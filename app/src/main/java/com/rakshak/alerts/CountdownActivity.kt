package com.rakshak.alerts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.rakshak.detection.TriggerType
import com.rakshak.ui.theme.RakshakTheme
import com.rakshak.ui.theme.AlertRed
import com.rakshak.ui.theme.HotMagenta
import com.rakshak.ui.theme.MidnightPlum
import kotlinx.coroutines.launch

class CountdownActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        if (android.os.Build.VERSION.SDK_INT >= 27) setTurnScreenOn(true)
        if (android.os.Build.VERSION.SDK_INT < 27) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { AlertState.state.collect { state ->
            if (state.complete && state.previewText == null && !state.active && !state.followUpActive && state.dialNumber == null) finish()
        } } }
        setContent { RakshakTheme { CountdownScreen() } }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun CountdownScreen() {
    val context = LocalContext.current
    val state by AlertState.state.collectAsState()
    val urgent = state.type == TriggerType.FREE_FALL
    val color = if (state.secondsRemaining <= 3) AlertRed else HotMagenta
    val message = when (state.type) {
        TriggerType.FREE_FALL -> "Free fall detected. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.IMPACT_FALL -> "Hard impact detected. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.VEHICLE_CRASH -> "Possible vehicle crash. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.MANUAL_SOS -> "SOS started. Sending help in ${state.secondsRemaining} seconds."
    }
    Surface(color = color, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (state.dryRun) "Test mode is on. Nothing will be sent." else "Rakshak alert", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text("", modifier = Modifier.height(12.dp))
                Text(message, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("${state.secondsRemaining}", style = MaterialTheme.typography.displayLarge, color = MidnightPlum, modifier = Modifier.padding(top = 22.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.active) {
                    SlideToCancel(onCancel = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_CANCEL)) })
                    Button(onClick = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_SEND)) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) { Text("Send help now") }
                } else if (state.followUpActive && !state.dryRun) {
                    Button(onClick = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_STOP_UPDATES)); (context as? CountdownActivity)?.finish() }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) { Text("I'm safe") }
                }
            }
        }
    }
    if (state.dialNumber != null && !state.dryRun && state.complete) AlertDialog(
        onDismissRequest = { AlertState.update(state.copy(dialNumber = null)) },
        title = { Text("Call emergency services") },
        text = { Text("Android cannot place this call by itself. The dialer is open with ${state.dialNumber}. Press Call if you want emergency services.") },
        confirmButton = { TextButton(onClick = { AlertState.update(state.copy(dialNumber = null)) }) { Text("OK") } },
    )
    if (state.previewText != null) AlertDialog(
        onDismissRequest = { (context as? CountdownActivity)?.finish() },
        title = { Text("Test alert preview") },
        text = { Text(state.previewText.orEmpty()) },
        confirmButton = { TextButton(onClick = { (context as? CountdownActivity)?.finish() }) { Text("Close") } },
    )
}

@Composable
private fun SlideToCancel(onCancel: () -> Unit) {
    var widthPx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var consumed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth().height(68.dp).padding(bottom = 12.dp).background(MidnightPlum.copy(alpha = 0.14f), RoundedCornerShape(34.dp))
            .pointerInput(Unit) {
                widthPx = size.width.toFloat()
                awaitEachGesture {
                    awaitFirstDown()
                    var x = 0f
                    var isPressed: Boolean
                    do {
                        val event = awaitPointerEvent()
                        x = event.changes.firstOrNull()?.position?.x ?: x
                        isPressed = event.changes.any { it.pressed }
                        if (x >= widthPx * 0.7f && !consumed) { consumed = true; onCancel() }
                    } while (isPressed && !consumed)
                    consumed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) { Text("Slide to cancel · I'm okay", style = MaterialTheme.typography.titleMedium, color = MidnightPlum) }
}
