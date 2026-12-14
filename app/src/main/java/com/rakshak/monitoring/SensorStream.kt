package com.rakshak.monitoring

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object SensorStream {
    private val mutableTrace = MutableStateFlow(List(64) { 1f })
    private val ringBuffer = ArrayDeque<Float>(64)
    @Volatile private var lastPublishedNanos = 0L
    val trace = mutableTrace.asStateFlow()

    @Synchronized fun push(value: Float) {
        if (ringBuffer.size == 64) ringBuffer.removeFirst()
        ringBuffer.addLast(value.coerceIn(0f, 8f))
        val now = System.nanoTime()
        if (now - lastPublishedNanos < 33_333_333L) return
        lastPublishedNanos = now
        mutableTrace.value = ringBuffer.toList()
    }

    @Synchronized fun reset() {
        ringBuffer.clear()
        repeat(64) { ringBuffer.addLast(1f) }
        mutableTrace.value = ringBuffer.toList()
        lastPublishedNanos = 0L
    }
}

object VehicleState { @Volatile var inVehicle: Boolean = false }
