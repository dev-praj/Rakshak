package com.rakshak.ui.components.stickerpop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.plus
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.text.BasicTextField
import com.rakshak.ui.components.onboarding.DiagonalPosterShape
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class ChunkyButtonStyle {
    Coral,
    Blue,
    Red,
    Ghost,
}

@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ChunkyButtonStyle = ChunkyButtonStyle.Coral,
    enabled: Boolean = true,
    leadingIcon: (@Composable RowScope.() -> Unit)? = null,
    trailingIcon: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = MachaTheme.colors
    val reducedMotion = rememberReducedMotion()
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val translateX = animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 4f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chunkyButtonPressX",
    )
    val translateY = animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 4f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chunkyButtonPressY",
    )
    val shadowAlpha = animateFloatAsState(
        targetValue = if (pressed && enabled) 0f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else 100),
        label = "chunkyButtonShadow",
    )
    val (fill, label, outline) = when (style) {
        ChunkyButtonStyle.Coral -> Triple(palette.primary, palette.primaryText, palette.primaryText)
        ChunkyButtonStyle.Blue -> Triple(palette.secondary, palette.secondaryText, palette.primaryText)
        ChunkyButtonStyle.Red -> Triple(MaterialTheme.colorScheme.error, palette.errorText, palette.primaryText)
        ChunkyButtonStyle.Ghost -> Triple(palette.surface, palette.secondary, palette.secondary)
    }
    val shape = RoundedCornerShape(percent = 50)
    val haptics = LocalHapticFeedback.current
    Box(modifier.height(72.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(66.dp)
                .align(Alignment.TopStart)
                .offset(x = 6.dp, y = 6.dp)
                .clip(shape)
                .background(palette.primaryText)
                .graphicsLayer { alpha = shadowAlpha.value },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(66.dp)
                .align(Alignment.TopStart)
                .graphicsLayer {
                    translationX = translateX.value.dp.toPx()
                    translationY = translateY.value.dp.toPx()
                    alpha = if (enabled) 1f else 0.5f
                }
                .clip(shape)
                .background(fill)
                .border(2.5.dp, outline, shape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactions,
                    indication = null,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, content = leadingIcon)
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    text = text,
                    modifier = Modifier.weight(1f),
                    color = label,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                if (trailingIcon != null) {
                    Spacer(Modifier.size(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, content = trailingIcon)
                }
            }
        }
    }
}

@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    hardShadow: Boolean = true,
    accent: Color? = null,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MachaTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Box(modifier) {
        if (hardShadow) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .clip(shape)
                    .background(palette.primaryText),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(containerColor ?: palette.surface)
                .border(2.5.dp, palette.text, shape)
                .drawBehind {
                    accent?.let { color -> drawRect(color, size = Size(6.dp.toPx(), size.height)) }
                }
                .padding(start = if (accent == null) 16.dp else 22.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
            content = content,
        )
    }
}

@Composable
fun StickerChip(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    outlined: Boolean = false,
) {
    val palette = MachaTheme.colors
    val fill = containerColor ?: palette.highlight
    val foreground = contentColor ?: palette.highlightText
    val shape = RoundedCornerShape(percent = 50)
    Box(modifier.height(34.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(shape)
                .background(palette.primaryText),
        )
        Box(
            Modifier
                .graphicsLayer { rotationZ = -3f }
                .clip(shape)
                .background(if (outlined) palette.background else fill)
                .border(1.5.dp, if (outlined) foreground else palette.primaryText, shape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = foreground, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
fun StickerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val palette = MachaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outline by animateColorAsState(
        targetValue = if (isError) palette.error else if (focused) palette.primary else palette.text,
        animationSpec = tween(180),
        label = "stickerFieldOutline",
    )
    val shape = RoundedCornerShape(22.dp)
    Column(modifier) {
        Box {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .clip(shape)
                    .background(palette.primaryText),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 72.dp)
                    .clip(shape)
                    .background(palette.surface)
                    .border(2.5.dp, outline, shape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.secondary),
                        contentAlignment = Alignment.Center,
                    ) { leadingIcon() }
                    Spacer(Modifier.size(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        color = if (isError) palette.error else palette.text.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.size(3.dp))
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 24.dp),
                        singleLine = singleLine,
                        interactionSource = interaction,
                        textStyle = TextStyle(
                            color = palette.text,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        cursorBrush = SolidColor(palette.primary),
                    )
                }
            }
        }
        if (supportingText != null) {
            Text(
                supportingText,
                modifier = Modifier.padding(start = 10.dp, top = 4.dp),
                color = if (isError) palette.error else palette.text.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    titleColor: Color = MachaTheme.colors.text,
    subtitleColor: Color = MachaTheme.colors.text.copy(alpha = 0.9f),
    titleSize: TextUnit = 50.sp,
) {
    Column(modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = titleColor,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value + 4f).sp,
                    letterSpacing = (-1.5).sp,
                ),
            )
            Text(
                text = subtitle,
                color = subtitleColor,
                style = MaterialTheme.typography.bodyLarge,
            )
    }
}

