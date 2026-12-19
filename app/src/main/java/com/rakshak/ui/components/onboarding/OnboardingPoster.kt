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
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.rakshak.ui.theme.LocalRakshakPalette
import com.rakshak.ui.theme.RakshakType
import com.rakshak.ui.theme.rememberReducedMotion
import kotlin.math.min
import kotlin.math.tan
import kotlinx.coroutines.delay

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
    active: Boolean = true,
    visibility: Float = 1f,
    activationCount: Int = 0,
    modifier: Modifier = Modifier,
) = OnboardingHero(pageIndex, active, visibility, activationCount, modifier)

@Composable
private fun OnboardingHero(
    pageIndex: Int,
    active: Boolean,
    visibility: Float,
    activationCount: Int,
    modifier: Modifier,
) {
    if (pageIndex == 1) {
        ContactsHero(
            modifier = modifier,
            isSelected = active,
            reducedMotion = rememberReducedMotion(),
        )
        return
    }
    val palette = LocalRakshakPalette.current
    val reducedMotion = rememberReducedMotion()
    val entry = remember(pageIndex) { Animatable(0f) }
    val idle = remember(pageIndex) { Animatable(0f) }
    val heartbeatProgress = remember(pageIndex) { Animatable(if (reducedMotion) 1f else 0f) }
    val stickerMotion = if (reducedMotion || !active) null else rememberInfiniteTransition(label = "onboardingStickerDrift")
    val stickerX by (stickerMotion?.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3_600), RepeatMode.Reverse),
        label = "onboardingStickerX",
    ) ?: remember { mutableFloatStateOf(0f) })
    val stickerY by (stickerMotion?.animateFloat(
        initialValue = 6f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(4_400), RepeatMode.Reverse),
        label = "onboardingStickerY",
    ) ?: remember { mutableFloatStateOf(0f) })
    LaunchedEffect(pageIndex, activationCount) {
        if (activationCount <= 0) return@LaunchedEffect
        if (reducedMotion) {
            entry.snapTo(1f)
            heartbeatProgress.snapTo(1f)
            return@LaunchedEffect
        }
        entry.snapTo(0f)
        entry.animateTo(
            targetValue = 1f,
            animationSpec = tween(900, easing = com.rakshak.ui.theme.RakshakMotion.expoOut),
        )
        if (pageIndex == 0) {
            heartbeatProgress.snapTo(0f)
            heartbeatProgress.animateTo(1f, tween(720))
        }
    }
    LaunchedEffect(pageIndex, active, visibility) {
        if (reducedMotion || !active || visibility <= 0.05f) {
            idle.stop()
            return@LaunchedEffect
        }
        while (true) {
            idle.animateTo(1f, tween(1200, easing = com.rakshak.ui.theme.RakshakMotion.standardDecelerate))
            idle.animateTo(0f, tween(1200, easing = com.rakshak.ui.theme.RakshakMotion.standardDecelerate))
        }
    }
    Canvas(
        modifier.graphicsLayer {
            val settle = entry.value
            val breath = idle.value * if (pageIndex == 0) 0.04f else 0.018f
            val heroScale = 0.9f + settle * 0.115f + breath
            scaleX = heroScale
            scaleY = heroScale
            rotationZ = (1f - settle) * -4f
            alpha = settle.coerceIn(0f, 1f)
            translationY = (1f - settle) * 18.dp.toPx()
        }.semantics {
            contentDescription = when (pageIndex) {
                0 -> "Shield and pulse illustration"
            1 -> "People connected illustration"
                2 -> "Medical details card illustration"
                else -> "Cancel control illustration"
            }
        },
    ) {
        val ink = palette.primaryText
        val cream = palette.text
        val flame = palette.primary
        val lemon = palette.highlight
        val unit = min(size.width, size.height)
        val center = Offset(size.width * 0.68f, size.height * 0.59f)
        val radius = min(size.width * 0.34f, size.height * 0.42f)

        val driftX = if (reducedMotion) 0f else stickerX
        val driftY = if (reducedMotion) 0f else stickerY
        val starCenter = Offset(size.width * 0.14f + driftX.dp.toPx(), size.height * 0.32f + driftY.dp.toPx())
        val star = Path().apply {
            for (point in 0 until 10) {
                val angle = Math.toRadians(-90.0 + point * 36.0)
                val pointRadius = if (point % 2 == 0) unit * 0.07f else unit * 0.032f
                val x = starCenter.x + kotlin.math.cos(angle).toFloat() * pointRadius
                val y = starCenter.y + kotlin.math.sin(angle).toFloat() * pointRadius
                if (point == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(Path().apply { addPath(star, Offset(3.dp.toPx(), 3.dp.toPx())) }, ink)
        drawPath(star, lemon)
        val circleCenter = Offset(size.width * 0.9f - driftX.dp.toPx(), size.height * 0.49f - driftY.dp.toPx())
        drawCircle(ink, unit * 0.062f, circleCenter)
        drawCircle(palette.success, unit * 0.052f, circleCenter)
        drawRoundRect(
            ink,
            Offset(size.width * 0.09f + driftX.dp.toPx(), size.height * 0.72f + driftY.dp.toPx()),
            Size(size.width * 0.13f, unit * 0.045f),
            cornerRadius = CornerRadius(unit * 0.022f),
        )
        val squareCenter = Offset(size.width * 0.84f - driftX.dp.toPx(), size.height * 0.25f + driftY.dp.toPx())
        rotate(18f, squareCenter) {
            drawRoundRect(
                ink,
                Offset(squareCenter.x - unit * 0.035f + 3.dp.toPx(), squareCenter.y - unit * 0.035f + 3.dp.toPx()),
                Size(unit * 0.07f, unit * 0.07f),
                cornerRadius = CornerRadius(unit * 0.012f),
            )
            drawRoundRect(
                palette.secondary,
                Offset(squareCenter.x - unit * 0.035f, squareCenter.y - unit * 0.035f),
                Size(unit * 0.07f, unit * 0.07f),
                cornerRadius = CornerRadius(unit * 0.012f),
            )
        }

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
                val shieldShadow = Path().apply { addPath(shield, Offset(6.dp.toPx(), 6.dp.toPx())) }
                drawPath(shieldShadow, ink)
                drawPath(shield, cream)
                val pulse = Path().apply {
                    moveTo(center.x - radius * 0.46f, center.y + radius * 0.08f)
                    lineTo(center.x - radius * 0.2f, center.y + radius * 0.08f)
                    lineTo(center.x - radius * 0.06f, center.y - radius * 0.2f)
                    lineTo(center.x + radius * 0.12f, center.y + radius * 0.38f)
                    lineTo(center.x + radius * 0.27f, center.y - radius * 0.02f)
                    lineTo(center.x + radius * 0.48f, center.y - radius * 0.02f)
                }
                val pulseLeft = center.x - radius * 0.46f
                val pulseRight = center.x + radius * 0.48f
                val clipRight = pulseLeft + (pulseRight - pulseLeft) * heartbeatProgress.value
                clipRect(
                    left = pulseLeft - unit * 0.05f,
                    top = center.y - radius * 0.32f,
                    right = clipRight,
                    bottom = center.y + radius * 0.5f,
                ) {
                    drawPath(pulse, ink, style = Stroke(width = unit * 0.035f))
                }
                drawCircle(lemon, radius * 0.026f, Offset(size.width * 0.89f, size.height * 0.31f))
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
                        drawCircle(lemon, radius * 0.026f, Offset(personCenter.x + head * 0.72f, personCenter.y - head * 0.72f))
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
                drawCircle(lemon, unit * 0.009f, Offset(cardTopLeft.x + cardWidth * 0.21f, cardTopLeft.y + cardHeight * 0.49f))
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
                drawCircle(lemon, unit * 0.009f, Offset(size.width * 0.88f, size.height * 0.32f))
                drawRect(cream, Offset(size.width * 0.07f, size.height * 0.75f), Size(size.width * 0.18f, unit * 0.035f))
                drawRect(cream, Offset(size.width * 0.27f, size.height * 0.75f), Size(size.width * 0.12f, unit * 0.035f))
            }
        }
    }
}

