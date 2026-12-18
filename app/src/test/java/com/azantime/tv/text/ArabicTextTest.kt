package com.azantime.tv.text

import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.SunPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class ArabicTextTest {
    private fun until(minutes: Long, seconds: Long = 0) = ArabicText.until(Duration.ofMinutes(minutes).plusSeconds(seconds))
    private val florida = ZoneId.of("America/New_York")

    @Test fun `counts minutes the Arabic way`() {
        assertEquals("بعد دقيقة", until(1))
        assertEquals("بعد دقيقتين", until(2))
        assertEquals("بعد 3 دقائق", until(3))
        assertEquals("بعد 10 دقائق", until(10))
        assertEquals("بعد 11 دقيقة", until(11))
        assertEquals("بعد 44 دقيقة", until(44))
    }

    @Test fun `counts hours and joins them`() {
        assertEquals("بعد ساعة", until(60))
        assertEquals("بعد ساعتين", until(120))
        assertEquals("بعد ساعة و5 دقائق", until(65))
        assertEquals("بعد 3 ساعات و12 دقيقة", until(192))
        assertEquals("بعد 11 ساعة ودقيقتين", until(662))
    }

    @Test fun `rounds up so it never says zero while time remains`() {
        assertEquals("بعد دقيقة", until(0, 5))
        assertEquals("بعد 44 دقيقة", until(43, 20))
        assertEquals("الآن", until(0))
    }

    @Test fun `writes times with Arabic morning and evening marks`() {
        fun at(text: String) = ArabicText.time(Instant.parse(text), florida)
        assertEquals("5:36 م", at("2026-12-17T22:36:00Z"))
        assertEquals("6:05 ص", at("2026-12-17T11:05:00Z"))
        assertEquals("12:27 م", at("2026-12-17T17:27:00Z"))
        assertEquals("12:05 ص", at("2026-12-17T05:05:00Z"))
    }

    @Test fun `writes the Hijri and Gregorian date`() {
        assertEquals("الخميس 8 رجب 1448، 17 ديسمبر 2026", ArabicText.fullDate(LocalDate.of(2026, 12, 17)))
        assertEquals("9 رجب", ArabicText.hijri(LocalDate.of(2026, 12, 18), withYear = false))
    }

    @Test fun `switches digits only when asked`() {
        assertEquals("5:36 م", ArabicText.digits("5:36 م", arabic = false))
        assertEquals("٥:٣٦ م", ArabicText.digits("5:36 م", arabic = true))
        assertEquals("٦٠٪", ArabicText.digits("60%", arabic = true))
    }

    @Test fun `names positions in a recording`() {
        assertEquals("7:12", ArabicText.position(432_000))
        assertEquals("33:16", ArabicText.position(1_996_000))
        assertEquals("أذان " + ArabicText.name(Prayer.MAGHRIB), "أذان المغرب")
    }

    @Test fun `the sun is on the horizon at sunrise and sunset, and highest at noon`() {
        // Wesley Chapel on 17 December 2026: sunrise 07:15, Dhuhr 12:27, Maghrib 17:36 local time.
        fun altitude(local: String) = SunPath.altitude(Instant.parse("2026-12-17T${local}:00Z").plusSeconds(5 * 3600), 28.2397, -82.3279)
        assertTrue(abs(altitude("07:15")) < 1.5)
        assertTrue(abs(altitude("17:36")) < 1.5)
        assertTrue(abs(altitude("12:26") - 38.4) < 1.0)
        assertTrue(altitude("06:05") < -12)
        assertTrue(altitude("12:26") > altitude("11:00") && altitude("12:26") > altitude("14:00"))
    }
}
