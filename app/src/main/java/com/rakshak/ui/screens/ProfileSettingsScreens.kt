package com.rakshak.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telephony.SubscriptionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.core.content.ContextCompat
import com.rakshak.RakshakApplication
import com.rakshak.alerts.AlertService
import com.rakshak.alerts.SimResolver
import com.rakshak.data.DeliveryRecord
import com.rakshak.data.MedicalProfile
import com.rakshak.data.RakshakSettings
import com.rakshak.monitoring.RakshakLog
import com.rakshak.ui.components.RakshakTextAction
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.components.RakshakSwitch
import com.rakshak.ui.components.stickerpop.ChunkyButton
import com.rakshak.ui.components.stickerpop.ChunkyButtonStyle
import com.rakshak.ui.components.stickerpop.DiagonalColorHeader
import com.rakshak.ui.components.stickerpop.ScreenHeroArt
import com.rakshak.ui.components.stickerpop.ScreenHeader
import com.rakshak.ui.components.stickerpop.StickerCard
import com.rakshak.ui.components.stickerpop.StickerChip
import com.rakshak.ui.components.stickerpop.StickerTextField
import com.rakshak.ui.components.stickerpop.StaggeredEntrance
import kotlinx.coroutines.launch

@Composable
fun MedicalIdScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as RakshakApplication
    val colors = MachaTheme.colors
    val medicalTitleSize = if (LocalConfiguration.current.screenWidthDp <= 360) 36.sp else 44.sp
    val profile by app.database.dao().medicalProfile().collectAsState(initial = null)
    val current = profile ?: MedicalProfile()
    var name by remember(profile) { mutableStateOf(current.name) }
    var blood by remember(profile) { mutableStateOf(current.bloodGroup) }
    var allergies by remember(profile) { mutableStateOf(current.allergies) }
    var conditions by remember(profile) { mutableStateOf(current.conditions) }
    var medications by remember(profile) { mutableStateOf(current.medications) }
    var address by remember(profile) { mutableStateOf(current.homeAddress) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    StaggeredEntrance(index = 0, triggerKey = profile?.name.orEmpty()) {
      Box(Modifier.fillMaxSize().background(colors.background).imePadding()) {
       LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp).padding(bottom = 92.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            DiagonalColorHeader(200.dp, colors.cream, ScreenHeroArt.MedicalId, profile?.name.orEmpty()) {
                ScreenHeader("Medical ID", "Stored on this phone and included in emergency alerts.", Modifier.fillMaxWidth().padding(start = 20.dp, end = 80.dp, top = 16.dp), titleColor = colors.primaryText, subtitleColor = colors.primaryText, titleSize = medicalTitleSize)
            }
        }
        item { StickerTextField(name, { name = it }, label = "Name", modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { StickerTextField(blood, { blood = it }, label = "Blood group", modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { StickerTextField(allergies, { allergies = it }, label = "Allergies", modifier = Modifier.fillMaxWidth()) }
        item { StickerTextField(conditions, { conditions = it }, label = "Conditions", modifier = Modifier.fillMaxWidth()) }
        item { StickerTextField(medications, { medications = it }, label = "Medications", modifier = Modifier.fillMaxWidth()) }
        item { StickerTextField(address, { address = it }, label = "Home address", modifier = Modifier.fillMaxWidth()) }
       }
       ChunkyButton(
           text = if (saved) "Saved" else "Save medical ID",
           onClick = {
               scope.launch {
                   app.database.dao().saveMedicalProfile(
                       MedicalProfile(
                           name = name,
                           bloodGroup = blood,
                           allergies = allergies,
                           conditions = conditions,
                           medications = medications,
                           homeAddress = address,
                       ),
                   )
                   saved = true
               }
           },
           modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
           leadingIcon = if (saved) ({ androidx.compose.material3.Icon(Icons.Default.Check, contentDescription = null) }) else null,
           style = ChunkyButtonStyle.Coral,
       )
      }
    }
}

@Composable
fun SettingsScreen(onDelivery: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as RakshakApplication
    val settings by app.preferences.settings.collectAsState(initial = RakshakSettings())
    val scope = rememberCoroutineScope()
    var openMenu by remember { mutableStateOf("") }
    var rationale by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val phonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> status = if (granted) "SIM options are available." else "SIM selection needs Phone permission. The default SMS SIM remains selected." }

    StaggeredEntrance(index = 0, triggerKey = settings.testMode) { LazyColumn(Modifier.fillMaxSize().background(MachaTheme.colors.background).padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            DiagonalColorHeader(200.dp, MachaTheme.colors.success, ScreenHeroArt.Settings, settings.testMode) {
                ScreenHeader("Settings", "", Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp), titleColor = MachaTheme.colors.successText, subtitleColor = MachaTheme.colors.successText, titleSize = 42.sp)
            }
        }
        item { SelectorRow("Sensitivity", settings.sensitivity, listOf("Low", "Medium", "High"), { openMenu = it }, openMenu) { openMenu = ""; scope.launch { app.preferences.setSensitivity(it) } } }
        item { SelectorRow("Impact and crash countdown", "${settings.impactCountdown} seconds", listOf("15 seconds", "30 seconds", "45 seconds"), { openMenu = it }, openMenu) { openMenu = ""; scope.launch { app.preferences.setImpactCountdown(it.substringBefore(' ').toInt()) } } }
        item { SettingSwitch("Free fall detection", settings.detectFreeFall) { scope.launch { app.preferences.setFreeFall(it) } } }
        item { SettingSwitch("Falls with impact", settings.detectImpact) { scope.launch { app.preferences.setImpact(it) } } }
        item { SettingSwitch("Vehicle crash detection", settings.detectCrash) { scope.launch { app.preferences.setCrash(it) } } }
        item { SelectorRow("Location update interval", "${settings.locationInterval} seconds", listOf("60 seconds", "120 seconds", "300 seconds"), { openMenu = it }, openMenu) { openMenu = ""; scope.launch { app.preferences.setLocationInterval(it.substringBefore(' ').toInt()) } } }
        item {
            StickerCard(Modifier.fillMaxWidth(), accent = MachaTheme.colors.highlight) {
                Column {
                    Text("SIM used for alerts", style = MaterialTheme.typography.titleMedium)
                    Text(SimResolver.carrierName(context, settings.simSubscriptionId), style = MaterialTheme.typography.bodyMedium)
                    ChunkyButton(text = "Choose SIM", onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) openMenu = "sim"
                        else rationale = "Phone permission lets Rakshak list active SIMs so you can choose which one sends emergency texts. If skipped, Android uses its default SMS SIM."
                    }, modifier = Modifier.width(160.dp), style = ChunkyButtonStyle.Ghost)
                    val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
                    val subscriptions = if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) runCatching { subscriptionManager.activeSubscriptionInfoList.orEmpty() }.getOrDefault(emptyList()) else emptyList()
                    DropdownMenu(expanded = openMenu == "sim", onDismissRequest = { openMenu = "" }) {
                        DropdownMenuItem(text = { Text("System default SMS SIM") }, onClick = { openMenu = ""; scope.launch { app.preferences.setSim(-1) } })
                        subscriptions.forEach { info -> DropdownMenuItem(text = { Text(info.displayName.toString()) }, onClick = { openMenu = ""; scope.launch { app.preferences.setSim(info.subscriptionId) } }) }
                    }
                }
            }
        }
        item { SelectorRow("Emergency number", settings.emergencyNumber, listOf("112", "108"), { openMenu = it }, openMenu) { openMenu = ""; scope.launch { app.preferences.setEmergencyNumber(it) } } }
        item { SettingSwitch("Test mode", settings.testMode) { scope.launch { app.preferences.setTestMode(it) } } }
        item {
            val overlayAllowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)
            StickerCard(Modifier.fillMaxWidth(), accent = MachaTheme.colors.error) {
                Column {
                    Text("Display over other apps", style = MaterialTheme.typography.titleMedium)
                    Text(if (overlayAllowed) "Enabled: Rakshak can take over the screen for countdowns." else "Optional: allow this if Rakshak should cover other apps during a countdown.", style = MaterialTheme.typography.bodyMedium)
                    RakshakTextAction(text = if (overlayAllowed) "Open app settings" else "Allow", onClick = {
                        if (Build.VERSION.SDK_INT >= 23) {
                            runCatching {
                                com.rakshak.monitoring.safeRun("Rakshak/Settings", "Overlay settings intent unavailable", Unit) {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                    })
                }
            }
        }
        item {
            val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
            val exactAllowed = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()
            StickerCard(Modifier.fillMaxWidth(), accent = MachaTheme.colors.secondary) {
                Column {
                    Text("Countdown reliability", style = MaterialTheme.typography.titleMedium)
                    Text(if (exactAllowed) "Exact alarm access is available." else "Allow exact alarms so a countdown can finish if Rakshak is closed.", style = MaterialTheme.typography.bodyMedium)
                    RakshakTextAction(
                        text = "Allow exact alarms",
                        onClick = { rationale = "Exact alarms let Rakshak finish an emergency countdown if Android closes the app. If skipped, Android may delay the final alert." },
                        enabled = !exactAllowed,
                    )
                }
            }
        }
        item {
            ChunkyButton(
                text = "Delivery status",
                onClick = onDelivery,
                modifier = Modifier.fillMaxWidth().revealSource("delivery"),
                style = ChunkyButtonStyle.Blue,
            )
        }
        item {
            ChunkyButton(
                text = "Export event log",
                onClick = {
                    val share = RakshakLog.exportIntent(context)
                    if (share != null) context.startActivity(Intent.createChooser(share, "Export event log"))
                },
                modifier = Modifier.fillMaxWidth(),
                style = ChunkyButtonStyle.Ghost,
            )
        }
        item {
            val powerManager = context.getSystemService(PowerManager::class.java)
            val batteryExempt = Build.VERSION.SDK_INT < 23 || powerManager.isIgnoringBatteryOptimizations(context.packageName)
            RakshakLog.service("DIAG_BATTERY_EXEMPT state=$batteryExempt")
            StickerCard(Modifier.fillMaxWidth(), accent = MachaTheme.colors.primary) {
                Column {
                    Text("Keep Rakshak running", style = MaterialTheme.typography.titleMedium)
                    Text("Allow background activity for reliable monitoring. On Xiaomi, Vivo, Oppo and Samsung, enable Autostart or background activity too.", style = MaterialTheme.typography.bodyMedium)
                    RakshakTextAction(text = "Open battery settings", onClick = {
                        rationale = "Battery optimization may stop sensor monitoring when the screen is off. Allowing Rakshak to run in the background can use more battery."
                    })
                }
            }
        }
        item { status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    } }
    if (rationale.isNotBlank()) AlertDialog(
        onDismissRequest = { rationale = "" },
        title = { Text("About this setting") },
        text = { Text(rationale) },
        confirmButton = { RakshakTextAction(text = "Continue", onClick = {
            val text = rationale
            rationale = ""
            when {
                text.startsWith("Phone permission") -> phonePermission.launch(Manifest.permission.READ_PHONE_STATE)
                text.startsWith("Exact alarms") -> if (Build.VERSION.SDK_INT >= 31) com.rakshak.monitoring.safeRun("Rakshak/Settings", "Exact-alarm settings intent unavailable", Unit) { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))) }
                else -> {
                    if (Build.VERSION.SDK_INT >= 23) {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).setData(android.net.Uri.parse("package:${context.packageName}"))
                        val opened = com.rakshak.monitoring.safeRun("Rakshak/Settings", "Battery settings intent unavailable", false) {
                            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            true
                        }
                        if (!opened) com.rakshak.monitoring.safeRun("Rakshak/Settings", "Battery settings fallback unavailable", Unit) {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }
            }
        }) },
        dismissButton = { RakshakTextAction(text = "Skip", onClick = { rationale = "" }) },
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cardColor by animateColorAsState(
        targetValue = if (checked) MachaTheme.colors.primary.copy(alpha = 0.10f) else MachaTheme.colors.surface,
        label = "settingSwitchFill",
    )
    StickerCard(Modifier.fillMaxWidth().animateContentSize(), accent = if (checked) MachaTheme.colors.primary else null, containerColor = cardColor) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            RakshakSwitch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun SelectorRow(label: String, value: String, options: List<String>, onOpen: (String) -> Unit, open: String, onSelect: (String) -> Unit) {
    StickerCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodyLarge); StickerChip(value, modifier = Modifier.padding(top = 8.dp)) }
            ChunkyButton(text = "Change", onClick = { onOpen(label) }, modifier = Modifier.width(112.dp), style = ChunkyButtonStyle.Ghost)
            DropdownMenu(expanded = open == label, onDismissRequest = { onOpen("") }) {
                options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option) }) }
            }
        }
    }
}

