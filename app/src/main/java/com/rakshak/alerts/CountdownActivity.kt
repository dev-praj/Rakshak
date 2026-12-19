package com.rakshak.alerts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.rakshak.detection.TriggerType
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.RakshakTheme
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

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
        WindowCompat.setDecorFitsSystemWindows(window, false)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { AlertState.state.collect { state ->
            if (state.complete && !state.active) finish()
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
    CountdownScreenLayout(
        state = state,
        onCancel = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_CANCEL)) },
        onSendNow = { context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_SEND)) },
        onSafe = {
            context.startService(android.content.Intent(context, AlertService::class.java).setAction(AlertService.ACTION_STOP_UPDATES))
            (context as? CountdownActivity)?.finish()
        },
        onClosePreview = { (context as? CountdownActivity)?.finish() },
    )
}

@Composable
private fun CountdownScreenLayout(
    state: AlertUiState,
    onCancel: () -> Unit,
    onSendNow: () -> Unit,
    onSafe: () -> Unit,
    onClosePreview: () -> Unit,
) {
    val palette = MachaTheme.colors
    val reducedMotion = rememberReducedMotion()
    val headline = when (state.type) {
        TriggerType.FREE_FALL -> "Free fall detected."
        TriggerType.IMPACT_FALL -> "Hard impact detected."
        TriggerType.VEHICLE_CRASH -> "Possible vehicle crash."
        TriggerType.MANUAL_SOS -> "SOS started."
    }
    val subline = "Sending help in ${state.secondsRemaining} seconds."
    val totalSeconds = remember(state.type) { state.secondsRemaining.coerceAtLeast(1) }
    val view = LocalView.current
    LaunchedEffect(palette.countdownBackground) {
        val window = (view.context as? ComponentActivity)?.window
        if (window != null) {
            view.post {
                window.decorView.setBackgroundColor(palette.countdownBackground.toArgb())
                window.statusBarColor = palette.countdownBackground.toArgb()
                window.navigationBarColor = palette.countdownBackground.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(palette.countdownBackground)) {
        Box(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            PosterCornerStickers(Modifier.matchParentSize(), reducedMotion)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxHeight < 620.dp
                val ringSize = min(maxWidth.value, maxHeight.value * if (compact) 0.40f else 0.46f).coerceAtLeast(150f).dp
                val numberWidthFraction = if (state.secondsRemaining >= 10) 0.54f else 0.78f
                val numberSize = min(260f, min(maxWidth.value * numberWidthFraction, maxHeight.value * 0.45f)).coerceAtLeast(120f).sp
                Column(
                    Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp)) {
                        if (state.dryRun) TestModeTag()
                        else Text(
                            "RAKSHAK ALERT",
                            color = palette.cream,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        AnimatedVisibility(
                            visible = true,
                            enter = if (reducedMotion) fadeIn(animationSpec = tween(0)) else
                                slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(260)) + fadeIn(tween(260)),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        Modifier.size(34.dp).background(palette.highlight, RoundedCornerShape(9.dp))
                                            .border(2.dp, palette.countdownInk, RoundedCornerShape(9.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = palette.countdownInk, modifier = Modifier.size(21.dp))
                                    }
                                    Text(
                                        headline,
                                        color = palette.cream,
                                        fontSize = if (compact) 34.sp else 36.sp,
                                        lineHeight = if (compact) 36.sp else 38.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.SansSerif,
                                        modifier = Modifier.weight(1f).semantics {
                                            heading()
                                            liveRegion = LiveRegionMode.Polite
                                        },
                                    )
                                }
                                Text(
                                    subline,
                                    color = palette.cream,
                                    fontSize = 20.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.semantics {
                                        if (state.secondsRemaining in setOf(5, 3, 2, 1)) liveRegion = LiveRegionMode.Polite
                                    },
                                )
                            }
                        }
                    }

                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CountdownRing(
                            seconds = state.secondsRemaining,
                            totalSeconds = totalSeconds,
                            ringSize = ringSize,
                            reducedMotion = reducedMotion,
                            lastSeconds = state.secondsRemaining in 1..3,
                        )
                        GiantNumber(
                            seconds = state.secondsRemaining,
                            size = numberSize,
                            reducedMotion = reducedMotion,
                            lastSeconds = state.secondsRemaining in 1..3,
                        )
                    }

                    Column(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state.active) {
                            SlideToCancel(onCancel = onCancel)
                            SendHelpButton(onClick = onSendNow)
                        } else if (state.followUpActive && !state.dryRun) {
                            SendHelpButton(text = "I'm safe", onClick = onSafe)
                        }
                    }
                }
            }
        }
    }

    if (state.dialNumber != null && !state.dryRun && state.complete) AlertDialog(
        onDismissRequest = { AlertState.update(state.copy(dialNumber = null)) },
        title = { Text("Call emergency services") },
        text = { Text("Android cannot place this call by itself. The dialer is open with ${state.dialNumber}. Press Call if you want emergency services.") },
        confirmButton = { com.rakshak.ui.components.RakshakTextAction(text = "OK", onClick = { AlertState.update(state.copy(dialNumber = null)) }) },
    )
    if (state.previewText != null) AlertDialog(
        onDismissRequest = onClosePreview,
        title = { Text("Test alert preview") },
        text = { Text(state.previewText.orEmpty()) },
        confirmButton = { com.rakshak.ui.components.RakshakTextAction(text = "Close", onClick = onClosePreview) },
    )
}

