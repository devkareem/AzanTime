package com.azantime.tv.text

import com.azantime.tv.prayer.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** Dates, times and durations as Arabic text. Digits are Western here; [digits] converts them when asked to. */
object ArabicText {
    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )
    private val months = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
    private val weekdays = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    fun name(prayer: Prayer): String = when (prayer) {
        Prayer.FAJR -> "الفجر"
        Prayer.DHUHR -> "الظهر"
        Prayer.ASR -> "العصر"
        Prayer.MAGHRIB -> "المغرب"
        Prayer.ISHA -> "العشاء"
    }

    fun weekday(date: LocalDate): String = weekdays[date.dayOfWeek.value - 1]

    fun hijri(date: LocalDate, withYear: Boolean = true): String {
        val h = HijrahDate.from(date)
        val text = "${h.get(ChronoField.DAY_OF_MONTH)} ${hijriMonths[h.get(ChronoField.MONTH_OF_YEAR) - 1]}"
        return if (withYear) "$text ${h.get(ChronoField.YEAR)}" else text
    }

    fun fullDate(date: LocalDate): String =
        "${weekday(date)} ${hijri(date)}، ${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year}"

    fun time(at: Instant, zone: ZoneId): String {
        val t = at.atZone(zone)
        val hour = (t.hour % 12).let { if (it == 0) 12 else it }
        return "$hour:${"%02d".format(java.util.Locale.ROOT, t.minute)} ${if (t.hour < 12) "ص" else "م"}"
    }

    /** "بعد 44 دقيقة". Rounded up, so it reads one minute until the moment itself. */
    fun until(left: Duration): String {
        val minutes = (left.toMillis().coerceAtLeast(0) + 59_999) / 60_000
        if (minutes == 0L) return "الآن"
        val parts = listOf(
            count(minutes / 60, "ساعة", "ساعتين", "ساعات"),
            count(minutes % 60, "دقيقة", "دقيقتين", "دقائق"),
        ).filter { it.isNotEmpty() }
        // The joining waw is written against a number but reads the same against a word.
        return "بعد " + parts.joinToString(" و")
    }

    /** Arabic counts one and two with the noun alone, three to ten with the plural, and beyond with the singular. */
    private fun count(n: Long, one: String, two: String, few: String): String = when (n) {
        0L -> ""
        1L -> one
        2L -> two
        in 3..10 -> "$n $few"
        else -> "$n $one"
    }

    fun minutes(n: Int): String = count(n.toLong(), "دقيقة", "دقيقتان", "دقائق")

    /** "7:12" for a position in a recording. */
    fun position(millis: Long): String {
        val seconds = millis.coerceAtLeast(0) / 1000
        return "${seconds / 60}:${"%02d".format(java.util.Locale.ROOT, seconds % 60)}"
    }

    fun digits(text: String, arabic: Boolean): String =
        if (!arabic) text else text.map { if (it in '0'..'9') '٠' + (it - '0') else if (it == '%') '٪' else it }.joinToString("")
}
