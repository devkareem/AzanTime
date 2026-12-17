package com.azantime.tv.location

import com.azantime.tv.prayer.Place
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerCalculator
import com.azantime.tv.prayer.PrayerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.LocalDate

class LocationTest {
    private val cities = Cities(File("src/main/assets/cities.tsv").readLines().asSequence())

    private fun ipwho(city: String, country: String, latitude: Double, longitude: Double, zone: String) =
        """{"success":true,"city":"$city","country_code":"$country","latitude":$latitude,"longitude":$longitude,"timezone":{"id":"$zone"}}"""

    private fun geojs(city: String?) =
        """{${city?.let { "\"city\":\"$it\"," }.orEmpty()}"country_code":"US","latitude":"27.9475","longitude":"-82.4584","timezone":"America/New_York"}"""

    private fun finder(first: () -> String, second: () -> String) =
        LocationFinder(cities) { url -> if ("ipwho" in url) first() else second() }

    private val down: () -> String = { throw IOException("no connection") }

    @Test fun `uses the proper Arabic name of a small town`() {
        val place = finder({ ipwho("Wesley Chapel", "US", 28.24, -82.33, "America/New_York") }, down).find()
        assertEquals("ويزلي تشابل", place?.city)
        assertEquals("America/New_York", place?.zone?.id)
    }

    @Test fun `falls back to the second service`() {
        assertEquals("تامبا", finder(down, { geojs("Tampa") }).find()?.city)
        assertEquals("تامبا", finder({ """{"success":false}""" }, { geojs("Tampa") }).find()?.city)
        assertEquals("تامبا", finder({ "<html>busy</html>" }, { geojs("Tampa") }).find()?.city)
    }

    @Test fun `asks the more accurate service first`() {
        val place = finder({ ipwho("Central Pasco", "US", 28.40, -82.45, "America/New_York") }, { geojs("Tampa") }).find()
        assertEquals("تامبا", place?.city)
    }

    @Test fun `a country-wide answer is not taken as a location`() = assertNull(finder(down, { geojs(null) }).find())

    @Test fun `gives nothing when both services fail, so the viewer chooses`() = assertNull(finder(down, down).find())

    @Test fun `keeps the service's own name far from any listed city`() {
        val place = finder({ ipwho("Alert", "CA", 82.5, -62.35, "America/Toronto") }, down).find()
        assertEquals("Alert", place?.city)
    }

    @Test fun `every city is usable`() {
        assertTrue(cities.all.size > 2000)
        cities.all.forEach { city ->
            val p: Place = city.place
            assertTrue(city.english, p.latitude in -90.0..90.0 && p.longitude in -180.0..180.0)
            assertTrue(city.english, p.city.isNotBlank() && p.country.length == 2)
            assertTrue(city.english, p.zone.rules.getOffset(java.time.Instant.EPOCH) != null)
        }
    }

    @Test fun `every city gets its prayers on the right day and in order`() {
        val wrong = cities.all.flatMap { city ->
            listOf("2026-06-21", "2026-12-21").map(LocalDate::parse).filter { date ->
                val day = PrayerCalculator.day(date, PrayerSettings(city.place))
                val ordered = listOf(day[Prayer.FAJR], day.sunrise, day[Prayer.DHUHR], day[Prayer.ASR], day[Prayer.MAGHRIB], day[Prayer.ISHA])
                day[Prayer.DHUHR].atZone(city.place.zone).toLocalDate() != date || ordered != ordered.sorted()
            }.map { "${city.english} $it" }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun `a city with an unknown time zone is left out without losing the others`() {
        val list = Cities(sequenceOf("أ\tA\t\tXX\t1\t1\tNowhere/New", "ب\tB\t\tEG\t30\t31\tAfrica/Cairo"))
        assertEquals(listOf("B"), list.all.map { it.english })
    }

    @Test fun `holy cities are listed by their usual names`() {
        assertTrue(cities.all.map { it.arabic }.containsAll(listOf("مكة المكرمة", "المدينة المنورة", "القدس", "القاهرة")))
    }
}
