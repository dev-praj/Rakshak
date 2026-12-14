package com.rakshak.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsPartTrackerTest {
    @Test fun waitsForEveryPartBeforeSent() {
        SmsPartTracker.begin(9L, 2)
        assertEquals("Sending", SmsPartTracker.onSent(9L, true))
        assertEquals("Sent", SmsPartTracker.onSent(9L, true))
    }

    @Test fun failedPartMarksFailed() {
        SmsPartTracker.begin(10L, 2)
        SmsPartTracker.onSent(10L, true)
        assertEquals("Failed: check SIM service or balance", SmsPartTracker.onSent(10L, false))
    }

    @Test fun deliveredAfterAllParts() {
        SmsPartTracker.begin(11L, 1)
        assertEquals("Sent", SmsPartTracker.onSent(11L, true))
        assertEquals("Delivered", SmsPartTracker.onDelivered(11L, true))
    }
}
