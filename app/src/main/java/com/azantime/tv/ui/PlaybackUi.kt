package com.azantime.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azantime.tv.Backdrop
import com.azantime.tv.PlaybackActivity
import com.azantime.tv.audio.Catalog
import com.azantime.tv.audio.Kind
import com.azantime.tv.audio.RecordingStore
import com.azantime.tv.audio.Step
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.text.ArabicText
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

const val DUA_TEXT = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ"
const val KAHF_OPENING = "ٱلْحَمْدُ لِلَّهِ ٱلَّذِىٓ أَنزَلَ عَلَىٰ عَبْدِهِ ٱلْكِتَٰبَ وَلَمْ يَجْعَل لَّهُۥ عِوَجَا"

@Composable
fun PlaybackUi(a: PlaybackActivity) = Stage(a.choices.arabicDigits) {
    val zone = a.settings?.place?.zone ?: ZoneId.systemDefault()
    val progress = if (a.durationMs > 0) a.positionMs.toFloat() / a.durationMs else 0f
    when (val step = a.step) {
        is Step.Azan -> AzanScreen(
            step.prayer, a.azanAt, zone, a.settings?.place?.city, voiceName(step.prayer, a),
            a.choices.duaOn, a.choices.azanBackdrop, a.choices.photoSeconds, progress, a::stopStep,
        )
        Step.Dua -> DuaScreen(a.choices.azanBackdrop, a.choices.photoSeconds, Moods.of(lastPrayer(a)), progress, a::stopStep)
        is Step.Kahf -> KahfScreen(
            ArabicText.weekday(Instant.now().atZone(zone).toLocalDate()) + " " + ArabicText.hijri(Instant.now().atZone(zone).toLocalDate(), withYear = false),
            a.reciter.name, a.positionMs, a.durationMs, a.paused, a.waitingForNetwork,
            a.choices.quranBackdrop, a.choices.photoSeconds, a::togglePause, a::stopStep,
        )
        null -> Unit
    }
}

private fun lastPrayer(a: PlaybackActivity): Prayer? = a.settings?.let { settings ->
    Prayer.entries.lastOrNull { prayer ->
        com.azantime.tv.prayer.PrayerCalculator.day(a.azanAt.atZone(settings.place.zone).toLocalDate(), settings)[prayer] <= a.azanAt.plusSeconds(60)
    }
}

private fun voiceName(prayer: Prayer?, a: PlaybackActivity): String {
    val (kind, id) = if (prayer == Prayer.FAJR) Kind.FAJR to a.choices.fajrAzan else Kind.AZAN to a.choices.azan
    val name = RecordingStore.list(kind).firstOrNull { it.id == id }?.name ?: id.substringAfter(':').substringBeforeLast('.')
    return if (RecordingStore.isCustom(id)) name else "أذان $name"
}

@Composable
fun BoxScope.AzanScreen(
    prayer: Prayer?, at: Instant, zone: ZoneId, city: String?, voice: String, duaFollows: Boolean,
    backdrop: Backdrop, seconds: Int, progress: Float, onStop: () -> Unit,
) {
    val mood = Moods.of(prayer)
    PhotoBackground(backdrop, mood, seconds, sideScrim(mood))
    Column(Modifier.align(Alignment.TopStart).padding(start = 96.dp, top = 150.dp).width(1000.dp), Arrangement.spacedBy(8.dp)) {
        Txt(if (prayer == null) "اختبار الأذان" else "حان الآن وقت صلاة", 52, weight = FontWeight.Medium)
        Txt(prayer?.let(ArabicText::name) ?: "الأذان", 250, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.3f)
        Txt(ArabicText.time(at, zone) + (city?.let { " في $it" } ?: ""), 52)
    }
    Foot(mood, "إيقاف الأذان", onStop) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Txt(voice, 38, weight = FontWeight.SemiBold)
            if (duaFollows) Txt("يليه الدعاء", 32, color = mood.soft)
        }
        ProgressLine(progress, mood.track)
    }
}

