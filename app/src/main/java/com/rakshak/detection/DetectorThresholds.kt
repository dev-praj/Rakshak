package com.rakshak.detection

/** Single source of Low/Medium/High detector numbers. Values are g-force or milliseconds. */
data class SensitivityBand(
    val freeFallMaxG: Float,
    val freeFallMs: Long,
    val impactMinG: Float,
    val impactAfterDropMs: Long = 1_000L,
    val stillMinG: Float = 0.88f,
    val stillMaxG: Float = 1.12f,
    val stillMaxGyro: Float = 0.12f,
    val stillMs: Long,
    val impactConfirmMinMs: Long = 5_000L,
    val impactConfirmMaxMs: Long = 10_000L,
    val orientationGyroIntegral: Float = 1.4f,
    val runningGyroMax: Float = 2.2f,
    val crashMinG: Float,
    val crashSpeedDropKmh: Float,
    val crashConfirmMs: Long = 5_000L,
    val drivingMinKmh: Float = 30f,
    val crashStillMs: Long = 2_500L,
)

object DetectorThresholds {
    const val STARTUP_GRACE_MS = 2_000L
    const val CANCEL_SUPPRESS_MS = 20_000L
    const val DESK_MIN_G = 0.96f
    const val DESK_MAX_G = 1.04f
    const val DESK_MAX_GYRO = 0.015f

    fun band(sensitivity: String): SensitivityBand = when (sensitivity) {
        "High" -> SensitivityBand(
            freeFallMaxG = 0.50f,
            freeFallMs = 140L,
            impactMinG = 3.2f,
            stillMs = 4_000L,
            crashMinG = 3.4f,
            crashSpeedDropKmh = 15f,
        )
        "Low" -> SensitivityBand(
            freeFallMaxG = 0.38f,
            freeFallMs = 280L,
            impactMinG = 5.0f,
            stillMs = 6_000L,
            crashMinG = 5.2f,
            crashSpeedDropKmh = 25f,
        )
        else -> SensitivityBand(
            freeFallMaxG = 0.45f,
            freeFallMs = 180L,
            impactMinG = 4.0f,
            stillMs = 5_000L,
            crashMinG = 4.2f,
            crashSpeedDropKmh = 20f,
        )
    }

    fun clampImpactToSensor(impactG: Float, accelerometerMaxG: Float?): Float {
        val maxG = accelerometerMaxG ?: return impactG
        if (maxG <= 0f) return impactG
        val usable = maxG * 0.82f
        return if (impactG > usable) usable.coerceAtLeast(2.4f) else impactG
    }
}
