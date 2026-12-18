package com.azantime.tv.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeTest {
    @Test fun `a quiet household gets a quiet azan`() {
        // This TV: scale of 100, usually at 5. The first test played at 33, which was far too loud.
        val level = Volume.automatic(current = 5, max = 100, fajr = false)
        assertTrue("was $level", level in 6..12)
    }

    @Test fun `Fajr is no louder than the household's level, but still audible`() {
        assertEquals(20, Volume.automatic(20, 100, fajr = true))
        assertEquals(8, Volume.automatic(0, 100, fajr = true))
    }

    @Test fun `a louder household gets a little more`() = assertEquals(42, Volume.automatic(30, 100, fajr = false))

    @Test fun `never above the maximum, on any scale`() {
        assertEquals(15, Volume.automatic(14, 15, fajr = false))
        assertTrue(Volume.automatic(0, 15, fajr = false) >= 1)
    }
}
