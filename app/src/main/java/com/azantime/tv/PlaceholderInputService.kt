package com.azantime.tv

import android.media.tv.TvInputService

/** A TV input with no channels. It exists only so that TCL's boot manager lets the app start after a power cut. */
class PlaceholderInputService : TvInputService() {
    override fun onCreateSession(inputId: String): Session? = null
}
