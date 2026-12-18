package com.azantime.tv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azantime.tv.AppModel
import com.azantime.tv.History
import com.azantime.tv.Outcome
import com.azantime.tv.Schedule
import com.azantime.tv.Screen
import com.azantime.tv.prayer.Event
import com.azantime.tv.prayer.NextEvent
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerCalculator
import com.azantime.tv.prayer.PrayerDay
import com.azantime.tv.prayer.PrayerSettings
import com.azantime.tv.prayer.SunPath
import com.azantime.tv.radio.RadioPlayer
import com.azantime.tv.text.ArabicText
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import kotlin.math.min

@Composable
fun rememberNow(): State<Instant> = produceState(Instant.now()) {
    while (true) {
        value = Instant.now()
        delay(1000)
    }
}

/** The next of the five prayers, whether or not its azan is switched on. */
fun nextPrayer(now: Instant, settings: PrayerSettings): Event.Azan =
    NextEvent.after(now.plus(NextEvent.TOO_LATE), settings.copy(enabled = Prayer.entries.toSet(), kahf = null)) as Event.Azan

@Composable
fun BoxScope.HomeScreen(m: AppModel) {
    val settings = m.settings ?: return
    val context = LocalContext.current
    val now by rememberNow()
    val zone = settings.place.zone
    val today = now.atZone(zone).toLocalDate()
    val day = remember(today, settings) { PrayerCalculator.day(today, settings) }
    val next = remember(now.epochSecond / 10, settings) { nextPrayer(now, settings) }
    val minute = now.epochSecond / 60

    SunCurve(day, settings, now, next, minute)

    Row(Modifier.fillMaxWidth().padding(start = 96.dp, end = 96.dp, top = 60.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Txt(settings.place.city, 38, weight = FontWeight.SemiBold)
            Txt(ArabicText.fullDate(today), 32, color = Ink.Muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(ArabicText.time(now, zone), 52, weight = FontWeight.SemiBold)
            val first = remember { FocusRequester() }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Btn("الإذاعة", Modifier.focusRequester(first)) { m.screen = Screen.RADIO }
                Btn("الإعدادات") { m.screen = Screen.SETTINGS }
            }
            LaunchedEffect(Unit) { first.requestFocus() }
        }
    }

    Column(Modifier.align(Alignment.TopStart).padding(start = 96.dp, top = 196.dp).width(760.dp)) {
        Txt(ArabicText.name(next.prayer), 136, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.25f)
        Txt(ArabicText.until(Duration.between(now, next.at)), 56, color = Ink.Sun, weight = FontWeight.Medium)
    }

    Column(Modifier.align(Alignment.TopEnd).padding(end = 96.dp, top = 224.dp).width(640.dp), Arrangement.spacedBy(6.dp), Alignment.End) {
        val kahf = remember(minute, settings) {
            NextEvent.after(now, settings.copy(enabled = emptySet()), Schedule.playedIds(context).toSet()) as? Event.Kahf
        }
        if (kahf != null) {
            Txt("سورة الكهف", 32, color = Ink.Muted)
            Txt(kahfWhen(kahf, now, settings), 40, weight = FontWeight.SemiBold, align = TextAlign.End)
        }
        val problem = remember(minute) { History.lastProblem(History.read(context), now.toEpochMilli()) }
        if (problem != null) {
            Txt(problemText(problem.id, problem.outcome), 30, Modifier.padding(top = 10.dp), Ink.Sun, align = TextAlign.End)
        }
        val station = m.radioIfOn?.station
        if (station != null && m.radioIfOn?.status == RadioPlayer.Status.PLAYING) {
            Txt("يُبث الآن: ${station.name}", 30, Modifier.padding(top = 10.dp), Ink.Muted, align = TextAlign.End, maxLines = 1)
        }
    }
}

private fun kahfWhen(kahf: Event.Kahf, now: Instant, settings: PrayerSettings): String {
    val zone = settings.place.zone
    val date = kahf.at.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    val day = when (date) {
        today -> "اليوم"
        today.plusDays(1) -> "غدًا ${ArabicText.weekday(date)}"
        else -> ArabicText.weekday(date)
    }
    return "$day، ${ArabicText.time(kahf.at, zone)}"
}

