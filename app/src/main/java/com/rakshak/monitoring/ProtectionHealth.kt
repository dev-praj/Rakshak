package com.rakshak.monitoring

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.rakshak.data.RakshakSettings

data class HealthItem(
    val id: String,
    val title: String,
    val detail: String,
    val required: Boolean,
    val fixLabel: String,
    val fix: Intent?,
)

data class ProtectionReport(
    val items: List<HealthItem>,
    val requiredOk: Boolean,
    val covered: Boolean,
) {
    val problems get() = items
}

object ProtectionHealth {
    fun inspect(context: Context, settings: RakshakSettings, contactCount: Int): ProtectionReport {
        val items = mutableListOf<HealthItem>()
        fun granted(permission: String) =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= 33 && !granted(Manifest.permission.POST_NOTIFICATIONS)) {
            items += HealthItem("notifications", "Notifications", "Required so monitoring and countdowns can run.", true, "Fix", permissionSettings(context))
        }
        if (!granted(Manifest.permission.SEND_SMS)) {
            items += HealthItem("sms", "SMS", "Required to text your emergency contacts.", true, "Fix", permissionSettings(context))
        }
        if (contactCount < 1) {
            items += HealthItem("contacts", "Emergency contact", "Add at least one person to text.", true, "Fix", null)
        }
        if (!granted(Manifest.permission.ACCESS_FINE_LOCATION) && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            items += HealthItem("location", "Location", "Alerts will say location is unavailable.", false, "Fix", permissionSettings(context))
        } else if (Build.VERSION.SDK_INT >= 29 && !granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            items += HealthItem("background_location", "Background location", "Location may be missing if an alert starts while the app is closed.", false, "Fix", permissionSettings(context))
        }
        val locationManager = context.getSystemService(LocationManager::class.java)
        val locationOn = locationManager?.isLocationEnabled == true
        if (!locationOn) {
            items += HealthItem("location_off", "Location is off", "Turn on Location in system settings.", false, "Fix", Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
        if (Build.VERSION.SDK_INT >= 34 && !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) {
            items += HealthItem("fullscreen", "Lock-screen countdown", "Allow full-screen alerts so a countdown can appear over the lock screen.", true, "Fix", Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
        }
        val powerManager = context.getSystemService(PowerManager::class.java)
        if (Build.VERSION.SDK_INT >= 23 && !powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
            items += HealthItem("battery", "Battery optimisation", "The system may stop sensors when the screen is off.", false, "Fix", Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")))
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) {
            items += HealthItem("alarms", "Exact alarms", "The countdown may be delayed if Rakshak is closed.", false, "Fix", Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
        }
        if (airplane(context)) {
            items += HealthItem("airplane", "Airplane mode", "SMS and calls will not go through until it is off.", true, "Fix", Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
        }
        val telephony = context.getSystemService(TelephonyManager::class.java)
        if (!airplane(context) && telephony?.simState == TelephonyManager.SIM_STATE_ABSENT) {
            items += HealthItem("nosim", "No SIM", "Insert a SIM or SMS cannot send.", true, "Fix", null)
        }
        val battery = batteryPercent(context)
        if (battery != null && battery <= 15) {
            items += HealthItem("low_battery", "Low battery ($battery%)", "Charge the phone so monitoring can keep running.", false, "Fix", null)
        }
        if (settings.monitoring && !settings.detectFreeFall && !settings.detectImpact && !settings.detectCrash) {
            items += HealthItem("detectors", "All detectors off", "Turn on at least one detector in Settings.", true, "Fix", null)
        }

        val requiredOk = items.none { it.required }
        val covered = settings.monitoring && requiredOk && !settings.testMode
        return ProtectionReport(items, requiredOk, covered)
    }

    private fun permissionSettings(context: Context) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))

    private fun airplane(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1

    private fun batteryPercent(context: Context): Int? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return (level * 100) / scale
    }
}
