package com.rakshak.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

object RakshakMotion {
    const val InstantMs = 120
    const val QuickMs = 220
    const val StandardMs = 380
    const val EmphasizedMs = 600
    const val HeroEntryMs = 900

    val standardDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val expoOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val standardAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    fun <T> snappy() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 500f,
    )

    fun <T> smooth() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = 380f,
    )

    fun <T> bouncy() = spring<T>(
        dampingRatio = 0.55f,
        stiffness = 300f,
    )
}