@Composable
private fun TestModeTag() {
    val palette = MachaTheme.colors
    Box(Modifier.padding(start = 6.dp, top = 8.dp)) {
        Box(Modifier.offset(5.dp, 5.dp).matchParentSize().background(palette.countdownInk, RoundedCornerShape(9.dp)))
        Text(
            "TEST MODE · NOTHING WILL BE SENT",
            color = palette.cream,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.15.sp,
            modifier = Modifier.rotate(-3f).background(palette.countdownTestBlue, RoundedCornerShape(9.dp))
                .border(2.dp, palette.cream, RoundedCornerShape(9.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun CountdownRing(seconds: Int, totalSeconds: Int, ringSize: androidx.compose.ui.unit.Dp, reducedMotion: Boolean, lastSeconds: Boolean) {
    val palette = MachaTheme.colors
    val progress = animateFloatAsState(
        targetValue = (seconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else tween(950),
        label = "countdownRingProgress",
    )
    val pulse = if (lastSeconds && !reducedMotion) {
        rememberInfiniteTransition(label = "lastSecondsRingPulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.035f,
            animationSpec = infiniteRepeatable(tween(300), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
            label = "ringPulse",
        )
    } else null
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(seconds, reducedMotion) {
        if (reducedMotion) ripple.snapTo(1f) else {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(420))
        }
    }
    Canvas(
        Modifier.size(ringSize).graphicsLayer {
            val scale = pulse?.value ?: 1f
            scaleX = scale
            scaleY = scale
        },
    ) {
        val stroke = 16.dp.toPx()
        val radius = this.size.minDimension / 2f - stroke / 2f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val diameter = radius * 2f
        drawCircle(
            color = palette.cream.copy(alpha = if (reducedMotion) 0f else 0.32f * (1f - ripple.value)),
            radius = radius * (0.58f + 0.42f * ripple.value),
            style = Stroke(width = 3.dp.toPx()),
        )
        drawArc(palette.countdownTrack, -90f, 360f, false, topLeft, androidx.compose.ui.geometry.Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(palette.cream, -90f, 360f * progress.value, false, topLeft, androidx.compose.ui.geometry.Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

@Composable
private fun GiantNumber(seconds: Int, size: androidx.compose.ui.unit.TextUnit, reducedMotion: Boolean, lastSeconds: Boolean) {
    val palette = MachaTheme.colors
    val punch = remember { Animatable(1f) }
    LaunchedEffect(seconds, reducedMotion) {
        if (reducedMotion) punch.snapTo(1f) else {
            punch.snapTo(1f)
            punch.animateTo(1.15f, spring(dampingRatio = 0.62f, stiffness = 950f))
            punch.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 850f))
        }
    }
    val pulse = if (lastSeconds && !reducedMotion) {
        rememberInfiniteTransition(label = "lastSecondsNumberPulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(tween(300), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
            label = "numberPulse",
        )
    } else null
    Box(contentAlignment = Alignment.Center) {
        Text(
            seconds.toString(),
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            color = palette.countdownInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(x = if (lastSeconds) 10.dp else 8.dp, y = if (lastSeconds) 10.dp else 8.dp),
        )
        Text(
            seconds.toString(),
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            color = palette.cream,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                val extraPulse = pulse?.value ?: 1f
                scaleX = punch.value * extraPulse
                scaleY = punch.value * extraPulse
            }.semantics { contentDescription = seconds.toString() },
        )
    }
}

@Composable
private fun SlideToCancel(onCancel: () -> Unit) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var rawProgress by remember { mutableFloatStateOf(0f) }
    var consumed by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 700f),
        label = "slideCancelProgress",
    )
    val haptics = LocalHapticFeedback.current
    val palette = MachaTheme.colors
    val hint = if (reducedMotion) null else rememberInfiniteTransition(label = "cancelChevronHint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_600)),
        label = "cancelChevronProgress",
    )
    Box(
        Modifier.fillMaxWidth().height(78.dp).padding(end = 6.dp, bottom = 6.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                customActions = listOf(CustomAccessibilityAction("Cancel") { onCancel(); true })
            }
            .pointerInput(onCancel) {
                awaitEachGesture {
                    awaitFirstDown()
                    var x = 0f
                    var isPressed: Boolean
                    var midpointTicked = false
                    consumed = false
                    do {
                        val event = awaitPointerEvent()
                        x = event.changes.firstOrNull()?.position?.x ?: x
                        rawProgress = (x / widthPx).coerceIn(0f, 1f)
                        isPressed = event.changes.any { it.pressed }
                        if (x >= widthPx * 0.5f && !midpointTicked) {
                            midpointTicked = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (x >= widthPx * 0.7f && !consumed) {
                            consumed = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCancel()
                        }
                    } while (isPressed && !consumed)
                    consumed = false
                    rawProgress = 0f
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().offset(5.dp, 5.dp).background(palette.countdownInk, CircleShape))
        Box(Modifier.matchParentSize().clip(CircleShape).background(palette.cream).border(2.5.dp, palette.countdownInk, CircleShape))
        Box(Modifier.matchParentSize().drawBehind {
            val visibleWidth = size.width * animatedProgress.coerceIn(0f, 1f)
            drawRoundRect(
                color = palette.countdownInk,
                size = androidx.compose.ui.geometry.Size(visibleWidth, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
            )
        })
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 72.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) { index ->
                Text(
                    ">",
                    color = palette.countdownInk.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.graphicsLayer {
                        val hintValue = hint?.value ?: 0f
                        translationX = hintValue * (widthPx - 150.dp.toPx()) + (index * 4).dp.toPx()
                        alpha = (0.35f + 0.45f * hintValue).coerceIn(0f, 0.8f)
                    },
                )
            }
        }
        Text(
            "Slide to cancel · I'm okay",
            color = palette.countdownInk,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).padding(start = 62.dp, end = 18.dp),
        )
        Box(
            Modifier.matchParentSize().drawWithContent {
                val visibleWidth = size.width * animatedProgress.coerceIn(0f, 1f)
                drawContext.canvas.save()
                drawContext.canvas.clipRect(0f, 0f, visibleWidth, size.height)
                drawContent()
                drawContext.canvas.restore()
            }.clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Slide to cancel · I'm okay",
                color = palette.cream,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 62.dp, end = 18.dp),
            )
        }
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset { IntOffset((animatedProgress * (widthPx - 64.dp.toPx())).roundToInt(), 0) }
                .padding(start = 4.dp).size(64.dp).background(palette.countdownInk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = palette.cream, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun SendHelpButton(text: String = "Send help now", onClick: () -> Unit) {
    val palette = MachaTheme.colors
    val reducedMotion = rememberReducedMotion()
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressOffset by animateFloatAsState(
        if (pressed && !reducedMotion) 5f else 0f,
        tween(if (reducedMotion) 0 else if (pressed) 70 else 120),
        label = "sendButtonPress",
    )
    Box(Modifier.fillMaxWidth().height(70.dp).padding(end = 6.dp, bottom = 6.dp)) {
        Box(Modifier.matchParentSize().offset(5.dp, 5.dp).clip(CircleShape).background(palette.countdownInk))
        Box(
            Modifier.matchParentSize().graphicsLayer { translationX = pressOffset.dp.toPx(); translationY = pressOffset.dp.toPx() }
                .clip(CircleShape).background(palette.countdownInk).border(2.5.dp, palette.cream, CircleShape)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = palette.cream, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun PosterCornerStickers(modifier: Modifier, reducedMotion: Boolean) {
    val palette = MachaTheme.colors
    val drift = if (reducedMotion) null else rememberInfiniteTransition(label = "cornerStickerDrift").animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2_400), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "stickerDrift",
    )
    Box(modifier) {
        Box(Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 3.dp).size(8.dp).graphicsLayer { translationY = (drift?.value ?: 0f).dp.toPx() }.background(palette.highlight, CircleShape))
        Box(Modifier.align(Alignment.CenterStart).padding(start = 4.dp).width(20.dp).height(5.dp).graphicsLayer { rotationZ = (drift?.value ?: 0f) * 0.5f }.background(palette.countdownInk, RoundedCornerShape(3.dp)))
        Box(Modifier.align(Alignment.BottomEnd).padding(bottom = 210.dp, end = 3.dp).width(22.dp).height(5.dp).graphicsLayer { translationY = -(drift?.value ?: 0f).dp.toPx() }.background(palette.cream.copy(alpha = 0.6f), RoundedCornerShape(3.dp)))
    }
}

@Composable
private fun CountdownPreview(state: AlertUiState, dark: Boolean) {
    RakshakTheme(darkTheme = dark) {
        CountdownScreenLayout(state, {}, {}, {}, {})
    }
}

@Preview(name = "Free fall · 8 seconds · dark", showBackground = true, widthDp = 393, heightDp = 852, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CountdownFreeFallEightPreview() = CountdownPreview(AlertUiState(active = true, secondsRemaining = 8), true)

@Preview(name = "Impact · 3 seconds · light", showBackground = true, widthDp = 393, heightDp = 852, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CountdownImpactThreePreview() = CountdownPreview(AlertUiState(active = true, type = TriggerType.IMPACT_FALL, secondsRemaining = 3), false)

@Preview(name = "One second · dark", showBackground = true, widthDp = 393, heightDp = 852, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CountdownOneSecondPreview() = CountdownPreview(AlertUiState(active = true, type = TriggerType.VEHICLE_CRASH, secondsRemaining = 1), true)

@Preview(name = "Test mode on", showBackground = true, widthDp = 393, heightDp = 852, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun CountdownTestModeOnPreview() = CountdownPreview(AlertUiState(active = true, dryRun = true, secondsRemaining = 8), false)

@Preview(name = "Test mode off", showBackground = true, widthDp = 393, heightDp = 852, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CountdownTestModeOffPreview() = CountdownPreview(AlertUiState(active = true, dryRun = false, secondsRemaining = 8), true)

@Preview(name = "360 × 640dp", showBackground = true, widthDp = 360, heightDp = 640, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CountdownCompactPreview() = CountdownPreview(AlertUiState(active = true, dryRun = true, secondsRemaining = 8), true)
