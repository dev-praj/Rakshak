package com.rakshak.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.rakshak.ui.theme.rememberReducedMotion

@Composable
fun RakshakPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    RakshakButtonSurface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentColor = colors.onPrimary,
        shape = RoundedCornerShape(percent = 50),
        fill = colors.primary,
        hapticType = HapticFeedbackType.TextHandleMove,
    ) {
        ButtonLabel(text, leadingIcon, colors.onPrimary)
    }
}

@Composable
fun RakshakSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    RakshakButtonSurface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentColor = colors.onSecondary,
        shape = RoundedCornerShape(percent = 50),
        fill = colors.secondary,
        hapticType = HapticFeedbackType.TextHandleMove,
    ) {
        ButtonLabel(text, leadingIcon, colors.onSecondary)
    }
}

@Composable
fun RakshakDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    RakshakButtonSurface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentColor = colors.onError,
        shape = RoundedCornerShape(percent = 50),
        fill = colors.error,
        hapticType = HapticFeedbackType.LongPress,
    ) {
        ButtonLabel(text, leadingIcon, colors.onError)
    }
}

@Composable
fun RakshakIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val color = if (danger) colors.error else colors.secondary
    val contentColor = if (danger) colors.onError else colors.onSecondary
    RakshakButtonSurface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        enabled = enabled,
        contentColor = contentColor,
        shape = CircleShape,
        fill = color,
        hapticType = if (danger) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
        description = contentDescription,
        contentPadding = 0.dp,
        minHeight = 48.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun RakshakTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val reducedMotion = rememberReducedMotion()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val alpha by animateFloatAsState(
        targetValue = if (!enabled) 0.45f else if (pressed) 0.72f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(120),
        label = "textActionAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && enabled && pressed) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else buttonSpring(),
        label = "textActionScale",
    )
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = source,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = colors.secondary.copy(alpha = alpha),
            style = MaterialTheme.typography.labelLarge,
            textDecoration = if (pressed && enabled) TextDecoration.Underline else TextDecoration.None,
        )
    }
}

@Composable
fun RakshakChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val reducedMotion = rememberReducedMotion()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceVariant.copy(alpha = 0.56f),
        animationSpec = if (reducedMotion) snap() else tween(180),
        label = "choiceChipFill",
    )
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed) 0.96f else if (selected && !reducedMotion) 1.02f else 1f,
        animationSpec = if (reducedMotion) snap() else buttonSpring(),
        label = "choiceChipScale",
    )
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(percent = 50))
            .background(background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.primary else colors.outline,
                shape = RoundedCornerShape(percent = 50),
            )
            .clickable(
                role = Role.Button,
                interactionSource = source,
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun RakshakButtonSurface(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    contentColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
    fill: Color,
    borderColor: Color? = null,
    hapticType: HapticFeedbackType,
    description: String? = null,
    contentPadding: androidx.compose.ui.unit.Dp = 18.dp,
    minHeight: androidx.compose.ui.unit.Dp = 56.dp,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && enabled && pressed) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else buttonSpring(),
        label = "buttonScale",
    )
    val haptics = LocalHapticFeedback.current
    val alpha = if (enabled) 1f else 0.46f
    Box(
        modifier
            .defaultMinSize(minHeight = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                this.shape = shape
            }
            .clip(shape)
            .background(fill, shape)
            .then(if (borderColor == null) Modifier else Modifier.border(1.5.dp, borderColor, shape))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = source,
                indication = null,
            ) {
                haptics.performHapticFeedback(hapticType)
                onClick()
            }
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description })
            .padding(horizontal = contentPadding, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ButtonLabel(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Box(Modifier.size(8.dp))
        }
        Text(text, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun buttonSpring() = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)