@Composable
private fun ContactsHero(
    modifier: Modifier,
    isSelected: Boolean,
    reducedMotion: Boolean,
) {
    val palette = LocalRakshakPalette.current
    val motion = if (isSelected && !reducedMotion) rememberInfiniteTransition(label = "contactsHeroMotion") else null
    val bubbleTravel = motion?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_000), RepeatMode.Reverse),
        label = "contactsBubbleTravel",
    ) ?: remember { mutableFloatStateOf(1f) }
    val bubblePulse = motion?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_200), RepeatMode.Reverse),
        label = "contactsBubblePulse",
    ) ?: remember { mutableFloatStateOf(0f) }
    val decorDriftX = motion?.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(3_600), RepeatMode.Reverse),
        label = "contactsDecorDriftX",
    ) ?: remember { mutableFloatStateOf(0f) }
    val decorDriftY = motion?.animateFloat(
        initialValue = 5f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(tween(4_300), RepeatMode.Reverse),
        label = "contactsDecorDriftY",
    ) ?: remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier.semantics { contentDescription = "Illustration of five trusted contacts around a phone" },
    ) {
        val avatarSize = minOf(64.dp, maxWidth * 0.18f, maxHeight * 0.17f).coerceAtLeast(56.dp)
        val phoneWidth = minOf(96.dp, maxWidth * 0.28f)
        val phoneHeight = minOf(138.dp, maxHeight * 0.38f)
        Canvas(Modifier.fillMaxSize()) {
            val driftX = decorDriftX.value.dp.toPx()
            val driftY = decorDriftY.value.dp.toPx()
            val starCenter = Offset(size.width * 0.14f + driftX, size.height * 0.29f + driftY)
            val starRadius = 10.dp.toPx()
            val spark = Path().apply {
                for (point in 0 until 10) {
                    val angle = Math.toRadians(-90.0 + point * 36.0)
                    val radius = if (point % 2 == 0) starRadius else starRadius * 0.46f
                    val x = starCenter.x + kotlin.math.cos(angle).toFloat() * radius
                    val y = starCenter.y + kotlin.math.sin(angle).toFloat() * radius
                    if (point == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(Path().apply { addPath(spark, Offset(2.dp.toPx(), 2.dp.toPx())) }, palette.primaryText)
            drawPath(spark, palette.highlight)
            val skyCircle = Offset(size.width * 0.9f - driftX, size.height * 0.47f - driftY)
            drawCircle(palette.primaryText, 9.dp.toPx(), skyCircle + Offset(2.dp.toPx(), 2.dp.toPx()))
            drawCircle(palette.success, 8.dp.toPx(), skyCircle)
            drawRoundRect(
                palette.primaryText,
                Offset(size.width * 0.09f + driftX, size.height * 0.72f + driftY),
                Size(36.dp.toPx(), 5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
            val squareCenter = Offset(size.width * 0.84f - driftX, size.height * 0.25f + driftY)
            rotate(18f, squareCenter) {
                drawRoundRect(
                    palette.primaryText,
                    Offset(squareCenter.x - 7.dp.toPx() + 2.dp.toPx(), squareCenter.y - 7.dp.toPx() + 2.dp.toPx()),
                    Size(14.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    palette.secondary,
                    Offset(squareCenter.x - 7.dp.toPx(), squareCenter.y - 7.dp.toPx()),
                    Size(14.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            val travel = bubbleTravel.value
            val from = Offset(size.width * 0.55f, size.height * 0.49f)
            val to = Offset(size.width * 0.76f, size.height * 0.34f)
            for (dot in 1..4) {
                val fraction = dot / 5f
                drawCircle(
                    color = palette.primaryText.copy(alpha = 0.55f),
                    radius = 1.5.dp.toPx(),
                    center = Offset(
                        from.x + (to.x - from.x) * fraction,
                        from.y + (to.y - from.y) * fraction,
                    ),
                )
            }
            val bubbleX = from.x + (to.x - from.x) * travel
            val bubbleY = from.y + (to.y - from.y) * travel
            val bubbleSize = Size(13.dp.toPx(), 10.dp.toPx())
            drawRoundRect(
                color = palette.primaryText,
                topLeft = Offset(bubbleX + 2.dp.toPx(), bubbleY + 2.dp.toPx()),
                size = bubbleSize,
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
            drawRoundRect(
                color = palette.text,
                topLeft = Offset(bubbleX, bubbleY),
                size = bubbleSize,
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
            drawCircle(palette.highlight, 1.5.dp.toPx(), Offset(bubbleX + 9.dp.toPx(), bubbleY + 5.dp.toPx()))
        }

        PhoneSticker(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -maxHeight * 0.015f)
                .width(phoneWidth)
                .height(phoneHeight),
            bubblePulse = bubblePulse,
        )

        val avatarColors = listOf(
            palette.primary,
            palette.secondary,
            palette.success,
            palette.highlight,
            palette.primaryText,
        )
        val positions = listOf(
            0.50f to 0.82f,
            0.13f to 0.55f,
            0.87f to 0.55f,
            0.25f to 0.34f,
            0.75f to 0.34f,
        )
        positions.forEachIndexed { index, (x, y) ->
            AvatarSticker(
                index = index,
                color = avatarColors[index],
                isSelected = isSelected,
                reducedMotion = reducedMotion,
                modifier = Modifier
                    .offset(x = maxWidth * x - avatarSize / 2f, y = maxHeight * y - avatarSize / 2f)
                    .size(avatarSize),
            )
        }
    }
}

@Composable
private fun AvatarSticker(
    index: Int,
    color: Color,
    isSelected: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRakshakPalette.current
    val entry = remember(index) { Animatable(if (isSelected && reducedMotion) 1f else 0f) }
    val drift = if (isSelected && !reducedMotion) rememberInfiniteTransition(label = "avatarDrift$index") else null
    val driftY = drift?.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 3_300 + index * 280, delayMillis = index * 240),
            RepeatMode.Reverse,
        ),
        label = "avatarDriftY$index",
    ) ?: remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isSelected, reducedMotion) {
        if (!isSelected) {
            entry.snapTo(0f)
        } else if (reducedMotion) {
            entry.snapTo(1f)
        } else {
            entry.snapTo(0f)
            delay(index * 70L)
            entry.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }
    Canvas(
        modifier.graphicsLayer {
            val progress = entry.value
            scaleX = progress
            scaleY = progress
            alpha = progress
            translationY = if (reducedMotion) 0f else driftY.value.dp.toPx()
            rotationZ = listOf(-8f, -4f, 4f, 6f, 8f)[index]
        },
    ) {
        val radius = min(size.width, size.height) / 2f - 1.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val outline = palette.primaryText
        val shadowCenter = center + Offset(3.dp.toPx(), 3.dp.toPx())
        drawCircle(outline, radius, shadowCenter)
        drawCircle(color, radius - 2.dp.toPx(), center)
        drawCircle(outline, radius - 1.dp.toPx(), center, style = Stroke(2.dp.toPx()))
        val glyph = if (index == 4) palette.text else palette.primaryText
        drawCircle(glyph, radius * 0.2f, Offset(center.x, center.y - radius * 0.23f))
        drawRoundRect(
            glyph,
            Offset(center.x - radius * 0.43f, center.y + radius * 0.05f),
            Size(radius * 0.86f, radius * 0.62f),
            cornerRadius = CornerRadius(radius * 0.34f),
        )
    }
}

@Composable
private fun PhoneSticker(
    modifier: Modifier,
    bubblePulse: State<Float>,
) {
    val palette = LocalRakshakPalette.current
    val shape = RoundedCornerShape(19.dp)
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .offset(x = 6.dp, y = 6.dp)
                .clip(shape)
                .background(palette.primaryText),
        )
        Column(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(palette.primaryText)
                .border(2.dp, palette.primaryText, shape)
                .padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(bottom = 6.dp)
                    .width(23.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.text),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .graphicsLayer {
                            val pulse = bubblePulse.value
                            scaleX = 1f + pulse * 0.035f
                            scaleY = 1f + pulse * 0.035f
                        }
                        .width(55.dp)
                        .height(38.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primaryText),
                    )
                    Column(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.text)
                            .border(1.5.dp, palette.primaryText, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(3) { line ->
                            Box(
                                Modifier
                                    .fillMaxWidth(if (line == 1) 0.58f else 0.78f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(palette.primaryText),
                            )
                        }
                    }
                    Canvas(Modifier.align(Alignment.TopEnd).size(9.dp)) {
                        drawCircle(palette.highlight)
                        drawCircle(palette.primaryText, style = Stroke(1.dp.toPx()))
                    }
                }
            }
            Box(
                Modifier
                    .padding(top = 7.dp)
                    .width(24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.text),
            )
        }
    }
}

@Composable
fun OnboardingStoryProgress(
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRakshakPalette.current
    val empty = palette.background.copy(alpha = 0.24f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { index ->
            val fill by animateFloatAsState(
                targetValue = if (index <= currentPage) 1f else 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "storySegment$index",
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(empty),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill)
                        .clip(RoundedCornerShape(3.dp))
                        .background(palette.background),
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
    val palette = LocalRakshakPalette.current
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
                style = RakshakType.onboardingPermissionTitle,
                color = palette.text,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = description,
                style = RakshakType.onboardingPermissionDescription,
                color = palette.muted,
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
) = ChunkyButton(text, onClick, modifier)

@Composable
private fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val palette = LocalRakshakPalette.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val stickerAlpha by animateFloatAsState(
        targetValue = if (pressed) 0f else 1f,
        animationSpec = tween(100),
        label = "onboardingButtonSticker",
    )
    val transition = if (reducedMotion) null else rememberInfiniteTransition(label = "onboardingButtonArrow")
    val animatedNudge by (transition?.animateFloat(
        initialValue = 0f,
        targetValue = if (pressed) 0f else 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "onboardingButtonArrowNudge",
    ) ?: androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) })
    val nudge = if (reducedMotion) 0f else animatedNudge
    val pushedX by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "onboardingButtonPushX",
    )
    val pushedY by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "onboardingButtonPushY",
    )
    val shape = RoundedCornerShape(percent = 50)
    Box(modifier.height(64.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .offset(x = 4.dp, y = 4.dp)
                .clip(shape)
                .background(palette.primaryText.copy(alpha = stickerAlpha)),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationX = pushedX.dp.toPx()
                    translationY = pushedY.dp.toPx()
                }
                .clip(shape)
                .background(palette.primary)
                .border(2.dp, palette.primaryText, shape)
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
                style = RakshakType.onboardingButton,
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
    val palette = LocalRakshakPalette.current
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
