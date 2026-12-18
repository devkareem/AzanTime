package com.azantime.tv

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.azantime.tv.prayer.KahfTime
import com.azantime.tv.prayer.NextEvent
import com.azantime.tv.prayer.Place
import com.azantime.tv.prayer.Prayer
import com.azantime.tv.prayer.PrayerSettings
import com.batoulapps.adhan2.CalculationMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class ScheduleTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val home = Place("ويزلي تشابل", "US", 28.2397, -82.3279, ZoneId.of("America/New_York"))
    private val settings = PrayerSettings(home)

    @Before @After fun clean() {
        listOf("schedule", "settings", "played", "history", "volume").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
        AlarmScheduler.clear(context)
    }

    private fun expected(s: PrayerSettings = settings) = NextEvent.after(Instant.now(), s)!!
    private fun androidAlarm() = context.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime
    private fun receive(action: String) = RearmReceiver().onReceive(context, Intent(action))

    private fun assertArmed(event: com.azantime.tv.prayer.Event) {
        assertEquals(event.id, AlarmScheduler.armedId(context))
        assertEquals(event.at.toEpochMilli(), AlarmScheduler.dueAt(context))
        assertEquals(event.at.toEpochMilli(), androidAlarm())
    }

    @Test fun nothingIsArmedBeforeALocationIsAccepted() {
        receive(Intent.ACTION_BOOT_COMPLETED)
        assertNull(AlarmScheduler.dueAt(context))
    }

    @Test fun savingSettingsArmsTheNextEvent() {
        SettingsStore.save(context, settings)
        assertArmed(expected())
    }

    @Test fun aRestartArmsTheSameEventAgain() {
        SettingsStore.save(context, settings)
        val before = expected()
        AlarmScheduler.clear(context)
        receive(Intent.ACTION_BOOT_COMPLETED)
        assertArmed(before)
    }

    @Test fun clockAndTimeZoneChangesArmAgain() {
        SettingsStore.save(context, settings)
        listOf(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED).forEach {
            AlarmScheduler.arm(context, 1L, "stale")
            receive(it)
            assertArmed(expected())
        }
    }

    @Test fun changingSettingsMovesTheAlarm() {
        SettingsStore.save(context, settings)
        val first = expected()
        val prayer = Prayer.entries.first { first.id.endsWith(it.name) || first.id.endsWith("KAHF") }
        val without = settings.copy(enabled = settings.enabled - prayer, kahf = null)
        SettingsStore.save(context, without)
        assertArmed(expected(without))
    }

    @Test fun afterPlayingTheNextOneIsArmedAndTheSameOneNeverReturns() {
        SettingsStore.save(context, settings)
        val first = expected()
        assertEquals(first.id, AlarmScheduler.claim(context, first.at.toEpochMilli()))
        Schedule.played(context, first.id)
        val second = AlarmScheduler.armedId(context)
        assertNotEquals(first.id, second)
        receive(Intent.ACTION_BOOT_COMPLETED)
        assertEquals(second, AlarmScheduler.armedId(context))
    }

    @Test fun theClockAndTheAlarmCannotBothPlayIt() {
        AlarmScheduler.arm(context, 5_000_000_000_000L, "2128-06-11/ASR")
        assertEquals("2128-06-11/ASR", AlarmScheduler.claim(context, 5_000_000_000_000L))
        assertNull(AlarmScheduler.claim(context, 5_000_000_000_000L))
    }

    @Test fun aTestSurvivesARestartAndThenGivesWayToTheSchedule() {
        SettingsStore.save(context, settings)
        val due = System.currentTimeMillis() + 60_000
        AlarmScheduler.arm(context, due)
        receive(Intent.ACTION_BOOT_COMPLETED)
        assertEquals(due, AlarmScheduler.dueAt(context))
        Schedule.played(context, AlarmScheduler.claim(context, due)!!)
        assertArmed(expected())
    }

    @Test fun whatPassedWhileTheTvWasUnpluggedIsRecordedAsMissedOnceAndNeverPlayedLate() {
        Schedule.startFresh(context)
        SettingsStore.save(context, settings)
        // As if the app had last looked a day ago.
        val dayAgo = System.currentTimeMillis() - 24 * 3600_000L
        context.getSharedPreferences("played", Context.MODE_PRIVATE).edit().putLong("checked", dayAgo).commit()
        receive(Intent.ACTION_BOOT_COMPLETED)
        val missed = History.read(context).filter { it.outcome == Outcome.MISSED }
        assertTrue("missed ${missed.map { it.id }}", missed.size in 5..7)
        assertTrue(missed.all { it.dueAt in dayAgo..System.currentTimeMillis() })
        assertArmed(expected())
        receive(Intent.ACTION_BOOT_COMPLETED)
        assertEquals(missed.size, History.read(context).count { it.outcome == Outcome.MISSED })
    }

    @Test fun nothingBeforeTheLocationWasAcceptedCountsAsMissed() {
        Schedule.startFresh(context)
        SettingsStore.save(context, settings)
        assertTrue(History.read(context).isEmpty())
    }

    @Test fun aLaterReportReplacesAnEarlierOneForTheSameAzan() {
        History.record(context, "2026-12-17/ASR", 1000L, Outcome.FIRED)
        History.record(context, "2026-12-17/ASR", 1000L, Outcome.PLAYED)
        assertEquals(listOf(Outcome.PLAYED), History.read(context).map { it.outcome })
        assertNull(History.lastProblem(History.read(context), now = 10_000_000L))
        History.record(context, "2026-12-17/MAGHRIB", 2000L, Outcome.FIRED)
        assertEquals("2026-12-17/MAGHRIB", History.lastProblem(History.read(context), now = 10_000_000L)?.id)
    }

    @Test fun choicesSurviveBeingSavedAndLoadedAndOldSavesGetDefaults() {
        val c = Choices(azan = "qatami", duaOn = false, volumes = mapOf(Prayer.FAJR to 10), letSleep = setOf(Prayer.FAJR),
            reciter = "husary", azanBackdrop = Backdrop.PLAIN, photoSeconds = 60, arabicDigits = true)
        Choices.save(context, c)
        assertEquals(c, Choices.load(context))
        assertEquals(Choices(azan = "qatami"), Choices.fromJson("{\"azan\":\"qatami\"}"))
    }

    @Test fun volumeIsRaisedAndPutBackEvenWhenTheTvWasMuted() {
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        val stream = android.media.AudioManager.STREAM_MUSIC
        audio.adjustStreamVolume(stream, android.media.AudioManager.ADJUST_UNMUTE, 0)
        audio.setStreamVolume(stream, 3, 0)
        audio.adjustStreamVolume(stream, android.media.AudioManager.ADJUST_MUTE, 0)
        val volume = com.azantime.tv.audio.Volume(context)
        volume.raise(Prayer.ASR, 60)
        assertEquals(false, audio.isStreamMute(stream))
        assertEquals(9, audio.getStreamVolume(stream))
        // A second azan arriving before the first is restored must not mistake the raised level for the household's.
        volume.raise(Prayer.ASR, 20)
        volume.restore()
        assertEquals(true, audio.isStreamMute(stream))
        audio.adjustStreamVolume(stream, android.media.AudioManager.ADJUST_UNMUTE, 0)
        assertEquals(3, audio.getStreamVolume(stream))
    }

    @Test fun aTestArmedByTheFirstVersionSurvivesTheUpdate() {
        val due = System.currentTimeMillis() + 6 * 3600_000L
        context.getSharedPreferences("schedule", Context.MODE_PRIVATE).edit().putLong("due_at", due).commit()
        receive(Intent.ACTION_MY_PACKAGE_REPLACED)
        assertEquals(AlarmScheduler.TEST_ID, AlarmScheduler.armedId(context))
        assertEquals(due, AlarmScheduler.dueAt(context))
        assertEquals(due, androidAlarm())
    }

    /** What a TV does when it force-stops the app: Android's alarm goes, and what the app saved stays. */
    private fun loseAndroidAlarm() {
        val alarm = PendingIntent.getBroadcast(context, 0, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java).cancel(alarm)
        alarm.cancel()
    }

    @Test fun theNudgeArmsAgainWhenAndroidLostTheAlarm() {
        SettingsStore.save(context, settings)
        val before = expected()
        loseAndroidAlarm()
        assertFalse(AlarmScheduler.alarmIsSet(context))
        receive(AlarmScheduler.ACTION_NUDGE)
        assertTrue(AlarmScheduler.alarmIsSet(context))
        assertArmed(before)
    }

    @Test fun theNudgeArmsAgainWhenTheArmedTimeHasLongPassed() {
        SettingsStore.save(context, settings)
        AlarmScheduler.arm(context, System.currentTimeMillis() - 3_600_000L, "stale")
        receive(AlarmScheduler.ACTION_NUDGE)
        assertArmed(expected())
    }

    @Test fun theNudgeLeavesAGoodAlarmAlone() {
        SettingsStore.save(context, settings)
        val log = context.getExternalFilesDir(null)!!.resolve("events.txt")
        val before = log.takeIf { it.exists() }?.readText().orEmpty()
        receive(AlarmScheduler.ACTION_NUDGE)
        assertArmed(expected())
        assertFalse(log.readText().removePrefix(before).contains("Repair"))
    }

    @Test fun theNudgeDoesNothingBeforeALocationIsAccepted() {
        receive(AlarmScheduler.ACTION_NUDGE)
        assertNull(AlarmScheduler.dueAt(context))
    }

    @Test fun theNudgeKeepsItselfSet() {
        receive(Intent.ACTION_BOOT_COMPLETED)
        val nudge = PendingIntent.getBroadcast(
            context, 2, Intent(context, RearmReceiver::class.java).setAction(AlarmScheduler.ACTION_NUDGE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
        )
        assertNotNull(nudge)
    }

    @Test fun settingsSurviveBeingSavedAndLoaded() {
        val s = PrayerSettings(
            home, CalculationMethod.KARACHI, hanafiAsr = true, shifts = mapOf(Prayer.ISHA to -7),
            enabled = setOf(Prayer.DHUHR, Prayer.ISHA), kahf = KahfTime.THURSDAY_AFTER_ISHA,
        )
        SettingsStore.save(context, s)
        assertEquals(s, SettingsStore.load(context))
        SettingsStore.save(context, s.copy(kahf = null))
        assertNull(SettingsStore.load(context)!!.kahf)
    }
}
