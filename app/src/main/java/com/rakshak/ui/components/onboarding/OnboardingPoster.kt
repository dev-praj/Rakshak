package com.rakshak.ui.components.onboarding

import android.Manifest
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rakshak.ui.theme.RakshakPalette
import com.rakshak.ui.theme.PressScale
import com.rakshak.ui.theme.rememberReducedMotion
import kotlin.math.min
import kotlin.math.tan

class DiagonalPosterShape(private val angleDegrees: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cutHeight = (tan(Math.toRadians(angleDegrees.toDouble())) * size.width)
            .toFloat()
            .coerceIn(0f, size.height * 0.45f)
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height - cutHeight)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun OnboardingPosterArtwork(
    pageIndex: Int,
    modifier: Modifier = Modifier,
) {
    val palette = RakshakPalette.Dark
    Canvas(
        modifier.semantics {
            contentDescription = when (pageIndex) {
                0 -> "Shield and pulse illustration"
                1 -> "People connected illustration"
                2 -> "Medical details card illustration"
                else -> "Cancel control illustration"
            }
        },
    ) {
        val ink = palette.background
        val cream = palette.text
        val flame = palette.primary
        val lemon = palette.highlight
        val unit = min(size.width, size.height)
        val center = Offset(size.width * 0.68f, size.height * 0.59f)
        val radius = min(size.width * 0.34f, size.height * 0.42f)

        when (pageIndex) {
            0 -> {
                val shield = Path().apply {
                    moveTo(center.x, center.y - radius)
                    lineTo(center.x + radius * 0.78f, center.y - radius * 0.63f)
                    lineTo(center.x + radius * 0.66f, center.y + radius * 0.24f)
                    cubicTo(
                        center.x + radius * 0.52f,
                        center.y + radius * 0.78f,
                        center.x + radius * 0.12f,
                        center.y + radius * 0.96f,
                        center.x,
                        center.y + radius * 1.08f,
                    )
                    cubicTo(
                        center.x - radius * 0.12f,
                        center.y + radius * 0.96f,
                        center.x - radius * 0.52f,
                        center.y + radius * 0.78f,
                        center.x - radius * 0.66f,
                        center.y + radius * 0.24f,
                    )
                    lineTo(center.x - radius * 0.78f, center.y - radius * 0.63f)
                    close()
                }
                drawPath(shield, ink)
                val pulse = Path().apply {
                    moveTo(center.x - radius * 0.46f, center.y + radius * 0.08f)
                    lineTo(center.x - radius * 0.2f, center.y + radius * 0.08f)
                    lineTo(center.x - radius * 0.06f, center.y - radius * 0.2f)
                    lineTo(center.x + radius * 0.12f, center.y + radius * 0.38f)
                    lineTo(center.x + radius * 0.27f, center.y - radius * 0.02f)
                    lineTo(center.x + radius * 0.48f, center.y - radius * 0.02f)
                }
                drawPath(pulse, cream, style = Stroke(width = unit * 0.022f))
                drawCircle(lemon, radius * 0.045f, Offset(size.width * 0.89f, size.height * 0.31f))
                drawRect(ink, Offset(size.width * 0.07f, size.height * 0.68f), Size(size.width * 0.22f, unit * 0.035f))
            }

            1 -> {
                val headRadius = radius * 0.28f
                val people = listOf(
                    Offset(center.x - radius * 0.62f, center.y - radius * 0.22f) to radius * 0.78f,
                    Offset(center.x + radius * 0.22f, center.y - radius * 0.3f) to radius,
                    Offset(center.x + radius * 0.94f, center.y - radius * 0.12f) to radius * 0.7f,
                )
                people.forEachIndexed { index, (personCenter, personScale) ->
                    val head = headRadius * personScale
                    drawCircle(cream, head, personCenter)
                    val bodyTop = personCenter.y + head * 0.72f
                    val bodyWidth = head * 2.25f
                    drawRoundRect(
                        cream,
                        Offset(personCenter.x - bodyWidth / 2f, bodyTop),
                        Size(bodyWidth, head * 1.8f),
                        cornerRadius = CornerRadius(head * 0.46f),
                    )
                    if (index == 1) {
                        drawCircle(lemon, radius * 0.045f, Offset(personCenter.x + head * 0.72f, personCenter.y - head * 0.72f))
                    }
                }
                drawLine(
                    ink,
                    Offset(center.x - radius * 0.83f, center.y + radius * 0.77f),
                    Offset(center.x + radius * 1.52f, center.y + radius * 0.77f),
                    unit * 0.035f,
                )
                drawLine(
                    cream.copy(alpha = 0.8f),
                    Offset(size.width * 0.08f, size.height * 0.7f),
                    Offset(size.width * 0.29f, size.height * 0.7f),
                    unit * 0.035f,
                )
            }

            2 -> {
                val cardWidth = size.width * 0.76f
                val cardHeight = size.height * 0.57f
                val cardTopLeft = Offset(size.width * 0.23f, size.height * 0.3f)
                val corner = CornerRadius(unit * 0.06f)
                drawRoundRect(ink, cardTopLeft, Size(cardWidth, cardHeight), cornerRadius = corner)
                drawRoundRect(
                    flame,
                    Offset(cardTopLeft.x + cardWidth * 0.08f, cardTopLeft.y + cardHeight * 0.17f),
                    Size(cardWidth * 0.26f, cardHeight * 0.66f),
                    cornerRadius = CornerRadius(unit * 0.035f),
                )
                for (line in 0..2) {
                    val y = cardTopLeft.y + cardHeight * (0.32f + line * 0.2f)
                    val endX = if (line == 1) 0.83f else 0.72f
                    drawRoundRect(
                        cream,
                        Offset(cardTopLeft.x + cardWidth * 0.43f, y),
                        Size(cardWidth * (endX - 0.43f), unit * 0.025f),
                        cornerRadius = CornerRadius(unit * 0.012f),
                    )
                }
                drawCircle(lemon, unit * 0.022f, Offset(cardTopLeft.x + cardWidth * 0.21f, cardTopLeft.y + cardHeight * 0.49f))
                drawRect(flame, Offset(size.width * 0.08f, size.height * 0.72f), Size(size.width * 0.2f, unit * 0.035f))
            }

            else -> {
                val trackWidth = size.width * 0.8f
                val trackHeight = unit * 0.19f
                val trackTop = center.y - trackHeight / 2f
                val trackLeft = size.width * 0.16f
                drawRoundRect(
                    ink,
                    Offset(trackLeft, trackTop),
                    Size(trackWidth, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f),
                )
                drawRoundRect(
                    cream,
                    Offset(trackLeft + trackHeight * 0.1f, trackTop + trackHeight * 0.1f),
                    Size(trackHeight * 0.8f, trackHeight * 0.8f),
                    cornerRadius = CornerRadius(trackHeight * 0.4f),
                )
                val arrow = Path().apply {
                    moveTo(trackLeft + trackHeight * 0.37f, center.y)
                    lineTo(trackLeft + trackHeight * 0.63f, center.y)
                    lineTo(trackLeft + trackHeight * 0.52f, center.y - trackHeight * 0.12f)
                    moveTo(trackLeft + trackHeight * 0.63f, center.y)
                    lineTo(trackLeft + trackHeight * 0.52f, center.y + trackHeight * 0.12f)
                }
                drawPath(arrow, ink, style = Stroke(width = unit * 0.018f))
                drawCircle(lemon, unit * 0.022f, Offset(size.width * 0.88f, size.height * 0.32f))
                drawRect(cream, Offset(size.width * 0.07f, size.height * 0.75f), Size(size.width * 0.18f, unit * 0.035f))
                drawRect(cream, Offset(size.width * 0.27f, size.height * 0.75f), Size(size.width * 0.12f, unit * 0.035f))
            }
        }
    }
}

