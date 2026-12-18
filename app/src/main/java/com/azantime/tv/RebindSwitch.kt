package com.azantime.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Does nothing and receives nothing. [ClockGuard] switches it on and off to make Android look at the app again. */
class RebindSwitch : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
