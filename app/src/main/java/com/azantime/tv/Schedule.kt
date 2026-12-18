package com.azantime.tv

import android.content.Context
import com.azantime.tv.prayer.NextEvent
import com.azantime.tv.prayer.PrayerSettings
import java.time.Instant

/** Decides what is armed next. Called after every azan, restart, clock change and settings change. */
object Schedule {
    private const val PREFS = "played"
    private const val KEY = "ids"
    private const val KEY_CHECKED = "checked"

    /** A day has at most six events, so this covers more than a week. */
    private const val REMEMBERED = 60

    fun refresh(context: Context, reason: String) {
        val now = Instant.now()
        val settings = SettingsStore.load(context)
        if (settings != null) noteMissed(context, settings, now)
        if (keepTest(context, now, reason)) return
        val next = settings?.let { NextEvent.after(now, it, playedIds(context).toSet()) }
        if (next == null) {
            AlarmScheduler.clear(context)
            EventLog.add(context, "$reason: nothing to arm")
        } else {
            EventLog.add(context, "$reason: next is ${next.id}")
            AlarmScheduler.arm(context, next.at.toEpochMilli(), next.id)
        }
    }

    /** Arms again when something is due to be armed and Android no longer holds its alarm, or its time has passed. */
    fun repair(context: Context) {
        val dueAt = AlarmScheduler.dueAt(context)
        if (dueAt == null && SettingsStore.load(context) == null) return
        val passed = dueAt != null && dueAt < System.currentTimeMillis() - NextEvent.TOO_LATE.toMillis()
        if (dueAt == null || passed || !AlarmScheduler.alarmIsSet(context)) refresh(context, "Repair")
    }

    /** Remembers an event so that no restart or settings change plays it again, then arms the one after it. */
    fun played(context: Context, id: String) {
        if (id != AlarmScheduler.TEST_ID) remember(context, listOf(id))
        refresh(context, "After $id")
    }

    /** Starts counting from now, so that nothing before the location was accepted is called missed. */
    fun startFresh(context: Context) {
        prefs(context).edit().putLong(KEY_CHECKED, System.currentTimeMillis()).commit()
    }

    /** Writes down whatever came and went while the TV was unplugged or blocked the app. */
    private fun noteMissed(context: Context, settings: PrayerSettings, now: Instant) {
        val checked = prefs(context).getLong(KEY_CHECKED, 0L)
        if (checked > 0L && checked < now.toEpochMilli()) {
            val missed = NextEvent.missed(Instant.ofEpochMilli(checked), now, settings, playedIds(context).toSet())
            missed.forEach { History.record(context, it.id, it.at.toEpochMilli(), Outcome.MISSED) }
            remember(context, missed.map { it.id })
        }
        // Stops short of now, so an event that is due but not yet too late is looked at again next time.
        prefs(context).edit().putLong(KEY_CHECKED, (now - NextEvent.TOO_LATE).toEpochMilli()).commit()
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

    private fun remember(context: Context, ids: List<String>) {
        if (ids.isEmpty()) return
        val all = (playedIds(context) + ids).distinct().takeLast(REMEMBERED)
        prefs(context).edit().putString(KEY, all.joinToString("\n")).commit()
    }

    fun playedIds(context: Context): List<String> =
        prefs(context).getString(KEY, null)?.split("\n").orEmpty()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
