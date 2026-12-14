package com.rakshak.monitoring

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.HandlerThread
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityRecognitionClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.rakshak.MainActivity
import com.rakshak.R
import com.rakshak.RakshakApplication
import com.rakshak.data.AlertEvent
import com.rakshak.detection.DetectionEngine
import com.rakshak.detection.DetectorConfig
import com.rakshak.alerts.AlertController
import com.rakshak.detection.TriggerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.toArgb

class MonitoringService : Service(), SensorEventListener {
    private val serviceStartedAt = android.os.SystemClock.elapsedRealtime()
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null
    @Volatile private var latestGyro = 0f
    @Volatile private var currentSpeed: Float? = null
    @Volatile private var engine = DetectionEngine(DetectorConfig(), android.os.SystemClock.elapsedRealtime())
    @Volatile private var detectorConfig = DetectorConfig()
    @Volatile private var testMode = false
    private var accelerometerMaxG: Float? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sensorThread: HandlerThread? = null
    private var sensorHandler: android.os.Handler? = null
    private val detectedEvents = Channel<com.rakshak.detection.DetectionEvent>(8)
    private var locationCallback: LocationCallback? = null
    private var activityClient: ActivityRecognitionClient? = null
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    @Volatile private var monitoringEnabled = false
    @Volatile private var stopRequested = false
    private var lastResetGeneration = MonitoringLifecycle.machine.resetGeneration
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastAccelerometerNanos = 0L
    private var sensorSampleCount = 0
    private var sensorRateWindowAt = android.os.SystemClock.elapsedRealtime()

    override fun onCreate() {
        super.onCreate()
        createChannel()
        if (!enterForeground()) return
        acquireMonitoringWakeLock()
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        accelerometerMaxG = accelerometer?.maximumRange?.div(SensorManager.GRAVITY_EARTH)
        RakshakLog.detector("Accelerometer range=${accelerometerMaxG?.let { "%.1f".format(it) } ?: "unknown"} g")
        sensorThread = HandlerThread("RakshakSensorSampling").apply { start() }
        sensorHandler = android.os.Handler(sensorThread!!.looper)
        registerSensors()
        configureDetection()
        consumeDetectedEvents()
        startHeartbeat()
        startLocationSampling()
        startActivityRecognition()
    }

