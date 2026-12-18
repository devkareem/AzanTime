package com.azantime.tv.audio

import android.content.Context
import android.media.AudioManager
import com.azantime.tv.EventLog
import com.azantime.tv.prayer.Prayer
import kotlin.math.roundToInt

/** Raises the TV's volume for an azan and puts it back afterwards, even if the app was closed in between. */
class Volume(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val prefs = context.getSharedPreferences("volume", Context.MODE_PRIVATE)

    /** [percent] null follows the household's own level. */
    fun raise(prayer: Prayer?, percent: Int?) {
        if (audio.isVolumeFixed) return
        restore()
        val muted = audio.isStreamMute(STREAM)
        // Unmute first: while muted, Android reports the level as 0 and the real one would be lost.
        if (muted) audio.adjustStreamVolume(STREAM, AudioManager.ADJUST_UNMUTE, 0)
        val before = audio.getStreamVolume(STREAM)
        prefs.edit().putInt(KEY_LEVEL, before).putBoolean(KEY_MUTED, muted).commit()
        val max = audio.getStreamMaxVolume(STREAM)
        audio.setStreamVolume(STREAM, if (percent != null) share(max, percent) else automatic(before, max, prayer == Prayer.FAJR), 0)
    }

    /**
     * Puts the household's level back. The saved level is forgotten only once the TV has really taken it: on the TCL a
     * change made while the app is in the background did not hold, and forgetting it then would leave the TV loud.
     */
    fun restore() {
        val before = prefs.getInt(KEY_LEVEL, -1)
        if (before < 0) return
        audio.setStreamVolume(STREAM, before, 0)
        if (audio.getStreamVolume(STREAM) != before) {
            EventLog.add(context, "Volume could not be put back to $before yet")
            return
        }
        if (prefs.getBoolean(KEY_MUTED, false)) audio.adjustStreamVolume(STREAM, AudioManager.ADJUST_MUTE, 0)
        prefs.edit().clear().commit()
    }

    companion object {
        private const val STREAM = AudioManager.STREAM_MUSIC
        private const val KEY_LEVEL = "level"
        private const val KEY_MUTED = "muted"
        private const val QUIETEST_PERCENT = 8

        /** Always audible, a little above the household's own level, and no louder than that level at Fajr. */
        fun automatic(current: Int, max: Int, fajr: Boolean): Int {
            val floor = share(max, QUIETEST_PERCENT)
            val lifted = if (fajr) current else (current * 1.4).roundToInt()
            return lifted.coerceAtLeast(floor).coerceAtMost(max)
        }

        private fun share(max: Int, percent: Int) = (max * percent / 100.0).roundToInt().coerceIn(1, max)
    }
}
