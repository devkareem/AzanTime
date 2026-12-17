package com.azantime.tv.location

import com.azantime.tv.prayer.Place
import java.time.DateTimeException
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.hypot

/** The built-in city list. One line per city: Arabic name, English name, region, country, latitude, longitude, zone. */
class Cities(lines: Sequence<String>) {
    data class City(val arabic: String, val english: String, val region: String, val place: Place)

    val all: List<City> = lines.filter { it.isNotBlank() && !it.startsWith("#") }.mapNotNull(::parse).toList()

    /** The nearest city that has an Arabic name; small suburbs often have none. */
    fun nearestNamed(latitude: Double, longitude: Double): City =
        all.filter { it.arabic.isNotEmpty() }.minBy { distanceKm(it.place, latitude, longitude) }

    /** Null for a city whose time zone is newer than the TV's own zone data. Without it the times would be wrong. */
    private fun parse(line: String): City? {
        val f = line.split('\t')
        val zone = try {
            ZoneId.of(f[6])
        } catch (_: DateTimeException) {
            return null
        }
        val place = Place(f[0].ifEmpty { f[1] }, f[3], f[4].toDouble(), f[5].toDouble(), zone)
        return City(f[0], f[1], f[2], place)
    }

    companion object {
        private const val KM_PER_DEGREE = 111.2

        /** Accurate enough to compare nearby cities. */
        fun distanceKm(place: Place, latitude: Double, longitude: Double): Double {
            val east = ((longitude - place.longitude + 540) % 360 - 180) * cos(Math.toRadians(latitude))
            return hypot(latitude - place.latitude, east) * KM_PER_DEGREE
        }
    }
}
