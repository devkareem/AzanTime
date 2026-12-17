package com.azantime.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restores the schedule after a restart, an update, or a clock change. */
class RearmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> Schedule.refresh(context, intent.action!!.substringAfterLast('.'))
        }
    }
}
