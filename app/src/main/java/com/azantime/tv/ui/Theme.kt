package com.azantime.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azantime.tv.R
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.text.ArabicText

object Ink {
    val Night = Color(0xFF0E1730)
    val Deep = Color(0xFF0A1124)
    val Panel = Color(0xFF18233F)
    val Chosen = Color(0xFF2A3A66)
    val Line = Color(0xFF3A4A73)
    val Ahead = Color(0xFF6577AB)
    val Light = Color(0xFFF4F1E8)
    val Muted = Color(0xFFB4BEDA)
    val Sun = Color(0xFFF5B83D)
    val Good = Color(0xFF9ED8B4)
}

/** The colours of one kind of full-screen playback: over photos, under the controls, and with no photos at all. */
data class Mood(val scrim: Color, val foot: Color, val plain: Color, val soft: Color, val track: Color)

object Moods {
    val Maghrib = Mood(Color(0xFF240911), Color(0xFF3F1420), Color(0xFF6E2430), Color(0xFFF6D9C4), Color(0xFF7A3A45))
    val Sea = Mood(Color(0xFF051C28), Color(0xFF07303F), Color(0xFF0B4A63), Color(0xFFCFE6EE), Color(0xFF2F6579))

    /** Each prayer takes the colour of its sky. A test looks like Maghrib. */
    fun of(prayer: Prayer?): Mood = when (prayer) {
        Prayer.FAJR -> Mood(Color(0xFF0E122E), Color(0xFF141A40), Color(0xFF1B2350), Color(0xFFD5DAF6), Color(0xFF3A4580))
        Prayer.DHUHR -> Mood(Color(0xFF082236), Color(0xFF0B3A56), Color(0xFF0F4C75), Color(0xFFCFE4F3), Color(0xFF2F6B91))
        Prayer.ASR -> Mood(Color(0xFF2E1C08), Color(0xFF543412), Color(0xFF7A4A1E), Color(0xFFF6E3C8), Color(0xFF8A6332))
        Prayer.ISHA -> Mood(Color(0xFF090C22), Color(0xFF10163A), Color(0xFF141B3D), Color(0xFFD3D8F2), Color(0xFF364074))
        Prayer.MAGHRIB, null -> Maghrib
    }
}

@OptIn(ExperimentalTextApi::class)
val Kufi = FontFamily(
    Font(R.font.reem_kufi, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)
val Plex = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_medium, FontWeight.Medium),
    Font(R.font.plex_arabic_semibold, FontWeight.SemiBold),
)
val Amiri = FontFamily(Font(R.font.amiri))

val LocalArabicDigits = compositionLocalOf { false }

/**
 * The 1920 by 1080 canvas the screens were designed on. Inside it one dp is one design pixel on any TV, so sizes are
 * the design's own numbers, and the TV's display and font settings cannot break a layout.
 */
@Composable
fun Stage(arabicDigits: Boolean, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Ink.Night)) {
        val scale = constraints.maxWidth / DESIGN_WIDTH
        CompositionLocalProvider(
            LocalDensity provides Density(scale, 1f),
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalArabicDigits provides arabicDigits,
        ) {
            Box(Modifier.size(DESIGN_WIDTH.dp, 1080.dp), content = content)
        }
    }
}

private const val DESIGN_WIDTH = 1920f

@Composable
fun Txt(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = Ink.Light,
    weight: FontWeight = FontWeight.Normal,
    font: FontFamily = Plex,
    lineHeight: Float = 1.4f,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = ArabicText.digits(text, LocalArabicDigits.current),
        modifier = modifier,
        style = TextStyle(
            color = color, fontSize = size.sp, fontWeight = weight, fontFamily = font,
            lineHeight = (size * lineHeight).sp, textAlign = align ?: TextAlign.Unspecified,
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
