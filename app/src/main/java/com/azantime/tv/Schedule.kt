package com.azantime.tv

import android.content.Context
import com.azantime.tv.prayer.NextEvent
import java.time.Instant

/** Decides what is armed next. Called after every azan, restart, clock change and settings change. */
object Schedule {
    private const val PREFS = "played"
    private const val KEY = "ids"

    /** A day has at most six events, so this covers more than a week. */
    private const val REMEMBERED = 60

    fun refresh(context: Context, reason: String) {
        val now = Instant.now()
        if (keepTest(context, now, reason)) return
        val settings = SettingsStore.load(context)
        val next = settings?.let { NextEvent.after(now, it, playedIds(context).toSet()) }
        if (next == null) {
            AlarmScheduler.clear(context)
            EventLog.add(context, "$reason: nothing to arm")
        } else {
            EventLog.add(context, "$reason: next is ${next.id}")
            AlarmScheduler.arm(context, next.at.toEpochMilli(), next.id)
        }
    }

    /** Remembers an event so that no restart or settings change plays it again, then arms the one after it. */
    fun played(context: Context, id: String) {
        if (id != AlarmScheduler.TEST_ID) {
            prefs(context).edit().putString(KEY, (playedIds(context) + id).takeLast(REMEMBERED).joinToString("\n")).commit()
        }
        refresh(context, "After $id")
    }

    /** A test the viewer started stays armed through restarts, unless its time has long passed. */
    private fun keepTest(context: Context, now: Instant, reason: String): Boolean {
        if (AlarmScheduler.armedId(context) != AlarmScheduler.TEST_ID) return false
        val dueAt = AlarmScheduler.dueAt(context) ?: return false
        if (Instant.ofEpochMilli(dueAt) < now - NextEvent.TOO_LATE) return false
        EventLog.add(context, "$reason: keeping the test")
        AlarmScheduler.arm(context, dueAt)
        return true
    }

    private fun playedIds(context: Context): List<String> =
        prefs(context).getString(KEY, null)?.split("\n").orEmpty()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
