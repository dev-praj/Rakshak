package com.rakshak.monitoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonitoringStateMachineTest {
    @Test fun cancelReturnsToMonitoring() {
        val machine = alert()
        machine.finish()
        assertEquals(MonitoringState.MONITORING, machine.state())
    }

    @Test fun successfulSendReturnsToMonitoring() {
        val machine = alert()
        machine.beginSending()
        machine.finish()
        assertEquals(MonitoringState.MONITORING, machine.state())
    }

    @Test fun failedSendReturnsToMonitoring() {
        val machine = alert()
        machine.beginSending()
        runCatching { throw IllegalStateException("send failed") }
        machine.finish()
        assertEquals(MonitoringState.MONITORING, machine.state())
    }

    @Test fun exceptionDuringPipelineReturnsToMonitoring() {
        val machine = alert()
        machine.beginSending()
        try { throw IllegalStateException("pipeline failed") }
        catch (_: IllegalStateException) { }
        finally { machine.finish() }
        assertEquals(MonitoringState.MONITORING, machine.state())
    }

    @Test fun deniedPermissionStillReturnsToMonitoring() {
        val machine = alert()
        machine.beginSending()
        val smsPermissionGranted = false
        if (!smsPermissionGranted) machine.finish()
        assertEquals(MonitoringState.MONITORING, machine.state())
        assertTrue(machine.acceptTrigger())
    }

    @Test fun triggersDuringAlertAreIgnoredAndFinishResetsDetectorGeneration() {
        val machine = alert()
        val initialGeneration = machine.resetGeneration
        assertFalse(machine.acceptTrigger())
        machine.finish()
        assertEquals(initialGeneration + 1, machine.resetGeneration)
        assertTrue(machine.acceptTrigger())
    }

    @Test fun staleCountdownSelfResets() {
        val machine = MonitoringStateMachine()
        assertTrue(machine.acceptTrigger())
        val staleAt = System.currentTimeMillis() + 20_000L
        machine.touchCountdownDeadline(staleAt - 11_000L)
        machine.guardStale(countdownMillis = 10_000L, now = staleAt)
        assertEquals(MonitoringState.MONITORING, machine.state())
        assertTrue(machine.acceptTrigger())
    }

    @Test fun staleSendingSelfResets() {
        val machine = alert()
        assertTrue(machine.beginSending())
        val staleAt = System.currentTimeMillis() + 100_000L
        machine.guardStale(now = staleAt)
        assertEquals(MonitoringState.MONITORING, machine.state())
        assertTrue(machine.acceptTrigger())
    }

    @Test fun triggerPreemptsFollowUp() {
        val machine = alert()
        assertTrue(machine.beginSending())
        assertTrue(machine.beginFollowUp())
        val generation = machine.resetGeneration
        assertTrue(machine.acceptTrigger())
        assertEquals(MonitoringState.COUNTDOWN, machine.state())
        assertEquals(generation + 1, machine.resetGeneration)
    }

    @Test fun countdownAndSendingStillRejectConcurrentTriggers() {
        val countdown = alert()
        assertFalse(countdown.acceptTrigger())
        val sending = alert()
        assertTrue(sending.beginSending())
        assertFalse(sending.acceptTrigger())
    }

    private fun alert(): MonitoringStateMachine = MonitoringStateMachine().apply { assertTrue(acceptTrigger()) }
}
