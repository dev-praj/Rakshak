package com.rakshak.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class RakshakColorTokens(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val primary: Color,
    val primaryText: Color,
    val secondary: Color,
    val secondaryText: Color,
    val highlight: Color,
    val highlightText: Color,
    val cream: Color,
    val success: Color,
    val successText: Color,
    val error: Color,
    val errorText: Color,
    val countdownBackground: Color,
    val countdownTrack: Color,
    val countdownInk: Color,
    val countdownTestBlue: Color,
)

typealias MachaPalette = RakshakColorTokens

object RakshakPalette {
    val Dark = RakshakColorTokens(
        background = Color(0xFF0E0E0D),
        surface = Color(0xFF171716),
        surface2 = Color(0xFF20201E),
        border = Color(0xFF2D2C2A),
        text = Color(0xFFF5F1EA),
        muted = Color(0xFF918D86),
        primary = Color(0xFFFF5C33),
        primaryText = Color(0xFF151517),
        secondary = Color(0xFF2F7BFF),
        secondaryText = Color(0xFFF5F1EA),
        highlight = Color(0xFFFFE14D),
        highlightText = Color(0xFF151517),
        cream = Color(0xFFF5F1EA),
        success = Color(0xFF4CC9F0),
        successText = Color(0xFF151517),
        error = Color(0xFFE8261C),
        errorText = Color(0xFFF5F1EA),
        countdownBackground = Color(0xFFC9150C),
        countdownTrack = Color(0xFFA3110A),
        countdownInk = Color(0xFF151517),
        countdownTestBlue = Color(0xFF174ECA),
    )

    val Light = RakshakColorTokens(
        background = Color(0xFFF5F1EA),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFEDE8DE),
        border = Color(0xFFDDD6C8),
        text = Color(0xFF151517),
        muted = Color(0xFF6B665E),
        primary = Color(0xFFF04A1A),
        primaryText = Color(0xFF151517),
        secondary = Color(0xFF1F5FE8),
        secondaryText = Color(0xFFFFFFFF),
        highlight = Color(0xFFE5B100),
        highlightText = Color(0xFF151517),
        cream = Color(0xFFF5F1EA),
        success = Color(0xFF1BA5D6),
        successText = Color(0xFF151517),
        error = Color(0xFFC9150C),
        errorText = Color(0xFFFFFFFF),
        countdownBackground = Color(0xFFC9150C),
        countdownTrack = Color(0xFFA3110A),
        countdownInk = Color(0xFF151517),
        countdownTestBlue = Color(0xFF174ECA),
    )

    fun forContext(context: Context): RakshakColorTokens {
        val isDark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        return if (isDark) Dark else Light
    }
}

object MachaColors {
    val Dark get() = RakshakPalette.Dark
    val Light get() = RakshakPalette.Light
    fun forContext(context: Context) = RakshakPalette.forContext(context)
}

val LocalRakshakPalette = staticCompositionLocalOf { RakshakPalette.Light }
val LocalMachaColors = LocalRakshakPalette
