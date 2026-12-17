package com.azantime.tv.prayer

import com.batoulapps.adhan2.CalculationMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class PrayerCalculatorTest {
    private fun place(city: String, country: String, latitude: Double, longitude: Double, zone: String) =
        Place(city, country, latitude, longitude, ZoneId.of(zone))

    private val tampa = place("Tampa", "US", 28.0342, -82.3974, "America/New_York")
    private val makkah = place("Makkah", "SA", 21.4225, 39.8262, "Asia/Riyadh")
    private val cairo = place("Cairo", "EG", 30.0444, 31.2357, "Africa/Cairo")
    private val istanbul = place("Istanbul", "TR", 41.0082, 28.9784, "Europe/Istanbul")

    /** [expected] is Fajr, sunrise, Dhuhr, Asr, Maghrib, Isha as published. */
    private fun check(settings: PrayerSettings, date: String, expected: String, tolerance: Int) {
        val day = PrayerCalculator.day(LocalDate.parse(date), settings)
        val actual = listOf(day[Prayer.FAJR], day.sunrise, day[Prayer.DHUHR], day[Prayer.ASR], day[Prayer.MAGHRIB], day[Prayer.ISHA])
            .map { it.atZone(settings.place.zone).toLocalTime() }
        expected.split(" ").map(LocalTime::parse).zip(actual).forEachIndexed { i, (want, got) ->
            val off = abs(Duration.between(want, got).toMinutes())
            assertTrue("${settings.place.city} $date time $i: published $want, calculated $got", off <= tolerance)
        }
    }

    @Test fun `matches the calendar of a Tampa mosque through the year`() {
        // Ash-Shurah Islamic Center, from its public calendar on mawaqit.net.
        val s = PrayerSettings(tampa)
        check(s, "2026-01-01", "06:12 07:21 12:33 15:26 17:46 18:55", 2)
        check(s, "2026-03-20", "06:29 07:33 13:37 17:03 19:41 20:45", 2)
        check(s, "2026-07-01", "05:21 06:37 13:34 17:04 20:30 21:46", 2)
        check(s, "2026-10-05", "06:20 07:25 13:18 16:41 19:11 20:15", 2)
        check(s, "2026-12-17", "06:05 07:15 12:26 15:18 17:37 18:46", 2)
    }

    // The next three compare with Aladhan, an independent calculation.
    @Test fun `matches Makkah`() {
        val s = PrayerSettings(makkah)
        check(s, "2026-12-17", "05:30 06:52 12:17 15:21 17:42 19:12", 2)
        check(s, "2026-07-01", "04:14 05:42 12:25 15:43 19:07 20:37", 2)
    }

    @Test fun `matches Cairo`() {
        check(PrayerSettings(cairo), "2026-12-17", "05:12 06:44 11:51 14:39 16:58 18:21", 2)
        // Egypt brought summer time back in 2023, which older Java versions do not know, so the offset is given here.
        val summer = cairo.copy(zone = ZoneId.of("+03:00"))
        check(PrayerSettings(summer), "2026-07-01", "04:12 05:57 12:59 16:35 20:00 21:33", 2)
    }

    @Test fun `matches Istanbul`() {
        val s = PrayerSettings(istanbul)
        check(s, "2026-12-17", "06:44 08:16 13:05 15:24 17:44 19:11", 2)
        check(s, "2026-07-01", "03:29 05:29 13:13 17:13 20:47 22:37", 2)
    }

    @Test fun `suggests the method of the country`() {
        assertEquals(CalculationMethod.NORTH_AMERICA, PrayerSettings(tampa).method)
        assertEquals(CalculationMethod.UMM_AL_QURA, PrayerSettings(makkah).method)
        assertEquals(CalculationMethod.EGYPTIAN, PrayerSettings(cairo).method)
    }

    @Test fun `Umm al-Qura delays Isha by half an hour in Ramadan`() {
        fun gap(date: String) = PrayerCalculator.day(LocalDate.parse(date), PrayerSettings(makkah))
            .let { Duration.between(it[Prayer.MAGHRIB], it[Prayer.ISHA]).toMinutes() }
        assertEquals(90, gap("2026-12-17"))
        assertEquals(120, gap("2026-02-25"))
    }

    @Test fun `Hanafi Asr is later`() {
        val date = LocalDate.parse("2026-12-17")
        val usual = PrayerCalculator.day(date, PrayerSettings(tampa))[Prayer.ASR]
        val hanafi = PrayerCalculator.day(date, PrayerSettings(tampa, hanafiAsr = true))[Prayer.ASR]
        assertTrue(Duration.between(usual, hanafi).toMinutes() in 30..60)
    }

    @Test fun `a shift moves only its own prayer`() {
        val date = LocalDate.parse("2026-12-17")
        val plain = PrayerCalculator.day(date, PrayerSettings(tampa))
        val moved = PrayerCalculator.day(date, PrayerSettings(tampa, shifts = mapOf(Prayer.ISHA to 5)))
        assertEquals(5, Duration.between(plain[Prayer.ISHA], moved[Prayer.ISHA]).toMinutes())
        assertEquals(plain[Prayer.MAGHRIB], moved[Prayer.MAGHRIB])
    }

    @Test(expected = IllegalArgumentException::class) fun `a shift over half an hour is refused`() {
        PrayerSettings(tampa, shifts = mapOf(Prayer.ISHA to 31))
    }
}
