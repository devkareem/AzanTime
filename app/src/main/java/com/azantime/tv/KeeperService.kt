package com.azantime.tv

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import com.azantime.tv.audio.Volume
import kotlinx.coroutines.launch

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
        running = true
        EventLog.add(this, "Clock started")
        AlarmScheduler.armNudge(this)
        // The TV's processor sleeps now and then in standby, and a sleeping processor cannot watch the clock.
        awake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "azantime:clock")
            .apply { setReferenceCounted(false) }
        AlarmScheduler.prefs(this).registerOnSharedPreferenceChangeListener(onScheduleChanged)
        check()
        keepRecordings()
        if (!PlaybackActivity.isOpen) Volume(this).restore()
    }

    /** Tries again every so often until the chosen azan and dua are on the TV. */
    private fun keepRecordings() {
        backgroundScope.launch {
            if (!recordings(this@KeeperService).sync(Choices.load(this@KeeperService))) {
                handler.postDelayed(::keepRecordings, RETRY_MS)
            }
        }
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
        handler.removeCallbacksAndMessages(null)
        AlarmScheduler.prefs(this).unregisterOnSharedPreferenceChangeListener(onScheduleChanged)
        awake.release()
        EventLog.add(this, "Clock stopped")
        running = false
        super.onDestroy()
    }

    companion object {
        /** True while the clock is being watched in this process. */
        @Volatile var running = false
            private set

        private const val STEP_MS = 15_000L
        private const val RETRY_MS = 10 * 60_000L
    }
}
