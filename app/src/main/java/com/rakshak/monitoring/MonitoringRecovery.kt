package com.rakshak.monitoring

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rakshak.MainActivity
import com.rakshak.RakshakApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import androidx.compose.ui.graphics.toArgb

object MonitoringRecovery {
    const val CHANNEL = "rakshak_recovery"
    const val NOTIFICATION_ID = 7015
    const val EXTRA_RESTART = "com.rakshak.monitoring.RESTART_FROM_NOTICE"
    const val EXTRA_FULLSCREEN_SETTINGS = "com.rakshak.alerts.OPEN_FULLSCREEN_SETTINGS"
    private const val PREFS = "rakshak_recovery"
    private const val CRASH_TIMES = "crash_times"
    private const val CRASH_WINDOW_MS = 120_000L

    fun initialize(context: Context) {
        ensureChannel(context)
        installCrashHandler(context.applicationContext)
        val request = PeriodicWorkRequestBuilder<MonitoringWatchdogWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("rakshak_monitor_watchdog", ExistingPeriodicWorkPolicy.KEEP, request)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val settings = (context.applicationContext as RakshakApplication).preferences.settings.first()
                if (settings.monitoring) {
                    delayStart(context)
                    MonitoringStarter.start(context, "app startup")
                }
            }.onFailure { RakshakLog.error("Rakshak/Service", "Startup recovery failed", it) }
        }
    }

    private suspend fun delayStart(context: Context) = withContext(Dispatchers.IO) { kotlinx.coroutines.delay(500L) }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Monitoring recovery", NotificationManager.IMPORTANCE_HIGH))
    }

    fun postRestartNotice(context: Context, message: String = "Rakshak stopped monitoring. Tap to restart.") {
        ensureChannel(context)
        val launch = Intent(context, MainActivity::class.java).putExtra(EXTRA_RESTART, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, 741, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(com.rakshak.R.drawable.ic_stat_rakshak)
            .setColor(com.rakshak.ui.theme.Ultraviolet.toArgb())
            .setContentTitle("Rakshak needs attention")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    fun postFullScreenSettingsNotice(context: Context) {
        ensureChannel(context)
        val launch = Intent(context, MainActivity::class.java).putExtra(EXTRA_FULLSCREEN_SETTINGS, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, 743, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(com.rakshak.R.drawable.ic_stat_rakshak)
            .setColor(com.rakshak.ui.theme.Ultraviolet.toArgb())
            .setContentTitle("Allow Rakshak countdowns")
            .setContentText("Enable full-screen intents so emergency countdowns appear on the lock screen.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Enable full-screen intents so emergency countdowns appear on the lock screen."))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    fun scheduleRestart(context: Context, delayMs: Long = 5_000L, countAsCrash: Boolean = false) {
        if (countAsCrash && !crashRestartAllowed(context)) {
            postRestartNotice(context, "Rakshak stopped monitoring after repeated errors. Tap to restart.")
            return
        }
        val intent = Intent(context, CrashRestartReceiver::class.java).putExtra("count_as_crash", countAsCrash)
        val pending = PendingIntent.getBroadcast(context, 742, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(AlarmManager::class.java)
        val at = System.currentTimeMillis() + delayMs
        try {
            if (Build.VERSION.SDK_INT >= 23) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
            else alarm.set(AlarmManager.RTC_WAKEUP, at, pending)
        } catch (error: Exception) {
            RakshakLog.error("Rakshak/Service", "Could not schedule a monitoring restart", error)
            postRestartNotice(context)
        }
    }

    private fun installCrashHandler(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { writeRotatingCrashLog(context, thread, error) }
                .onFailure { RakshakLog.error("Rakshak/Service", "Could not write crash log", it) }
            if (isMonitoringEnabled(context)) scheduleRestart(context, countAsCrash = true)
            previous?.uncaughtException(thread, error)
        }
    }

    private fun writeRotatingCrashLog(context: Context, thread: Thread, error: Throwable) {
        val writer = StringWriter()
        error.printStackTrace(PrintWriter(writer))
        val line = "${System.currentTimeMillis()} thread=${thread.name}\n${writer}\n"
        val file = File(context.filesDir, "rakshak-crash.log")
        synchronized(this) {
            val old = if (file.exists()) file.readBytes() else byteArrayOf()
            val appended = old + line.toByteArray(StandardCharsets.UTF_8)
            val retained = if (appended.size > 50 * 1024) appended.copyOfRange(appended.size - 50 * 1024, appended.size) else appended
            FileOutputStream(file, false).use { it.write(retained) }
        }
    }

    private fun crashRestartAllowed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val times = prefs.getString(CRASH_TIMES, "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.filter { now - it < CRASH_WINDOW_MS }
        return times.size < 3
    }

    private fun recordCrash(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val recent = prefs.getString(CRASH_TIMES, "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.filter { now - it < CRASH_WINDOW_MS }
        val updated = (recent + now).takeLast(3)
        prefs.edit().putString(CRASH_TIMES, updated.joinToString(",")).apply()
        return updated.size
    }

    private fun isMonitoringEnabled(context: Context): Boolean =
        runCatching { kotlinx.coroutines.runBlocking(Dispatchers.IO) { (context.applicationContext as RakshakApplication).preferences.settings.first().monitoring } }.getOrDefault(false)

    internal suspend fun handleCrashRestart(context: Context, countAsCrash: Boolean) {
        if (!isMonitoringEnabled(context)) return
        val count = if (countAsCrash) recordCrash(context) else 0
        if (countAsCrash && count >= 3) {
            postRestartNotice(context, "Rakshak stopped monitoring after repeated errors. Tap to restart.")
        } else {
            MonitoringStarter.start(context, "crash recovery")
        }
    }
}

object MonitoringStarter {
    fun start(context: Context, reason: String) {
        try {
            RakshakLog.service("DIAG_FGS_START reason=$reason")
            ContextCompat.startForegroundService(context, Intent(context, MonitoringService::class.java))
            RakshakLog.service("Monitoring service start requested: $reason")
        } catch (error: Exception) {
            RakshakLog.error("Rakshak/Service", "Monitoring service could not start: $reason", error)
            MonitoringRecovery.postRestartNotice(context, "Rakshak could not start monitoring. Tap to restart.")
        }
    }
}

class CrashRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { MonitoringRecovery.handleCrashRestart(context.applicationContext, intent?.getBooleanExtra("count_as_crash", false) == true) }
            finally { pending.finish() }
        }
    }
}

class MonitoringWatchdogWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val app = applicationContext as RakshakApplication
        val settings = app.preferences.settings.first()
        val heartbeat = app.preferences.heartbeat.first()
        if (settings.monitoring && (heartbeat == 0L || System.currentTimeMillis() - heartbeat > 120_000L)) {
            MonitoringStarter.start(applicationContext, "watchdog heartbeat expired")
        }
        Result.success()
    } catch (error: Exception) {
        RakshakLog.error("Rakshak/Service", "Monitoring watchdog failed", error)
        Result.retry()
    }
}
