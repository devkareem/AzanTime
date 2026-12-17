package com.azantime.tv

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import com.azantime.tv.prayer.NextEvent

/** The moment an azan is due: open the full-screen player over whatever is showing, waking the TV if needed. */
object AzanTrigger {
    /** [source] is the clock or the alarm. Both may call this for the same azan; only the first one plays it. */
    fun fire(context: Context, dueAt: Long, source: String) {
        val id = AlarmScheduler.claim(context, dueAt) ?: return
        Schedule.played(context, id)
        val late = System.currentTimeMillis() - dueAt
        val power = context.getSystemService(PowerManager::class.java)
        val wasAwake = power.isInteractive
        EventLog.add(context, "$id due, noticed by the $source $late ms late, screen was ${if (wasAwake) "on" else "off"}")

        if (late > NextEvent.TOO_LATE.toMillis()) {
            EventLog.add(context, "Too late to play, skipped")
            return
        }
        if (!Settings.canDrawOverlays(context)) {
            EventLog.add(context, "Not allowed over other apps, so the screen may be blocked")
        }
        if (!wasAwake) wake(power)
        context.startActivity(
            Intent(context, PlaybackActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AlarmScheduler.EXTRA_DUE_AT, dueAt)
                .putExtra(PlaybackActivity.EXTRA_WOKE_TV, !wasAwake),
        )
    }

    /** The player also asks to turn the screen on, which is what works on the TCL. This covers other firmware. */
    @Suppress("DEPRECATION")
    private fun wake(power: PowerManager) {
        power.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "azantime:wake",
        ).acquire(20_000L)
    }
}
