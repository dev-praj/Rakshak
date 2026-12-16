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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.rakshak.detection.TriggerType
import com.rakshak.ui.theme.RakshakTheme
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.components.RakshakDangerButton
import com.rakshak.ui.components.RakshakPrimaryButton
import com.rakshak.ui.components.RakshakTextAction
import com.rakshak.ui.theme.rememberReducedMotion
import kotlin.math.roundToInt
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
    val palette = MachaTheme.colors
    val alertColor = palette.error
    val message = when (state.type) {
        TriggerType.FREE_FALL -> "Free fall detected. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.IMPACT_FALL -> "Hard impact detected. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.VEHICLE_CRASH -> "Possible vehicle crash. Sending help in ${state.secondsRemaining} seconds."
        TriggerType.MANUAL_SOS -> "SOS started. Sending help in ${state.secondsRemaining} seconds."
    }
    Surface(color = palette.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    if (state.dryRun) "TEST MODE · NOTHING WILL BE SENT" else "RAKSHAK ALERT",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (state.dryRun) palette.secondary else palette.error,
                )
                Text("", modifier = Modifier.height(12.dp))
                Text(message, style = MaterialTheme.typography.headlineMedium, color = palette.text)
                CountdownNumber(state.secondsRemaining, alertColor)
            }
            Column(horizontalAlignment = Alignment.Start) {
                if (state.active) {
                    SlideToCancel(onCancel = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_CANCEL)) })
                    RakshakDangerButton(
                        text = "Send help now",
                        onClick = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_SEND)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (state.followUpActive && !state.dryRun) {
                    RakshakPrimaryButton(
                        text = "I'm safe",
                        onClick = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_STOP_UPDATES)); (context as? CountdownActivity)?.finish() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    if (state.dialNumber != null && !state.dryRun && state.complete) AlertDialog(
        onDismissRequest = { AlertState.update(state.copy(dialNumber = null)) },
        title = { Text("Call emergency services") },
        text = { Text("Android cannot place this call by itself. The dialer is open with ${state.dialNumber}. Press Call if you want emergency services.") },
        confirmButton = { RakshakTextAction(text = "OK", onClick = { AlertState.update(state.copy(dialNumber = null)) }) },
    )
    if (state.previewText != null) AlertDialog(
        onDismissRequest = { (context as? CountdownActivity)?.finish() },
        title = { Text("Test alert preview") },
        text = { Text(state.previewText.orEmpty()) },
        confirmButton = { RakshakTextAction(text = "Close", onClick = { (context as? CountdownActivity)?.finish() }) },
    )
}

@Composable
private fun SlideToCancel(onCancel: () -> Unit) {
    var widthPx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var consumed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val hintProgress = if (reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "cancelArrow")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1_600)),
            label = "cancelHintProgress",
        )
        progress
    }
    val colors = MachaTheme.colors
    Box(
        Modifier.fillMaxWidth().height(68.dp).padding(bottom = 12.dp)
            .background(
                colors.surface2,
                RoundedCornerShape(12.dp),
            )
            .pointerInput(Unit) {
                widthPx = size.width.toFloat()
                awaitEachGesture {
                    awaitFirstDown()
                    var x = 0f
                    var isPressed: Boolean
                    do {
                        val event = awaitPointerEvent()
                        x = event.changes.firstOrNull()?.position?.x ?: x
                        progress = (x / widthPx).coerceIn(0f, 1f)
                        isPressed = event.changes.any { it.pressed }
                        if (x >= widthPx * 0.7f && !consumed) {
                            consumed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCancel()
                        }

                    } while (isPressed && !consumed)
                    consumed = false
                    progress = 0f
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceAtLeast(0.02f))
                .height(68.dp)
                .align(Alignment.CenterStart)
                .background(colors.error.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
        )
        Icon(
            imageVector = Icons.Default.ArrowForward,
            contentDescription = null,
            tint = colors.muted.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((hintProgress * (widthPx - 64.dp.toPx())).roundToInt(), 0) }
                .padding(start = 16.dp),
        )
        Text("Slide to cancel · I'm okay", style = MaterialTheme.typography.titleMedium, color = colors.text)
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((progress * (widthPx - 56.dp.toPx())).roundToInt(), 0) }
                .padding(start = 4.dp)
                .size(48.dp)
                .background(colors.error, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = colors.errorText)
        }
    }
}

@Composable
private fun CountdownNumber(seconds: Int, color: Color) {
    Crossfade(targetState = seconds, label = "countdownTick") { value ->
        Text(
            "$value",
            style = MaterialTheme.typography.displayLarge,
            color = color,
            modifier = Modifier.padding(top = 22.dp),
        )
    }
}
