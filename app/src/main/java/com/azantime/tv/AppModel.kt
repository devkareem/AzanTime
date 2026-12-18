package com.azantime.tv

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.azantime.tv.location.Cities
import com.azantime.tv.prayer.Place
import com.azantime.tv.prayer.PrayerSettings
import com.azantime.tv.prayer.suggestedMethod
import com.azantime.tv.radio.Favourites
import com.azantime.tv.radio.RadioDirectory
import com.azantime.tv.radio.RadioPlayer
import com.azantime.tv.radio.Station
import kotlinx.coroutines.launch
import java.io.File

enum class Screen { SETUP, HOME, RADIO, RADIO_PLAYING, SETTINGS, CITIES }

/** What the screens show and change. Every change is saved at once; there is no save button. */
class AppModel(private val context: Context) {
    var settings by mutableStateOf(SettingsStore.load(context))
        private set
    var choices by mutableStateOf(Choices.load(context))
        private set
    var screen by mutableStateOf(if (settings == null) Screen.SETUP else Screen.HOME)

    /** Changes whenever the kept recordings may have changed, so screens look again. */
    var recordingsVersion by mutableIntStateOf(0)
        private set

    val cities by lazy { Cities(context.assets.open("cities.tsv").bufferedReader().lineSequence()) }
    val store = recordings(context)
    /** Built on first use. Creating players at launch cost seconds on a TV short of memory. */
    val radio by lazy { RadioPlayer(context).also { radioBuilt = true } }
    private var radioBuilt = false

    /** The station playing, without building the player just to ask. */
    val radioIfOn: RadioPlayer? get() = if (radioBuilt) radio else null
    val directory by lazy {
        RadioDirectory(context.assets.open("quran_radios.json").bufferedReader().use { it.readText() }, File(context.cacheDir, "radio"))
    }
    private val favouriteStore = Favourites(context)
    var favourites by mutableStateOf(favouriteStore.all())
        private set

    /** Plays a voice so it can be heard before it is chosen. */
    private val preview by lazy { ExoPlayer.Builder(context).build().also { previewBuilt = true } }
    private var previewBuilt = false
    var previewing by mutableStateOf<String?>(null)
        private set

    fun change(next: PrayerSettings) {
        settings = next
        SettingsStore.save(context, next)
    }

    fun change(next: Choices) {
        val voices = next.azan != choices.azan || next.fajrAzan != choices.fajrAzan || next.duaOn != choices.duaOn
        choices = next
        Choices.save(context, next)
        if (voices) keepRecordings()
    }

    /** The viewer accepted a place. The method follows the country unless they had already chosen one for it. */
    fun accept(place: Place) {
        val before = settings
        if (before == null) Schedule.startFresh(context)
        val method = if (before != null && before.place.country == place.country) before.method else suggestedMethod(place.country)
        change(before?.copy(place = place, method = method) ?: PrayerSettings(place))
        screen = Screen.HOME
    }

    fun keepRecordings() {
        backgroundScope.launch {
            store.sync(choices)
            recordingsVersion++
        }
    }

    fun toggleFavourite(station: Station) {
        favourites = favouriteStore.toggle(station)
    }

    fun preview(id: String, source: String) {
        if (previewing == id) return stopPreview()
        radioIfOn?.pause()
        previewing = id
        preview.setMediaItem(MediaItem.fromUri(if (source.startsWith("/")) "file://$source" else source))
        preview.prepare()
        preview.playWhenReady = true
    }

    fun stopPreview() {
        previewing = null
        if (previewBuilt) preview.stop()
    }

    fun release() {
        radioIfOn?.release()
        if (previewBuilt) preview.release()
    }
}
