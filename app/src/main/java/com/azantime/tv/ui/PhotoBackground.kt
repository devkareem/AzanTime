package com.azantime.tv.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.azantime.tv.Backdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** The photos inside the app. Each is 1920 by 1080, so only the one showing and the next are ever in memory. */
object Photos {
    data class Credit(val file: String, val title: String, val author: String, val license: String)

    fun files(context: Context, backdrop: Backdrop): List<String> {
        val prefix = when (backdrop) {
            Backdrop.MOSQUES -> "mosque_"
            Backdrop.NATURE -> "nature_"
            Backdrop.PLAIN -> return emptyList()
        }
        return context.assets.list(FOLDER).orEmpty().filter { it.startsWith(prefix) }.sorted()
    }

    fun load(context: Context, file: String): ImageBitmap =
        context.assets.open("$FOLDER/$file").use { BitmapFactory.decodeStream(it) }.asImageBitmap()

    fun credits(context: Context): List<Credit> {
        val list = JSONArray(context.assets.open("$FOLDER/credits.json").bufferedReader().use { it.readText() })
        return (0 until list.length()).map { list.getJSONObject(it) }
            .map { Credit(it.getString("file"), it.getString("title"), it.getString("author"), it.getString("license")) }
    }

    /** A different opening photo each time, so two azans in a row do not begin alike. */
    fun nextStart(context: Context, backdrop: Backdrop, count: Int): Int {
        val prefs = context.getSharedPreferences("photos", Context.MODE_PRIVATE)
        val start = (prefs.getInt(backdrop.name, -1) + 1) % count.coerceAtLeast(1)
        prefs.edit().putInt(backdrop.name, start).apply()
        return start
    }

    private const val FOLDER = "photos"
    const val BLEND_MS = 2_000
}

/**
 * Full-screen photos that blend from one to the next, under a darkening layer that keeps the words readable.
 * [scrim] sits between photo and text and never changes with the photo.
 */
@Composable
fun PhotoBackground(backdrop: Backdrop, mood: Mood, seconds: Int, scrim: Brush) {
    val context = LocalContext.current
    val files = remember(backdrop) { Photos.files(context, backdrop) }
    Box(Modifier.fillMaxSize().background(mood.plain)) {
        if (files.isEmpty()) return@Box
        var photo by remember(backdrop) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(backdrop, seconds) {
            var index = Photos.nextStart(context, backdrop, files.size)
            while (true) {
                photo = withContext(Dispatchers.IO) { Photos.load(context, files[index]) }
                delay(seconds * 1000L)
                index = (index + 1) % files.size
            }
        }
        Crossfade(photo, Modifier.fillMaxSize(), tween(Photos.BLEND_MS), label = "photo") { shown ->
            if (shown != null) Image(shown, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(scrim))
    }
}
