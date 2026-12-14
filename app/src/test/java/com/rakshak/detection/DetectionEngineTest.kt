package com.rakshak.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionEngineTest {
    @Test fun ignoresStartupGracePeriod() {
        val detector = DetectionEngine(DetectorConfig(), 0L)
        val startupEvents = (0L..1_950L step 50L).flatMap { detector.sample(it, 0.1f, 1f) }
        assertTrue(startupEvents.isEmpty())
        val afterGrace = (2_000L..2_300L step 50L).flatMap { detector.sample(it, 0.1f, 1f) }
        assertEquals(TriggerType.FREE_FALL, afterGrace.first().type)
    }

    @Test fun freeFallTriggersWithoutImpact() {
        val detector = DetectionEngine(DetectorConfig(), 0L)
        var events = emptyList<DetectionEvent>()
        for (t in 2_000L..2_350L step 50L) events += detector.sample(t, 0.1f, 0.8f)
        assertEquals(TriggerType.FREE_FALL, events.first().type)
    }

    @Test fun mediumSensitivityDetectsAThirtyCentimeterDropWindow() {
        val detector = DetectionEngine(DetectorConfig(sensitivity = "Medium"), 0L)
        val events = (2_000L..2_200L step 10L).flatMap { detector.sample(it, 0.12f, 0.3f) }
        assertEquals(TriggerType.FREE_FALL, events.first().type)
    }

    @Test fun highSensitivityUsesShorterWindow() {
        val detector = DetectionEngine(DetectorConfig(sensitivity = "High"), 0L)
        val events = (2_000L..2_180L step 20L).flatMap { detector.sample(it, 0.1f, 0.8f) }
        assertEquals(TriggerType.FREE_FALL, events.first().type)
    }

    @Test fun runningBouncesDoNotCountAsFreeFall() {
        val detector = DetectionEngine(DetectorConfig(), 0L)
        val events = (2_000L..2_400L step 20L).flatMap { detector.sample(it, 0.2f, 3.0f) }
        assertTrue(events.none { it.type == TriggerType.FREE_FALL })
    }

    @Test fun impactFallNeedsStillnessAfterDropAndHit() {
        val detector = DetectionEngine(DetectorConfig(impactEnabled = true, freeFallEnabled = true), 0L)
        val events = mutableListOf<DetectionEvent>()
        for (t in 2_000L..2_200L step 20L) events += detector.sample(t, 0.1f, 0.2f)
        events += detector.sample(2_250L, 4.5f, 0.4f)
        for (t in 2_300L..8_000L step 50L) events += detector.sample(t, 1.0f, 0.04f)
        assertTrue(events.any { it.type == TriggerType.FREE_FALL })
        assertTrue(events.any { it.type == TriggerType.IMPACT_FALL && it.upgradesCurrentAlert })
    }

    @Test fun potholeWithoutSpeedDropIsNotACrash() {
        val detector = DetectionEngine(DetectorConfig(crashEnabled = true), 0L)
        val events = mutableListOf<DetectionEvent>()
        events += detector.sample(2_000L, 1.0f, 0.1f, speedKmh = 50f, inVehicle = true)
        events += detector.sample(2_050L, 5.0f, 0.8f, speedKmh = 48f, inVehicle = true)
        for (t in 2_100L..6_000L step 50L) events += detector.sample(t, 1.0f, 0.05f, speedKmh = 45f, inVehicle = true)
        assertTrue(events.none { it.type == TriggerType.VEHICLE_CRASH })
    }

    @Test fun crashNeedsImpactSpeedDropAndStillness() {
        val detector = DetectionEngine(DetectorConfig(crashEnabled = true), 0L)
        val events = mutableListOf<DetectionEvent>()
        events += detector.sample(2_000L, 1.0f, 0.1f, speedKmh = 55f, inVehicle = true)
        events += detector.sample(2_040L, 5.5f, 1.0f, speedKmh = 52f, inVehicle = true)
        for (t in 2_100L..5_000L step 50L) events += detector.sample(t, 1.0f, 0.04f, speedKmh = 2f, inVehicle = true)
        assertTrue(events.any { it.type == TriggerType.VEHICLE_CRASH })
    }

    @Test fun lowRangeAccelerometerLowersImpactThreshold() {
        val low = DetectorThresholds.clampImpactToSensor(5.0f, 2.8f)
        assertTrue(low < 5.0f)
        assertTrue(low >= 2.4f)
    }

    @Test fun cancelSuppressesImmediateRetrigger() {
        val detector = DetectionEngine(DetectorConfig(), 0L)
        detector.recordCancelledFreeFall(2_400L)
        val events = (2_450L..3_000L step 20L).flatMap { detector.sample(it, 0.1f, 0.2f) }
        assertTrue(events.isEmpty())
    }
}
