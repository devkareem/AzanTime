package com.azantime.tv

import android.content.Context
import com.azantime.tv.prayer.KahfTime
import com.azantime.tv.prayer.Place
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerSettings
import com.batoulapps.adhan2.CalculationMethod
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZoneId

/**
 * The household's choices, kept on the TV.
 *
 * Plain SharedPreferences rather than DataStore, because the alarm and restart receivers must read them at once.
 */
object SettingsStore {
    private const val PREFS = "settings"
    private const val KEY = "prayer"

    /** Null until a location has been accepted. Nothing plays before then. */
    fun load(context: Context): PrayerSettings? = prefs(context).getString(KEY, null)?.let(::fromJson)

    /** Saves at once and moves the next azan to match. */
    fun save(context: Context, settings: PrayerSettings) {
        prefs(context).edit().putString(KEY, toJson(settings)).commit()
        Schedule.refresh(context, "Settings changed")
    }

    fun toJson(s: PrayerSettings): String = JSONObject()
        .put("city", s.place.city).put("country", s.place.country)
        .put("latitude", s.place.latitude).put("longitude", s.place.longitude)
        .put("zone", s.place.zone.id)
        .put("method", s.method.name)
        .put("hanafiAsr", s.hanafiAsr)
        .put("shifts", JSONObject(s.shifts.mapKeys { it.key.name }))
        .put("enabled", JSONArray(s.enabled.map { it.name }))
        .put("kahf", s.kahf?.name ?: "")
        .toString()

    fun fromJson(text: String): PrayerSettings {
        val j = JSONObject(text)
        val shifts = j.getJSONObject("shifts")
        val enabled = j.getJSONArray("enabled")
        return PrayerSettings(
            place = Place(
                j.getString("city"), j.getString("country"),
                j.getDouble("latitude"), j.getDouble("longitude"), ZoneId.of(j.getString("zone")),
            ),
            method = CalculationMethod.valueOf(j.getString("method")),
            hanafiAsr = j.getBoolean("hanafiAsr"),
            shifts = Prayer.entries.filter { shifts.has(it.name) }.associateWith { shifts.getInt(it.name) },
            enabled = (0 until enabled.length()).map { Prayer.valueOf(enabled.getString(it)) }.toSet(),
            kahf = j.getString("kahf").ifEmpty { null }?.let(KahfTime::valueOf),
        )
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
