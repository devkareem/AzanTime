package com.azantime.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Android's own alarm. On time while the screen is on, and a backup for [KeeperService] when it is off. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AzanTrigger.fire(context, intent.getLongExtra(AlarmScheduler.EXTRA_DUE_AT, 0L), "alarm")
        // If the alarm got here first, the clock may not be running at all.
        val pending: PendingResult? = goAsync()
        ClockGuard.watch(context) { pending?.finish() }
    }
}