@Composable
fun OnboardingStoryProgress(
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    val ink = RakshakPalette.Dark.background
    val empty = ink.copy(alpha = 0.28f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { index ->
            val fill by animateFloatAsState(
                targetValue = if (index <= currentPage) 1f else 0f,
                animationSpec = tween(320),
                label = "storySegment$index",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(empty),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fill)
                        .fillMaxSize()
                        .background(ink),
                )
            }
        }
    }
}

@Composable
fun OnboardingPermissionCard(
    title: String,
    description: String,
    permission: String,
    granted: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = RakshakPalette.Dark
    val iconColor = if (permission == Manifest.permission.CALL_PHONE ||
        permission == Manifest.permission.ACTIVITY_RECOGNITION ||
        permission == Manifest.permission.POST_NOTIFICATIONS
    ) {
        palette.secondary
    } else {
        palette.primary
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(
                width = 1.5.dp,
                color = if (active) palette.primary else palette.border,
                shape = RoundedCornerShape(16.dp),
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconColor),
            contentAlignment = Alignment.Center,
        ) {
            PermissionGlyph(permission, Modifier.size(24.dp), palette.background)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.text,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.text.copy(alpha = 0.82f),
            )
        }
        if (granted) {
            Canvas(Modifier.size(24.dp).semantics { contentDescription = "Granted" }) {
                val check = Path().apply {
                    moveTo(size.width * 0.16f, size.height * 0.52f)
                    lineTo(size.width * 0.41f, size.height * 0.76f)
                    lineTo(size.width * 0.86f, size.height * 0.24f)
                }
                drawPath(check, palette.success, style = Stroke(width = 2.5.dp.toPx()))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Not granted",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                )
                Canvas(Modifier.size(12.dp)) {
                    drawCircle(palette.border, style = Stroke(width = 1.5.dp.toPx()))
                }
            }
        }
    }
}