enum class ScreenHeroArt {
    Home,
    People,
    MedicalId,
    Settings,
}

@Composable
fun DiagonalColorHeader(
    height: Dp,
    color: Color,
    art: ScreenHeroArt,
    triggerKey: Any,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = MachaTheme.colors
    val reducedMotion = rememberReducedMotion()
    val reveal = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val drift = if (reducedMotion) null else rememberInfiniteTransition(label = "headerStickerMotion")
    val driftX = drift?.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(3_600), RepeatMode.Reverse),
        label = "headerStickerX",
    )
    val driftY = drift?.animateFloat(
        initialValue = 5f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(tween(4_200), RepeatMode.Reverse),
        label = "headerStickerY",
    )
    LaunchedEffect(triggerKey, reducedMotion) {
        if (reducedMotion) reveal.snapTo(1f)
        else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(360, easing = com.rakshak.ui.theme.RakshakMotion.expoOut))
        }
    }
    Box(modifier.fillMaxWidth().height(height + 20.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val headerHeight = (size.height - 20.dp.toPx()).coerceAtLeast(0f)
            val cut = (kotlin.math.tan(Math.toRadians(6.0)) * size.width).toFloat()
            val split = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, headerHeight)
                lineTo(0f, (headerHeight - cut).coerceAtLeast(headerHeight * 0.82f))
                close()
            }
            clipRect(right = size.width * reveal.value) {
                drawPath(split, color)
            }
            val dx = driftX?.value?.dp?.toPx() ?: 0f
            val dy = driftY?.value?.dp?.toPx() ?: 0f
            val unit = minOf(size.width, headerHeight)
            val sparkCenter = Offset(size.width * 0.72f + dx, headerHeight * 0.82f + dy)
            val sparkRadius = unit * 0.045f
            val spark = Path().apply {
                repeat(10) { point ->
                    val angle = Math.toRadians(-90.0 + point * 36.0)
                    val radius = if (point % 2 == 0) sparkRadius else sparkRadius * 0.46f
                    val x = sparkCenter.x + cos(angle).toFloat() * radius
                    val y = sparkCenter.y + sin(angle).toFloat() * radius
                    if (point == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(Path().apply { addPath(spark, Offset(2.dp.toPx(), 2.dp.toPx())) }, palette.primaryText)
            drawPath(spark, palette.highlight)
            val skyDot = Offset(size.width * 0.9f - dx, headerHeight * 0.4f - dy)
            drawCircle(palette.primaryText, unit * 0.035f, skyDot + Offset(2.dp.toPx(), 2.dp.toPx()))
            drawCircle(palette.success, unit * 0.03f, skyDot)
            drawRoundRect(
                palette.primaryText,
                Offset(size.width * 0.09f + dx, headerHeight * 0.78f + dy),
                Size(unit * 0.13f, unit * 0.015f),
                cornerRadius = CornerRadius(unit * 0.008f),
            )
            val stickerCenter = Offset(size.width * 0.84f - dx, headerHeight * 0.25f + dy)
            rotate(18f, stickerCenter) {
                drawRoundRect(
                    palette.primaryText,
                    Offset(stickerCenter.x - unit * 0.03f + 2.dp.toPx(), stickerCenter.y - unit * 0.03f + 2.dp.toPx()),
                    Size(unit * 0.06f, unit * 0.06f),
                    cornerRadius = CornerRadius(unit * 0.01f),
                )
                drawRoundRect(
                    palette.secondary,
                    Offset(stickerCenter.x - unit * 0.03f, stickerCenter.y - unit * 0.03f),
                    Size(unit * 0.06f, unit * 0.06f),
                    cornerRadius = CornerRadius(unit * 0.01f),
                )
            }
            drawHeroArt(art, palette, size.width, headerHeight, dx, dy)
        }
        Box(Modifier.fillMaxWidth().height(height), content = content)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeroArt(
    art: ScreenHeroArt,
    palette: com.rakshak.ui.theme.RakshakColorTokens,
    width: Float,
    height: Float,
    driftX: Float,
    driftY: Float,
) {
    val center = Offset(width * 0.78f - driftX, height * 0.82f + driftY)
    val unit = minOf(width, height)
    val size = unit * 0.25f
    val radius = size * 0.42f
    when (art) {
        ScreenHeroArt.Home -> {
            drawCircle(palette.primaryText, radius, center, style = Stroke(4.dp.toPx()))
            drawCircle(palette.text, radius * 0.72f, center, style = Stroke(3.dp.toPx()))
            val pulse = Path().apply {
                moveTo(center.x - radius * 0.65f, center.y)
                lineTo(center.x - radius * 0.25f, center.y)
                lineTo(center.x - radius * 0.06f, center.y - radius * 0.35f)
                lineTo(center.x + radius * 0.12f, center.y + radius * 0.32f)
                lineTo(center.x + radius * 0.28f, center.y - radius * 0.1f)
                lineTo(center.x + radius * 0.65f, center.y - radius * 0.1f)
            }
            drawPath(pulse, palette.primaryText, style = Stroke(3.5.dp.toPx()))
        }
        ScreenHeroArt.People -> {
            listOf(-0.55f, 0f, 0.55f).forEachIndexed { index, x ->
                val person = Offset(center.x + radius * x, center.y + if (index == 1) 0f else radius * 0.12f)
                drawCircle(palette.primaryText, radius * 0.22f, Offset(person.x, person.y - radius * 0.3f))
                drawRoundRect(
                    palette.text,
                    Offset(person.x - radius * 0.28f, person.y - radius * 0.05f),
                    Size(radius * 0.56f, radius * 0.52f),
                    cornerRadius = CornerRadius(radius * 0.22f),
                )
            }
        }
        ScreenHeroArt.MedicalId -> {
            val card = androidx.compose.ui.geometry.Offset(center.x - size * 0.46f, center.y - size * 0.34f)
            drawRoundRect(palette.primaryText, card + Offset(5.dp.toPx(), 5.dp.toPx()), Size(size * 0.92f, size * 0.68f), CornerRadius(size * 0.08f))
            drawRoundRect(palette.text, card, Size(size * 0.92f, size * 0.68f), CornerRadius(size * 0.08f))
            drawCircle(palette.primary, size * 0.13f, Offset(card.x + size * 0.22f, center.y))
            drawRoundRect(palette.primaryText, Offset(card.x + size * 0.42f, center.y - size * 0.16f), Size(size * 0.37f, size * 0.06f), CornerRadius(size * 0.03f))
            drawRoundRect(palette.primaryText, Offset(card.x + size * 0.42f, center.y + size * 0.03f), Size(size * 0.28f, size * 0.05f), CornerRadius(size * 0.03f))
        }
        ScreenHeroArt.Settings -> {
            drawCircle(palette.primaryText, radius * 0.78f, center, style = Stroke(5.dp.toPx()))
            drawCircle(palette.text, radius * 0.46f, center)
            drawCircle(palette.primaryText, radius * 0.22f, center)
            repeat(8) { tooth ->
                val angle = tooth * 45f
                rotate(angle, center) {
                    drawRoundRect(
                        palette.primaryText,
                        Offset(center.x - size * 0.045f, center.y - radius - size * 0.08f),
                        Size(size * 0.09f, size * 0.16f),
                        CornerRadius(size * 0.03f),
                    )
                }
            }
        }
    }
}

@Composable
fun StaggeredEntrance(
    index: Int,
    triggerKey: Any,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val progress = remember(index, triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(index, triggerKey, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            delay(index * 50L)
            progress.animateTo(
                1f,
                animationSpec = tween(280, easing = com.rakshak.ui.theme.RakshakMotion.expoOut),
            )
        }
    }
    Box(
        modifier.graphicsLayer {
            val value = progress.value
            alpha = value
            translationY = (1f - value) * 24.dp.toPx()
            scaleX = 0.96f + value * 0.04f
            scaleY = 0.96f + value * 0.04f
        },
        content = content,
    )
}
