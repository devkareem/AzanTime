package com.azantime.tv.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class NextEventTest {
    private val zone = ZoneId.of("America/New_York")
    private val town = Place("Wesley Chapel", "US", 28.2397, -82.3279, zone)
    private val settings = PrayerSettings(town)

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()
    private fun next(now: String, s: PrayerSettings = settings, played: Set<String> = emptySet()) = NextEvent.after(at(now), s, played)
    private fun Event?.clock(): LocalTime = this!!.at.atZone(zone).toLocalTime()

    @Test fun `finds the next prayer today`() = assertEquals("2026-12-17/MAGHRIB", next("2026-12-17T16:52")?.id)

    @Test fun `after Isha it is tomorrow's Fajr`() = assertEquals("2026-12-18/FAJR", next("2026-12-17T21:00")?.id)

    @Test fun `skips a prayer that is switched off`() {
        val s = settings.copy(enabled = Prayer.entries.toSet() - Prayer.FAJR)
        assertEquals("2026-12-19/DHUHR", next("2026-12-18T21:00", s)?.id)
    }

    @Test fun `a prayer four minutes ago still plays, six minutes ago does not`() {
        val asr = PrayerCalculator.day(LocalDate.parse("2026-12-17"), settings)[Prayer.ASR]
        assertEquals("2026-12-17/ASR", NextEvent.after(asr + Duration.ofMinutes(4), settings)?.id)
        assertEquals("2026-12-17/MAGHRIB", NextEvent.after(asr + Duration.ofMinutes(6), settings)?.id)
    }

    @Test fun `a prayer that has played is not played again when it is shifted later`() {
        val played = setOf("2026-12-17/ISHA")
        val later = settings.copy(shifts = mapOf(Prayer.ISHA to 10))
        assertEquals("2026-12-18/FAJR", next("2026-12-17T18:48", later, played)?.id)
    }

    @Test fun `Al-Kahf plays on Friday one hour before Dhuhr`() {
        val kahf = next("2026-12-18T09:00")
        assertEquals("2026-12-18/KAHF", kahf?.id)
        assertEquals(LocalTime.of(11, 27), kahf.clock())
    }

    @Test fun `Al-Kahf one hour after sunrise`() {
        val kahf = next("2026-12-18T07:30", settings.copy(kahf = KahfTime.HOUR_AFTER_SUNRISE))
        assertEquals("2026-12-18/KAHF", kahf?.id)
        assertEquals(LocalTime.of(8, 15), kahf.clock())
    }

    @Test fun `Al-Kahf on Thursday night belongs to Friday`() {
        val kahf = next("2026-12-17T19:00", settings.copy(kahf = KahfTime.THURSDAY_AFTER_ISHA))
        assertEquals("2026-12-18/KAHF", kahf?.id)
        assertEquals(LocalTime.of(19, 16), kahf.clock())
    }

    @Test fun `changing the time after it played does not play it twice in one Friday`() {
        val played = setOf("2026-12-18/KAHF")
        assertEquals("2026-12-18/DHUHR", next("2026-12-18T09:00", settings, played)?.id)
    }

    @Test fun `Al-Kahf can be switched off`() = assertEquals("2026-12-18/DHUHR", next("2026-12-18T09:00", settings.copy(kahf = null))?.id)

    @Test fun `Al-Kahf plays once in every week of the year`() {
        KahfTime.entries.forEach { time ->
            val s = settings.copy(enabled = emptySet(), kahf = time)
            var now = at("2026-01-01T00:00")
            val fridays = mutableListOf<LocalDate>()
            repeat(52) {
                val event = NextEvent.after(now, s, fridays.map { "$it/KAHF" }.toSet()) as Event.Kahf
                fridays += event.friday
                now = event.at + Duration.ofMinutes(10)
            }
            assertTrue("$time", fridays.zipWithNext().all { (a, b) -> a.plusDays(7) == b })
        }
    }

    @Test fun `times follow daylight saving in spring and autumn`() {
        // Clocks go forward on 8 March 2026 and back on 1 November 2026.
        assertEquals(LocalTime.of(12, 41), next("2026-03-07T12:00").clock())
        assertEquals(LocalTime.of(13, 41), next("2026-03-08T12:00").clock())
        assertEquals(LocalTime.of(13, 14), next("2026-10-31T13:00").clock())
        assertEquals(LocalTime.of(12, 14), next("2026-11-01T12:00").clock())
    }

    @Test fun `reads the prayer out of an event's name`() {
        assertEquals(Prayer.MAGHRIB, NextEvent.prayerOf("2026-12-17/MAGHRIB"))
        assertNull(NextEvent.prayerOf("2026-12-18/KAHF"))
        assertNull(NextEvent.prayerOf("test"))
        assertTrue(NextEvent.isKahf("2026-12-18/KAHF") && NextEvent.isKahf("2026-12-18/NOW/KAHF") && !NextEvent.isKahf("2026-12-17/ASR"))
    }

    @Test fun `after a day unplugged, everything that passed is missed and nothing else`() {
        val missed = NextEvent.missed(at("2026-12-17T12:00"), at("2026-12-18T12:00"), settings, played = setOf("2026-12-17/ASR"))
        assertEquals(
            listOf("2026-12-17/DHUHR", "2026-12-17/MAGHRIB", "2026-12-17/ISHA", "2026-12-18/FAJR", "2026-12-18/KAHF"),
            missed.map { it.id },
        )
    }

    @Test fun `a prayer still within five minutes is not yet missed`() {
        val asr = PrayerCalculator.day(LocalDate.parse("2026-12-17"), settings)[Prayer.ASR]
        assertEquals(emptyList<Event>(), NextEvent.missed(asr.minusSeconds(60), asr + Duration.ofMinutes(4), settings, emptySet()))
        assertEquals(1, NextEvent.missed(asr.minusSeconds(60), asr + Duration.ofMinutes(6), settings, emptySet()).size)
    }

    @Test fun `nothing to play when everything is off`() = assertNull(next("2026-12-17T12:00", settings.copy(enabled = emptySet(), kahf = null)))
}
