package com.rakshak.alerts

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Geocoder
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.PowerManager
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.rakshak.MainActivity
import com.rakshak.RakshakApplication
import com.rakshak.data.AlertEvent
import com.rakshak.data.DeliveryRecord
import com.rakshak.data.EmergencyContact
import com.rakshak.data.MedicalProfile
import com.rakshak.data.RakshakSettings
import com.rakshak.detection.TriggerType
import com.rakshak.monitoring.MonitoringLifecycle
import com.rakshak.monitoring.MonitoringState
import com.rakshak.monitoring.RakshakLog
import com.rakshak.monitoring.MonitoringRecovery
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.toArgb
import kotlin.coroutines.resume

class AlertService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var type = TriggerType.FREE_FALL
    private var dryRun = false
    private var endAt = 0L
    private var tone: ToneGenerator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var updatesStopped = false
    private var lastLocation: android.location.Location? = null
    private var startedAt = 0L
    private var lastSentAt = 0L
    private var emergencyNumber = "112"
    private var tts: android.speech.tts.TextToSpeech? = null
    private var ttsReady = false
    private var sending = false
    private var startPending = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var followUpRunnable: Runnable? = null

    private val ticker = object : Runnable {
        override fun run() {
            MonitoringLifecycle.machine.touchAlertService()
            val remaining = ((endAt - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
            AlertState.update(AlertUiState(true, type, remaining, dryRun))
            if (remaining <= 0) { handler.removeCallbacks(this); sendPipeline() }
            else {
                playAlertPulse(remaining)
                updateNotification(remaining)
                handler.postDelayed(this, 1_000L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        MonitoringLifecycle.machine.touchAlertService()
        AlertController.ensureChannel(this)
        val locationGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val healthGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        val notification = buildNotification("Preparing alert")
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                var fgsType = (if (healthGranted) ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH else 0) or if (locationGranted) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
                if (Build.VERSION.SDK_INT >= 34 && fgsType == 0) fgsType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
                if (fgsType == 0) startForeground(NOTIFICATION_ID, notification)
                else startForeground(NOTIFICATION_ID, notification, fgsType)
            } else startForeground(NOTIFICATION_ID, notification)
        } catch (error: Exception) {
            RakshakLog.error("Rakshak/Alert", "Could not enter foreground alert service", error)
            com.rakshak.monitoring.MonitoringRecovery.postRestartNotice(this, "Emergency alert could not start. Check notification and location permissions.")
            stopSelf()
            return
        }
        val saved = getSharedPreferences(PREFS, MODE_PRIVATE)
        type = runCatching { TriggerType.valueOf(saved.getString("type", type.name) ?: type.name) }.getOrDefault(type)
        dryRun = saved.getBoolean("dry", false)
        endAt = saved.getLong("active_end", 0L)
        if (endAt > 0L) MonitoringLifecycle.machine.touchCountdownDeadline(endAt)
        startedAt = System.currentTimeMillis()
        updatesStopped = saved.getBoolean("updates_stopped", false)
        tts = android.speech.tts.TextToSpeech(this) { status ->
            ttsReady = status == android.speech.tts.TextToSpeech.SUCCESS
            if (!ttsReady) RakshakLog.alert("Text to speech initialization failed")
        }
        if (endAt > System.currentTimeMillis()) {
            if (MonitoringLifecycle.machine.state() == MonitoringState.MONITORING) MonitoringLifecycle.machine.acceptTrigger()
            val remaining = ((endAt - System.currentTimeMillis() + 999) / 1000).toInt()
            AlertState.update(AlertUiState(true, type, remaining, dryRun))
            startLocationRequest()
            requestAudioFocus()
            scheduleAlarm(endAt)
            handler.post(ticker)
            updateNotification(remaining)
            launchCountdownActivity(endAt)
        } else if (endAt > 0L) {
            handler.post { sendPipeline() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCountdown(intent)
            ACTION_CANCEL -> cancelAlert()
            ACTION_SEND -> sendPipeline()
            ACTION_UPGRADE -> {
                val upgraded = TriggerType.valueOf(intent.getStringExtra(EXTRA_TYPE) ?: TriggerType.IMPACT_FALL.name)
                if (AlertState.state.value.active) {
                    type = upgraded
                    AlertState.update(AlertState.state.value.copy(type = type))
                    updateNotification(AlertState.state.value.secondsRemaining)
                } else {
                    startCountdown(Intent(this, AlertService::class.java).setAction(ACTION_START).putExtra(EXTRA_TYPE, upgraded.name))
                }
            }
            ACTION_STOP_UPDATES -> {
                updatesStopped = true
                followUpRunnable?.let { handler.removeCallbacks(it) }
                followUpRunnable = null
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("updates_stopped", true).apply()
                AlertState.update(AlertState.state.value.copy(followUpActive = false, dialNumber = null))
                if (!AlertState.state.value.active) {
                    MonitoringLifecycle.machine.finish()
                    stopSelf()
                } else updateNotification(0)
            }
            null -> {
                if (endAt > System.currentTimeMillis() || AlertState.state.value.active) {
                    RakshakLog.alert("Sticky alert service restart; resuming active countdown")
                } else if (endAt > 0L) {
                    handler.post { sendPipeline() }
                } else stopSelf(startId)
            }
            else -> { RakshakLog.alert("Unknown alert service action: ${intent.action}"); stopSelf(startId) }
        }
        return START_REDELIVER_INTENT
    }

    private fun startCountdown(intent: Intent) {
        if (AlertState.state.value.active || startPending) return
        startPending = true
        type = runCatching { TriggerType.valueOf(intent.getStringExtra(EXTRA_TYPE) ?: "FREE_FALL") }.getOrDefault(TriggerType.FREE_FALL)
        scope.launch {
            val settings = runCatching { (application as RakshakApplication).preferences.settings.first() }
                .onFailure { RakshakLog.error("Rakshak/Alert", "Could not read alert settings", it) }.getOrNull()
            val duration = if (type == TriggerType.FREE_FALL) 10 else settings?.impactCountdown ?: 30
            handler.post {
                startPending = false
                followUpRunnable?.let { handler.removeCallbacks(it) }
                followUpRunnable = null
                dryRun = intent.getBooleanExtra(EXTRA_DRY_RUN, false) || settings?.testMode == true
                endAt = System.currentTimeMillis() + duration * 1_000L
                MonitoringLifecycle.machine.touchCountdownDeadline(endAt)
                startedAt = System.currentTimeMillis()
                updatesStopped = false
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putLong("active_end", endAt).putString("type", type.name).putBoolean("dry", dryRun).putBoolean("updates_stopped", false).apply()
                acquireWakeLock()
                AlertState.update(AlertUiState(true, type, duration, dryRun))
                scheduleAlarm(endAt)
                startLocationRequest()
                requestAudioFocus()
                handler.removeCallbacks(ticker)
                handler.post(ticker)
                updateNotification(duration)
                launchCountdownActivity(endAt)
                if (Build.VERSION.SDK_INT >= 34) {
                    val allowed = getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
                    if (!allowed) MonitoringRecovery.postFullScreenSettingsNotice(this@AlertService)
                }
                RakshakLog.alert("Countdown started for $type ($duration seconds)")
            }
        }
    }

    private fun launchCountdownActivity(deadline: Long) {
        val canOverlay = android.os.Build.VERSION.SDK_INT >= 23 &&
            android.provider.Settings.canDrawOverlays(this)
        val launch = Intent(this, CountdownActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TYPE, type.name)
            .putExtra("deadline", deadline)
        try {
            startActivity(launch)
        } catch (error: Exception) {
            RakshakLog.alert("Direct countdown launch blocked; full-screen intent remains fallback canOverlay=$canOverlay")
        }
    }

    private fun scheduleAlarm(at: Long) {
        val am = getSystemService(ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(this, 501, Intent(this, AlertAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (_: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }

    private fun startLocationRequest() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val client = LocationServices.getFusedLocationProviderClient(this)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { if (it != null) lastLocation = it }
        client.lastLocation.addOnSuccessListener { if (lastLocation == null || (it != null && it.accuracy < (lastLocation?.accuracy ?: Float.MAX_VALUE))) lastLocation = it }
    }

    private fun playAlertPulse(seconds: Int) {
        if (tone == null) tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }
            .onFailure { RakshakLog.error("Rakshak/Alert", "Could not start alert tone", it) }.getOrNull()
        val freeFall = type == TriggerType.FREE_FALL
        val pulses = if (freeFall && seconds <= 3) 2 else 1
        repeat(pulses) { i -> handler.postDelayed({ runCatching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 130) } }, (i * 380L)) }
        runCatching {
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(110, if (freeFall) 130 else 230))
            else @Suppress("DEPRECATION") vibrator.vibrate(110)
        }.onFailure { RakshakLog.error("Rakshak/Alert", "Alert vibration failed", it) }
        if (!freeFall && seconds % 8 == 0 && ttsReady) runCatching {
            tts?.speak("Are you okay?", android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "rakshak-alert")
        }.onFailure { RakshakLog.error("Rakshak/Alert", "Alert voice prompt failed", it) }
    }

    private fun requestAudioFocus() {
        runCatching {
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            ).build()
            audioManager?.requestAudioFocus(focusRequest!!)
        } else @Suppress("DEPRECATION") audioManager?.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }.onFailure { RakshakLog.error("Rakshak/Alert", "Could not request alert audio focus", it) }
    }

    private fun sendPipeline() {
        if (AlertState.state.value.complete || sending) return
        if (MonitoringLifecycle.machine.state() == MonitoringState.MONITORING) MonitoringLifecycle.machine.acceptTrigger()
        if (!MonitoringLifecycle.machine.beginSending()) {
            RakshakLog.alert("Send ignored; alert state=${MonitoringLifecycle.machine.state()}")
            return
        }
        sending = true
        handler.removeCallbacks(ticker)
        stopSignals()
        acquireWakeLock()
        scope.launch {
          try {
            val app = application as RakshakApplication
            val profile = app.database.dao().medicalProfile().first() ?: MedicalProfile()
            val settings = app.preferences.settings.first()
            emergencyNumber = settings.emergencyNumber
            val contacts = app.database.dao().getContacts()
            val location = lastLocation ?: lastKnownLocation()
            startLocationRequest()
            val message = createMessage(profile, type, location)
            if (dryRun || settings.testMode) {
                app.database.dao().log(AlertEvent(triggerType = type.name, outcome = "dry run"))
                releaseWakeLock()
                handler.post {
                    AlertState.update(AlertUiState(false, type, 0, true, message, true))
                    updateNotification("Test complete. Nothing was sent.")
                    MonitoringLifecycle.machine.finish()
                    handler.postDelayed({ stopSelf() }, 60_000L)
                }
                return@launch
            }
            SimResolver.persistIfChanged(this@AlertService, settings.simSubscriptionId)
            var sendRequested = 0
            val hasSmsPermission = ContextCompat.checkSelfPermission(this@AlertService, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
            if (contacts.isEmpty()) {
                RakshakLog.alert("No emergency contacts; SMS skipped")
            } else if (!hasSmsPermission) {
                contacts.forEach { app.database.dao().addDelivery(DeliveryRecord(recipientName = it.name, recipientNumber = it.number, status = "Failed: allow SMS in Settings")) }
            } else {
                contacts.forEach { contact -> if (sendToContact(contact, message, settings, location)) sendRequested++ }
            }
            placeEmergencyCall(settings.emergencyNumber)
            launch { sendReverseAddress(profile, contacts, location, settings) }
            val sendSummary = when {
                contacts.isEmpty() -> "No SMS sent. Add an emergency contact."
                !hasSmsPermission -> "No SMS sent. Allow SMS permission in Settings."
                sendRequested == contacts.size -> "SMS requested for all ${contacts.size} contacts."
                else -> "SMS requested for $sendRequested of ${contacts.size} contacts. Check delivery status."
            }
            app.database.dao().log(AlertEvent(triggerType = type.name, outcome = sendSummary))
            val follow = !updatesStopped
            releaseWakeLock()
            handler.post {
                AlertState.update(AlertUiState(false, type, 0, false, null, true, follow, settings.emergencyNumber))
                updateNotification(sendSummary)
                if (follow) {
                    MonitoringLifecycle.machine.beginFollowUp()
                    scheduleFollowUp(settings, location)
                } else MonitoringLifecycle.machine.finish()
                handler.postDelayed({ if (!updatesStopped) stopSelf() }, (10 * 60_000L - (System.currentTimeMillis() - startedAt)).coerceAtLeast(15_000L))
            }
          } catch (error: Exception) {
            RakshakLog.error("Rakshak/Alert", "Emergency message pipeline failed", error)
            releaseWakeLock()
            runCatching { (application as RakshakApplication).database.dao().log(AlertEvent(triggerType = type.name, outcome = "Failed: ${error.javaClass.simpleName}")) }
            handler.post {
                AlertState.update(AlertUiState(false, type, 0, dryRun, null, true))
                updateNotification("Alert could not send. Check contacts, permissions, and SIM service.")
                MonitoringLifecycle.machine.finish()
                handler.postDelayed({ stopSelf() }, 60_000L)
            }
          }
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld != true) {
                wakeLock = (getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Rakshak:AlertCountdown")
                    .apply { setReferenceCounted(false); acquire(10 * 60_000L) }
            }
        }.onFailure { RakshakLog.error("Rakshak/Alert", "Could not hold CPU awake for alert", it) }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    private suspend fun awaitPreciseLocation(): android.location.Location? = suspendCancellableCoroutine { continuation ->
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) { continuation.resume(null); return@suspendCancellableCoroutine }
        LocationServices.getFusedLocationProviderClient(this).getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location -> if (continuation.isActive) continuation.resume(location) }
            .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
    }

    private suspend fun lastKnownLocation(): android.location.Location? = suspendCancellableCoroutine { c ->
        try { LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { if (c.isActive) c.resume(it) }.addOnFailureListener { if (c.isActive) c.resume(null) } }
        catch (_: SecurityException) { c.resume(null) }
    }

    private fun createMessage(profile: MedicalProfile, trigger: TriggerType, location: android.location.Location?): String {
        val whenText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val place = location?.let {
            val ageMs = System.currentTimeMillis() - it.time
            val freshness = if (ageMs > 30_000L) "old location ${ageMs / 1000}s" else "fresh"
            "https://maps.google.com/?q=${it.latitude},${it.longitude} (${it.accuracy.toInt()} m, $freshness, $whenText)"
        } ?: "Location unavailable ($whenText)"
        val kind = when (trigger) { TriggerType.FREE_FALL -> "a fall"; TriggerType.IMPACT_FALL -> "a hard impact"; TriggerType.VEHICLE_CRASH -> "a vehicle crash"; TriggerType.MANUAL_SOS -> "an SOS" }
        val medical = buildString {
            append("Blood: ${profile.bloodGroup.ifBlank { "not set" }}")
            if (profile.allergies.isNotBlank()) append(". Allergies: ${profile.allergies}")
            if (profile.conditions.isNotBlank()) append(". Conditions: ${profile.conditions}")
            if (profile.medications.isNotBlank()) append(". Meds: ${profile.medications}")
            if (profile.homeAddress.isNotBlank()) append(". Home: ${profile.homeAddress}")
        }
        return "EMERGENCY: ${profile.name.ifBlank { "Rakshak user" }} may have had $kind. Location: $place. $medical. Please call ${profile.name.ifBlank { "them" }} or send help."
    }

    private suspend fun sendToContact(contact: EmergencyContact, message: String, settings: RakshakSettings, location: android.location.Location?): Boolean {
        val app = application as RakshakApplication
        val rowId = app.database.dao().addDelivery(DeliveryRecord(recipientName = contact.name, recipientNumber = contact.number, status = "Sending", latitude = location?.latitude, longitude = location?.longitude, accuracyMeters = location?.accuracy))
        try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) throw SecurityException("SMS permission is missing")
            val manager = SimResolver.smsManager(this, settings.simSubscriptionId)
            val parts = manager.divideMessage(message)
            SmsPartTracker.begin(rowId, parts.size)
            val sent = ArrayList<PendingIntent>()
            val delivered = ArrayList<PendingIntent>()
            parts.forEachIndexed { index, _ ->
                sent += statusPending(rowId, "sent", index)
                delivered += statusPending(rowId, "delivered", index + 100)
            }
            try {
                manager.sendMultipartTextMessage(contact.number, null, parts, sent, delivered)
            } catch (selectedSimError: Exception) {
                val fallback = SimResolver.smsManager(this, -1)
                if (fallback === manager) throw selectedSimError
                fallback.sendMultipartTextMessage(contact.number, null, parts, sent, delivered)
            }
            lastSentAt = System.currentTimeMillis()
            return true
        } catch (e: Exception) {
            val reason = when (e) {
                is SecurityException -> "Failed: allow SMS permission in Settings"
                else -> "Queued: check SIM service or balance"
            }
            app.database.dao().updateDelivery(rowId, reason)
            if (e !is SecurityException) scheduleRetry(contact, message, settings, location, rowId)
            return false
        }
    }

    private fun smsManager(subscriptionId: Int): SmsManager = SimResolver.smsManager(this, subscriptionId)

    private fun statusPending(rowId: Long, state: String, part: Int): PendingIntent {
        val intent = Intent(this, SmsStatusReceiver::class.java).putExtra("row_id", rowId).putExtra("status", state)
        return PendingIntent.getBroadcast(this, (rowId * 1000 + part).toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun scheduleRetry(contact: EmergencyContact, message: String, settings: RakshakSettings, location: android.location.Location?, rowId: Long) {
        val began = System.currentTimeMillis()
        lateinit var retry: Runnable
        retry = object : Runnable {
            override fun run() {
            if (System.currentTimeMillis() - began > 10 * 60_000L) { scope.launch { (application as RakshakApplication).database.dao().updateDelivery(rowId, "Failed: check SIM service or balance") }; return }
                scope.launch {
                    try {
                        val manager = SimResolver.smsManager(this@AlertService, settings.simSubscriptionId)
                        val parts = manager.divideMessage(message)
                        SmsPartTracker.begin(rowId, parts.size)
                        val sent = ArrayList<PendingIntent>()
                        val delivered = ArrayList<PendingIntent>()
                        parts.forEachIndexed { index, _ ->
                            sent += statusPending(rowId, "sent", index)
                            delivered += statusPending(rowId, "delivered", index + 100)
                        }
                        manager.sendMultipartTextMessage(contact.number, null, parts, sent, delivered)
                    } catch (_: Exception) { handler.postDelayed(retry, 15_000L) }
                }
            }
        }
        handler.postDelayed(retry, 15_000L)
    }

    private suspend fun sendReverseAddress(profile: MedicalProfile, contacts: List<EmergencyContact>, location: android.location.Location?, settings: RakshakSettings) {
        if (location == null || !Geocoder.isPresent() || contacts.isEmpty()) return
        try {
            @Suppress("DEPRECATION") val address = withTimeoutOrNull(5_000L) { Geocoder(this@AlertService, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()?.getAddressLine(0) }
            if (!address.isNullOrBlank()) sendSimpleSms(contacts, "Nearest address: $address.", settings)
        } catch (_: Exception) { }
    }

    private fun sendSimpleSms(contacts: List<EmergencyContact>, body: String, settings: RakshakSettings) {
        if (dryRun || ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return
        contacts.forEach { c -> runCatching { SimResolver.smsManager(this, settings.simSubscriptionId).sendTextMessage(c.number, null, body, null, null) } }
    }

    private fun placeEmergencyCall(number: String) {
        try {
            val dial = Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(dial)
            RakshakLog.alert("Opened dialer for $number. User must press Call.")
        } catch (error: Exception) {
            RakshakLog.error("Rakshak/Alert", "Could not open dialer", error)
        }
    }

    private fun scheduleFollowUp(settings: RakshakSettings, initial: android.location.Location?) {
        if (updatesStopped || dryRun || System.currentTimeMillis() - startedAt > 10 * 60_000L) return
        followUpRunnable = object : Runnable {
            override fun run() {
                if (updatesStopped || dryRun || System.currentTimeMillis() - startedAt > 10 * 60_000L) {
                    MonitoringLifecycle.machine.finish()
                    return
                }
                val client = LocationServices.getFusedLocationProviderClient(this@AlertService)
                val fine = ContextCompat.checkSelfPermission(this@AlertService, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = ContextCompat.checkSelfPermission(this@AlertService, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!fine && !coarse) {
                    scheduleFollowUp(settings, initial)
                    return
                }
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { now ->
                    val previous = lastLocation ?: initial
                    if (now != null && (previous == null || previous.distanceTo(now) > 25f)) {
                        val message = "Update ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())}: https://maps.google.com/?q=${now.latitude},${now.longitude} (~${now.accuracy.toInt()} m)"
                        scope.launch {
                            val latest = (application as RakshakApplication).preferences.settings.first()
                            if (latest.testMode) return@launch
                            (application as RakshakApplication).database.dao().getContacts().forEach {
                                runCatching { SimResolver.smsManager(this@AlertService, latest.simSubscriptionId).sendTextMessage(it.number, null, message, null, null) }
                            }
                        }
                        lastLocation = now
                    }
                    scheduleFollowUp(settings, now ?: initial)
                }.addOnFailureListener { scheduleFollowUp(settings, initial) }
            }
        }
        handler.postDelayed(followUpRunnable!!, settings.locationInterval * 1_000L)
    }

    private fun cancelAlert() {
        handler.removeCallbacks(ticker)
        followUpRunnable?.let { handler.removeCallbacks(it) }
        followUpRunnable = null
        stopSignals()
        val am = getSystemService(ALARM_SERVICE) as AlarmManager
        am.cancel(PendingIntent.getBroadcast(this, 501, Intent(this, AlertAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        scope.launch { (application as RakshakApplication).database.dao().log(AlertEvent(triggerType = type.name, outcome = "cancelled")) }
        if (type == TriggerType.FREE_FALL) startService(Intent(this, com.rakshak.monitoring.MonitoringService::class.java).setAction(com.rakshak.monitoring.MonitoringService.ACTION_FREE_FALL_CANCELLED))
        releaseWakeLock()
        MonitoringLifecycle.machine.finish()
        AlertState.update(AlertUiState(false, type, 0, dryRun, null, true))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopSignals() {
        runCatching { tone?.release() }; tone = null
        runCatching { if (Build.VERSION.SDK_INT >= 26) focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) } }
        runCatching { (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).cancel() }
    }

    private fun notificationText(): String = when (type) { TriggerType.FREE_FALL -> "Free fall detected"; TriggerType.IMPACT_FALL -> "Possible hard impact"; TriggerType.VEHICLE_CRASH -> "Possible vehicle crash"; TriggerType.MANUAL_SOS -> "SOS alert" }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, CountdownActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TYPE, type.name)
            .putExtra("deadline", endAt)
        val open = PendingIntent.getActivity(this, 502, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopUpdates = PendingIntent.getService(this, 503, Intent(this, AlertService::class.java).setAction(ACTION_STOP_UPDATES), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val call = PendingIntent.getActivity(this, 504, Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$emergencyNumber")), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val fullScreenAllowed = Build.VERSION.SDK_INT < 34 || runCatching { getSystemService(NotificationManager::class.java).canUseFullScreenIntent() }.getOrDefault(false)
        val builder = NotificationCompat.Builder(this, CHANNEL).setSmallIcon(com.rakshak.R.drawable.ic_stat_rakshak).setColor(com.rakshak.ui.theme.AlertRed.toArgb())
            .setContentTitle(notificationText()).setContentText(text).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setOngoing(true)
            .addAction(0, "Call emergency services", call)
            .addAction(0, "Stop sending updates", stopUpdates)
        if (fullScreenAllowed) builder.setFullScreenIntent(open, true) else builder.setContentIntent(open)
        return builder.build()
    }

    private fun updateNotification(seconds: Int) = updateNotification("Sending help in $seconds seconds")
    private fun updateNotification(text: String) { getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(text)) }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); followUpRunnable?.let { handler.removeCallbacks(it) }; followUpRunnable = null; stopSignals(); releaseWakeLock(); tts?.stop(); tts?.shutdown(); scope.cancel(); if (MonitoringLifecycle.machine.state() != MonitoringState.MONITORING) MonitoringLifecycle.machine.finish(); super.onDestroy() }

    companion object {
        const val ACTION_START = "com.rakshak.alerts.START"
        const val ACTION_CANCEL = "com.rakshak.alerts.CANCEL"
        const val ACTION_SEND = "com.rakshak.alerts.SEND"
        const val ACTION_UPGRADE = "com.rakshak.alerts.UPGRADE"
        const val ACTION_STOP_UPDATES = "com.rakshak.alerts.STOP_UPDATES"
        const val EXTRA_TYPE = "trigger_type"
        const val EXTRA_DRY_RUN = "dry_run"
        const val CHANNEL = "rakshak_alerts"
        const val NOTIFICATION_ID = 7010
        const val PREFS = "rakshak_alert_session"
    }
}

class AlertAlarmReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val svc = Intent(context, AlertService::class.java).setAction(AlertService.ACTION_SEND)
        ContextCompat.startForegroundService(context, svc)
    }
}

class SmsStatusReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("row_id", -1L)
        val kind = intent.getStringExtra("status") ?: return
        val success = resultCode == android.app.Activity.RESULT_OK
        val status = if (kind == "delivered") SmsPartTracker.onDelivered(id, success) else SmsPartTracker.onSent(id, success)
        if (status != null) kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { (context.applicationContext as RakshakApplication).database.dao().updateDelivery(id, status) }
    }
}
