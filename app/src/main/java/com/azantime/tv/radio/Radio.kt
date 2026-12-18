package com.azantime.tv.radio

import android.content.Context
import com.azantime.tv.Http
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale

data class Station(val name: String, val note: String, val url: String)

/** Which stations of the world to show. */
sealed interface WorldFilter {
    data object Arabic : WorldFilter
    data object Everywhere : WorldFilter
    data class Country(val code: String) : WorldFilter
    data class Search(val text: String) : WorldFilter
}

/**
 * Finds stations. Quran channels come from mp3quran's public list, with a copy inside the app; the rest of the world
 * from Radio Browser, a free community directory whose servers come and go, so each is tried in turn.
 */
class RadioDirectory(private val bundledQuran: String, private val cache: File, private val fetch: (String) -> String = Http::text) {

    /** The saved list at once. [refreshQuran] brings it up to date. */
    fun quran(): List<Station> = NATIONAL + (saved(QURAN_FILE)?.let(::usable) ?: parseQuran(bundledQuran))

    /** A saved list that was cut short, for example by the TV closing the app mid-save, is passed over. */
    private fun usable(text: String): List<Station>? = try {
        parseQuran(text).takeIf { it.size >= MIN_QURAN }
    } catch (_: JSONException) {
        null
    }

    fun refreshQuran(): List<Station> {
        val list = try {
            JSONObject(fetch(QURAN_URL)).getJSONArray("radios").toString()
        } catch (_: IOException) {
            return quran()
        } catch (_: JSONException) {
            return quran()
        }
        // A near-empty answer is a fault at the source, not the end of the other channels.
        if (parseQuran(list).size >= MIN_QURAN) save(QURAN_FILE, list)
        return quran()
    }

    /** Null when no server answers and nothing was saved earlier. */
    fun world(filter: WorldFilter): List<Station>? {
        val query = when (filter) {
            WorldFilter.Arabic -> "language=arabic"
            WorldFilter.Everywhere -> ""
            is WorldFilter.Country -> "countrycode=${filter.code}"
            is WorldFilter.Search -> "name=${URLEncoder.encode(filter.text.trim(), "UTF-8")}"
        }
        val file = "world_${query.hashCode()}.json"
        val fresh = firstServer("/json/stations/search?$query&hidebroken=true&order=clickcount&reverse=true&limit=80")
        if (fresh != null) {
            save(file, fresh)
            return parseWorld(fresh)
        }
        return try {
            saved(file)?.let(::parseWorld)
        } catch (_: JSONException) {
            null
        }
    }

    private fun firstServer(path: String): String? = SERVERS.firstNotNullOfOrNull { server ->
        try {
            fetch("https://$server.api.radio-browser.info$path").also { JSONArray(it) }
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        }
    }

    private fun saved(name: String) = File(cache, name).takeIf { it.exists() }?.readText()
    private fun save(name: String, text: String) {
        cache.mkdirs()
        // Written beside the real file and then swapped in, so a half-written list is never left behind.
        val part = File(cache, "$name.part")
        part.writeText(text)
        part.renameTo(File(cache, name))
    }

    companion object {
        private const val QURAN_URL = "https://www.mp3quran.net/api/v3/radios?language=ar"
        private const val QURAN_FILE = "quran.json"
        private const val MIN_QURAN = 50
        private val SERVERS = listOf("fi1", "de1", "de2", "all")
        private const val QURAN_RADIO = "إذاعة القرآن الكريم"

        val NATIONAL = listOf(
            Station(QURAN_RADIO, "القاهرة", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
            Station(QURAN_RADIO, "السعودية", "https://live.kwikmotion.com/sbrksaquranradiolive/ksaquranradio/playlist.m3u8"),
            Station(QURAN_RADIO, "قطر", "https://live.kwikmotion.com/qmcquranradiolive/quranradio/playlist.m3u8"),
            Station(QURAN_RADIO, "نابلس", "http://www.quran-radio.org:8002/"),
        )

        /** Country codes offered in the filter, the Arab world first. */
        val COUNTRIES = (
            "EG SA AE QA KW BH OM YE JO PS LB SY IQ SD LY TN DZ MA MR US CA GB FR DE ES IT NL BE SE NO TR PK IN ID MY " +
                "BA RU UA GR PT CH AT IE AU NZ BR AR MX JP KR CN ZA NG KE SN"
            ).split(" ")

        fun countryName(code: String): String = Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.forLanguageTag("ar"))

        fun parseQuran(text: String): List<Station> {
            val list = JSONArray(text)
            return (0 until list.length()).map { list.getJSONObject(it) }.map {
                val url = it.getString("url")
                Station(it.getString("name").replace(Regex("\\s+"), " ").trim(' ', '-'), quranNote(url), url)
            }.distinctBy { it.url }
        }

        /** Tells apart channels that share a reciter's name. */
        private fun quranNote(url: String): String {
            val id = url.substringAfterLast('/')
            return when {
                "translation" in id -> "ترجمة المعاني"
                "mojawwad" in id -> "تلاوة مجودة"
                "warsh" in id -> "رواية ورش"
                "qalon" in id || "qaloon" in id -> "رواية قالون"
                "dori" in id || "doori" in id -> "رواية الدوري"
                else -> "بث متواصل"
            }
        }

        fun parseWorld(text: String): List<Station> {
            val list = JSONArray(text)
            return (0 until list.length()).map { list.getJSONObject(it) }.mapNotNull {
                val name = it.optString("name").replace(Regex("\\s+"), " ").trim()
                val url = it.optString("url_resolved").ifEmpty { it.optString("url") }
                val country = it.optString("countrycode")
                if (name.isEmpty() || !url.startsWith("http")) null
                else Station(name, if (country.length == 2) countryName(country) else "", url)
            }.distinctBy { it.url }
        }
    }
}

/** The household's favourite stations, the first four filled in to start with. */
class Favourites(context: Context) {
    private val prefs = context.getSharedPreferences("radio", Context.MODE_PRIVATE)

    fun all(): List<Station> = prefs.getString(KEY, null)?.let(::read) ?: RadioDirectory.NATIONAL

    fun toggle(station: Station): List<Station> {
        val now = all()
        val next = if (now.any { it.url == station.url }) now.filter { it.url != station.url } else now + station
        val json = JSONArray(next.map { JSONObject().put("name", it.name).put("note", it.note).put("url", it.url) })
        prefs.edit().putString(KEY, json.toString()).commit()
        return next
    }

    private fun read(text: String): List<Station> {
        val list = JSONArray(text)
        return (0 until list.length()).map { list.getJSONObject(it) }
            .map { Station(it.getString("name"), it.getString("note"), it.getString("url")) }
    }

    private companion object {
        const val KEY = "favourites"
    }
}
