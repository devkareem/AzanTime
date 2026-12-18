package com.azantime.tv

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.azantime.tv.prayer.NextEvent

/** The moment something is due: open the full-screen player over whatever is showing, waking the TV if allowed. */
object AzanTrigger {
    /** [source] is the clock or the alarm. Both may call this for the same event; only the first one plays it. */
    fun fire(context: Context, dueAt: Long, source: String) {
        val id = AlarmScheduler.claim(context, dueAt) ?: return
        val late = System.currentTimeMillis() - dueAt
        val awake = context.getSystemService(PowerManager::class.java).isInteractive
        EventLog.add(context, "$id due, noticed by the $source $late ms late, screen was ${if (awake) "on" else "off"}")
        when {
            late > NextEvent.TOO_LATE.toMillis() -> History.record(context, id, dueAt, Outcome.MISSED)
            !awake && NextEvent.prayerOf(id) in Choices.load(context).letSleep ->
                History.record(context, id, dueAt, Outcome.LEFT_ASLEEP)
            else -> {
                // Replaced once the player reports back. If it never does, the TV blocked the screen.
                History.record(context, id, dueAt, Outcome.FIRED)
                open(context, id, dueAt, wokeTv = !awake)
            }
        }
        Schedule.played(context, id)
    }

    /** Opens the player for an event. The player's own request turns the screen on, which is what works on the TCL. */
    fun open(context: Context, id: String, dueAt: Long, wokeTv: Boolean) {
        context.startActivity(
            Intent(context, PlaybackActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(PlaybackActivity.EXTRA_ID, id)
                .putExtra(AlarmScheduler.EXTRA_DUE_AT, dueAt)
                .putExtra(PlaybackActivity.EXTRA_WOKE_TV, wokeTv),
        )
    }
}
