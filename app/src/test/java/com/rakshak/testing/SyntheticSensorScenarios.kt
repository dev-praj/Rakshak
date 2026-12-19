package com.rakshak.testing

import com.rakshak.detection.DetectionEngine
import com.rakshak.detection.DetectorConfig
import com.rakshak.detection.DetectionEvent
import com.rakshak.detection.TriggerType

data class SensorFrame(
    val timeMs: Long,
    val accelerationG: Float,
    val gyroMagnitude: Float = 0f,
    val speedKmh: Float? = null,
    val inVehicle: Boolean = false,
    val desk: Boolean = false,
)

data class SensorScenario(
    val name: String,
    val frames: List<SensorFrame>,
    val expectedTrigger: TriggerType? = null,
    val expectedWhenEnabled: (DetectorConfig) -> Boolean = { false },
)

/** Repeatable 100 Hz accelerometer/gyro streams for tests; the app's fallback sensor rate is 100 Hz. */
object SyntheticSensorScenarios {
    private const val RATE_MS = 10L

    fun all(): List<SensorScenario> = buildList {
        lastTime = 1_990L
        add(SensorScenario("resting on table", rest(desk = true)))
        add(SensorScenario("walking", periodic(2_000L) { i -> (0.82f + (i % 5) * 0.07f) to 0.45f }))
        add(SensorScenario("running", periodic(2_000L) { i -> (if (i % 3 == 0) 0.24f else 1.3f) to 3.0f }))
        add(SensorScenario("climbing stairs", periodic(2_000L) { i -> 0.76f + (i % 4) * 0.11f to 0.8f }))
        add(SensorScenario("sitting down hard", buildList { repeat(30) { add(frame(0.92f, 0.4f)) }; add(frame(2.1f, 0.7f)); repeat(600) { add(frame(1f, 0.03f)) } }))
        add(fall("phone tossed onto bed", fallMs = 160L, impactG = 1.6f, expected = null))
        listOf(500L, 1_000L, 1_500L).forEach { fallMs ->
            listOf(2f, 4f, 6f, 10f, 15f, 32f).forEach { impact ->
                val expected = if (fallMs >= 280L && impact >= 5f) TriggerType.IMPACT_FALL else TriggerType.FREE_FALL
                add(fall("free fall ${fallMs}ms + ${impact}g", fallMs, impact, expected))
            }
        }
        add(fall("fall impact, no movement", 500L, 6f, TriggerType.IMPACT_FALL, moveAfter = false))
        add(fall("fall impact, normal movement", 500L, 6f, TriggerType.FREE_FALL, moveAfter = true))
        add(crash("vehicle crash 5g", impactG = 5f, speedDrop = true, expected = TriggerType.VEHICLE_CRASH))
        add(crash("vehicle crash 10g", impactG = 10f, speedDrop = true, expected = TriggerType.VEHICLE_CRASH))
        add(crash("vehicle crash 15g", impactG = 15f, speedDrop = true, expected = TriggerType.VEHICLE_CRASH))
        add(crash("hard braking", impactG = 1.8f, speedDrop = true, expected = null))
        add(crash("speed bump or pothole", impactG = 5.5f, speedDrop = false, expected = null))
        add(crash("door slam", impactG = 10f, speedDrop = false, expected = null))
        add(SensorScenario("phone dropped in a car", crashFrames(8f, speedDrop = false)))
        add(SensorScenario("sensor dropout", listOf(frame(1f, at = 2_000L), frame(1f, at = 4_000L), frame(1f, at = 4_010L))))
        add(SensorScenario("duplicated timestamps", listOf(frame(0.1f, at = 2_000L), frame(0.1f, at = 2_000L), frame(1f, at = 2_010L))))
        add(SensorScenario("very noisy data", periodic(1_000L) { i -> listOf(0.7f, 1.4f, 0.6f, 1.7f)[i % 4] to 1.1f }))
        add(SensorScenario("sensor delivering zeros", periodic(600L) { 0f to 0f }, TriggerType.FREE_FALL, { it.freeFallEnabled }))
        add(SensorScenario("isolated spike above 30g", listOf(frame(1f, at = 2_000L), frame(34f, at = 2_010L)) + rest().takeLast(150)))
        add(SensorScenario("slow tumbling", periodic(4_000L) { 0.75f to 0.5f }))
    }

