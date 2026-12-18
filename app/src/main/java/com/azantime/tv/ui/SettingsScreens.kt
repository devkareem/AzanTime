package com.azantime.tv.ui

import android.Manifest
import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azantime.tv.AlarmScheduler
import com.azantime.tv.AppModel
import com.azantime.tv.AzanTrigger
import com.azantime.tv.Backdrop
import com.azantime.tv.ClockGuard
import com.azantime.tv.History
import com.azantime.tv.KeeperService
import com.azantime.tv.Outcome
import com.azantime.tv.Screen
import com.azantime.tv.audio.Catalog
import com.azantime.tv.audio.Kind
import com.azantime.tv.audio.Recording
import com.azantime.tv.audio.RecordingStore
import com.azantime.tv.prayer.KahfTime
import com.azantime.tv.prayer.NextEvent
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerCalculator
import com.azantime.tv.prayer.PrayerSettings
import com.azantime.tv.text.ArabicText
import com.batoulapps.adhan2.CalculationMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private val SECTIONS = listOf("الأذان والدعاء", "الصلوات والصوت", "سورة الكهف", "الخلفيات", "الموقع والحساب", "الجاهزية")

/** Remembered while the app is open, so returning from a test or the city list comes back to the same section. */
private var lastSection = 0

@Composable
fun BoxScope.SettingsScreen(m: AppModel) {
    var section by remember { mutableIntStateOf(lastSection) }
    val settings = m.settings ?: return
    DisposableEffect(Unit) { onDispose { m.stopPreview() } }
    Row(Modifier.fillMaxSize().padding(horizontal = 96.dp, vertical = 60.dp), Arrangement.spacedBy(80.dp)) {
        Column(Modifier.width(400.dp).fillMaxHeight(), Arrangement.spacedBy(12.dp)) {
            Txt("الإعدادات", 60, Modifier.padding(bottom = 24.dp), font = Kufi, weight = FontWeight.SemiBold)
            val first = remember { FocusRequester() }
            SECTIONS.forEachIndexed { i, name ->
                // Moving onto a section shows it at once; there is nothing to press.
                Press({ section = i }, (if (i == lastSection) Modifier.focusRequester(first) else Modifier).fillMaxWidth().defaultMinSize(minHeight = 84.dp),
                    rest = if (i == section) Ink.Chosen else Ink.Night, restInk = if (i == section) Ink.Light else Ink.Muted,
                    onFocus = { section = i; lastSection = i; m.stopPreview() }, align = Alignment.CenterStart) { ink ->
                    Txt(name, 36, Modifier.padding(horizontal = 32.dp), ink, if (i == section) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            LaunchedEffect(Unit) { first.requestFocus() }
            Spacer(Modifier.weight(1f))
            Press({ m.screen = Screen.HOME }, Modifier.fillMaxWidth().defaultMinSize(minHeight = 84.dp), rest = Ink.Night, restInk = Ink.Muted, align = Alignment.CenterStart) { ink ->
                Txt("العودة إلى الرئيسية", 34, Modifier.padding(horizontal = 32.dp), ink)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            when (section) {
                0 -> AzanSection(m)
                1 -> PrayersSection(m, settings)
                2 -> KahfSection(m, settings)
                3 -> BackdropSection(m)
                4 -> LocationSection(m, settings)
                else -> ReadySection(m)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------- azan

@Composable
private fun AzanSection(m: AppModel) {
    val context = LocalContext.current
    var pickingFajr by remember { mutableStateOf(false) }
    var usbFiles by remember { mutableStateOf<List<UsbAudio>?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    val customs = remember(m.recordingsVersion) { m.store.customs() }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) usbFiles = findAudio(context) else note = "لم يُسمح بقراءة الملفات الصوتية."
    }

    Heading("صوت الأذان")
    (Catalog.AZANS + customs).forEach { voice ->
        val chosen = m.choices.azan == voice.id
        Line(
            voice.name, ticked = chosen, chosen = chosen,
            value = when {
                m.previewing == voice.id -> "إيقاف الاستماع"
                chosen -> "المختار"
                else -> "استماع"
            },
        ) {
            // Pressing a voice chooses it and plays it. Pressing it again stops the sound.
            if (!chosen) m.change(m.choices.copy(azan = voice.id))
            m.preview(voice.id, if (RecordingStore.isCustom(voice.id)) voice.url else m.store.source(Kind.AZAN, voice.id).takeIf { m.store.isKept(Kind.AZAN, voice.id) } ?: voice.url)
        }
    }
    SubHeading("الفجر والدعاء")
    Line("أذان الفجر", note = "فيه «الصلاة خير من النوم»", value = Catalog.FAJR_AZANS.firstOrNull { it.id == m.choices.fajrAzan }?.name) { pickingFajr = true }
    Switch("الدعاء بعد الأذان", m.choices.duaOn) { m.change(m.choices.copy(duaOn = it)) }
    Line("إضافة تسجيل من USB", note = note, value = "اختيار ملف") {
        note = null
        askPermission.launch(Manifest.permission.READ_MEDIA_AUDIO)
    }
    if (customs.isNotEmpty()) Txt("التسجيلات المضافة تبقى على التلفاز بعد نزع وحدة USB.", 30, color = Ink.Muted)

    if (pickingFajr) {
        ChoiceDialog("أذان الفجر", Catalog.FAJR_AZANS.map { Option(it.name) }, Catalog.FAJR_AZANS.indexOfFirst { it.id == m.choices.fajrAzan }, m.choices.arabicDigits, { pickingFajr = false }) {
            m.change(m.choices.copy(fajrAzan = Catalog.FAJR_AZANS[it].id))
            pickingFajr = false
        }
    }
    usbFiles?.let { files ->
        if (files.isEmpty()) {
            note = "لا توجد ملفات صوتية. أدخل وحدة USB فيها ملف MP3 ثم حاول مرة أخرى."
            usbFiles = null
        } else {
            ChoiceDialog("اختر التسجيل", files.map { Option(it.name, it.volume) }, -1, m.choices.arabicDigits, { usbFiles = null }) { i ->
                val file = files[i]
                usbFiles = null
                try {
                    val id = m.store.import(file.name) { to ->
                        context.contentResolver.openInputStream(file.uri)!!.use { input -> to.outputStream().use { input.copyTo(it) } }
                    }
                    m.change(m.choices.copy(azan = id))
                    m.keepRecordings()
                    note = "أُضيف «${file.name}» واختير صوتًا للأذان."
                } catch (_: java.io.IOException) {
                    note = "تعذّرت قراءة الملف."
                } catch (_: SecurityException) {
                    note = "تعذّرت قراءة الملف."
                }
            }
        }
    }
}

private class UsbAudio(val name: String, val volume: String, val uri: android.net.Uri)

private const val MAX_IMPORT_BYTES = 20_000_000L

/** Audio files Android has indexed on any storage, removable drives first. */
private fun findAudio(context: Context): List<UsbAudio> {
    val columns = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.VOLUME_NAME, MediaStore.Audio.Media.SIZE)
    val found = mutableListOf<UsbAudio>()
    val table = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    context.contentResolver.query(table, columns, null, null, MediaStore.Audio.Media.DISPLAY_NAME)?.use { rows ->
        while (rows.moveToNext()) {
            if (rows.getLong(3) !in 1..MAX_IMPORT_BYTES) continue
            val volume = rows.getString(2).orEmpty()
            val where = if (volume == MediaStore.VOLUME_EXTERNAL_PRIMARY) "ذاكرة التلفاز" else "وحدة USB"
            found += UsbAudio(rows.getString(1), where, ContentUris.withAppendedId(table, rows.getLong(0)))
        }
    }
    return found.sortedBy { it.volume == "ذاكرة التلفاز" }
}

// ------------------------------------------------------------------------------------------------------- prayers

private val VOLUMES = listOf<Int?>(null, 5, 10, 15, 20, 25, 30, 40, 50, 60, 80, 100)
private val SHIFTS = (-PrayerSettings.MAX_SHIFT..PrayerSettings.MAX_SHIFT step 1).toList()

@Composable
private fun PrayersSection(m: AppModel, settings: PrayerSettings) {
    val day = remember(settings) { PrayerCalculator.day(LocalDate.now(settings.place.zone), settings) }
    var volumeOf by remember { mutableStateOf<Prayer?>(null) }
    var shiftOf by remember { mutableStateOf<Prayer?>(null) }
    val widths = listOf(1.2f, 1.3f, 1.2f, 1.4f, 1.2f, 1.2f)
    Heading("الصلوات والصوت")
    Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), Arrangement.spacedBy(16.dp)) {
        listOf("الصلاة", "الوقت", "الأذان", "إيقاظ التلفاز", "الصوت", "تعديل الوقت").forEachIndexed { i, title ->
            Txt(title, 30, Modifier.weight(widths[i]), Ink.Muted, align = if (i < 2) null else TextAlign.Center)
        }
    }
    Prayer.entries.forEach { prayer ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink.Panel).padding(horizontal = 32.dp, vertical = 14.dp),
            Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
        ) {
            Txt(ArabicText.name(prayer), 38, Modifier.weight(widths[0]), weight = FontWeight.SemiBold)
            Txt(ArabicText.time(day[prayer], settings.place.zone), 32, Modifier.weight(widths[1]))
            val on = prayer in settings.enabled
            Cell(if (on) "مفعّل" else "متوقف", on, Modifier.weight(widths[2])) {
                m.change(settings.copy(enabled = if (on) settings.enabled - prayer else settings.enabled + prayer))
            }
            val wakes = prayer !in m.choices.letSleep
            Cell(if (wakes) "نعم" else "لا", wakes, Modifier.weight(widths[3])) {
                m.change(m.choices.copy(letSleep = if (wakes) m.choices.letSleep + prayer else m.choices.letSleep - prayer))
            }
            Cell(volumeName(m.choices.volumes[prayer]), false, Modifier.weight(widths[4])) { volumeOf = prayer }
            Cell(shiftName(settings.shifts[prayer] ?: 0), false, Modifier.weight(widths[5])) { shiftOf = prayer }
        }
    }
    Txt(
        "«إيقاظ التلفاز» يشغّل الشاشة إذا كان التلفاز في وضع الاستعداد. والصوت «تلقائي» يعلو قليلًا عن مستواكم المعتاد، ثم يعود كما كان بعد الأذان.",
        32, Modifier.padding(top = 8.dp), Ink.Muted,
    )
    volumeOf?.let { prayer ->
        ChoiceDialog("صوت أذان ${ArabicText.name(prayer)}", VOLUMES.map { Option(volumeName(it)) }, VOLUMES.indexOf(m.choices.volumes[prayer]), m.choices.arabicDigits, { volumeOf = null }) { i ->
            val level = VOLUMES[i]
            m.change(m.choices.copy(volumes = if (level == null) m.choices.volumes - prayer else m.choices.volumes + (prayer to level)))
            volumeOf = null
        }
    }
    shiftOf?.let { prayer ->
        ChoiceDialog("تعديل وقت ${ArabicText.name(prayer)}", SHIFTS.map { Option(shiftName(it)) }, SHIFTS.indexOf(settings.shifts[prayer] ?: 0), m.choices.arabicDigits, { shiftOf = null }) { i ->
            m.change(settings.copy(shifts = if (SHIFTS[i] == 0) settings.shifts - prayer else settings.shifts + (prayer to SHIFTS[i])))
            shiftOf = null
        }
    }
}

private fun volumeName(percent: Int?) = if (percent == null) "تلقائي" else "$percent%"
/** The sign stays on the left of its number, as numbers are written, inside right-to-left text. */
private fun shiftName(minutes: Int) = when {
    minutes == 0 -> "بلا تعديل"
    minutes > 0 -> "\u2066+$minutes\u2069 د"
    else -> "\u2066−${-minutes}\u2069 د"
}

@Composable
private fun Cell(label: String, strong: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Press(onClick, modifier.height(72.dp), rest = if (strong) Ink.Chosen else Ink.Night, restInk = if (strong) Ink.Light else Ink.Muted, radius = 12) { ink ->
        Txt(label, 30, color = ink, weight = if (strong) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------------------- kahf

@Composable
private fun KahfSection(m: AppModel, settings: PrayerSettings) {
    val context = LocalContext.current
    val zone = settings.place.zone
    val friday = remember(settings) { LocalDate.now(zone).with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)) }
    val fridayTimes = remember(settings) { PrayerCalculator.day(friday, settings) }
    val thursdayTimes = remember(settings) { PrayerCalculator.day(friday.minusDays(1), settings) }
    Heading("سورة الكهف كل جمعة")
    Switch("التشغيل التلقائي", settings.kahf != null) { m.change(settings.copy(kahf = if (it) KahfTime.HOUR_BEFORE_DHUHR else null)) }
    SubHeading("وقت التلاوة")
    val times = listOf(
        Triple(KahfTime.HOUR_BEFORE_DHUHR, "قبل الظهر بساعة", "الجمعة " + ArabicText.time(fridayTimes[Prayer.DHUHR].minusSeconds(3600), zone)),
        Triple(KahfTime.HOUR_AFTER_SUNRISE, "بعد الشروق بساعة", "الجمعة " + ArabicText.time(fridayTimes.sunrise.plusSeconds(3600), zone)),
        Triple(KahfTime.THURSDAY_AFTER_ISHA, "ليلة الجمعة بعد العشاء", "الخميس " + ArabicText.time(thursdayTimes[Prayer.ISHA].plusSeconds(1800), zone)),
    )
    times.forEach { (time, title, at) ->
        Line(title, value = at, ticked = settings.kahf == time, chosen = settings.kahf == time) { m.change(settings.copy(kahf = time)) }
    }
    SubHeading("القارئ")
    Catalog.RECITERS.forEach { reciter ->
        val chosen = m.choices.reciter == reciter.id
        Line(reciter.name, value = "${reciter.minutes} دقيقة", ticked = chosen, chosen = chosen) { m.change(m.choices.copy(reciter = reciter.id)) }
    }
    Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) {
        Btn("تشغيل السورة الآن") { AzanTrigger.open(context, "${LocalDate.now(zone)}/NOW/KAHF", System.currentTimeMillis(), wokeTv = false) }
        Txt("تُبث التلاوة من الإنترنت ولا تُحفظ على التلفاز.", 32, color = Ink.Muted)
    }
}

// ----------------------------------------------------------------------------------------------------- backdrops

private val INTERVALS = listOf(15, 30, 60, 120)

@Composable
private fun BackdropSection(m: AppModel) {
    val context = LocalContext.current
    var pickingInterval by remember { mutableStateOf(false) }
    var showingCredits by remember { mutableStateOf(false) }
    Heading("خلفية الأذان والدعاء")
    BackdropTiles(m.choices.azanBackdrop, Moods.Maghrib.plain) { m.change(m.choices.copy(azanBackdrop = it)) }
    Heading("خلفية القرآن والإذاعة", Modifier.padding(top = 12.dp))
    BackdropTiles(m.choices.quranBackdrop, Moods.Sea.plain) { m.change(m.choices.copy(quranBackdrop = it)) }
    Spacer(Modifier.height(4.dp))
    Line("تتغير الصورة كل", value = intervalName(m.choices.photoSeconds)) { pickingInterval = true }
    Line("أسماء المصورين", value = "عرض") { showingCredits = true }
    if (pickingInterval) {
        ChoiceDialog("تتغير الصورة كل", INTERVALS.map { Option(intervalName(it)) }, INTERVALS.indexOf(m.choices.photoSeconds), m.choices.arabicDigits, { pickingInterval = false }) {
            m.change(m.choices.copy(photoSeconds = INTERVALS[it]))
            pickingInterval = false
        }
    }
    if (showingCredits) {
        val credits = remember { Photos.credits(context) }
        ChoiceDialog("الصور من ويكيميديا كومنز", credits.map { Option(it.author, "${it.license} · ${it.title}") }, -1, m.choices.arabicDigits, { showingCredits = false }) { showingCredits = false }
    }
}

private fun intervalName(seconds: Int) = if (seconds < 60) "$seconds ثانية" else if (seconds == 60) "دقيقة" else "دقيقتين"

@Composable
private fun BackdropTiles(chosen: Backdrop, plain: Color, onPick: (Backdrop) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
        listOf(Backdrop.MOSQUES to "مساجد", Backdrop.NATURE to "طبيعة", Backdrop.PLAIN to "لون هادئ بلا صور").forEach { (kind, name) ->
            Press({ onPick(kind) }, Modifier.weight(1f), rest = if (kind == chosen) Ink.Chosen else Ink.Panel, radius = 16) { ink ->
                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val sample by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, kind) {
                        value = Photos.files(context, kind).firstOrNull()?.let { withContext(Dispatchers.IO) { Photos.load(context, it) } }
                    }
                    Box(Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(10.dp)).background(plain)) {
                        sample?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                    Txt(name, 32, Modifier.padding(top = 10.dp, bottom = 4.dp), ink, if (kind == chosen) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------------ location

private val METHODS = listOf(
    CalculationMethod.NORTH_AMERICA to "أمريكا الشمالية (ISNA)", CalculationMethod.MUSLIM_WORLD_LEAGUE to "رابطة العالم الإسلامي",
    CalculationMethod.UMM_AL_QURA to "أم القرى", CalculationMethod.EGYPTIAN to "الهيئة المصرية العامة للمساحة",
    CalculationMethod.KARACHI to "جامعة العلوم الإسلامية بكراتشي", CalculationMethod.MOON_SIGHTING_COMMITTEE to "لجنة رؤية الهلال",
    CalculationMethod.DUBAI to "دبي", CalculationMethod.KUWAIT to "الكويت", CalculationMethod.QATAR to "قطر",
    CalculationMethod.TURKEY to "رئاسة الشؤون الدينية التركية", CalculationMethod.SINGAPORE to "سنغافورة",
)

@Composable
private fun LocationSection(m: AppModel, settings: PrayerSettings) {
    var pickingMethod by remember { mutableStateOf(false) }
    val zone = settings.place.zone
    val today = LocalDate.now(zone)
    Heading("الموقع والحساب")
    Line("المدينة", value = settings.place.city, note = "اضغط لاختيار مدينة أخرى") { m.screen = Screen.CITIES }
    Line("إعادة تحديد الموقع تلقائيًا", note = "من اتصال الإنترنت", value = "تحديد") { m.screen = Screen.SETUP }
    Line("طريقة الحساب", note = "مقترحة حسب البلد، ويمكن مطابقتها مع مسجدك", value = METHODS.firstOrNull { it.first == settings.method }?.second) { pickingMethod = true }
    SubHeading("وقت العصر")
    listOf(false to "الجمهور", true to "الحنفي").forEach { (hanafi, name) ->
        val at = remember(settings, hanafi) { PrayerCalculator.day(today, settings.copy(hanafiAsr = hanafi))[Prayer.ASR] }
        Line(name, value = ArabicText.time(at, zone), ticked = settings.hanafiAsr == hanafi, chosen = settings.hanafiAsr == hanafi) { m.change(settings.copy(hanafiAsr = hanafi)) }
    }
    SubHeading("العرض")
    Switch("الأرقام العربية المشرقية", m.choices.arabicDigits, note = if (m.choices.arabicDigits) "٠١٢٣٤٥٦٧٨٩" else "0123456789") { m.change(m.choices.copy(arabicDigits = it)) }
    Txt("يُعرف الموقع التقريبي من اتصال الإنترنت مرة واحدة، ثم تُحسب المواقيت على التلفاز دون اتصال.", 32, Modifier.padding(top = 8.dp), Ink.Muted)
    if (pickingMethod) {
        ChoiceDialog("طريقة الحساب", METHODS.map { (method, name) -> Option(name, methodNote(method, settings)) }, METHODS.indexOfFirst { it.first == settings.method }, m.choices.arabicDigits, { pickingMethod = false }) {
            m.change(settings.copy(method = METHODS[it].first))
            pickingMethod = false
        }
    }
}

/** Fajr and Isha by this method today, the two times the methods disagree on. */
private fun methodNote(method: CalculationMethod, settings: PrayerSettings): String {
    val day = PrayerCalculator.day(LocalDate.now(settings.place.zone), settings.copy(method = method))
    return "الفجر ${ArabicText.time(day[Prayer.FAJR], settings.place.zone)}، العشاء ${ArabicText.time(day[Prayer.ISHA], settings.place.zone)}"
}

// ----------------------------------------------------------------------------------------------------- readiness

@Composable
private fun ReadySection(m: AppModel) {
    val context = LocalContext.current
    val now by rememberNow()
    var showingHistory by remember { mutableStateOf(false) }
    val tick = now.epochSecond / 5
    val history = remember(tick) { History.read(context) }
    val overlay = remember(tick) { Settings.canDrawOverlays(context) }
    val exact = remember(tick) { context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }
    val clockAllowed = remember(tick) { ClockGuard.allowed(context) }
    val clockRunning = remember(tick) { KeeperService.running }
    val clock = clockAllowed && clockRunning
    val kept = remember(tick, m.recordingsVersion, m.choices) {
        m.store.isKept(Kind.AZAN, m.choices.azan) && m.store.isKept(Kind.FAJR, m.choices.fajrAzan) && (!m.choices.duaOn || m.store.isKept(Kind.DUA, m.choices.dua))
    }
    val played = history.any { it.outcome == Outcome.PLAYED || it.outcome == Outcome.LATE }
    val woke = remember(tick) { context.getSharedPreferences("ready", Context.MODE_PRIVATE).getLong("woke", 0L) > 0L }
    val tcl = Build.MANUFACTURER.contains("TCL", ignoreCase = true) || Build.BRAND.contains("TCL", ignoreCase = true)

    Heading("هل التلفاز جاهز للأذان؟")
    Check(overlay, "الظهور فوق التطبيقات", "ليظهر الأذان فوق أي تطبيق يعمل", if (overlay) "مسموح" else "غير مسموح، أعد تشغيل برنامج التثبيت من الكمبيوتر")
    Check(exact, "المنبّه الدقيق", "ليبدأ الأذان في وقته", if (exact) "مسموح" else "غير مسموح")
    Check(clock, "ساعة التطبيق في وضع الاستعداد", "ليُرفع الأذان في وقته والتلفاز مطفأ", if (clock) "تعمل" else if (clockAllowed) "تُعاد الآن، انتظر لحظات" else "متوقفة، أعد تشغيل برنامج التثبيت من الكمبيوتر")
    if (tcl) Check(played, "التشغيل التلقائي في TCL", "يُسمح به من الكمبيوتر أثناء التثبيت", if (played) "يعمل" else "غير مؤكد")
    Check(kept, "تسجيلات الأذان والدعاء", "محفوظة على التلفاز لتعمل دون إنترنت", if (kept) "محفوظة" else "جارٍ التنزيل")
    Check(woke, "الإيقاظ من وضع الاستعداد", "يؤكده الاختبار أدناه", if (woke) "نجح" else "لم يُختبر")

    val armedTest = remember(tick) { AlarmScheduler.dueAt(context)?.takeIf { AlarmScheduler.armedId(context) == AlarmScheduler.TEST_ID } }
    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(28.dp), Alignment.CenterVertically) {
        Btn("جرّب الأذان بعد دقيقة") { AlarmScheduler.arm(context, System.currentTimeMillis() + 60_000L) }
        Btn("السجل", rest = Ink.Panel) { showingHistory = true }
        Txt(
            if (armedTest != null) "الاختبار عند ${ArabicText.time(Instant.ofEpochMilli(armedTest), m.settings!!.place.zone)}. أطفئ التلفاز بجهاز التحكم وانتظر." else "أطفئ التلفاز بجهاز التحكم بعد الضغط، وانتظر الأذان.",
            32, Modifier.weight(1f), if (armedTest != null) Ink.Sun else Ink.Light,
        )
    }
    val last = history.lastOrNull { it.id != AlarmScheduler.TEST_ID }
    Txt(if (last == null) "لم يحن وقت أي أذان منذ التثبيت." else "آخر حدث: " + historyLine(last.id, last.dueAt, last.outcome, m), 32, Modifier.padding(top = 8.dp), Ink.Muted)

    if (showingHistory) {
        val lines = history.reversed().map { Option(historyTitle(it.id), ArabicText.weekday(Instant.ofEpochMilli(it.dueAt).atZone(m.settings!!.place.zone).toLocalDate()) + " " + ArabicText.time(Instant.ofEpochMilli(it.dueAt), m.settings!!.place.zone) + "، " + outcomeText(it.outcome)) }
        ChoiceDialog("السجل", lines.ifEmpty { listOf(Option("لا يوجد شيء بعد")) }, -1, m.choices.arabicDigits, { showingHistory = false }) { showingHistory = false }
    }
}

private fun historyTitle(id: String) = when {
    id == AlarmScheduler.TEST_ID -> "اختبار"
    NextEvent.isKahf(id) -> "سورة الكهف"
    else -> NextEvent.prayerOf(id)?.let { "أذان ${ArabicText.name(it)}" } ?: id
}

private fun outcomeText(outcome: Outcome) = when (outcome) {
    Outcome.PLAYED -> "في وقته"
    Outcome.LATE -> "تأخر"
    Outcome.STOPPED -> "أُوقف بجهاز التحكم"
    Outcome.MISSED -> "فات وقته والتلفاز مفصول أو التطبيق ممنوع"
    Outcome.LEFT_ASLEEP -> "لم يوقظ التلفاز حسب إعدادك"
    Outcome.NO_SOUND -> "ظهر بلا صوت"
    Outcome.NO_INTERNET -> "لم يعمل لانقطاع الإنترنت"
    Outcome.FIRED -> "لم تظهر الشاشة"
}

private fun historyLine(id: String, dueAt: Long, outcome: Outcome, m: AppModel) =
    "${historyTitle(id)} ${ArabicText.time(Instant.ofEpochMilli(dueAt), m.settings!!.place.zone)}، ${outcomeText(outcome)}."

@Composable
private fun Check(ok: Boolean, title: String, note: String, state: String) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 100.dp).clip(RoundedCornerShape(14.dp)).background(Ink.Panel).padding(horizontal = 32.dp, vertical = 8.dp),
        Arrangement.spacedBy(28.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(if (ok) Ink.Good else Ink.Sun), contentAlignment = Alignment.Center) {
            if (ok) Tick(Ink.Night) else Txt("!", 32, color = Ink.Night, weight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f)) {
            Txt(title, 36, weight = FontWeight.SemiBold, maxLines = 1)
            Txt(note, 30, color = Ink.Muted, maxLines = 1)
        }
        Txt(state, 32, weight = FontWeight.Medium, maxLines = 1)
    }
}