@Composable
fun DeliveryStatusScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as RakshakApplication
    val deliveries by app.database.dao().deliveries().collectAsState(initial = emptyList())
    val colors = MachaTheme.colors
    LazyColumn(Modifier.fillMaxSize().background(colors.background).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Delivery status", style = MaterialTheme.typography.headlineMedium)
                RakshakTextAction(
                    text = "Stop sending updates",
                    onClick = { context.startService(Intent(context, AlertService::class.java).setAction(AlertService.ACTION_STOP_UPDATES)) },
                )
            }
            Text("Most recent emergency messages and their delivery state.", style = MaterialTheme.typography.bodyMedium)
        }
        if (deliveries.isEmpty()) item { Text("No emergency messages sent yet.") }
        items(deliveries) { record ->
            androidx.compose.foundation.layout.Box(Modifier.animateItem()) {
                DeliveryItem(record)
            }
        }
    }
}

@Composable
private fun DeliveryItem(record: DeliveryRecord) {
    val colors = MachaTheme.colors
    StickerCard(Modifier.fillMaxWidth(), accent = colors.secondary) {
        Column {
            Text(record.recipientName, style = MaterialTheme.typography.titleMedium)
            Text(record.recipientNumber, style = MaterialTheme.typography.bodyMedium)
            Crossfade(targetState = record.status, label = "deliveryStatus") { status ->
                Text(
                    status,
                    color = when {
                        status.contains("failed", ignoreCase = true) ||
                            status.contains("denied", ignoreCase = true) -> colors.error
                        status.contains("sent", ignoreCase = true) ||
                            status.contains("delivered", ignoreCase = true) -> colors.success
                        status.contains("pending", ignoreCase = true) ||
                            status.contains("queued", ignoreCase = true) ||
                            status.contains("sending", ignoreCase = true) -> colors.secondary
                        else -> colors.muted
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            val loc = if (record.latitude != null && record.longitude != null) "${record.latitude}, ${record.longitude} (±${record.accuracyMeters?.toInt() ?: 0} m)" else "No location attached"
            Text("Last location sent: $loc", style = MaterialTheme.typography.bodySmall)
        }
    }
}
