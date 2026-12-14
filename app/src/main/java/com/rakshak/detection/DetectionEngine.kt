package com.rakshak.detection

import com.rakshak.monitoring.RakshakLog

enum class TriggerType { FREE_FALL, IMPACT_FALL, VEHICLE_CRASH, MANUAL_SOS }

data class DetectorConfig(
    val sensitivity: String = "Medium",
    val freeFallEnabled: Boolean = true,
    val impactEnabled: Boolean = false,
    val crashEnabled: Boolean = false,
    val accelerometerMaxG: Float? = null,
)

data class DetectionEvent(val type: TriggerType, val upgradesCurrentAlert: Boolean = false)

/** Pure, replayable detector. Input acceleration is total g-force; gyro is radians per second. */
class DetectionEngine(private val config: DetectorConfig, private val serviceStartedAt: Long) {
    private val band = DetectorThresholds.band(config.sensitivity)
    private val impactThreshold = DetectorThresholds.clampImpactToSensor(band.impactMinG, config.accelerometerMaxG)
    private val crashThreshold = DetectorThresholds.clampImpactToSensor(band.crashMinG, config.accelerometerMaxG)

    private var freeFallStart: Long? = null
    private var dropAt: Long? = null
    private var freeFallEmitted = false
    private var impactAt: Long? = null
    private var stillSince: Long? = null
    private var orientationIntegral = 0f
    private var lastSampleAt: Long? = null
    private var crashAt: Long? = null
    private var crashSpeedAtImpact: Float? = null
    private var crashCandidate = false
    private var cancelledUntil = 0L

    fun sample(
        timeMs: Long,
        accelerationG: Float,
        gyroMagnitude: Float,
        speedKmh: Float? = null,
        inVehicle: Boolean = false,
        dockedOrDeskVibration: Boolean = false,
    ): List<DetectionEvent> {
        val dt = lastSampleAt?.let { (timeMs - it).coerceIn(0L, 80L) } ?: 0L
        lastSampleAt = timeMs
        if (timeMs - serviceStartedAt < DetectorThresholds.STARTUP_GRACE_MS) {
            resetFall()
            return emptyList()
        }
        if (timeMs < cancelledUntil) {
            resetFall()
            return emptyList()
        }
        if (dockedOrDeskVibration) {
            resetFall()
            return emptyList()
        }
        val events = mutableListOf<DetectionEvent>()
        val lowG = accelerationG < band.freeFallMaxG
        val looksLikeRunning = lowG && gyroMagnitude > band.runningGyroMax
        if (lowG && !looksLikeRunning) {
            if (freeFallStart == null) freeFallStart = timeMs
            val duration = timeMs - (freeFallStart ?: timeMs)
            if (duration >= band.freeFallMs && dropAt == null) dropAt = timeMs
            if (duration >= band.freeFallMs && !freeFallEmitted) {
                freeFallEmitted = true
                if (config.freeFallEnabled) events += DetectionEvent(TriggerType.FREE_FALL)
            }
        } else {
            freeFallStart = null
            freeFallEmitted = false
        }
        if (dropAt != null && timeMs - dropAt!! > band.impactAfterDropMs && impactAt == null) dropAt = null

        val activeDropAt = dropAt
        if (activeDropAt != null && timeMs - activeDropAt <= band.impactAfterDropMs && accelerationG >= impactThreshold && impactAt == null) {
            impactAt = timeMs
            stillSince = null
            orientationIntegral = 0f
        }
        if (impactAt != null) {
            orientationIntegral += gyroMagnitude * (dt / 1_000f)
        }
        val isStill = accelerationG in band.stillMinG..band.stillMaxG && gyroMagnitude < band.stillMaxGyro
        if (isStill) {
            if (stillSince == null) stillSince = timeMs
        } else {
            stillSince = null
        }
        val impactMoment = impactAt
        if (config.impactEnabled && impactMoment != null) {
            val age = timeMs - impactMoment
            if (age in band.impactConfirmMinMs..band.impactConfirmMaxMs) {
                val stillLongEnough = isStill && timeMs - (stillSince ?: timeMs) >= band.stillMs
                val flipped = orientationIntegral >= band.orientationGyroIntegral
                if (stillLongEnough || flipped) {
                    events += DetectionEvent(TriggerType.IMPACT_FALL, upgradesCurrentAlert = config.freeFallEnabled)
                    impactAt = null
                    dropAt = null
                    orientationIntegral = 0f
                }
            } else if (age > band.impactConfirmMaxMs) {
                impactAt = null
                orientationIntegral = 0f
            }
        }

        val driving = inVehicle || (speedKmh ?: 0f) > band.drivingMinKmh
        if (config.crashEnabled && driving && accelerationG >= crashThreshold && crashAt == null) {
            crashAt = timeMs
            crashCandidate = true
            crashSpeedAtImpact = speedKmh
        }
        val crashMoment = crashAt
        if (crashCandidate && crashMoment != null) {
            if (timeMs - crashMoment > band.crashConfirmMs) {
                crashAt = null
                crashCandidate = false
                crashSpeedAtImpact = null
            } else {
                val dropped = speedKmh != null && crashSpeedAtImpact != null &&
                    crashSpeedAtImpact!! - speedKmh >= band.crashSpeedDropKmh
                val stopped = speedKmh != null && speedKmh < 5f && crashSpeedAtImpact != null && crashSpeedAtImpact!! >= band.drivingMinKmh
                val settled = isStill && stillSince != null && timeMs - stillSince!! >= band.crashStillMs
                val tumbling = orientationIntegral >= band.orientationGyroIntegral
                if ((dropped || stopped) && (settled || tumbling)) {
                    events += DetectionEvent(TriggerType.VEHICLE_CRASH)
                    crashAt = null
                    crashCandidate = false
                    crashSpeedAtImpact = null
                }
            }
        }
        return events
    }

    fun recordCancelledFreeFall(timeMs: Long) {
        cancelledUntil = timeMs + DetectorThresholds.CANCEL_SUPPRESS_MS
        resetFall()
        impactAt = null
        crashAt = null
        crashCandidate = false
        RakshakLog.detector("Free-fall cancelled; suppressed ${DetectorThresholds.CANCEL_SUPPRESS_MS}ms")
    }

    private fun resetFall() {
        freeFallStart = null
        dropAt = null
        freeFallEmitted = false
    }
}
