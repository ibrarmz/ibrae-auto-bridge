package dev.caraalink.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoVideoDpiTest {
    @Test
    fun matchesTheSizesChosenInTheCar() {
        assertEquals(160, AppSettings.autoVideoDpi(1280, 720))
        assertEquals(240, AppSettings.autoVideoDpi(1920, 1080))
    }

    @Test
    fun staysWithinAndroidAutoLimits() {
        assertEquals(120, AppSettings.autoVideoDpi(800, 480))
        assertEquals(320, AppSettings.autoVideoDpi(3840, 2160))
    }
}
