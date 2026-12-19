package com.rakshak.detection

import com.rakshak.testing.SyntheticSensorScenarios
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntheticScenarioMatrixTest {
    @Test fun scenarioOutcomesMatchCurrentDetectorRulesAcrossSensitivityAndToggles() {
        var failures = mutableListOf<String>()
        val totals = mutableMapOf<String, IntArray>() // true positive, false negative, false positive
        val scenarios = SyntheticSensorScenarios.all()
        for (sensitivity in listOf("Low", "Medium", "High")) {
            val counts = totals.getOrPut(sensitivity) { IntArray(3) }
            for (freeFall in listOf(false, true)) for (impact in listOf(false, true)) for (crash in listOf(false, true)) {
                val config = DetectorConfig(sensitivity, freeFall, impact, crash)
                for (scenario in scenarios) {
                    val expected = scenario.expectedWhenEnabled(config)
                    val events = SyntheticSensorScenarios.run(scenario, config)
                    val actual = events.isNotEmpty()
                    when {
                        expected && actual -> counts[0]++
                        expected -> counts[1]++
                        actual -> counts[2]++
                    }
                    if (expected != actual) failures += "$sensitivity F$freeFall I$impact C$crash ${scenario.name}: expected=$expected actual=$actual events=${events.map { it.type }}"
                }
            }
        }
        println("SYNTHETIC ACCURACY SUMMARY (TP, FN, FP)")
        totals.forEach { (sensitivity, counts) -> println("$sensitivity: ${counts.joinToString()}") }
        assertTrue("Scenario mismatches:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test fun thresholdEdgesAreCheckedJustBelowAndAbove() {
        for (sensitivity in listOf("Low", "Medium", "High")) {
            val band = DetectorThresholds.band(sensitivity)
            fun freeFall(g: Float, duration: Long): List<DetectionEvent> {
                val engine = DetectionEngine(DetectorConfig(sensitivity), 0L)
                return (0..duration step 10L).flatMap { engine.sample(2_000L + it, g, 0.2f) }
            }
            assertTrue("$sensitivity below free-fall duration", freeFall(band.freeFallMaxG - 0.01f, band.freeFallMs - 10L).isEmpty())
            assertTrue("$sensitivity above free-fall duration", freeFall(band.freeFallMaxG - 0.01f, band.freeFallMs + 10L).any { it.type == TriggerType.FREE_FALL })
        }
    }
}