@Composable
fun OnboardingActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RakshakPalette.Dark
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) PressScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "onboardingButtonScale",
    )
    val translationY by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "onboardingButtonOffset",
    )
    val stickerAlpha by animateFloatAsState(
        targetValue = if (pressed) 0f else 1f,
        animationSpec = tween(100),
        label = "onboardingButtonSticker",
    )
    val transition = rememberInfiniteTransition(label = "onboardingButtonArrow")
    val nudge by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reducedMotion || pressed) 0f else 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "onboardingButtonArrowNudge",
    )
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.height(63.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .offset(y = 3.dp)
                .clip(shape)
                .background(palette.border.copy(alpha = stickerAlpha)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.translationY = translationY.dp.toPx()
                }
                .clip(shape)
                .background(palette.primary)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .semantics { contentDescription = text },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 50.dp),
                color = palette.primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Canvas(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 20.dp)
                    .size(20.dp)
                    .graphicsLayer { translationX = nudge.dp.toPx() }
                    .semantics { contentDescription = "Continue" },
            ) {
                val arrow = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.5f)
                    lineTo(size.width * 0.82f, size.height * 0.5f)
                    moveTo(size.width * 0.53f, size.height * 0.2f)
                    lineTo(size.width * 0.83f, size.height * 0.5f)
                    lineTo(size.width * 0.53f, size.height * 0.8f)
                }
                drawPath(arrow, palette.primaryText, style = Stroke(width = 2.dp.toPx()))
            }
        }
    }
}

@Composable
fun OnboardingMutedAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RakshakPalette.Dark
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            color = palette.muted,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PermissionGlyph(
    permission: String,
    modifier: Modifier,
    color: Color,
) {
    Canvas(modifier) {
        val stroke = Stroke(width = 2.dp.toPx())
        when (permission) {
            Manifest.permission.SEND_SMS -> {
                drawRoundRect(
                    color,
                    Offset(size.width * 0.1f, size.height * 0.18f),
                    Size(size.width * 0.8f, size.height * 0.62f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = stroke,
                )
                drawLine(
                    color,
                    Offset(size.width * 0.3f, size.height * 0.42f),
                    Offset(size.width * 0.7f, size.height * 0.42f),
                    stroke.width,
                )
            }

            Manifest.permission.CALL_PHONE -> {
                drawArc(
                    color,
                    135f,
                    220f,
                    false,
                    Offset(size.width * 0.17f, size.height * 0.12f),
                    Size(size.width * 0.66f, size.height * 0.76f),
                    style = stroke,
                )
            }

            Manifest.permission.ACTIVITY_RECOGNITION -> {
                drawLine(color, Offset(size.width * 0.08f, size.height * 0.55f), Offset(size.width * 0.3f, size.height * 0.55f), stroke.width)
                drawLine(color, Offset(size.width * 0.3f, size.height * 0.55f), Offset(size.width * 0.43f, size.height * 0.25f), stroke.width)
                drawLine(color, Offset(size.width * 0.43f, size.height * 0.25f), Offset(size.width * 0.58f, size.height * 0.75f), stroke.width)
                drawLine(color, Offset(size.width * 0.58f, size.height * 0.75f), Offset(size.width * 0.72f, size.height * 0.45f), stroke.width)
                drawLine(color, Offset(size.width * 0.72f, size.height * 0.45f), Offset(size.width * 0.92f, size.height * 0.45f), stroke.width)
            }

            Manifest.permission.POST_NOTIFICATIONS -> {
                drawCircle(color, size.width * 0.32f, Offset(size.width / 2f, size.height * 0.42f), style = stroke)
                drawLine(color, Offset(size.width * 0.24f, size.height * 0.8f), Offset(size.width * 0.76f, size.height * 0.8f), stroke.width)
            }

            else -> {
                drawCircle(color, size.width * 0.3f, Offset(size.width / 2f, size.height * 0.42f), style = stroke)
                drawLine(color, Offset(size.width * 0.5f, size.height * 0.72f), Offset(size.width * 0.5f, size.height * 0.9f), stroke.width)
            }
        }
    }
}