    private fun enterForeground(): Boolean {
        val locationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val healthGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val type = (if (healthGranted) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0) or if (locationGranted) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
                if (Build.VERSION.SDK_INT >= 34 && type == 0) {
                    RakshakLog.service("Cannot start monitoring: location or activity permission required on this Android version")
                    MonitoringRecovery.postRestartNotice(this, "Allow Location or Activity permission so Rakshak can keep monitoring.")
                    stopSelf()
                    return false
                }
                if (type == 0) startForeground(NOTIFICATION_ID, notification())
                else startForeground(NOTIFICATION_ID, notification(), type)
            } else startForeground(NOTIFICATION_ID, notification())
            true
        } catch (error: Exception) {
            RakshakLog.error("Rakshak/Service", "Could not enter foreground monitoring", error)
            MonitoringRecovery.postRestartNotice(this, "Rakshak could not start monitoring. Check app permissions, then tap to restart.")
            stopSelf()
            false
        }
    }

    private fun registerSensors() {
        val handler = sensorHandler ?: return
        fun register(sensor: Sensor?, name: String): Boolean {
            if (sensor == null) {
                RakshakLog.service("$name sensor is unavailable")
                return false
            }
            val highRate = try { sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_FASTEST, 0, handler) }
            catch (error: SecurityException) {
                RakshakLog.error("Rakshak/Service", "$name high-rate sensor permission denied; falling back", error)
                false
            } catch (error: RuntimeException) {
                RakshakLog.error("Rakshak/Service", "$name sensor registration failed; falling back", error)
                false
            }
            if (highRate) return true
            return try {
                sensorManager.registerListener(this, sensor, 10_000, 0, handler).also {
                    RakshakLog.service("$name sensor fallback registered at 100 Hz: $it")
                }
            } catch (error: Exception) {
                RakshakLog.error("Rakshak/Service", "$name sensor fallback registration failed", error)
                false
            }
        }
        val accelerometerReady = register(accelerometer, "Accelerometer")
        register(gyroscope, "Gyroscope")
        if (!accelerometerReady) MonitoringRecovery.postRestartNotice(this, "Rakshak could not read the accelerometer. Check this phone's sensor settings, then tap to restart.")
    }

    private fun configureDetection() {
        serviceScope.launch {
            val prefs = (application as RakshakApplication).preferences
            prefs.settings.collect { settings ->
                monitoringEnabled = settings.monitoring
                testMode = settings.testMode
                val next = DetectorConfig(settings.sensitivity, settings.detectFreeFall, settings.detectImpact, settings.detectCrash, accelerometerMaxG)
                if (next != detectorConfig) {
                    detectorConfig = next
                    engine = DetectionEngine(detectorConfig, serviceStartedAt)
                }
                RakshakLog.service("Detection settings loaded; monitoring=${settings.monitoring} sensitivity=${settings.sensitivity} freeFall=${settings.detectFreeFall} impact=${settings.detectImpact} crash=${settings.detectCrash} testMode=${settings.testMode}")
            }
        }
    }

    private fun consumeDetectedEvents() {
        serviceScope.launch {
            for (event in detectedEvents) {
                RakshakLog.detector("Trigger detected: ${event.type}")
                runCatching { (application as RakshakApplication).database.dao().log(AlertEvent(triggerType = event.type.name, outcome = "triggered")) }
                    .onFailure { RakshakLog.error("Rakshak/Detector", "Could not save trigger", it) }
                if (event.upgradesCurrentAlert) {
                    if (MonitoringLifecycle.machine.state() == MonitoringState.COUNTDOWN) {
                        try { startService(Intent(this@MonitoringService, com.rakshak.alerts.AlertService::class.java).setAction(com.rakshak.alerts.AlertService.ACTION_UPGRADE).putExtra("type", event.type.name)) }
                        catch (error: Exception) { RakshakLog.error("Rakshak/Alert", "Could not upgrade the active alert", error) }
                    }
                } else {
                    AlertController.begin(this@MonitoringService, event.type, dryRun = testMode)
                }
            }
        }
    }

    private fun startHeartbeat() {
        serviceScope.launch {
            val preferences = (application as RakshakApplication).preferences
            while (true) {
                runCatching { preferences.setHeartbeat() }
                    .onFailure { RakshakLog.error("Rakshak/Service", "Could not write monitoring heartbeat", it) }
                MonitoringLifecycle.machine.guardStale()
                kotlinx.coroutines.delay(30_000L)
            }
        }
    }

    private fun startLocationSampling() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val client = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 3_000L).setMinUpdateIntervalMillis(1_500L).build()
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) { currentSpeed = result.lastLocation?.let { if (it.hasSpeed()) it.speed * 3.6f else 0f } }
        }
        try { client.requestLocationUpdates(request, locationCallback!!, mainHandler.looper) } catch (_: SecurityException) { }
    }

    private fun startActivityRecognition() {
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return
        activityClient = ActivityRecognition.getClient(this)
        val intent = Intent(this, VehicleActivityReceiver::class.java)
        val pending = PendingIntent.getBroadcast(this, 401, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { activityClient?.requestActivityUpdates(5_000L, pending) } catch (_: SecurityException) { }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
            latestGyro = kotlin.math.sqrt(event.values.sumOf { it.toDouble() * it }.toFloat())
            return
        }
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        sensorSampleCount++
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (lastAccelerometerNanos != 0L) {
            val gapMs = (event.timestamp - lastAccelerometerNanos) / 1_000_000L
            if (gapMs > 500L) {
                val powerManager = getSystemService(POWER_SERVICE) as PowerManager
                RakshakLog.detector("DIAG_SAMPLE_GAP gapMs=$gapMs screenInteractive=${powerManager.isInteractive}")
            }
        }
        lastAccelerometerNanos = event.timestamp
        val rateWindow = nowElapsed - sensorRateWindowAt
        if (rateWindow >= 10_000L) {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            val sampleRate = sensorSampleCount * 1000f / rateWindow
            RakshakLog.detector("DIAG_SENSOR_RATE hz=${"%.1f".format(sampleRate)} screenInteractive=${powerManager.isInteractive}")
            sensorSampleCount = 0
            sensorRateWindowAt = nowElapsed
        }
        // Sensor timestamps use the same monotonic elapsed-realtime time base.
        // Use sample time instead of callback time so UI scheduling delay cannot
        // stretch a short free-fall into a false trigger or hide a real one.
        val t = event.timestamp / 1_000_000L
        val magnitude = kotlin.math.sqrt(event.values.sumOf { it.toDouble() * it }.toFloat()) / SensorManager.GRAVITY_EARTH
        SensorStream.push(magnitude)
        if (MonitoringLifecycle.machine.state() != MonitoringState.MONITORING) return
        val generation = MonitoringLifecycle.machine.resetGeneration
        if (generation != lastResetGeneration) {
            lastResetGeneration = generation
            engine = DetectionEngine(detectorConfig, t)
            SensorStream.reset()
            RakshakLog.detector("Detector buffers reset after alert")
        }
        val nearDesk = magnitude in com.rakshak.detection.DetectorThresholds.DESK_MIN_G..com.rakshak.detection.DetectorThresholds.DESK_MAX_G && latestGyro < com.rakshak.detection.DetectorThresholds.DESK_MAX_GYRO
        val events = engine.sample(t, magnitude, latestGyro, currentSpeed, VehicleState.inVehicle, nearDesk)
        events.forEach { detectedEvents.trySend(it) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRequested = true
            serviceScope.launch { (application as RakshakApplication).preferences.setMonitoring(false); releaseMonitoringWakeLock(); stopSelf() }
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_FREE_FALL_CANCELLED) {
            sensorHandler?.post { engine.recordCancelledFreeFall(android.os.SystemClock.elapsedRealtime()) }
            return START_STICKY
        }

        if (intent == null) {
            RakshakLog.service("Sticky service restart received")
            serviceScope.launch {
                val enabled = (application as RakshakApplication).preferences.settings.first().monitoring
                monitoringEnabled = enabled
                if (!enabled) stopSelf(startId)
            }
        }
        return START_STICKY
    }

    private fun acquireMonitoringWakeLock() {
        runCatching {
            if (wakeLock?.isHeld != true) {
                wakeLock = (getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "Rakshak:Monitoring",
                ).apply { setReferenceCounted(false); acquire() }
            }
        }.onFailure { RakshakLog.error("Rakshak/Service", "Could not hold monitoring wake lock", it) }
    }

    private fun releaseMonitoringWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (monitoringEnabled && !stopRequested) {
            RakshakLog.service("Task removed; scheduling monitoring recovery")
            MonitoringRecovery.scheduleRestart(this, 10_000L, countAsCrash = false)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        RakshakLog.service("Monitoring service destroyed; requestedStop=$stopRequested enabled=$monitoringEnabled")
        releaseMonitoringWakeLock()
        if (::sensorManager.isInitialized) sensorManager.unregisterListener(this)
        sensorThread?.quitSafely()
        sensorThread = null
        sensorHandler = null
        locationCallback?.let { com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(it) }
        activityClient?.let {
            val pi = PendingIntent.getBroadcast(this, 401, Intent(this, VehicleActivityReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            it.removeActivityUpdates(pi)
        }
        serviceScope.cancel()
        detectedEvents.close()
        if (monitoringEnabled && !stopRequested) MonitoringRecovery.scheduleRestart(this, 5_000L, countAsCrash = false)
        super.onDestroy()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Safety monitoring", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(com.rakshak.R.drawable.ic_stat_rakshak)
            .setColor(com.rakshak.ui.theme.Ultraviolet.toArgb())
            .setContentTitle("Rakshak is monitoring")
            .setContentText("Fall and crash monitoring is active.")
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.rakshak.monitoring.STOP"
        const val ACTION_FREE_FALL_CANCELLED = "com.rakshak.monitoring.FREE_FALL_CANCELLED"
        const val CHANNEL = "rakshak_monitoring"
        const val NOTIFICATION_ID = 7001
    }
}

class VehicleActivityReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = com.google.android.gms.location.ActivityRecognitionResult.extractResult(intent)
        VehicleState.inVehicle = result?.mostProbableActivity?.type == com.google.android.gms.location.DetectedActivity.IN_VEHICLE
    }
}

class BootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = (context.applicationContext as RakshakApplication).preferences.settings.first()
                if (settings.monitoring) MonitoringStarter.start(context, "boot completed")
            } catch (error: Exception) { RakshakLog.error("Rakshak/Service", "Boot recovery failed", error) }
            pending.finish()
        }
    }
}
