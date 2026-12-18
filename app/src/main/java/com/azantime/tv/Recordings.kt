package com.azantime.tv

import android.content.Context
import com.azantime.tv.audio.RecordingStore
import java.io.File

/** The one folder of recordings kept on this TV. */
fun recordings(context: Context) = RecordingStore(File(context.filesDir, "recordings"))
