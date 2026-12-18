package com.azantime.tv.audio

import com.azantime.tv.prayer.Prayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSessionTest {
    private val s = PlaybackSession()

    @Test fun `azan then dua then done`() {
        assertEquals(Step.Azan(Prayer.ASR), s.azan(Prayer.ASR, withDua = true, positionMs = 0))
        assertEquals(Step.Dua, s.finished())
        assertNull(s.finished())
        assertNull(s.step)
    }

    @Test fun `no dua when it is switched off`() {
        s.azan(Prayer.ASR, withDua = false, positionMs = 0)
        assertNull(s.finished())
    }

    @Test fun `stopping the azan skips the dua`() {
        s.azan(Prayer.ASR, withDua = true, positionMs = 0)
        assertNull(s.stopped())
    }

    @Test fun `stopping the dua ends it`() {
        s.azan(Prayer.ASR, withDua = true, positionMs = 0)
        s.finished()
        assertNull(s.stopped())
    }

    @Test fun `recitation alone plays and ends`() {
        assertEquals(Step.Kahf(0), s.kahf())
        assertNull(s.finished())
    }

    @Test fun `an azan pauses the recitation, which resumes where it stopped after the dua`() {
        s.kahf()
        assertEquals(Step.Azan(Prayer.DHUHR), s.azan(Prayer.DHUHR, withDua = true, positionMs = 432_000))
        assertEquals(Step.Dua, s.finished())
        assertEquals(Step.Kahf(432_000), s.finished())
        assertNull(s.finished())
    }

    @Test fun `stopping that azan still returns to the recitation`() {
        s.kahf()
        s.azan(Prayer.DHUHR, withDua = true, positionMs = 60_000)
        assertEquals(Step.Kahf(60_000), s.stopped())
    }

    @Test fun `stopping the recitation ends it for good`() {
        s.kahf()
        assertNull(s.stopped())
        assertNull(s.step)
    }

    @Test fun `recitation due during an azan waits for the azan and dua`() {
        val azan = s.azan(Prayer.DHUHR, withDua = true, positionMs = 0)
        assertEquals(azan, s.kahf())
        assertEquals(Step.Dua, s.finished())
        assertEquals(Step.Kahf(0), s.finished())
    }

    @Test fun `a second azan during the dua keeps the paused recitation's place`() {
        s.kahf()
        s.azan(Prayer.ASR, withDua = true, positionMs = 90_000)
        s.finished()
        s.azan(null, withDua = false, positionMs = 5_000)
        assertEquals(Step.Kahf(90_000), s.finished())
    }

    @Test fun `asking for the recitation twice does not restart it`() {
        val first = s.kahf()
        assertEquals(first, s.kahf())
    }
}
