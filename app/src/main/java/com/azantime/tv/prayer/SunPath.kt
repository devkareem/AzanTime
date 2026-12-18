package com.azantime.tv.prayer

import java.time.Instant
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** The sun's height, for drawing the day on the home screen. Good to a fraction of a degree. */
object SunPath {
    private const val DAY_SECONDS = 86_400.0
    private val epoch2000: Instant = Instant.parse("2000-01-01T12:00:00Z")

    /** Degrees above the horizon, negative below it. */
    fun altitude(at: Instant, latitude: Double, longitude: Double): Double {
        val days = (at.epochSecond - epoch2000.epochSecond) / DAY_SECONDS
        val meanAnomaly = Math.toRadians(357.529 + 0.98560028 * days)
        val meanLongitude = 280.459 + 0.98564736 * days
        val ecliptic = Math.toRadians(meanLongitude + 1.915 * sin(meanAnomaly) + 0.020 * sin(2 * meanAnomaly))
        val tilt = Math.toRadians(23.439 - 0.00000036 * days)
        val declination = asin(sin(tilt) * sin(ecliptic))
        val rightAscension = kotlin.math.atan2(cos(tilt) * sin(ecliptic), cos(ecliptic))
        val sidereal = Math.toRadians((18.697374558 + 24.06570982441908 * days) * 15 + longitude)
        val hourAngle = sidereal - rightAscension
        val lat = Math.toRadians(latitude)
        return Math.toDegrees(asin(sin(lat) * sin(declination) + cos(lat) * cos(declination) * cos(hourAngle)))
    }
}
