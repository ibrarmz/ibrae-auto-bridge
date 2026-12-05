package dev.caraalink.aa

import dev.caraalink.aa.ParkedDetector.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkedDetectorTest {
    private fun still(d: ParkedDetector, from: Long, to: Long) {
        var t = from
        while (t <= to) { d.onFix(t, 0.2f); t += 1_000 }
    }

    @Test fun sendsNothingUntilTheCarHasStoodStillLongEnough() {
        val d = ParkedDetector()
        still(d, 0, 4_000)
        assertEquals(State.UNKNOWN, d.state)
        assertNull(ParkedDetector.statusFor(d.state))
        assertTrue(d.onFix(5_000, 0.3f))
        assertEquals(State.PARKED, d.state)
        assertEquals(ParkedDetector.UNRESTRICTED, ParkedDetector.statusFor(d.state))
    }

    @Test fun drivingNeverUnlocks() {
        val d = ParkedDetector()
        var t = 0L
        repeat(60) { d.onFix(t, 13.0f); t += 1_000 }
        assertEquals(State.UNKNOWN, d.state)
    }

    @Test fun slowCrawlAtATrafficLightDoesNotUnlock() {
        val d = ParkedDetector()
        var t = 0L
        repeat(30) { d.onFix(t, if (it % 2 == 0) 0.5f else 1.5f); t += 1_000 }
        assertEquals(State.UNKNOWN, d.state)
    }

    @Test fun movingAgainRestrictsImmediately() {
        val d = ParkedDetector()
        still(d, 0, 6_000)
        assertTrue(d.onFix(7_000, 2.5f))
        assertEquals(State.MOVING, d.state)
        assertEquals(ParkedDetector.MOVING, ParkedDetector.statusFor(d.state))
    }

    @Test fun inBetweenSpeedKeepsTheCurrentState() {
        val d = ParkedDetector()
        still(d, 0, 6_000)
        assertFalse(d.onFix(7_000, 1.5f))
        assertEquals(State.PARKED, d.state)
    }

    @Test fun aFixWithoutSpeedRestricts() {
        val d = ParkedDetector()
        still(d, 0, 6_000)
        assertTrue(d.onFix(7_000, null))
        assertEquals(State.MOVING, d.state)
    }

    @Test fun losingTheGpsWhileParkedRestricts() {
        val d = ParkedDetector()
        still(d, 0, 6_000)
        assertFalse(d.onTick(15_000))
        assertTrue(d.onTick(16_001))
        assertEquals(State.MOVING, d.state)
    }

    @Test fun parkingAgainAfterDrivingUnlocksAgain() {
        val d = ParkedDetector()
        still(d, 0, 6_000)
        d.onFix(7_000, 10f)
        still(d, 8_000, 12_000)
        assertEquals(State.MOVING, d.state)
        assertTrue(d.onFix(13_000, 0.1f))
        assertEquals(State.PARKED, d.state)
    }

    @Test fun movingMaskKeepsVoiceAllowed() {
        assertEquals(0, ParkedDetector.MOVING and 4) // DRIVE_STATUS_NO_VOICE_INPUT
        assertEquals(27, ParkedDetector.MOVING)
    }
}
