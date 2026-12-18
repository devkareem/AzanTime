package com.azantime.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azantime.tv.AppModel
import com.azantime.tv.Screen
import com.azantime.tv.location.Cities
import com.azantime.tv.location.LocationFinder
import com.azantime.tv.prayer.Place
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerCalculator
import com.azantime.tv.prayer.PrayerSettings
import com.azantime.tv.text.ArabicText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

private const val LOOKUP_TRIES = 3
private const val LOOKUP_PATIENCE_MS = 8_000L

/** Finds the home's city, shows today's prayers for it, and waits for the viewer to agree or choose another. */
@Composable
fun BoxScope.SetupScreen(m: AppModel) {
    var found by remember { mutableStateOf<Place?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        found = null
        // A home connection can drop for a moment, so one failure is not taken as the answer.
        repeat(LOOKUP_TRIES) {
            // A lookup on a broken connection can hang far longer than anyone should wait at a first screen.
            found = withTimeoutOrNull(LOOKUP_PATIENCE_MS) { async(Dispatchers.IO) { LocationFinder(m.cities).find() }.await() }
            if (found != null) return@LaunchedEffect
            delay(2000)
        }
        failed = true
    }
    Column(Modifier.align(Alignment.Center).width(1400.dp), Arrangement.spacedBy(28.dp)) {
        Txt("مواقيت الصلاة", 110, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.3f)
        val place = found
        when {
            place != null -> {
                Txt("موقعك حسب اتصال الإنترنت", 36, color = Ink.Muted)
                Txt(place.city, 76, weight = FontWeight.SemiBold)
                val day = remember(place) { PrayerCalculator.day(LocalDate.now(place.zone), PrayerSettings(place)) }
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.SpaceBetween) {
                    Prayer.entries.forEach { prayer ->
                        Column {
                            Txt(ArabicText.name(prayer), 34, color = Ink.Muted)
                            Txt(ArabicText.time(day[prayer], place.zone), 48, weight = FontWeight.SemiBold)
                        }
                    }
                }
                val yes = remember { FocusRequester() }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Btn("هذا موقعي", Modifier.focusRequester(yes)) { m.accept(place) }
                    Btn("اختيار مدينة أخرى", rest = Ink.Panel) { m.screen = Screen.CITIES }
                }
                LaunchedEffect(place) { yes.requestFocus() }
            }
            failed -> {
                Txt("تعذّر تحديد موقعك. تأكد من اتصال التلفاز بالإنترنت، أو اختر مدينتك.", 40)
                val retry = remember { FocusRequester() }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Btn("إعادة المحاولة", Modifier.focusRequester(retry)) { attempt++ }
                    Btn("اختيار المدينة", rest = Ink.Panel) { m.screen = Screen.CITIES }
                }
                LaunchedEffect(Unit) { retry.requestFocus() }
            }
            else -> {
                Txt("جارٍ تحديد موقعك…", 44, color = Ink.Muted)
                val choose = remember { FocusRequester() }
                Btn("اختيار المدينة بنفسي", Modifier.focusRequester(choose), rest = Ink.Panel) { m.screen = Screen.CITIES }
                LaunchedEffect(Unit) { choose.requestFocus() }
            }
        }
    }
}

private const val LISTED = 150

/** Every built-in city, nearest first, narrowed by typing part of a name in Arabic or English. */
@Composable
fun BoxScope.CityScreen(m: AppModel) {
    var query by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    val here = m.settings?.place
    val cities = remember(query) {
        val matches = m.cities.all.filter { query.isBlank() || query in it.arabic || it.english.contains(query, ignoreCase = true) }
        val ordered = if (here != null) matches.sortedBy { Cities.distanceKm(it.place, here.latitude, here.longitude) }
        else matches.sortedWith(compareBy({ it.arabic.isEmpty() }, { it.arabic.ifEmpty { it.english } }))
        ordered.take(LISTED)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 96.dp, vertical = 60.dp), Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Txt("اختيار المدينة", 72, font = Kufi, weight = FontWeight.SemiBold, lineHeight = 1.3f)
            val search = remember { FocusRequester() }
            Btn(if (query.isBlank()) "بحث باسم المدينة" else "بحث: $query", Modifier.focusRequester(search)) { typing = true }
            LaunchedEffect(Unit) { search.requestFocus() }
        }
        if (cities.isEmpty()) Txt("لا توجد مدينة بهذا الاسم.", 36, color = Ink.Muted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(cities) { _, city ->
                val country = com.azantime.tv.radio.RadioDirectory.countryName(city.place.country)
                Line(city.arabic.ifEmpty { city.english }, note = if (city.arabic.isEmpty()) null else city.english, value = country) {
                    m.accept(city.place)
                }
            }
        }
    }
    if (typing) {
        TextDialog("اسم المدينة", "بالعربية أو الإنجليزية", m.choices.arabicDigits, { typing = false }) {
            query = it
            typing = false
        }
    }
}
