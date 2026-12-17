package com.azantime.tv

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.addCallback

/** Covers the screen, takes over the sound, plays, and then hands the TV back. */
class PlaybackActivity : ComponentActivity() {
    private lateinit var audio: AudioManager
    private var focus: AudioFocusRequest? = null
    private var player: MediaPlayer? = null
    private var volumeBefore: Int? = null
    private var wasMuted = false
    private var ended = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        audio = getSystemService(AudioManager::class.java)
        onBackPressedDispatcher.addCallback { end("Stopped with Back") }
        setContent { PlaybackScreen(onStop = { end("Stopped with the button") }) }
        // A TV that was off shows this screen at once but needs a few seconds to light up, and the first words of an
        // azan must not be lost to that.
        val wait = if (intent.getBooleanExtra(EXTRA_WOKE_TV, false)) PANEL_WARM_UP_MS else 0L
        handler.postDelayed(::start, wait)
    }

    private fun start() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS) end("Another app took the sound")
            }
            .build()
        focus = request
        val granted = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        raiseVolume()
        player = MediaPlayer.create(this, R.raw.test_tone, attributes, audio.generateAudioSessionId())?.apply {
            isLooping = true
            start()
        }
        handler.postDelayed({ end("Finished") }, TEST_LENGTH_MS)
        val late = System.currentTimeMillis() - intent.getLongExtra(AlarmScheduler.EXTRA_DUE_AT, 0L)
        EventLog.add(
            this,
            "Playing $late ms after the due time, sound focus ${if (granted) "granted" else "refused"}, player ${if (player == null) "failed" else "ok"}",
        )
    }

    private fun raiseVolume() {
        if (audio.isVolumeFixed) return
        wasMuted = audio.isStreamMute(AudioManager.STREAM_MUSIC)
        // Unmute first: while muted, Android reports the level as 0 and the real one would be lost.
        if (wasMuted) audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
        volumeBefore = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        // Loud enough to notice, but never a jump: a third of the maximum was far too loud on the real TV.
        val audible = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * 12 / 100
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, maxOf(volumeBefore!!, audible), 0)
    }

    private fun restoreVolume() {
        val before = volumeBefore ?: return
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, before, 0)
        if (wasMuted) audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)
    }

    override fun onResume() {
        super.onResume()
        val on = getSystemService(PowerManager::class.java).isInteractive
        EventLog.add(this, "Azan screen in front, TV screen is ${if (on) "on" else "off"}")
    }

    private fun end(reason: String) {
        if (ended) return
        ended = true
        handler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        restoreVolume()
        focus?.let { audio.abandonAudioFocusRequest(it) }
        EventLog.add(this, reason + if (intent.getBooleanExtra(EXTRA_WOKE_TV, false)) ", TV had been woken" else "")
        finishAndRemoveTask()
    }

    override fun onDestroy() {
        end("Closed by the system")
        super.onDestroy()
    }

    companion object {
        const val EXTRA_WOKE_TV = "woke_tv"

        /** On the TCL the picture starts to brighten about 4 s after waking. */
        private const val PANEL_WARM_UP_MS = 5_000L
        private const val TEST_LENGTH_MS = 60_000L
    }
}
