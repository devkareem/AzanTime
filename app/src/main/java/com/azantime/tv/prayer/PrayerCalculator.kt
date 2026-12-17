package com.azantime.tv.prayer

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** Works out a day's prayers on the TV itself. Needs no internet. */
object PrayerCalculator {
    private const val RAMADAN = 9

    fun day(date: LocalDate, settings: PrayerSettings): PrayerDay {
        val parameters = settings.method.parameters
            .copy(madhab = if (settings.hanafiAsr) Madhab.HANAFI else Madhab.SHAFI)
        val times = PrayerTimes(
            Coordinates(settings.place.latitude, settings.place.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters,
        )
        // Umm al-Qura puts Isha 90 minutes after Maghrib, and 120 in Ramadan.
        val ramadanIsha = if (settings.method == CalculationMethod.UMM_AL_QURA && isRamadan(date)) 30L else 0L

        fun at(prayer: Prayer, millis: Long, extraMinutes: Long = 0) =
            prayer to Instant.ofEpochMilli(millis).plusSeconds(60 * (extraMinutes + (settings.shifts[prayer] ?: 0)))

        return PrayerDay(
            date = date,
            sunrise = Instant.ofEpochMilli(times.sunrise.toEpochMilliseconds()),
            times = mapOf(
                at(Prayer.FAJR, times.fajr.toEpochMilliseconds()),
                at(Prayer.DHUHR, times.dhuhr.toEpochMilliseconds()),
                at(Prayer.ASR, times.asr.toEpochMilliseconds()),
                at(Prayer.MAGHRIB, times.maghrib.toEpochMilliseconds()),
                at(Prayer.ISHA, times.isha.toEpochMilliseconds(), ramadanIsha),
            ),
        )
    }

    private fun isRamadan(date: LocalDate) = HijrahDate.from(date).get(ChronoField.MONTH_OF_YEAR) == RAMADAN
}
