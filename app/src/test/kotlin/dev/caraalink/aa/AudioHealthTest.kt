package dev.caraalink.aa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioHealthTest {
    @Test
    fun bufferIsAtLeast250msAt48kStereo() {
        // 48 000 Hz × 2 ch × 2 bytes × 0.25 s
        assertEquals(48_000, AudioHealth.bufferBytes(minBuf = 7_680, sampleRate = 48_000, channelCount = 2))
    }

    @Test
    fun bufferKeepsPlatformMinimumWhenLarger() {
        assertEquals(120_000, AudioHealth.bufferBytes(minBuf = 60_000, sampleRate = 48_000, channelCount = 2))
    }

    @Test
    fun prerollNeverExceedsHalfTheBuffer() {
        assertEquals(19_200, AudioHealth.prerollBytes(48_000, 48_000, 2))
        assertEquals(10_000, AudioHealth.prerollBytes(20_000, 48_000, 2))
    }

    @Test
    fun aFewUnderrunsDoNotRebuild() {
        val w = UnderrunWatch()
        w.reset(0, 0)
        assertFalse(w.shouldRebuild(1_000, 4))
    }

    @Test
    fun manyUnderrunsInTheWindowRebuildOnce() {
        val w = UnderrunWatch()
        w.reset(0, 0)
        assertTrue(w.shouldRebuild(1_000, 5))
        // The new track starts its own count; a second burst right away is held off by the minimum gap.
        w.reset(1_000, 0)
        assertFalse(w.shouldRebuild(2_000, 9))
        w.reset(6_500, 0)
        assertTrue(w.shouldRebuild(7_000, 6))
    }

    @Test
    fun underrunsSpreadOverTimeDoNotRebuild() {
        val w = UnderrunWatch()
        w.reset(0, 0)
        assertFalse(w.shouldRebuild(2_000, 3))
        assertFalse(w.shouldRebuild(3_500, 6)) // window expired: restarts counting from 6
        assertFalse(w.shouldRebuild(4_000, 8))
    }
}
