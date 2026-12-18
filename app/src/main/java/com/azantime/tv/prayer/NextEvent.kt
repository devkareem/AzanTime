package com.azantime.tv.prayer

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** Something the TV will play by itself. [id] names it once and for all, so it is never played twice. */
sealed interface Event {
    val at: Instant
    val id: String

    data class Azan(val prayer: Prayer, val date: LocalDate, override val at: Instant) : Event {
        override val id get() = "$date/$prayer"
    }

    /** [friday] is the Friday whose window this belongs to, even when it plays on Thursday night. */
    data class Kahf(val friday: LocalDate, override val at: Instant) : Event {
        override val id get() = "$friday/KAHF"
    }
}

object NextEvent {
    /** An azan later than this is skipped rather than played at the wrong time. */
    val TOO_LATE: Duration = Duration.ofMinutes(5)

    private const val DAYS_AHEAD = 8L

    /** The prayer in an azan's id, or null for Al-Kahf and tests. */
    fun prayerOf(id: String): Prayer? = Prayer.entries.firstOrNull { it.name == id.substringAfter('/', "") }

    fun isKahf(id: String): Boolean = id.endsWith("/KAHF")

    /** The next thing to play, leaving out anything in [played] and anything already too late. */
    fun after(now: Instant, settings: PrayerSettings, played: Set<String> = emptySet()): Event? {
        val today = now.atZone(settings.place.zone).toLocalDate()
        // Starts yesterday, because in the far north Isha can fall after midnight.
        return (-1..DAYS_AHEAD).asSequence()
            .flatMap { events(today.plusDays(it), settings) }
            .filter { it.at >= now - TOO_LATE && it.id !in played }
            .minByOrNull { it.at }
    }

    /** What should have played after [from] but is now too late, oldest first. */
    fun missed(from: Instant, now: Instant, settings: PrayerSettings, played: Set<String>): List<Event> {
        val first = from.atZone(settings.place.zone).toLocalDate()
        val last = now.atZone(settings.place.zone).toLocalDate()
        return generateSequence(maxOf(first, last.minusDays(2))) { it.plusDays(1) }.takeWhile { it <= last }
            .flatMap { events(it, settings) }
            .filter { it.at >= from && it.at < now - TOO_LATE && it.id !in played }
            .sortedBy { it.at }.toList()
    }

    private fun events(date: LocalDate, settings: PrayerSettings): List<Event> {
        val day = PrayerCalculator.day(date, settings)
        val azans = settings.enabled.map { Event.Azan(it, date, day[it]) }
        return azans + listOfNotNull(kahf(date, day, settings.kahf))
    }

    private fun kahf(date: LocalDate, day: PrayerDay, time: KahfTime?): Event.Kahf? {
        val hour = Duration.ofHours(1)
        return when {
            time == KahfTime.HOUR_BEFORE_DHUHR && date.dayOfWeek == DayOfWeek.FRIDAY ->
                Event.Kahf(date, day[Prayer.DHUHR] - hour)
            time == KahfTime.HOUR_AFTER_SUNRISE && date.dayOfWeek == DayOfWeek.FRIDAY ->
                Event.Kahf(date, day.sunrise + hour)
            time == KahfTime.THURSDAY_AFTER_ISHA && date.dayOfWeek == DayOfWeek.THURSDAY ->
                Event.Kahf(date.plusDays(1), day[Prayer.ISHA] + Duration.ofMinutes(30))
            else -> null
        }
    }
}
