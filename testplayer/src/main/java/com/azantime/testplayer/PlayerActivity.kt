package com.azantime.testplayer

import android.app.Activity
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.sin

/** Behaves like a video app: holds sound focus, keeps the screen on, and stops when it loses focus. */
class PlayerActivity : Activity() {
    private lateinit var track: AudioTrack
    private lateinit var label: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        label = TextView(this).apply { textSize = 40f; gravity = Gravity.CENTER; setBackgroundColor(Color.rgb(20, 90, 60)) }
        setContentView(label)
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build()
        val rate = 22_050
        val samples = ShortArray(rate) { (4000 * sin(2 * PI * 220 * it / rate)).toInt().toShort() }
        track = AudioTrack.Builder().setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.size * 2).build()
        track.write(samples, 0, samples.size)
        track.setLoopPoints(0, samples.size, -1)
        getSystemService(AudioManager::class.java).requestAudioFocus(
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener { if (it < 0) { track.pause(); say("Lost sound focus ($it), paused") } }
                .build(),
        )
        track.play()
        say("Playing")
    }

    override fun onPause() { super.onPause(); say("Covered by another app") }
    override fun onResume() { super.onResume(); Log.i(TAG, "In front") }
    override fun onDestroy() { track.release(); super.onDestroy() }

    private fun say(text: String) { Log.i(TAG, text); label.text = text }

    private companion object { const val TAG = "TestPlayer" }
}