@Composable
fun BoxScope.DuaScreen(backdrop: Backdrop, seconds: Int, mood: Mood, progress: Float, onStop: () -> Unit) {
    PhotoBackground(backdrop, mood, seconds, SolidColor(mood.scrim.copy(alpha = Legibility.FULL)))
    Column(Modifier.padding(start = 96.dp, end = 96.dp, top = 84.dp), Arrangement.spacedBy(20.dp)) {
        Txt("الدعاء بعد الأذان", 44, color = mood.soft, weight = FontWeight.Medium)
        Txt(DUA_TEXT, 112, font = Amiri, lineHeight = 1.7f)
    }
    Foot(mood, "إنهاء", onStop) {
        Txt("رواه البخاري", 32, color = mood.soft)
        ProgressLine(progress, mood.track)
    }
}

@Composable
fun BoxScope.KahfScreen(
    date: String, reciter: String, positionMs: Long, durationMs: Long, paused: Boolean, waiting: Boolean,
    backdrop: Backdrop, seconds: Int, onPause: () -> Unit, onStop: () -> Unit,
) {
    val mood = Moods.Sea
    PhotoBackground(backdrop, mood, seconds, sideScrim(mood, Legibility.VERSE))
    Column(Modifier.align(Alignment.TopStart).padding(start = 96.dp, top = 84.dp).width(1300.dp), Arrangement.spacedBy(4.dp)) {
        Txt(date, 44, color = mood.soft, weight = FontWeight.Medium)
        Txt("سورة الكهف", 170, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.3f)
    }
    Txt(KAHF_OPENING, 76, Modifier.absoluteOffset(y = 440.dp).padding(horizontal = 96.dp), font = Amiri, lineHeight = 1.9f)
    Foot(mood, if (paused) "متابعة" else "إيقاف مؤقت", onPause, second = "إنهاء" to onStop) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Txt(reciter, 38, weight = FontWeight.SemiBold)
            if (durationMs > 0) Txt("${ArabicText.position(positionMs)} من ${ArabicText.position(durationMs)}", 32)
        }
        ProgressLine(if (durationMs > 0) positionMs.toFloat() / durationMs else 0f, mood.track)
        Txt(
            if (waiting) "في انتظار الاتصال بالإنترنت، وستبدأ التلاوة تلقائيًا" else "إذا حان الأذان تتوقف التلاوة ثم تُستأنف بعد الدعاء",
            30, color = if (waiting) Ink.Sun else mood.soft,
        )
    }
}

/** Darkest on the side the words are on, so the photo shows through on the other. */
fun sideScrim(mood: Mood, side: Legibility.Side = Legibility.HEADLINE): Brush = Brush.horizontalGradient(
    0f to mood.scrim.copy(alpha = side.far), Legibility.MIDDLE to mood.scrim.copy(alpha = side.middle), 1f to mood.scrim.copy(alpha = side.near),
)

/** The band of controls along the bottom. The first button holds the remote's focus. */
@Composable
fun BoxScope.Foot(
    mood: Mood, button: String, onButton: () -> Unit, second: Pair<String, () -> Unit>? = null,
    third: (@Composable RowScope.() -> Unit)? = null, content: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    Row(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(240.dp).background(mood.foot.copy(alpha = 0.94f))
            .padding(start = 96.dp, end = 96.dp, bottom = 44.dp),
        Arrangement.spacedBy(80.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(18.dp)) { content() }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Btn(button, Modifier.focusRequester(focus), rest = mood.track, onClick = onButton)
            third?.invoke(this)
            if (second != null) Btn(second.first, rest = mood.track, onClick = second.second)
        }
    }
    // Asked again after the screen has settled: when one step replaces another, the old button leaving can take the
    // focus with it.
    LaunchedEffect(button) {
        repeat(4) {
            focus.requestFocus()
            delay(200)
        }
    }
}
