package com.rakshak.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Ultraviolet,
    onPrimary = OnUltraviolet,
    secondary = HotMagenta,
    onSecondary = OnHotMagenta,
    tertiary = IceCyan,
    onTertiary = OnIceCyan,
    error = AlertRed,
    onError = OnAlertRed,
    background = MintMilk,
    onBackground = MidnightPlum,
    surface = PanelLight,
    onSurface = MidnightPlum,
    surfaceVariant = MintMilk,
    onSurfaceVariant = MutedLight,
    outline = OutlineLight,
    outlineVariant = OutlineLight,
)

private val DarkColors = darkColorScheme(
    primary = Ultraviolet,
    onPrimary = OnUltraviolet,
    secondary = HotMagenta,
    onSecondary = OnHotMagenta,
    tertiary = IceCyan,
    onTertiary = OnIceCyan,
    error = AlertRed,
    onError = OnAlertRed,
    background = Blackberry,
    onBackground = MintMilk,
    surface = PanelDark,
    onSurface = MintMilk,
    surfaceVariant = PanelDark,
    onSurfaceVariant = MutedDark,
    outline = OutlineDark,
    outlineVariant = OutlineDark,
)

private val RakshakShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object GrapeMatcha {
    val colors: RakshakColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRakshakColors.current
}

@Composable
fun RakshakTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkRakshakColors else LightRakshakColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = palette.background.toArgb()
            window.navigationBarColor = palette.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }
    CompositionLocalProvider(LocalRakshakColors provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = RakshakTypography,
            shapes = RakshakShapes,
            content = content,
        )
    }
}
