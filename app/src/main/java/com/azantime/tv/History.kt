package com.azantime.tv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class Outcome {
    /** Fired, but the player has not reported back. If it stays so, the TV blocked the screen. */
    FIRED, PLAYED, LATE, STOPPED, MISSED, LEFT_ASLEEP, NO_SOUND, NO_INTERNET;

    val isProblem get() = this in setOf(FIRED, MISSED, NO_SOUND, NO_INTERNET)
}

data class HistoryEntry(val id: String, val dueAt: Long, val outcome: Outcome)

/** What became of each recent azan and recitation, so a silent one is noticed. */
object History {
    private const val KEY = "entries"
    private const val KEPT = 40
    const val LATE_AFTER_MS = 60_000L

    fun read(context: Context): List<HistoryEntry> {
        val list = JSONArray(prefs(context).getString(KEY, null) ?: "[]")
        return (0 until list.length()).map { list.getJSONObject(it) }
            .map { HistoryEntry(it.getString("id"), it.getLong("dueAt"), Outcome.valueOf(it.getString("outcome"))) }
    }

    /** Records or updates an event. A later report replaces an earlier one for the same event. */
    @Synchronized
    fun record(context: Context, id: String, dueAt: Long, outcome: Outcome) {
        val entries = read(context).filter { it.id != id || it.dueAt != dueAt } + HistoryEntry(id, dueAt, outcome)
        val json = JSONArray(entries.sortedBy { it.dueAt }.takeLast(KEPT).map {
            JSONObject().put("id", it.id).put("dueAt", it.dueAt).put("outcome", it.outcome.name)
        })
        prefs(context).edit().putString(KEY, json.toString()).commit()
        EventLog.add(context, "$id: $outcome")
    }

    /** The latest real azan or recitation that went wrong, until a later one succeeds. */
    fun lastProblem(entries: List<HistoryEntry>, now: Long): HistoryEntry? =
        entries.filter { it.id != AlarmScheduler.TEST_ID && now - it.dueAt > 2 * LATE_AFTER_MS }
            .lastOrNull()?.takeIf { it.outcome.isProblem }

    private fun prefs(context: Context) = context.getSharedPreferences("history", Context.MODE_PRIVATE)
}
