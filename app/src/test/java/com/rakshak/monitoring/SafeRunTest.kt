package com.rakshak.monitoring

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeRunTest {
    @Test
    fun catchesFailureLogsAndReturnsFallback() {
        var logged = false
        val result = safeRun(
            tag = "test",
            message = "boundary failed",
            fallback = false,
            onFailure = { tag, message, error ->
                logged = tag == "test" && message == "boundary failed" && error.message == "boom"
            },
        ) {
            throw IllegalStateException("boom")
        }

        assertFalse(result)
        assertTrue(logged)
    }

    @Test
    fun cancellationIsNotConvertedToFallback() {
        try {
            safeRun("test", "cancel", 0) { throw CancellationException("cancelled") }
            throw AssertionError("CancellationException should propagate")
        } catch (_: CancellationException) {
        }
    }

    @Test
    fun laterPipelineStepsRunAfterAnIsolatedFailure() {
        var laterStepRan = false
        val firstResult = safeRun("test", "sms step failed", false) {
            throw IllegalStateException("sms failure")
        }
        safeRun("test", "call step failed", Unit) {
            laterStepRan = true
        }

        assertFalse(firstResult)
        assertTrue(laterStepRan)
    }
}
