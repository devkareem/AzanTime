package com.azantime.tv

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Keeps exactly one event armed. Its time and name are also saved, because Android forgets alarms when the TV restarts.
 */
object AlarmScheduler {
    const val EXTRA_DUE_AT = "due_at"

    private const val PREFS = "schedule"
    private const val KEY_DUE_AT = "due_at"
    private const val KEY_ID = "id"

    /** The name used by the test button, which belongs to no prayer. */
    const val TEST_ID = "test"

    fun arm(context: Context, dueAt: Long, id: String = TEST_ID) {
        prefs(context).edit().putLong(KEY_DUE_AT, dueAt).putString(KEY_ID, id).commit()
        val show = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager(context).setAlarmClock(AlarmManager.AlarmClockInfo(dueAt, show), fire(context, dueAt))
        EventLog.add(context, "Armed $id for ${dueAt - System.currentTimeMillis()} ms from now")
    }

    fun dueAt(context: Context): Long? = prefs(context).getLong(KEY_DUE_AT, 0L).takeIf { it > 0 }

    /** The event's name for the first caller only, so the clock and the alarm never both play the same azan. */
    @Synchronized
    fun claim(context: Context, dueAt: Long): String? {
        if (dueAt(context) != dueAt) return null
        val id = armedId(context) ?: TEST_ID
        clear(context)
        return id
    }

    /** What is armed, or null. */
    fun armedId(context: Context): String? =
        // The first version armed only tests and saved no name, so a time without a name is a test from before the update.
        prefs(context).getString(KEY_ID, null) ?: dueAt(context)?.let { TEST_ID }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_DUE_AT).remove(KEY_ID).commit()
        alarmManager(context).cancel(fire(context, 0))
    }

    private fun fire(context: Context, dueAt: Long) = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_DUE_AT, dueAt),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun alarmManager(context: Context) = context.getSystemService(AlarmManager::class.java)
}
