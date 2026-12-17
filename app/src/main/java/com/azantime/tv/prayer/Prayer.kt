package com.azantime.tv.prayer

import com.batoulapps.adhan2.CalculationMethod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Prayer { FAJR, DHUHR, ASR, MAGHRIB, ISHA }

/** When the Friday recitation of Surah Al-Kahf starts. */
enum class KahfTime { HOUR_BEFORE_DHUHR, HOUR_AFTER_SUNRISE, THURSDAY_AFTER_ISHA }

data class Place(
    val city: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
)

data class PrayerSettings(
    val place: Place,
    val method: CalculationMethod = suggestedMethod(place.country),
    val hanafiAsr: Boolean = false,
    /** Minutes added to a prayer to match the local mosque, from -30 to 30. */
    val shifts: Map<Prayer, Int> = emptyMap(),
    val enabled: Set<Prayer> = Prayer.entries.toSet(),
    val kahf: KahfTime? = KahfTime.HOUR_BEFORE_DHUHR,
) {
    init {
        require(shifts.values.all { it in -MAX_SHIFT..MAX_SHIFT }) { "A prayer can move by at most $MAX_SHIFT minutes" }
    }

    companion object {
        const val MAX_SHIFT = 30
    }
}

data class PrayerDay(val date: LocalDate, val sunrise: Instant, val times: Map<Prayer, Instant>) {
    operator fun get(prayer: Prayer): Instant = times.getValue(prayer)
}

/** The method customary in a country. Muslim World League is the usual choice where there is no local one. */
fun suggestedMethod(country: String): CalculationMethod = when (country.uppercase()) {
    "US", "CA" -> CalculationMethod.NORTH_AMERICA
    "SA", "YE" -> CalculationMethod.UMM_AL_QURA
    "EG", "SD", "SS", "LY", "SY", "LB", "PS", "IL", "JO", "IQ" -> CalculationMethod.EGYPTIAN
    "AE", "OM", "BH" -> CalculationMethod.DUBAI
    "KW" -> CalculationMethod.KUWAIT
    "QA" -> CalculationMethod.QATAR
    "PK", "IN", "BD", "AF" -> CalculationMethod.KARACHI
    "TR" -> CalculationMethod.TURKEY
    "SG", "MY", "ID", "BN" -> CalculationMethod.SINGAPORE
    "GB" -> CalculationMethod.MOON_SIGHTING_COMMITTEE
    else -> CalculationMethod.MUSLIM_WORLD_LEAGUE
}
