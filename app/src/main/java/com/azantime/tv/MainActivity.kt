package com.azantime.tv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import com.azantime.tv.audio.Volume
import com.azantime.tv.radio.RadioPlayer
import com.azantime.tv.ui.CityScreen
import com.azantime.tv.ui.HomeScreen
import com.azantime.tv.ui.RadioPlayingScreen
import com.azantime.tv.ui.RadioScreen
import com.azantime.tv.ui.SettingsScreen
import com.azantime.tv.ui.SetupScreen
import com.azantime.tv.ui.Stage

class MainActivity : ComponentActivity() {
    private lateinit var model: AppModel

    /** True when the radio was silenced by this screen going away, so it can come back after an azan. */
    private var radioWasOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = AppModel(applicationContext)
        model.keepRecordings()
        // Off the main thread: working out a week of prayer times must not delay the first picture.
        backgroundScope.launch { Schedule.refresh(applicationContext, "Opened") }
        setContent {
            Stage(model.choices.arabicDigits) {
                BackHandler(model.screen != Screen.HOME && model.screen != Screen.SETUP) {
                    model.screen = when (model.screen) {
                        Screen.RADIO_PLAYING -> Screen.RADIO
                        Screen.CITIES -> if (model.settings == null) Screen.SETUP else Screen.SETTINGS
                        else -> Screen.HOME
                    }
                }
                // A still list would be burnt into the screen over hours of listening, so the screen may sleep on it.
                val playing = model.radioIfOn?.status == RadioPlayer.Status.PLAYING
                LaunchedEffect(playing, model.screen) {
                    val keepOn = playing && model.screen == Screen.RADIO_PLAYING
                    if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                when (model.screen) {
                    Screen.SETUP -> SetupScreen(model)
                    Screen.HOME -> HomeScreen(model)
                    Screen.RADIO -> RadioScreen(model)
                    Screen.RADIO_PLAYING -> RadioPlayingScreen(model)
                    Screen.SETTINGS -> SettingsScreen(model)
                    Screen.CITIES -> CityScreen(model)
                }
            }
        }
    }

    /** Back in front. After an azan the same station returns; after anything else the radio stays off. */
    override fun onStart() {
        super.onStart()
        if (radioWasOn) model.radioIfOn?.resume()
        // In case an azan was cut short and its volume could not be put back from the background.
        if (!PlaybackActivity.isOpen) Volume(this).restore()
        radioWasOn = false
        ClockGuard.watch(this)
    }

    /** Radio plays only while this app is on screen. */
    override fun onStop() {
        super.onStop()
        model.stopPreview()
        val radio = model.radioIfOn ?: return
        if (radio.isOn && PlaybackActivity.isOpen) {
            radioWasOn = true
            radio.pause()
        } else {
            radio.stop()
        }
    }

    override fun onDestroy() {
        model.release()
        super.onDestroy()
    }
}