fun problemText(id: String, outcome: Outcome): String {
    val what = NextEvent.prayerOf(id)?.let { "أذان ${ArabicText.name(it)}" } ?: "سورة الكهف"
    return when (outcome) {
        Outcome.NO_SOUND -> "ظهر $what بلا صوت"
        Outcome.NO_INTERNET -> "لم تُشغَّل $what لانقطاع الإنترنت"
        else -> "لم يُشغَّل $what في وقته"
    }
}

/**
 * The sun's path through today, with each prayer marked where the sun then stands. The day runs from right to left.
 * Drawn in real design pixels, so the labels beside it can be placed against the same numbers.
 */
@Composable
private fun BoxScope.SunCurve(day: PrayerDay, settings: PrayerSettings, now: Instant, next: Event.Azan, minute: Long) {
    val place = settings.place
    val start = day[Prayer.FAJR].minusSeconds(EDGE_SECONDS)
    val end = day[Prayer.ISHA].plusSeconds(EDGE_SECONDS)
    val span = Duration.between(start, end).seconds.toDouble()
    fun altitude(at: Instant) = SunPath.altitude(at, place.latitude, place.longitude)
    val peak = remember(day) { altitude(day[Prayer.DHUHR]).coerceAtLeast(1.0) }
    val scale = min(DEGREE_PX, MAX_RISE / peak)
    fun x(at: Instant) = (RIGHT - Duration.between(start, at).seconds / span * (RIGHT - LEFT)).toFloat()
    fun y(at: Instant) = (HORIZON - altitude(at) * scale).toFloat().coerceAtMost(1060f)

    val points = remember(day, minute) {
        (0..STEPS).map { start.plusSeconds((span * it / STEPS).toLong()) }.map { Triple(it, x(it), y(it)) }
    }
    Canvas(Modifier.fillMaxSize()) {
        fun px(v: Float) = v.dp.toPx()
        drawRect(Ink.Deep, Offset(0f, px(HORIZON)), Size(size.width, size.height - px(HORIZON)))
        fun path(part: List<Triple<Instant, Float, Float>>) = Path().apply {
            part.forEachIndexed { i, (_, px, py) -> if (i == 0) moveTo(px(px), px(py)) else lineTo(px(px), px(py)) }
        }
        val split = points.indexOfLast { it.first <= now }
        if (split > 0) drawPath(path(points.take(split + 1)), Ink.Light, style = Stroke(px(5f)))
        if (split < points.lastIndex) {
            drawPath(
                path(points.drop(split.coerceAtLeast(0))), Ink.Ahead,
                style = Stroke(px(5f), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px(4f), px(14f)))),
            )
        }
        drawLine(Ink.Line, Offset(0f, px(HORIZON)), Offset(size.width, px(HORIZON)), px(3f))
        Prayer.entries.forEach { prayer ->
            val at = day[prayer]
            val centre = Offset(px(x(at)), px(y(at)))
            drawCircle(Ink.Night, px(11f), centre)
            drawCircle(if (prayer == next.prayer && next.date == day.date) Ink.Sun else Ink.Light, px(11f), centre, style = Stroke(px(5f)))
        }
        if (now in start..end) drawCircle(Ink.Sun, px(36f), Offset(px(x(now)), px(y(now))))
    }
    // Each label sits where the curve leaves room: beside the dawn and night points, above the daytime ones.
    Prayer.entries.forEach { prayer ->
        val at = day[prayer]
        val (cx, top) = when (prayer) {
            Prayer.FAJR -> x(at) - 128 to 846f
            Prayer.DHUHR -> x(at) to y(at) - 136
            Prayer.ASR -> x(at) - 128 to y(at) - 112
            Prayer.MAGHRIB -> x(at) - 140 to 668f
            Prayer.ISHA -> x(at) + 140 to 862f
        }
        val color = when {
            prayer == next.prayer && next.date == day.date -> Ink.Sun
            at < now -> Ink.Muted
            else -> Ink.Light
        }
        // Measured from the left edge like the drawing, whatever the reading direction.
        Column(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset((cx - 130).dp, top.dp).width(260.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(ArabicText.name(prayer), 34, color = color, weight = FontWeight.Medium)
            Txt(ArabicText.time(at, place.zone), 44, color = color, weight = FontWeight.SemiBold, lineHeight = 1.2f)
        }
    }
}

private const val HORIZON = 800f
private const val LEFT = 96f
private const val RIGHT = 1824f
private const val DEGREE_PX = 5.2
private const val MAX_RISE = 236.0
private const val STEPS = 180
private const val EDGE_SECONDS = 4_700L
