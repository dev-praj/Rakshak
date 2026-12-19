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
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.MinTouchDp
import com.rakshak.ui.theme.PressScale
import com.rakshak.ui.theme.rakshakSnapSpring
import com.rakshak.ui.theme.rakshakSpring

@Composable
fun RakshakScreenBackground(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MachaTheme.colors.background),
    ) { content() }
}

@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val colors = MachaTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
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
    val colors = MachaTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supportingText,
        isError = isError,
        singleLine = singleLine,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedLabelColor = colors.secondary,
            unfocusedLabelColor = colors.muted,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.border,
            cursorColor = colors.primary,
            errorBorderColor = colors.error,
            errorLabelColor = colors.error,
            errorCursorColor = colors.error,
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
    val palette = MachaTheme.colors
    val containerColor = container ?: palette.primary
    val contentColor = content ?: palette.primaryText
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
        shape = RoundedCornerShape(12.dp),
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
    val colors = MachaTheme.colors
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
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = colors.secondary),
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
    val colors = MachaTheme.colors
    val haptics = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 36.dp else 2.dp,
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
            .size(width = 72.dp, height = 52.dp)
            .clickable(role = Role.Switch) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(72.dp)
                .height(40.dp)
                .offset(x = 6.dp, y = 6.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.primaryText),
        )
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(72.dp)
                .height(40.dp)
                .scale(scaleX = stretch, scaleY = 1f)
                .clip(RoundedCornerShape(percent = 50))
                .background(if (checked) colors.primary else colors.surface2)
                .border(2.5.dp, colors.text, RoundedCornerShape(percent = 50)),
        )
        Box(
            Modifier
                .padding(top = 7.dp)
                .offset(x = thumbOffset)
                .size(34.dp)
                .clip(CircleShape)
                .background(if (checked) colors.primaryText else colors.text)
                .border(2.dp, colors.primaryText, CircleShape),
        )
    }
}
