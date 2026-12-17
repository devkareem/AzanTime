package com.azantime.tv

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService

/**
 * Watches the clock so an azan is on time while the TV is in standby.
 *
 * The TV this is built for holds back every app's alarms while its screen is off. Android keeps a notification
 * listener running, so this is one, in name only: the manifest turns off every kind of notification, and nothing here
 * reads any. The ordinary alarm stays armed as a backup, and whichever comes first plays.
 */
class KeeperService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private val check = Runnable { check() }
    private lateinit var awake: PowerManager.WakeLock

    private val onScheduleChanged = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> check() }

    override fun onCreate() {
        super.onCreate()
        EventLog.add(this, "Clock started")
        // The TV's processor sleeps now and then in standby, and a sleeping processor cannot watch the clock.
        awake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "azantime:clock")
            .apply { setReferenceCounted(false) }
        AlarmScheduler.prefs(this).registerOnSharedPreferenceChangeListener(onScheduleChanged)
        check()
    }

    private fun check() {
        handler.removeCallbacks(check)
        val dueAt = AlarmScheduler.dueAt(this)
        if (dueAt == null) {
            awake.release()
            return
        }
        val wait = dueAt - System.currentTimeMillis()
        if (wait <= 0) {
            AzanTrigger.fire(this, dueAt, "clock")
            return
        }
        if (!awake.isHeld) awake.acquire()
        // Short steps, because the handler's own clock stops whenever the processor sleeps.
        handler.postDelayed(check, minOf(wait, STEP_MS))
    }

    override fun onDestroy() {
        handler.removeCallbacks(check)
        AlarmScheduler.prefs(this).unregisterOnSharedPreferenceChangeListener(onScheduleChanged)
        awake.release()
        EventLog.add(this, "Clock stopped")
        super.onDestroy()
    }

    private companion object {
        const val STEP_MS = 15_000L
    }
}
