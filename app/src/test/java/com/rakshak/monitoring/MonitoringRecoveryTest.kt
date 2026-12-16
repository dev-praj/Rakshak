package com.rakshak.monitoring

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonitoringRecoveryTest {
    @Test
    fun restartLimitAllowsAtMostThreeRecentCrashes() {
        val now = 200_000L

        assertTrue(MonitoringRecovery.crashRestartAllowed(listOf(now - 119_000L, now - 60_000L), now))
        assertFalse(MonitoringRecovery.crashRestartAllowed(listOf(now - 119_000L, now - 60_000L, now - 1L), now))
    }

    @Test
    fun oldAndFutureCrashTimesDoNotConsumeRestartBudget() {
        val now = 200_000L

        assertTrue(MonitoringRecovery.crashRestartAllowed(listOf(now - 120_001L, now + 1L), now))
    }

    @Test
    fun startupCrashesDoNotAutoRestart() {
        assertFalse(MonitoringRecovery.shouldAutoRestart(29_999L))
        assertTrue(MonitoringRecovery.shouldAutoRestart(30_000L))
    }
}
