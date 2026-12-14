package com.rakshak.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

const val PressScale = 0.96f
const val ScreenTransitionMs = 250
const val IconSizeDefault = 24
const val IconSizeInline = 20
const val IconSizeNav = 26
const val MinTouchDp = 48

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

fun <T> rakshakSpring() = spring<T>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

fun <T> rakshakSnapSpring() = spring<T>(
    dampingRatio = 0.72f,
    stiffness = Spring.StiffnessMedium,
)

fun rakshakTween(duration: Int = ScreenTransitionMs) = tween<Float>(durationMillis = duration)

fun rakshakOffsetTween(duration: Int = ScreenTransitionMs) = tween<IntOffset>(durationMillis = duration)
