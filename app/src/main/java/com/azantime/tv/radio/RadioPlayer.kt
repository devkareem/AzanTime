package com.azantime.tv.radio

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.azantime.tv.Http

/** Plays one live station, and says so plainly when a station is not broadcasting. */
@OptIn(UnstableApi::class) // Following a redirect from https to http has no stable setting yet.
class RadioPlayer(context: Context) {
    enum class Status { IDLE, CONNECTING, PLAYING, UNAVAILABLE }

    var station by mutableStateOf<Station?>(null)
        private set
    var status by mutableStateOf(Status.IDLE)
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var attempts = 0
    // Many stations, Cairo's Quran radio among them, hand a secure address on to a plain one.
    private val streams = DefaultMediaSourceFactory(
        DefaultDataSource.Factory(
            context,
            DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setUserAgent(Http.USER_AGENT),
        ),
    )
    private val player = ExoPlayer.Builder(context).setMediaSourceFactory(streams).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
            /* handleAudioFocus = */ true,
        )
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    attempts = 0
                    status = Status.PLAYING
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (++attempts > MAX_ATTEMPTS) status = Status.UNAVAILABLE else handler.postDelayed(::connect, RETRY_MS)
            }
        })
    }

    fun play(next: Station) {
        station = next
        attempts = 0
        connect()
    }

    /** The same station again, as after an azan. Live radio rejoins the broadcast; it does not resume from a pause. */
    fun resume() {
        if (station != null && status != Status.UNAVAILABLE) connect()
    }

    /** Silent, but remembers the station. */
    fun pause() {
        handler.removeCallbacksAndMessages(null)
        player.stop()
        if (status != Status.UNAVAILABLE) status = Status.IDLE
    }

    fun stop() {
        pause()
        station = null
        status = Status.IDLE
    }

    val isOn get() = station != null && status != Status.IDLE && status != Status.UNAVAILABLE

    fun release() {
        handler.removeCallbacksAndMessages(null)
        player.release()
    }

    private fun connect() {
        val url = station?.url ?: return
        status = Status.CONNECTING
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.playWhenReady = true
    }

    private companion object {
        const val MAX_ATTEMPTS = 4
        const val RETRY_MS = 3_000L
    }
}
