package com.azantime.tv

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Puts the clock service back when Android has stopped running it.
 *
 * Android normally restarts [KeeperService] by itself. On the TV this is built for it once stayed disconnected for a
 * whole night, although the app itself was started twice in that time, and Fajr was left to the alarm, which that TV
 * holds back for up to an hour in standby. So every time any part of the app runs, it checks that its clock is running
 * too, and a regular nudge makes sure some part of the app does run.
 */
object ClockGuard {
    private const val KEY_ASKED_AT = "clock_asked_at"

    /** Android connects the service within a second or two of the app starting, when it is going to. */
    const val GRACE_MS = 3_000L

    /** Asking again sooner than this gains nothing and could turn into a loop. */
    private const val MIN_GAP_MS = 60_000L

    /** While any part of the app is alive it looks this often, which is far sooner than the nudge would. */
    private const val LOOK_MS = 60_000L

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private var looking = false

    /** True when the owner, or the install script, has given the access the clock service needs. */
    fun allowed(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            .split(':').contains(component(context).flattenToString())

    /** Sets the next nudge, then looks after a short wait. [done] is for a caller that must stay alive until then. */
    fun watch(context: Context, done: () -> Unit = {}) {
        val app = context.applicationContext
        AlarmScheduler.armNudge(app)
        handler.postDelayed({
            reconnectIfStopped(app)
            done()
        }, GRACE_MS)
        if (!looking) {
            looking = true
            keepLooking(app)
        }
    }

    private fun keepLooking(app: Context) {
        handler.postDelayed({
            reconnectIfStopped(app)
            keepLooking(app)
        }, LOOK_MS)
    }

    /** Returns true when it asked Android to reconnect the service. */
    fun reconnectIfStopped(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val prefs = AlarmScheduler.prefs(context)
        if (!shouldAsk(KeeperService.running, allowed(context), prefs.getLong(KEY_ASKED_AT, 0L), now)) return false
        prefs.edit().putLong(KEY_ASKED_AT, now).apply()
        EventLog.add(context, "Clock was not running, asking Android to reconnect it")
        // Android looks at its list of listeners again whenever a part of an app is switched on or off, and connects
        // any that it should be running. Nothing else an app can do makes it look. The part switched here does
        // nothing; the clock service itself is never switched off, because that could cost it its access.
        val packages = context.packageManager
        val switch = ComponentName(context, RebindSwitch::class.java)
        val on = packages.getComponentEnabledSetting(switch) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        packages.setComponentEnabledSetting(
            switch,
            if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        return true
    }

    /** Only when the clock is stopped, the access is there, and it has not just been asked for. */
    fun shouldAsk(running: Boolean, allowed: Boolean, askedAt: Long, now: Long): Boolean =
        !running && allowed && (now - askedAt) !in 0 until MIN_GAP_MS

    private fun component(context: Context) = ComponentName(context, KeeperService::class.java)
}
