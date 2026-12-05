package dev.caraalink.service

import dev.caraalink.connection.CarLink
import dev.caraalink.connection.ConnectionPhase
import dev.caraalink.connection.ConnectionSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkPolicyTest {
    private val error = ConnectionSnapshot(phase = ConnectionPhase.ERROR)

    @Test
    fun stopsOnlyOnTheChangeIntoError() {
        assertTrue(UsbLinkForegroundService.shouldStopOnError(ConnectionPhase.STREAMING, error))
        // A leftover ERROR must not stop a new cable session's first update.
        assertFalse(UsbLinkForegroundService.shouldStopOnError(ConnectionPhase.ERROR, error.copy(link = CarLink.CABLE)))
        assertFalse(UsbLinkForegroundService.shouldStopOnError(ConnectionPhase.ATTACHED, ConnectionSnapshot(phase = ConnectionPhase.STREAMING)))
    }

    @Test
    fun qdlinkReconnectsWaitAtLeastSixSecondsAndBackOff() {
        // QDLink ignores a new cable session within 6 s of the last one.
        assertEquals(6_000L, UsbLinkForegroundService.reconnectDelayMs(1))
        assertEquals(6_000L, UsbLinkForegroundService.reconnectDelayMs(2))
        assertEquals(10_000L, UsbLinkForegroundService.reconnectDelayMs(3))
        assertEquals(60_000L, UsbLinkForegroundService.reconnectDelayMs(5))
        // Past the table, the last step repeats instead of failing.
        assertEquals(60_000L, UsbLinkForegroundService.reconnectDelayMs(50))
        assertEquals(6_000L, UsbLinkForegroundService.reconnectDelayMs(0))
    }

    @Test
    fun releasesUsbOnceWhenTheCarNeverStartsVideo() {
        val gap = UsbLinkForegroundService.NO_VIDEO_RELEASE_GAP_MS
        // Plugged in, no VIDEO_CTRL yet, never released before: release.
        assertTrue(UsbLinkForegroundService.shouldReleaseForNoVideo(1_000_000L, ConnectionPhase.ATTACHED, 0L))
        // Video already running, or the session already ended: leave it alone.
        assertFalse(UsbLinkForegroundService.shouldReleaseForNoVideo(1_000_000L, ConnectionPhase.STREAMING, 0L))
        assertFalse(UsbLinkForegroundService.shouldReleaseForNoVideo(1_000_000L, ConnectionPhase.ERROR, 0L))
        // The attach that follows a release doesn't release again (no loop)...
        assertFalse(UsbLinkForegroundService.shouldReleaseForNoVideo(1_000_000L + 10_000L, ConnectionPhase.ATTACHED, 1_000_000L))
        // ...but a later drive can.
        assertTrue(UsbLinkForegroundService.shouldReleaseForNoVideo(1_000_000L + gap, ConnectionPhase.ATTACHED, 1_000_000L))
    }
}
