package com.azantime.tv

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.azantime.tv.audio.Catalog
import com.azantime.tv.audio.Kind
import com.azantime.tv.audio.PlaybackSession
import com.azantime.tv.audio.Reciter
import com.azantime.tv.audio.Step
import com.azantime.tv.audio.StreamRetry
import com.azantime.tv.audio.Volume
import com.azantime.tv.prayer.NextEvent
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerSettings
import com.azantime.tv.ui.PlaybackUi
import java.io.File
import java.time.Instant

/** Covers the screen, takes over the sound, plays the azan and dua or the recitation, and then hands the TV back. */
class PlaybackActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val session = PlaybackSession()
    private lateinit var player: ExoPlayer
    private lateinit var volume: Volume

    // What the screen shows.
    var step by mutableStateOf<Step?>(null)
        private set
    var paused by mutableStateOf(false)
        private set
    var waitingForNetwork by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var choices by mutableStateOf(Choices())
        private set
    var settings by mutableStateOf<PrayerSettings?>(null)
        private set
    var azanAt by mutableStateOf<Instant>(Instant.EPOCH)
        private set
    var reciter by mutableStateOf(Catalog.RECITERS.first())
        private set

    /** The events being played, to report how each one went. */
    private var azan: Event? = null
    private var kahf: Event? = null
    private val kahfRetry = StreamRetry(Catalog.RECITERS.size)
    private var soundStarted = false
    private var wokeTv = false

    private class Event(val id: String, val dueAt: Long)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isOpen = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volume = Volume(this)
        player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            addListener(listener)
        }
        onBackPressedDispatcher.addCallback { stopStep() }
        setContent { PlaybackUi(this) }
        handler.post(tick)
        begin(intent)
    }

    /** Something else fell due while this screen was already up. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        begin(intent)
    }

    private fun begin(intent: Intent) {
        choices = Choices.load(this)
        settings = SettingsStore.load(this)
        val event = Event(
            intent.getStringExtra(EXTRA_ID) ?: AlarmScheduler.TEST_ID,
            intent.getLongExtra(AlarmScheduler.EXTRA_DUE_AT, System.currentTimeMillis()),
        )
        // A TV that was off shows this screen at once but needs a few seconds to light up, and the first words must not
        // be lost to that.
        wokeTv = intent.getBooleanExtra(EXTRA_WOKE_TV, false)
        val delay = if (wokeTv) PANEL_WARM_UP_MS else 0L
        val before = session.step
        if (NextEvent.isKahf(event.id)) {
            kahf = event
            val next = session.kahf()
            if (next == before) return
            reciter = Catalog.reciter(choices.reciter)
            kahfRetry.playing()
            volume.raise(null, null)
            play(next, delay)
        } else {
            val prayer = NextEvent.prayerOf(event.id)
            azan = event
            azanAt = Instant.ofEpochMilli(event.dueAt)
            val next = session.azan(prayer, choices.duaOn, player.currentPosition)
            volume.raise(prayer, prayer?.let { choices.volumes[it] })
            play(next, delay)
        }
    }

    private fun play(next: Step, delay: Long = 0L) {
        handler.removeCallbacks(retryKahf)
        handler.removeCallbacks(silentEnd)
        handler.removeCallbacks(startSound)
        handler.removeCallbacks(saySlow)
        step = next
        EventLog.add(this, "Playing $next")
        paused = false
        waitingForNetwork = false
        positionMs = 0L
        durationMs = 0L
        val store = recordings(this)
        val (source, from) = when (next) {
            is Step.Azan ->
                if (next.prayer == Prayer.FAJR) store.source(Kind.FAJR, choices.fajrAzan) to 0L
                else store.source(Kind.AZAN, choices.azan) to 0L
            Step.Dua -> store.source(Kind.DUA, choices.dua) to 0L
            is Step.Kahf -> reciter.url to next.fromMs
        }
        player.setMediaItem(mediaItem(source), from)
        player.playWhenReady = false
        player.prepare()
        handler.postDelayed(startSound, delay)
    }

    private fun mediaItem(source: String) =
        MediaItem.fromUri(if (source.startsWith("/")) File(source).toUri() else source.toUri())

    private val startSound = Runnable { player.playWhenReady = true }

    private val tick = object : Runnable {
        override fun run() {
            positionMs = player.currentPosition
            durationMs = player.duration.coerceAtLeast(0L)
            handler.postDelayed(this, 500)
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) return
            waitingForNetwork = false
            soundStarted = true
            when (step) {
                is Step.Azan -> azan?.let { report(it) }
                is Step.Kahf -> {
                    kahfRetry.playing()
                    kahf?.let { report(it) }
                }
                else -> Unit
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            handler.removeCallbacks(saySlow)
            when (state) {
                // The player tries on its own for a long while before it reports a failure, so say so sooner.
                Player.STATE_BUFFERING -> if (step is Step.Kahf) handler.postDelayed(saySlow, SLOW_MS)
                Player.STATE_ENDED -> advance(session.finished())
                else -> Unit
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady || reason != Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS) return
            // Another app took the sound for good. A recitation can wait for the viewer; an azan cannot.
            if (step is Step.Kahf) paused = true else stopStep()
        }

        override fun onPlayerError(error: PlaybackException) {
            EventLog.add(this@PlaybackActivity, "Cannot play $step: ${error.errorCodeName}")
            when (step) {
                is Step.Kahf -> kahfFailed()
                is Step.Azan -> {
                    azan?.let { History.record(this@PlaybackActivity, it.id, it.dueAt, Outcome.NO_SOUND) }
                    handler.postDelayed(silentEnd, SILENT_MS)
                }
                // The words of the dua are on the screen, so leave time to read them.
                else -> handler.postDelayed(silentEnd, SILENT_MS)
            }
        }
    }

    private val silentEnd = Runnable { advance(session.finished()) }
    private val saySlow = Runnable { waitingForNetwork = true }

    private fun kahfFailed() {
        when (kahfRetry.failed(System.currentTimeMillis(), isOnline(), started = player.currentPosition > 0)) {
            StreamRetry.Next.GIVE_UP -> {
                kahf?.let { History.record(this, it.id, it.dueAt, Outcome.NO_INTERNET) }
                advance(session.stopped())
                return
            }
            StreamRetry.Next.OTHER_RECITER -> reciter = nextReciter()
            StreamRetry.Next.SAME -> Unit
        }
        waitingForNetwork = true
        handler.postDelayed(retryKahf, RETRY_MS)
    }

    private val retryKahf = Runnable {
        val at = player.currentPosition
        player.setMediaItem(mediaItem(reciter.url), at)
        player.prepare()
        player.playWhenReady = true
    }

    private fun nextReciter(): Reciter =
        Catalog.RECITERS[(Catalog.RECITERS.indexOf(reciter) + 1) % Catalog.RECITERS.size]

    private fun isOnline(): Boolean {
        val connectivity = getSystemService(ConnectivityManager::class.java)
        return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }

    private fun report(event: Event) {
        val late = System.currentTimeMillis() - event.dueAt > History.LATE_AFTER_MS
        if (wokeTv) getSharedPreferences("ready", MODE_PRIVATE).edit().putLong("woke", System.currentTimeMillis()).apply()
        val known = History.read(this).lastOrNull { it.id == event.id && it.dueAt == event.dueAt }?.outcome
        if (known == Outcome.PLAYED || known == Outcome.LATE) return
        History.record(this, event.id, event.dueAt, if (late) Outcome.LATE else Outcome.PLAYED)
    }

    /** The stop button and Back. */
    fun stopStep() {
        val event = if (step is Step.Azan) azan else if (step is Step.Kahf) kahf else null
        event?.let { History.record(this, it.id, it.dueAt, Outcome.STOPPED) }
        advance(session.stopped())
    }

    fun togglePause() {
        paused = !paused
        player.playWhenReady = !paused
    }

    /** For the next step, or null when there is nothing left to play. */
    private fun advance(next: Step?) {
        if (next == null) close() else play(next)
    }

    private fun close() {
        if (isFinishing) return
        handler.removeCallbacksAndMessages(null)
        player.stop()
        volume.restore()
        isOpen = false
        EventLog.add(this, "Handed the TV back")
        finishAndRemoveTask()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE -> {
            if (step is Step.Kahf) togglePause()
            true
        }
        // The remote's Next button moves on, as from the azan to its dua.
        KeyEvent.KEYCODE_MEDIA_NEXT -> {
            advance(session.finished())
            true
        }
        KeyEvent.KEYCODE_MEDIA_STOP -> {
            stopStep()
            true
        }
        else -> super.onKeyDown(keyCode, event)
    }

    /** The viewer went elsewhere or switched the TV off. Before any sound, this is only the TV still waking up. */
    override fun onStop() {
        super.onStop()
        if (soundStarted) close()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        player.release()
        volume.restore()
        isOpen = false
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_WOKE_TV = "woke_tv"

        /** True while this screen is up, so radio knows to come back afterwards. */
        @Volatile
        var isOpen = false
            private set

        /** On the TCL the picture starts to brighten about 4 s after waking. */
        private const val PANEL_WARM_UP_MS = 5_000L
        private const val SILENT_MS = 30_000L
        private const val RETRY_MS = 8_000L
        private const val SLOW_MS = 6_000L
    }
}
