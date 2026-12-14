package com.rakshak.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rakshak.ui.theme.RakshakTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import com.rakshak.BuildConfig
import com.rakshak.RakshakApplication
import com.rakshak.alerts.AlertController
import com.rakshak.data.RakshakSettings
import com.rakshak.detection.TriggerType
import com.rakshak.monitoring.MonitoringService
import com.rakshak.monitoring.MonitoringStarter
import com.rakshak.monitoring.ProtectionHealth
import com.rakshak.monitoring.SensorStream
import com.rakshak.ui.components.PrimaryPillButton
import com.rakshak.ui.components.RakshakScreenBackground
import com.rakshak.ui.components.RakshakSwitch
import com.rakshak.ui.components.TonalPillButton
import com.rakshak.ui.theme.GrapeMatcha
import com.rakshak.ui.theme.PressScale
import com.rakshak.ui.theme.rakshakSnapSpring
import com.rakshak.ui.theme.rakshakSpring
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(onDelivery: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = GrapeMatcha.colors
    val app = context.applicationContext as RakshakApplication
    val settings by app.preferences.settings.collectAsState(initial = RakshakSettings())
    val contacts by app.database.dao().contacts().collectAsState(initial = emptyList())
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val report = remember(settings, contacts.size, lifecycleState) {
        ProtectionHealth.inspect(context, settings, contacts.size)
    }
    val trace by SensorStream.trace.collectAsState()
    val scope = rememberCoroutineScope()
    var testDialog by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val holdProgress by animateFloatAsState(
        if (pressed) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(2_000),
        label = "sosHold",
    )
    val sosScale by animateFloatAsState(
        targetValue = if (pressed) PressScale else 1f,
        animationSpec = rakshakSnapSpring(),
        label = "sosScale",
    )
    LaunchedEffect(pressed) {
        if (pressed) {
            repeat(3) {
                kotlinx.coroutines.delay(500L)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    RakshakScreenBackground {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Rakshak", style = MaterialTheme.typography.titleLarge, color = colors.grape)
                    Text(
                        when {
                            settings.testMode -> "Test mode is on. Nothing will be sent."
                            report.covered -> "You're covered"
                            settings.monitoring -> "Monitoring is on, but something still needs a fix."
                            else -> "Protection is off"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                RakshakSwitch(
                    checked = settings.monitoring,
                    onCheckedChange = { on ->
                        scope.launch { app.preferences.setMonitoring(on) }
                        if (on) MonitoringStarter.start(context, "home switch")
                        else context.startService(Intent(context, MonitoringService::class.java).setAction(MonitoringService.ACTION_STOP))
                    },
                )
            }

            StatusBlob(
                gForce = trace.lastOrNull() ?: 1f,
                active = report.covered,
                modifier = Modifier.size(220.dp),
            )
            if (report.problems.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Protection health", style = MaterialTheme.typography.titleMedium, color = colors.grape)
                    report.problems.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.panel)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = colors.onBackground)
                                Text(item.detail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            if (item.fix != null) {
                                TextButton(onClick = { runCatching { context.startActivity(item.fix.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) {
                                    Text("Fix", color = colors.grape)
                                }
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryPillButton(
                    text = "Test an alert",
                    onClick = { testDialog = true },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(sosScale)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(colors.cherry)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    pressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val completed = kotlinx.coroutines.withTimeoutOrNull(2_000L) { tryAwaitRelease() } == null
                                    pressed = false
                                    if (completed) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        AlertController.begin(context, TriggerType.MANUAL_SOS, settings.testMode, launchActivity = true)
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(holdProgress.coerceAtLeast(0.02f))
                            .height(56.dp)
                            .align(Alignment.CenterStart)
                            .background(colors.blackberry.copy(alpha = 0.18f)),
                    )
                    Text(
                        "Hold 2 seconds for SOS",
                        color = colors.onCherry,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                    )
                }
                TonalPillButton(text = "Delivery status", onClick = onDelivery)
            }
        }
    }

    if (testDialog) {
        AlertDialog(
            onDismissRequest = { testDialog = false },
            containerColor = colors.panel,
            title = { Text("Choose an alert to test", color = colors.onBackground) },
            text = {
                Column {
                    listOf(TriggerType.FREE_FALL, TriggerType.IMPACT_FALL, TriggerType.VEHICLE_CRASH).forEach { type ->
                        TextButton(onClick = {
                            testDialog = false
                            AlertController.begin(context, type, true, launchActivity = true)
                        }) { Text(type.label(), color = colors.grape) }
                    }
                    if (BuildConfig.DEBUG) {
                        TextButton(onClick = {
                            testDialog = false
                            AlertController.begin(context, TriggerType.FREE_FALL, true, launchActivity = true)
                        }) { Text("Debug: launch locked-screen countdown", color = colors.muted) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { testDialog = false }) { Text("Close", color = colors.grape) }
            },
        )
    }
}

private fun TriggerType.label() = when (this) {
    TriggerType.FREE_FALL -> "Free fall"
    TriggerType.IMPACT_FALL -> "Hard impact"
    TriggerType.VEHICLE_CRASH -> "Vehicle crash"
    TriggerType.MANUAL_SOS -> "SOS"
}

@Composable
private fun StatusBlob(gForce: Float, active: Boolean, modifier: Modifier = Modifier) {
    val colors = GrapeMatcha.colors
    val reducedMotion = rememberReducedMotion()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scale = remember { Animatable(1f) }
    val blobColor = if (active) colors.matcha else colors.blobOff
    val labelColor = if (active) colors.onMatcha else colors.onBackground
    DisposableEffect(active, reducedMotion, lifecycleOwner) {
        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate).launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (!active || reducedMotion) {
                    scale.snapTo(1f)
                    return@repeatOnLifecycle
                }
                while (isActive) {
                    scale.animateTo(1.055f, rakshakSpring())
                    scale.animateTo(1f, rakshakSpring())
                }
            }
        }
        onDispose { job.cancel() }
    }
    Box(modifier.scale(scale.value), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c = Offset(w / 2f, h / 2f)
            val path = Path().apply {
                moveTo(c.x, h * 0.12f)
                cubicTo(w * 0.78f, h * 0.08f, w * 0.96f, h * 0.32f, w * 0.90f, h * 0.52f)
                cubicTo(w * 0.96f, h * 0.74f, w * 0.70f, h * 0.96f, c.x, h * 0.90f)
                cubicTo(w * 0.28f, h * 0.97f, w * 0.04f, h * 0.72f, w * 0.10f, h * 0.48f)
                cubicTo(w * 0.06f, h * 0.26f, w * 0.24f, h * 0.10f, c.x, h * 0.12f)
                close()
            }
            drawPath(path, color = blobColor)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("%.1f".format(gForce), style = MaterialTheme.typography.displayMedium, color = labelColor)
            Text("g", style = MaterialTheme.typography.titleSmall, color = labelColor.copy(alpha = 0.8f))
            Spacer(Modifier.height(6.dp))
            Text(
                if (active) "You're covered" else "Off",
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAF5FF)
@Composable
private fun StatusBlobOnPreview() {
    RakshakTheme {
        Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            StatusBlob(gForce = 1.0f, active = true, modifier = Modifier.size(280.dp))
        }
    }
}
