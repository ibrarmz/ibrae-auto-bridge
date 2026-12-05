package dev.caraalink.aa

/**
 * IBRAE Link (2026-12-05): decides from the phone's GPS speed whether the car is standing still, so Android Auto
 * can lift its driving limits (the "Pausa de seguridad" list lock) only while parked, like a factory head unit.
 *
 * Wire values, from aasdk (opencardev/aasdk 9bf6adf, protobuf/aap_protobuf/service/sensorsource/message/):
 * SensorBatch.driving_status_data = field 13, DrivingStatusData{ required int32 status = 1 }, and DrivingStatus is a
 * bit mask: UNRESTRICTED 0, NO_VIDEO 1, NO_KEYBOARD_INPUT 2, NO_VOICE_INPUT 4, NO_CONFIG 8, LIMIT_MESSAGE_LEN 16.
 * openauto (4cc739b, SensorService.cpp) sends UNRESTRICTED once and forever; this app never does that: it starts
 * with nothing sent (Android Auto's own default, the limits seen in the car), sends UNRESTRICTED only after the
 * car has stood still for [stillMs], and sends [MOVING] as soon as the car moves or the GPS goes quiet.
 */
class ParkedDetector(
    private val stillMs: Long = 5_000,
    private val stillMps: Float = 1.0f,   // under 3.6 km/h counts as stopped (GPS speed jitters when still)
    private val movingMps: Float = 2.0f,  // 7.2 km/h and up is moving; in between keeps the current state
    private val staleMs: Long = 10_000,   // no fix for this long while parked -> assume moving
) {
    enum class State { UNKNOWN, PARKED, MOVING }

    var state = State.UNKNOWN
        private set
    private var stillSince: Long? = null
    private var lastFixAt: Long? = null

    /** A GPS fix; [speedMps] is null when the fix carries no speed. Returns true when [state] changed. */
    fun onFix(now: Long, speedMps: Float?): Boolean {
        lastFixAt = now
        return when {
            speedMps == null -> { stillSince = null; leaveParked() }
            speedMps >= movingMps -> { stillSince = null; leaveParked() }
            speedMps < stillMps -> {
                val since = stillSince ?: now.also { stillSince = it }
                if (now - since >= stillMs && state != State.PARKED) { state = State.PARKED; true } else false
            }
            else -> { stillSince = null; false }
        }
    }

    /** Called periodically: a parked state without fresh fixes falls back to moving (fail safe). */
    fun onTick(now: Long): Boolean {
        val last = lastFixAt
        return if (state == State.PARKED && (last == null || now - last > staleMs)) leaveParked() else false
    }

    /** Only a parked state is ever left; from UNKNOWN nothing is sent, so Android Auto keeps its own default. */
    private fun leaveParked(): Boolean =
        if (state == State.PARKED) { state = State.MOVING; true } else false

    companion object {
        const val UNRESTRICTED = 0
        /** NO_VIDEO | NO_KEYBOARD_INPUT | NO_CONFIG | LIMIT_MESSAGE_LEN. Voice stays allowed: it's the safe input. */
        const val MOVING = 1 or 2 or 8 or 16

        fun statusFor(state: State): Int? = when (state) {
            State.UNKNOWN -> null
            State.PARKED -> UNRESTRICTED
            State.MOVING -> MOVING
        }
    }
}
