package com.rakshak.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

object MachaTheme {
    val colors: MachaPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalMachaColors.current
}

private fun lightColorScheme(palette: MachaPalette) = lightColorScheme(
    primary = palette.primary,
    onPrimary = palette.primaryText,
    primaryContainer = palette.primary,
    onPrimaryContainer = palette.primaryText,
    inversePrimary = palette.primary,
    secondary = palette.secondary,
    onSecondary = palette.secondaryText,
    secondaryContainer = palette.secondary,
    onSecondaryContainer = palette.secondaryText,
    tertiary = palette.success,
    onTertiary = palette.successText,
    tertiaryContainer = palette.success,
    onTertiaryContainer = palette.successText,
    error = palette.error,
    onError = palette.errorText,
    errorContainer = palette.error,
    onErrorContainer = palette.errorText,
    background = palette.background,
    onBackground = palette.text,
    surface = palette.surface,
    onSurface = palette.text,
    surfaceVariant = palette.surface2,
    onSurfaceVariant = palette.muted,
    inverseSurface = palette.text,
    inverseOnSurface = palette.background,
    outline = palette.border,
    outlineVariant = palette.border,
    scrim = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.32f),
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent,
)

private fun darkColorScheme(palette: MachaPalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = palette.primaryText,
    primaryContainer = palette.primary,
    onPrimaryContainer = palette.primaryText,
    inversePrimary = palette.primary,
    secondary = palette.secondary,
    onSecondary = palette.secondaryText,
    secondaryContainer = palette.secondary,
    onSecondaryContainer = palette.secondaryText,
    tertiary = palette.success,
    onTertiary = palette.successText,
    tertiaryContainer = palette.success,
    onTertiaryContainer = palette.successText,
    error = palette.error,
    onError = palette.errorText,
    errorContainer = palette.error,
    onErrorContainer = palette.errorText,
    background = palette.background,
    onBackground = palette.text,
    surface = palette.surface,
    onSurface = palette.text,
    surfaceVariant = palette.surface2,
    onSurfaceVariant = palette.muted,
    inverseSurface = palette.text,
    inverseOnSurface = palette.background,
    outline = palette.border,
    outlineVariant = palette.border,
    scrim = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.32f),
    surfaceTint = androidx.compose.ui.graphics.Color.Transparent,
)

private val MachaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RakshakTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) RakshakPalette.Dark else RakshakPalette.Light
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
    val selectionColor = palette.primary.copy(alpha = 0.35f)
    CompositionLocalProvider(
        LocalRakshakPalette provides palette,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = selectionColor,
            backgroundColor = selectionColor,
        ),
        LocalRippleConfiguration provides RippleConfiguration(
            color = palette.primary.copy(alpha = 0.18f),
        ),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkColorScheme(palette) else lightColorScheme(palette),
            typography = RakshakTypography,
            shapes = MachaShapes,
            content = content,
        )
    }
}
