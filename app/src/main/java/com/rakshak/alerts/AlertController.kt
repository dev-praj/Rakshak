package com.rakshak.alerts

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.app.Activity
import android.os.Build
import com.rakshak.detection.TriggerType
import com.rakshak.monitoring.MonitoringLifecycle
import com.rakshak.monitoring.RakshakLog
import com.rakshak.monitoring.MonitoringRecovery
import com.rakshak.monitoring.SafeServiceStarter

object AlertController {
    fun begin(context: Context, type: TriggerType, dryRun: Boolean, launchActivity: Boolean = false): Boolean {
        if (!MonitoringLifecycle.machine.acceptTrigger()) {
            RakshakLog.alert("DIAG_TRIGGER_REJECTED type=${type.name} state=${MonitoringLifecycle.machine.state()} stateAgeMs=${MonitoringLifecycle.machine.enteredDuration()}")
            return false
        }
        if (!com.rakshak.monitoring.safeRun("Rakshak/Alert", "Could not create alert notification channel", false) {
                ensureChannel(context)
                true
            }
        ) {
            MonitoringLifecycle.machine.finish()
            return false
        }
        val intent = Intent(context, AlertService::class.java).setAction(AlertService.ACTION_START)
            .putExtra(AlertService.EXTRA_TYPE, type.name).putExtra(AlertService.EXTRA_DRY_RUN, dryRun)
        val started = SafeServiceStarter.startForegroundService(
            context,
            intent,
            "emergency alert",
        ) {
            MonitoringLifecycle.machine.finish()
            MonitoringRecovery.postRestartNotice(context)
        }
        if (started && launchActivity && context is Activity) {
            runCatching { context.startActivity(Intent(context, CountdownActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
                .onFailure { RakshakLog.error("Rakshak/Alert", "Countdown screen could not open; foreground alert remains active", it) }
        }
        return started
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(AlertService.CHANNEL, "Emergency alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Countdowns for possible accidents"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            enableLights(true)
            setBypassDnd(true)
            setSound(android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI, android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
        })
    }
}
