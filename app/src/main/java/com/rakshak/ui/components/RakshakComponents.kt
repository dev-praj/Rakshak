package com.rakshak.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rakshak.ui.theme.GrapeMatcha
import com.rakshak.ui.theme.MinTouchDp
import com.rakshak.ui.theme.PressScale
import com.rakshak.ui.theme.rakshakSnapSpring
import com.rakshak.ui.theme.rakshakSpring

@Composable
fun RakshakScreenBackground(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(GrapeMatcha.colors.background),
    ) { content() }
}

@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val colors = GrapeMatcha.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.panel),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun RakshakTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
) {
    val colors = GrapeMatcha.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supportingText,
        isError = isError,
        singleLine = singleLine,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.panel,
            unfocusedContainerColor = colors.panel,
            focusedTextColor = colors.onBackground,
            unfocusedTextColor = colors.onBackground,
            focusedLabelColor = colors.grape,
            unfocusedLabelColor = colors.muted,
            focusedBorderColor = colors.grape,
            unfocusedBorderColor = colors.outline,
            cursorColor = colors.grape,
            errorBorderColor = colors.cherry,
            errorLabelColor = colors.cherry,
            errorCursorColor = colors.cherry,
        ),
    )
}

@Composable
fun pressScaleModifier(enabled: Boolean = true): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) PressScale else 1f,
        animationSpec = rakshakSnapSpring(),
        label = "pressScale",
    )
    return Modifier.scale(scale)
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color? = null,
    content: Color? = null,
    haptic: Boolean = true,
) {
    val palette = GrapeMatcha.colors
    val containerColor = container ?: palette.hotMagenta
    val contentColor = content ?: palette.onHotMagenta
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) PressScale else 1f,
        animationSpec = rakshakSnapSpring(),
        label = "pillPress",
    )
    Button(
        onClick = {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .height(MinTouchDp.dp)
            .scale(scale),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.5f),
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
    ) {
        Text(text)
    }
}

@Composable
fun TonalPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GrapeMatcha.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) PressScale else 1f,
        animationSpec = rakshakSnapSpring(),
        label = "tonalPress",
    )
    TextButton(
        onClick = onClick,
        interactionSource = source,
        modifier = modifier.height(MinTouchDp.dp).scale(scale),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.textButtonColors(contentColor = colors.grape),
    ) {
        Text(text)
    }
}

@Composable
fun RakshakSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GrapeMatcha.colors
    val haptics = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = rakshakSpring(),
        label = "switchThumb",
    )
    val stretch by animateFloatAsState(
        targetValue = if (checked) 1.08f else 1f,
        animationSpec = rakshakSpring(),
        label = "switchStretch",
    )
    Box(
        modifier
            .size(width = 52.dp, height = MinTouchDp.dp)
            .clickable(role = Role.Switch) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .width(52.dp)
                .height(32.dp)
                .scale(scaleX = stretch, scaleY = 1f)
                .clip(RoundedCornerShape(percent = 50))
                .background(if (checked) colors.matcha else colors.outline),
        )
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(28.dp)
                .clip(CircleShape)
                .background(if (checked) colors.onMatcha else colors.panel)
                .border(1.dp, colors.outline.copy(alpha = 0.4f), CircleShape),
        )
    }
}
