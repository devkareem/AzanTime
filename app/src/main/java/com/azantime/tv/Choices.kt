package com.azantime.tv

import android.content.Context
import com.azantime.tv.audio.Catalog
import com.azantime.tv.prayer.Prayer
import org.json.JSONArray
import org.json.JSONObject

enum class Backdrop { MOSQUES, NATURE, PLAIN }

/** Everything the household chooses apart from the prayer times themselves. */
data class Choices(
    val azan: String = Catalog.AZANS.first().id,
    val fajrAzan: String = Catalog.FAJR_AZANS.first().id,
    val dua: String = Catalog.DUAS.first().id,
    val duaOn: Boolean = true,
    /** Volume in percent. A prayer that is missing follows the household's own level. */
    val volumes: Map<Prayer, Int> = emptyMap(),
    /** Prayers that must not turn on a TV that is in standby. */
    val letSleep: Set<Prayer> = emptySet(),
    val reciter: String = Catalog.RECITERS.first().id,
    val azanBackdrop: Backdrop = Backdrop.MOSQUES,
    val quranBackdrop: Backdrop = Backdrop.NATURE,
    val photoSeconds: Int = 30,
    val arabicDigits: Boolean = false,
) {
    fun toJson(): String = JSONObject()
        .put("azan", azan).put("fajrAzan", fajrAzan).put("dua", dua).put("duaOn", duaOn)
        .put("volumes", JSONObject(volumes.mapKeys { it.key.name }))
        .put("letSleep", JSONArray(letSleep.map { it.name }))
        .put("reciter", reciter)
        .put("azanBackdrop", azanBackdrop.name).put("quranBackdrop", quranBackdrop.name)
        .put("photoSeconds", photoSeconds).put("arabicDigits", arabicDigits)
        .toString()

    companion object {
        /** Anything missing, as after an update that adds a choice, takes its default. */
        fun fromJson(text: String): Choices {
            val j = JSONObject(text)
            val d = Choices()
            val volumes = j.optJSONObject("volumes") ?: JSONObject()
            val sleep = j.optJSONArray("letSleep") ?: JSONArray()
            return Choices(
                azan = j.optString("azan", d.azan),
                fajrAzan = j.optString("fajrAzan", d.fajrAzan),
                dua = j.optString("dua", d.dua),
                duaOn = j.optBoolean("duaOn", d.duaOn),
                volumes = Prayer.entries.filter { volumes.has(it.name) }.associateWith { volumes.getInt(it.name) },
                letSleep = (0 until sleep.length()).map { Prayer.valueOf(sleep.getString(it)) }.toSet(),
                reciter = j.optString("reciter", d.reciter),
                azanBackdrop = Backdrop.valueOf(j.optString("azanBackdrop", d.azanBackdrop.name)),
                quranBackdrop = Backdrop.valueOf(j.optString("quranBackdrop", d.quranBackdrop.name)),
                photoSeconds = j.optInt("photoSeconds", d.photoSeconds),
                arabicDigits = j.optBoolean("arabicDigits", d.arabicDigits),
            )
        }

        fun load(context: Context): Choices = prefs(context).getString(KEY, null)?.let(::fromJson) ?: Choices()

        fun save(context: Context, choices: Choices) {
            prefs(context).edit().putString(KEY, choices.toJson()).commit()
        }

        private const val KEY = "choices"
        private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    }
}
