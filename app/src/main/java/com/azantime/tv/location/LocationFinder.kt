package com.azantime.tv.location

import com.azantime.tv.prayer.Place
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.DateTimeException
import java.time.ZoneId

/**
 * Finds the home's approximate location from its internet connection.
 *
 * The lookup service sees the connection's public address, as any website does, and is sent nothing else.
 */
class LocationFinder(private val cities: Cities, private val fetch: (String) -> String = ::httpGet) {
    /** Null when no service answers, and then the viewer picks a city. Call off the main thread. */
    fun find(): Place? = SERVICES.firstNotNullOfOrNull { service ->
        try {
            service.read(JSONObject(fetch(service.url)))?.let(::named)
        } catch (_: IOException) {
            null
        } catch (_: org.json.JSONException) {
            null
        } catch (_: DateTimeException) {
            null
        }
    }

    /** Uses the nearest listed city for a proper Arabic name, as long as it really is the same area. */
    private fun named(found: Place): Place {
        val city = cities.nearestNamed(found.latitude, found.longitude)
        val near = Cities.distanceKm(city.place, found.latitude, found.longitude) <= SAME_AREA_KM
        return if (near && city.place.country == found.country) city.place else found
    }

    private class Service(val url: String, val read: (JSONObject) -> Place?)

    private companion object {
        const val SAME_AREA_KM = 25.0

        val SERVICES = listOf(
            Service("https://get.geojs.io/v1/ip/geo.json") { json ->
                // Without a city this service returns the middle of the country, which is no use here.
                if (json.optString("city").isEmpty()) null else Place(
                    json.getString("city"), json.getString("country_code"),
                    json.getString("latitude").toDouble(), json.getString("longitude").toDouble(),
                    ZoneId.of(json.getString("timezone")),
                )
            },
            Service("https://ipwho.is/") { json ->
                if (!json.optBoolean("success")) null else Place(
                    json.getString("city"), json.getString("country_code"),
                    json.getDouble("latitude"), json.getDouble("longitude"),
                    ZoneId.of(json.getJSONObject("timezone").getString("id")),
                )
            },
        )

        const val TIMEOUT_MS = 10_000

        fun httpGet(url: String): String {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
                return connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
