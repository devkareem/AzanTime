package com.azantime.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azantime.tv.AppModel
import com.azantime.tv.Screen
import com.azantime.tv.radio.RadioDirectory
import com.azantime.tv.radio.RadioPlayer
import com.azantime.tv.radio.Station
import com.azantime.tv.radio.WorldFilter
import com.azantime.tv.text.ArabicText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration

private val TABS = listOf("المفضلة", "القرآن الكريم", "إذاعات العالم")

/** Remembered while the app is open, so coming back from a station returns to the same list. */
private var lastTab = 1
private var lastFilter: WorldFilter = WorldFilter.Arabic

@Composable
fun BoxScope.RadioScreen(m: AppModel) {
    var tab by remember { mutableIntStateOf(lastTab) }
    var filter by remember { mutableStateOf(lastFilter) }
    var quran by remember { mutableStateOf(m.directory.quran()) }
    var world by remember { mutableStateOf<List<Station>?>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var choosingCountry by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf<String?>(null) }
    var askingAddress by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { quran = withContext(Dispatchers.IO) { m.directory.refreshQuran() } }
    LaunchedEffect(tab, filter) {
        lastTab = tab
        lastFilter = filter
        if (tab != 2) return@LaunchedEffect
        loading = true
        world = withContext(Dispatchers.IO) { m.directory.world(filter) }
        loading = false
    }

    val stations = when (tab) {
        0 -> m.favourites
        1 -> quran
        else -> world.orEmpty()
    }
    Column(Modifier.fillMaxSize().padding(start = 96.dp, end = 96.dp, top = 60.dp), Arrangement.spacedBy(24.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Txt("الإذاعة", 72, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.3f)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Btn("بحث", rest = Ink.Panel) { searching = true }
                Btn("إضافة برابط", rest = Ink.Panel) { askingAddress = true }
                Btn("الرئيسية", rest = Ink.Panel) { m.screen = Screen.HOME }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            val firstTab = remember { FocusRequester() }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TABS.forEachIndexed { i, name ->
                    Press({ tab = i }, (if (i == tab) Modifier.focusRequester(firstTab) else Modifier).defaultMinSize(minHeight = 76.dp),
                        rest = if (i == tab) Ink.Chosen else Ink.Night, restInk = if (i == tab) Ink.Light else Ink.Muted, onFocus = { tab = i }) { ink ->
                        Txt(name, 34, Modifier.padding(horizontal = 36.dp), ink, if (i == tab) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
            LaunchedEffect(Unit) { firstTab.requestFocus() }
            if (tab == 2) Btn(filterName(filter), rest = Ink.Panel) { choosingCountry = true }
        }
        val message = when {
            tab == 2 && loading -> "جارٍ التحميل…"
            tab == 2 && world == null -> "تعذّر الوصول إلى دليل الإذاعات. تأكد من الإنترنت ثم حاول مرة أخرى."
            stations.isEmpty() && tab == 0 -> "لا توجد إذاعات مفضلة بعد. افتح إذاعة واضغط «إضافة إلى المفضلة»."
            stations.isEmpty() -> "لا توجد إذاعات مطابقة."
            else -> null
        }
        if (message != null) Txt(message, 36, color = Ink.Muted)
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.weight(1f).padding(bottom = if (m.radio.station != null) 196.dp else 40.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            itemsIndexed(stations) { _, station ->
                val on = m.radio.station?.url == station.url
                Press({ m.radio.play(station); m.screen = Screen.RADIO_PLAYING }, Modifier.height(168.dp),
                    rest = if (on) Ink.Chosen else Ink.Panel, align = Alignment.TopStart) { ink ->
                    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 22.dp), Arrangement.SpaceBetween) {
                        Txt(station.name, 36, color = ink, weight = FontWeight.SemiBold, lineHeight = 1.3f, maxLines = 1)
                        Txt(station.note, 28, color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
    NowPlayingBar(m)

    if (choosingCountry) {
        val options = listOf(Option("إذاعات عربية"), Option("كل العالم")) + RadioDirectory.COUNTRIES.map { Option(RadioDirectory.countryName(it)) }
        val selected = when (val f = filter) {
            WorldFilter.Arabic -> 0
            WorldFilter.Everywhere -> 1
            is WorldFilter.Country -> 2 + RadioDirectory.COUNTRIES.indexOf(f.code)
            is WorldFilter.Search -> -1
        }
        ChoiceDialog("إذاعات أي بلد؟", options, selected, m.choices.arabicDigits, { choosingCountry = false }) { i ->
            filter = when (i) {
                0 -> WorldFilter.Arabic
                1 -> WorldFilter.Everywhere
                else -> WorldFilter.Country(RadioDirectory.COUNTRIES[i - 2])
            }
            choosingCountry = false
        }
    }
    if (searching) {
        TextDialog("بحث عن إذاعة", "جزء من اسم الإذاعة", m.choices.arabicDigits, { searching = false }) {
            filter = WorldFilter.Search(it)
            tab = 2
            searching = false
        }
    }
    if (askingAddress) {
        TextDialog("رابط البث", "http://", m.choices.arabicDigits, { askingAddress = false }) {
            askingAddress = false
            if (it.startsWith("http://") || it.startsWith("https://")) adding = it
        }
    }
    adding?.let { url ->
        TextDialog("اسم الإذاعة", "الاسم الذي يظهر في المفضلة", m.choices.arabicDigits, { adding = null }) { name ->
            val station = Station(name, "أضفتها بنفسك", url)
            if (m.favourites.none { it.url == url }) m.toggleFavourite(station)
            adding = null
            m.radio.play(station)
            m.screen = Screen.RADIO_PLAYING
        }
    }
}

private fun filterName(filter: WorldFilter) = when (filter) {
    WorldFilter.Arabic -> "إذاعات عربية"
    WorldFilter.Everywhere -> "كل العالم"
    is WorldFilter.Country -> RadioDirectory.countryName(filter.code)
    is WorldFilter.Search -> "بحث: ${filter.text}"
}

fun statusText(status: RadioPlayer.Status) = when (status) {
    RadioPlayer.Status.PLAYING -> "بث مباشر"
    RadioPlayer.Status.CONNECTING -> "جارٍ الاتصال…"
    RadioPlayer.Status.UNAVAILABLE -> "الإذاعة غير متاحة الآن"
    RadioPlayer.Status.IDLE -> "متوقفة"
}

@Composable
private fun BoxScope.NowPlayingBar(m: AppModel) {
    val station = m.radio.station ?: return
    Row(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(180.dp).background(Ink.Deep).padding(start = 96.dp, end = 96.dp, bottom = 24.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
            Dot(if (m.radio.status == RadioPlayer.Status.PLAYING) Ink.Sun else Ink.Line)
            Column {
                Txt(station.name, 38, weight = FontWeight.SemiBold, maxLines = 1)
                Txt(listOf(station.note, statusText(m.radio.status)).filter { it.isNotEmpty() }.joinToString("، "), 30, color = Ink.Muted, maxLines = 1)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Btn("ملء الشاشة") { m.screen = Screen.RADIO_PLAYING }
            Btn("إيقاف") { m.radio.stop() }
        }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(22.dp).clip(CircleShape).background(color))

@Composable
fun BoxScope.RadioPlayingScreen(m: AppModel) {
    val station = m.radio.station
    if (station == null) {
        LaunchedEffect(Unit) { m.screen = Screen.RADIO }
        return
    }
    val mood = Moods.Sea
    PhotoBackground(m.choices.quranBackdrop, mood, m.choices.photoSeconds, sideScrim(mood))
    Column(Modifier.align(Alignment.TopStart).padding(start = 96.dp, top = 170.dp).width(1400.dp), Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(if (m.radio.status == RadioPlayer.Status.PLAYING) Ink.Sun else Ink.Line)
            Txt(statusText(m.radio.status), 44, weight = FontWeight.Medium, color = if (m.radio.status == RadioPlayer.Status.UNAVAILABLE) Ink.Sun else Ink.Light)
        }
        Txt(station.name, if (station.name.length > 22) 110 else 150, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.35f, maxLines = 2)
        Txt(station.note, 52)
    }
    val favourite = m.favourites.any { it.url == station.url }
    val settings = m.settings
    val now by rememberNow()
    Foot(mood, "إيقاف", { m.radio.stop(); m.screen = Screen.RADIO }, second = "القنوات" to { m.screen = Screen.RADIO },
        third = { Btn(if (favourite) "إزالة من المفضلة" else "إضافة إلى المفضلة", rest = mood.track) { m.toggleFavourite(station) } }) {
        if (settings != null) {
            val next = remember(now.epochSecond / 10, settings) { nextPrayer(now, settings) }
            Txt("${ArabicText.name(next.prayer)} ${ArabicText.until(Duration.between(now, next.at))}", 38, weight = FontWeight.SemiBold)
        }
        Txt("تتوقف الإذاعة عند الأذان ثم تعود بعد الدعاء", 30, color = mood.soft)
    }
}
