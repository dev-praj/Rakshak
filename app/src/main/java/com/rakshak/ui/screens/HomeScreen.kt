package com.rakshak.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.currentStateAsState
import com.rakshak.BuildConfig
import com.rakshak.RakshakApplication
import com.rakshak.alerts.AlertController
import com.rakshak.data.RakshakSettings
import com.rakshak.detection.TriggerType
import com.rakshak.monitoring.MonitoringService
import com.rakshak.monitoring.MonitoringStarter
import com.rakshak.monitoring.ProtectionHealth
import com.rakshak.monitoring.SensorStream
import com.rakshak.ui.components.RakshakScreenBackground
import com.rakshak.ui.components.RakshakSwitch
import com.rakshak.ui.components.RakshakTextAction
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.components.stickerpop.ChunkyButton
import com.rakshak.ui.components.stickerpop.ChunkyButtonStyle
import com.rakshak.ui.components.stickerpop.DiagonalColorHeader
import com.rakshak.ui.components.stickerpop.ScreenHeroArt
import com.rakshak.ui.components.stickerpop.ScreenHeader
import com.rakshak.ui.components.stickerpop.StickerCard
import com.rakshak.ui.components.stickerpop.StickerChip
import com.rakshak.ui.components.stickerpop.StaggeredEntrance
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.PressScale
import com.rakshak.ui.theme.rakshakSnapSpring
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(onDelivery: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = MachaTheme.colors
    val app = context.applicationContext as RakshakApplication
    val settings by app.preferences.settings.collectAsState(initial = RakshakSettings())
    val contacts by app.database.dao().contacts().collectAsState(initial = emptyList())
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val report = remember(settings, contacts.size, lifecycleState) {
        ProtectionHealth.inspect(context, settings, contacts.size)
    }
    val headerStatus = when {
        settings.testMode -> "Test mode is on. Nothing will be sent."
        report.covered -> "You're covered"
        settings.monitoring -> "Monitoring is on, but something still needs a fix."
        else -> "Protection is off"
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
    RakshakScreenBackground {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StaggeredEntrance(index = 0, triggerKey = settings.monitoring) {
              DiagonalColorHeader(
                height = 200.dp,
                color = colors.primary,
                art = ScreenHeroArt.Home,
                triggerKey = settings.monitoring,
              ) {
                Row(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 20.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        ScreenHeader(
                            title = "Rakshak",
                            subtitle = "",
                            titleColor = colors.primaryText,
                            subtitleColor = colors.primaryText,
                            titleSize = 42.sp,
                        )
                        StickerChip(
                            text = headerStatus,
                            containerColor = colors.highlight,
                            contentColor = colors.highlightText,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    MonitoringSwitch(
                        checked = settings.monitoring,
                        onCheckedChange = { on ->
                            scope.launch { app.preferences.setMonitoring(on) }
                            if (on) MonitoringStarter.start(context, "home switch")
                            else context.startService(Intent(context, MonitoringService::class.java).setAction(MonitoringService.ACTION_STOP))
                        },
                    )
                }
              }
            }

            StaggeredEntrance(index = 1, triggerKey = settings.monitoring) { StatusPanel(
                gForce = trace.lastOrNull() ?: 1f,
                active = report.covered,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).offset(y = (-24).dp),
            ) }
            if (report.problems.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Protection health", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    report.problems.forEach { item ->
                        StickerCard(modifier = Modifier.fillMaxWidth(), hardShadow = false, accent = colors.error) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = colors.text)
                                Text(item.detail, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            }
                            if (item.fix != null) {
                                RakshakTextAction(text = "Fix", onClick = {
                                    com.rakshak.monitoring.safeRun("Rakshak/Home", "Permission settings intent unavailable", Unit) {
                                        context.startActivity(item.fix.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                })
                            }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChunkyButton(
                    text = "Test an alert",
                    onClick = { testDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    style = ChunkyButtonStyle.Coral,
                )
                Box(Modifier.fillMaxWidth().height(86.dp)) {
                  Box(Modifier.fillMaxWidth().height(80.dp).offset(x = 6.dp, y = 6.dp).clip(RoundedCornerShape(28.dp)).background(colors.primaryText))
                  Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .scale(sosScale)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.error, RoundedCornerShape(28.dp))
                        .border(3.dp, colors.primaryText, RoundedCornerShape(28.dp))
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
                            .height(80.dp)
                            .align(Alignment.CenterStart)
                            .background(colors.primaryText.copy(alpha = 0.18f)),
                    )
                    Text(
                        "Hold 2 seconds for SOS",
                        color = colors.errorText,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    ManualSosProgressRing(
                        progress = holdProgress,
                        pressed = pressed,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).width(60.dp).height(60.dp),
                    )
                  }
                }
                ChunkyButton(
                    text = "Delivery status",
                    onClick = onDelivery,
                    modifier = Modifier.fillMaxWidth().revealSource("delivery"),
                    style = ChunkyButtonStyle.Blue,
                )
            }
        }
    }

    AnimatedVisibility(
        visible = testDialog,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
    ) {
        AlertDialog(
            onDismissRequest = { testDialog = false },
            containerColor = colors.surface,
            title = { Text("Choose an alert to test", color = colors.text) },
            text = {
                Column {
                    listOf(TriggerType.FREE_FALL, TriggerType.IMPACT_FALL, TriggerType.VEHICLE_CRASH).forEach { type ->
                        RakshakTextAction(text = type.label(), onClick = {
                            testDialog = false
                            AlertController.begin(context, type, true, launchActivity = true)
                        })
                    }
                    if (BuildConfig.DEBUG) {
                        RakshakTextAction(text = "Debug: launch locked-screen countdown", onClick = {
                            testDialog = false
                            AlertController.begin(context, TriggerType.FREE_FALL, true, launchActivity = true)
                        })
                    }
                }
            },
            confirmButton = { RakshakTextAction(text = "Close", onClick = { testDialog = false }) },
        )
    }
}

@Composable
private fun MonitoringSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    RakshakSwitch(checked = checked, onCheckedChange = onCheckedChange)
}

@Composable
private fun ManualSosProgressRing(progress: Float, pressed: Boolean, modifier: Modifier = Modifier) {
    val colors = MachaTheme.colors
    Canvas(modifier) {
        val radius = size.minDimension / 2f - 2.dp.toPx()
        val ringColor = colors.errorText.copy(alpha = if (pressed) 0.9f else 0.58f)
        drawCircle(
            color = ringColor.copy(alpha = 0.28f),
            radius = radius,
            style = Stroke(width = 3.dp.toPx()),
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(2.dp.toPx(), 2.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(
                size.width - 4.dp.toPx(),
                size.height - 4.dp.toPx(),
            ),
            style = Stroke(width = 3.dp.toPx()),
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
private fun StatusPanel(gForce: Float, active: Boolean, modifier: Modifier = Modifier) {
    val colors = MachaTheme.colors
    val accent by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) colors.success else colors.border,
        label = "monitoringStatusAccent",
    )
    StickerCard(modifier = modifier.fillMaxWidth(), accent = accent, containerColor = colors.surface) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(4.dp)
                .height(56.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                if (active) "MONITORING" else "PROTECTION OFF",
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accent else colors.muted,
            )
            Text(
                if (active) "You're covered" else "Turn monitoring on to begin",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("G-FORCE", style = MaterialTheme.typography.labelLarge, color = colors.muted)
            Text("%.1f g".format(gForce), style = MaterialTheme.typography.displaySmall.copy(fontSize = 50.sp, lineHeight = 54.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black), color = colors.text)
        }
      }
    }
}
