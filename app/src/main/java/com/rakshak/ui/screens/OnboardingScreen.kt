package com.rakshak.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private data class Page(val title: String, val body: String, val note: String)
private data class PermissionStep(val permission: String, val title: String, val reason: String, val skip: String)

private val pages = listOf(
    Page("A little more peace of mind", "Rakshak watches for falls and crashes while you go about your day.", "You can turn monitoring off at any time."),
    Page("Choose who we contact", "Add up to five people Rakshak can reach if you need help.", "Without contacts, Rakshak cannot text someone you trust."),
    Page("Share helpful medical details", "Your medical ID can help contacts understand what responders may need to know.", "This is optional and stays on this phone."),
    Page("You stay in control", "You get time to cancel a possible accident alert before Rakshak sends help.", "You can review your choices in Settings."),
)

private val permissions = listOf(
    PermissionStep(Manifest.permission.SEND_SMS, "Allow emergency texts", "Rakshak uses your SIM to text your emergency contacts if an alert is not cancelled.", "If skipped, Rakshak cannot text your contacts."),
    PermissionStep(Manifest.permission.CALL_PHONE, "Allow emergency calls", "Rakshak can call 112 or 108 after sending an alert.", "If skipped, Rakshak can still try to text your contacts."),
    PermissionStep(Manifest.permission.ACCESS_FINE_LOCATION, "Share your location", "Rakshak adds your current location to emergency texts.", "If skipped, texts will say that location is unavailable."),
    PermissionStep(Manifest.permission.ACCESS_BACKGROUND_LOCATION, "Allow location while monitoring", "Rakshak can locate you when an alert starts while the app is closed.", "If skipped, location may be unavailable when the app is closed."),
    PermissionStep(Manifest.permission.ACTIVITY_RECOGNITION, "Recognize vehicle travel", "Rakshak uses activity recognition to help detect vehicle crashes.", "If skipped, crash detection can use available GPS speed only."),
    PermissionStep(Manifest.permission.POST_NOTIFICATIONS, "Show monitoring and alert notices", "Rakshak uses notifications to show when monitoring is active and when an alert is running.", "If skipped, Android may hide these notices."),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var permissionIndex by remember { mutableIntStateOf(0) }
    var showRationale by remember { mutableStateOf(false) }
    var askingPermissions by remember { mutableStateOf(false) }
    val currentStep = permissions.getOrNull(permissionIndex)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionIndex++
        showRationale = permissionIndex < permissions.size
        if (permissionIndex >= permissions.size) { askingPermissions = false; onFinish() }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.Start) {
        Column {
            Text("Rakshak", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(48.dp))
            Text(pages[pageIndex].title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Text(pages[pageIndex].body, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(24.dp))
            Text(pages[pageIndex].note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column {
            Text("${pageIndex + 1} of ${pages.size}", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { if (pageIndex < pages.lastIndex) pageIndex++ else { askingPermissions = true; permissionIndex = 0; showRationale = true } }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (pageIndex == pages.lastIndex) "Continue to permissions" else "Continue")
            }
            if (pageIndex > 0) OutlinedButton(onClick = { pageIndex-- }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Back") }
        }
    }
    if (askingPermissions && showRationale && currentStep != null) {
        val alreadyGranted = ContextCompat.checkSelfPermission(context, currentStep.permission) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            androidx.compose.runtime.LaunchedEffect(permissionIndex) { permissionIndex++; if (permissionIndex >= permissions.size) { askingPermissions = false; onFinish() } }
        } else {
            AlertDialog(
                onDismissRequest = { permissionIndex++; if (permissionIndex >= permissions.size) { askingPermissions = false; onFinish() } },
                title = { Text(currentStep.title) },
                text = { Column { Text(currentStep.reason); Spacer(Modifier.height(12.dp)); Text(currentStep.skip, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                confirmButton = { TextButton(onClick = {
                    showRationale = false
                    if (currentStep.permission == Manifest.permission.ACCESS_BACKGROUND_LOCATION && Build.VERSION.SDK_INT >= 30) {
                        runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))) }
                        permissionIndex++
                        showRationale = permissionIndex < permissions.size
                    } else permissionLauncher.launch(currentStep.permission)
                }) { Text("Continue") } },
                dismissButton = { TextButton(onClick = { permissionIndex++; if (permissionIndex >= permissions.size) { askingPermissions = false; onFinish() } }) { Text("Skip") } },
            )
        }
    }
}