    fun run(scenario: SensorScenario, config: DetectorConfig): List<DetectionEvent> {
        val engine = DetectionEngine(config, serviceStartedAt = 0L)
        return scenario.frames.flatMap { f ->
            engine.sample(f.timeMs, f.accelerationG, f.gyroMagnitude, f.speedKmh, f.inVehicle, f.desk)
        }
    }

    private fun fall(
        name: String,
        fallMs: Long,
        impactG: Float,
        expected: TriggerType?,
        moveAfter: Boolean = false,
    ): SensorScenario {
        val frames = buildList {
            lastTime = 1_990L
            repeat((fallMs / RATE_MS).toInt() + 1) { add(frame(0.1f, 0.25f)) }
            add(frame(impactG, 0.7f))
            if (moveAfter) repeat(40) { add(frame(1.2f, 1.3f)) }
            repeat(800) { add(frame(1f, 0.03f)) }
        }
        val expectedEnabled: (DetectorConfig) -> Boolean = when (expected) {
            TriggerType.IMPACT_FALL, TriggerType.FREE_FALL -> { config ->
                val band = com.rakshak.detection.DetectorThresholds.band(config.sensitivity)
                (config.freeFallEnabled && fallMs >= band.freeFallMs) ||
                    (config.impactEnabled && impactG >= band.impactMinG)
            }
            null -> { _ -> false }
            else -> { _ -> false }
        }
        return SensorScenario(name, frames, expected, expectedEnabled)
    }

    private fun crash(name: String, impactG: Float, speedDrop: Boolean, expected: TriggerType?): SensorScenario =
        SensorScenario(name, crashFrames(impactG, speedDrop), expected) { config ->
            expected == TriggerType.VEHICLE_CRASH && speedDrop && config.crashEnabled &&
                impactG >= com.rakshak.detection.DetectorThresholds.band(config.sensitivity).crashMinG
        }

    private fun crashFrames(impactG: Float, speedDrop: Boolean): List<SensorFrame> = buildList {
        lastTime = 1_990L
        add(frame(1f, 0.1f, 55f, inVehicle = true, at = 2_000L))
        add(frame(impactG, 0.6f, 52f, inVehicle = true))
        repeat(400) { i ->
            val speed = if (speedDrop && i >= 10) 2f else if (speedDrop) 52f else 48f
            add(frame(1f, 0.03f, speed, inVehicle = true))
        }
    }

    private fun rest(desk: Boolean = false): List<SensorFrame> = periodic(2_000L) { 1f to 0.003f }.map { it.copy(desk = desk) }

    private fun periodic(durationMs: Long, value: (Int) -> Pair<Float, Float>): List<SensorFrame> = buildList {
        lastTime = 1_990L
        repeat((durationMs / RATE_MS).toInt() + 1) { i ->
            val (g, gyro) = value(i)
            add(frame(g, gyro))
        }
    }

    private fun frame(
        g: Float,
        gyro: Float = 0f,
        speed: Float? = null,
        inVehicle: Boolean = false,
        desk: Boolean = false,
        at: Long? = null,
    ): SensorFrame {
        val time = at ?: (lastTime + RATE_MS)
        lastTime = time
        return SensorFrame(time, g, gyro, speed, inVehicle, desk)
    }

    private var lastTime = 1_990L
}

class FakeClock(var nowMs: Long = 0L) {
    fun advanceBy(milliseconds: Long) { nowMs += milliseconds }
}

class FakeSensorSource {
    fun replay(scenario: SensorScenario, sink: (SensorFrame) -> Unit) {
        scenario.frames.forEach(sink)
    }
}

data class RecordedSms(val destination: String, val body: String)
class FakeSmsSender { val sent = mutableListOf<RecordedSms>(); fun send(number: String, body: String) { sent += RecordedSms(number, body) } }
class FakeCallPlacer { val dialed = mutableListOf<String>(); fun place(number: String) { dialed += number } }
class FakeLocationProvider(var current: Pair<Double, Double>? = null) { fun lastLocation() = current }
