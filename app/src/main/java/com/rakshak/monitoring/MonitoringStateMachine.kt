package com.rakshak.monitoring

enum class MonitoringState { MONITORING, COUNTDOWN, SENDING, FOLLOW_UP }

/** Shared alert gate. Only one alert can run while the detector remains live. */
class MonitoringStateMachine {
    @Volatile private var current = MonitoringState.MONITORING
    @Volatile private var enteredAt = System.currentTimeMillis()
    @Volatile private var alertServiceAliveAt = 0L
    @Volatile private var countdownDeadline = 0L
    @Volatile var resetGeneration: Long = 0L
        private set

    @Synchronized fun state(): MonitoringState = current
    @Synchronized fun touchAlertService(now: Long = System.currentTimeMillis()) { alertServiceAliveAt = now }
    @Synchronized fun enteredDuration(now: Long = System.currentTimeMillis()): Long = (now - enteredAt).coerceAtLeast(0L)
    @Synchronized fun touchCountdownDeadline(deadline: Long) { countdownDeadline = deadline }
    @Synchronized fun guardStale(countdownMillis: Long = 55_000L, now: Long = System.currentTimeMillis()) {
        val liveAlertService = now - alertServiceAliveAt < 20_000L
        val deadline = if (countdownDeadline > 0L) countdownDeadline else now - 0L + countdownMillis
        val stale = when (current) {
            MonitoringState.COUNTDOWN -> now > deadline + 10_000L && !liveAlertService
            MonitoringState.SENDING -> now - enteredAt > 90_000L && !liveAlertService
            else -> false
        }
        if (stale) {
            current = MonitoringState.MONITORING
            enteredAt = now
            countdownDeadline = 0L
            resetGeneration++
        }
    }
    @Synchronized fun acceptTrigger(): Boolean {
        guardStale(now = System.currentTimeMillis())
        if (current == MonitoringState.FOLLOW_UP) {
            current = MonitoringState.COUNTDOWN
            enteredAt = System.currentTimeMillis()
            countdownDeadline = enteredAt + 55_000L
            resetGeneration++
            return true
        }
        if (current != MonitoringState.MONITORING) return false
        current = MonitoringState.COUNTDOWN
        enteredAt = System.currentTimeMillis()
        countdownDeadline = enteredAt + 55_000L
        return true
    }
    @Synchronized fun beginSending(): Boolean {
        if (current != MonitoringState.COUNTDOWN) return false
        current = MonitoringState.SENDING
        enteredAt = System.currentTimeMillis()
        touchAlertService(enteredAt)
        return true
    }
    @Synchronized fun beginFollowUp(): Boolean {
        if (current != MonitoringState.SENDING) return false
        current = MonitoringState.FOLLOW_UP
        enteredAt = System.currentTimeMillis()
        return true
    }
    @Synchronized fun finish(): Long {
        current = MonitoringState.MONITORING
        enteredAt = System.currentTimeMillis()
        countdownDeadline = 0L
        resetGeneration += 1
        return resetGeneration
    }
}

object MonitoringLifecycle {
    val machine = MonitoringStateMachine()
}
