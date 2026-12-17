package com.azantime.tv

import android.app.AlarmManager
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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
        listOf("schedule", "settings", "played").forEach {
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
