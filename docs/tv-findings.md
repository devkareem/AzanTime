# TV findings

What was tested, where, and what happened. Update this after every run on the real TV.

## Google TV emulator, Android 14 (17 December 2026)

Each test armed the app's own alarm and used the same path a real azan will use.

| Test | Result |
|---|---|
| Over another app playing sound, with our app's process killed | Opened 0.2 to 0.4 s after the due time. The other app faded out, lost sound focus after about 2 s, and was back in front afterwards. |
| TV muted | Heard at the set level, muted again afterwards, previous level kept after unmuting |
| Standby (`KEYCODE_SLEEP`) | Screen turned on and playback started 0.15 s after the due time |
| Standby while Android was forced towards deep sleep | Same as standby |
| Restart without opening the app | Schedule restored by itself, played 0.4 s after the due time |
| Screensaver | **Not tested.** The emulator would not start one. |

The emulator has no TCL software, so it says nothing about Safety Guard, auto-start, or real standby.

### Problems found and fixed

- **Permission lost after a restart.** `appops set` only changes memory, and Android saves it later. A restart soon after installing dropped the overlay permission, and the alarm then fired with nothing on screen. `scripts/install-tv.sh` now runs `appops write-settings`. Owners of the same TCL model report `AUTO_START` resetting after a power cut; this may be part of the reason, which the TV test will show.
- **Volume lost when muted.** Android reports level 0 while muted. The app now unmutes before saving the level.

### Still open

- After waking the TV, the app closes but the screen stays on until the TV's own idle timer. The requirement is standby within 15 minutes.

## Google TV emulator, the full app (17 December 2026)

Driven with remote keys and checked from logs and screenshots.

| Test | Result |
|---|---|
| First run | Found the right town, armed the next prayer, fetched and checksum-verified the three recordings |
| Real scheduled azan | Isha fired at 18:46 by itself, on time, while the radio was being tested |
| Test azan over a playing app | Azan 190 s, then the dua 24 s, then back to the other app. Volume 4, 6, 4. |
| Azan and dua with no internet | Both played from the kept copies |
| Al-Kahf | Streamed, paused and resumed with the remote. An azan interrupted it and it continued from 24.8 s. |
| Al-Kahf with no internet | Shows that it is waiting after 6 s. Back ends it. Recovery when the connection returns was not seen, because the emulator's connection could not be switched off and on. |
| Radio | Cairo (redirects to HTTP), Nablus (HTTP), Saudi (HLS) and a world station played. An azan and Al-Kahf each silenced it and the same station returned. Leaving the app stopped it. |
| Radio extras | Search, country filter, a station added by address, and favourites kept after a restart |
| Settings | Every section reached by remote. Changes kept after a restart. A revoked permission was reported. |
| Imported recording | Played as the azan after its source file was deleted |
| Home screen | Checked in the evening, before Fajr (Cairo), in the morning (Tokyo) and after sunset (Los Angeles) |

Not covered on the emulator: anything specific to the TCL, a real USB drive, and the standby setting that stops a prayer waking the TV.

## TCL Smart TV Pro, Android 14

Started 17 December 2026. Build `TCL/G10_4K_US/G10:14/UTT2.250416.001/AU12`.

| Test | Result |
|---|---|
| Home screen, first try | **Failed.** The alarm was due on time, but TCL skipped it: `callee_does't_have_OP_ASSOC_START_permission`. |
| Home screen, after allowing `ASSOC_START` | Opened and played 4.5 s after the due time, with the app's process already closed by TCL. Returned to the home screen and restored the volume. |
| Over YouTube | Passed, reported by the owner. Played 6.2 s after the due time. |
| On an HDMI input | |
| Screensaver | |
| Standby, 1 minute, alarm only | **Too late.** Due 17:33:53, delivered 17:36:30. The app then woke the TV and played, 2 min 38 s late. |
| Standby, 1 minute, with the clock service | Passed. Noticed 0.03 s after the due time, woke the TV and was playing after 1.0 s. The app's process stayed alive throughout. The Mac was connected over ADB, which may have helped keep the TV awake. |
| Standby, 1 minute, sound held until the picture is up | Passed, and the owner confirmed both picture and sound. Sound 5.8 s after the due time. |
| Standby overnight, about 8 hours (Fajr, 18 December) | **Played, but 4 min 11 s late.** Due 06:06:00, noticed 06:10:11 by the alarm, not by the clock service. The TV woke and played the azan and the dua in full. One more minute and it would have been skipped as too late. |
| Standby, 13 minutes after an update (Al-Kahf, 18 December) | Passed. Due 11:27:00, noticed by the clock service 12 ms late, the TV woke and the recitation was playing by 11:27:08. |
| Standby: 1 hour | |
| Unplugged for 10 seconds, app not opened | |
| Does the screen go back to standby by itself, and after how long | |

### The full app on the TV (17 December 2026, evening)

- **Opened over YouTube while the TV was out of memory, the developer build stalled.** The TV has 1.9 GB of memory and its swap was full; Android was killing YouTube and Google's own voice search timed out in the same second. Our app took over 20 seconds to start, and the TV showed its "not responding" dialog (`executing service KeeperService`). No crash. Since then the app builds its players only when first used, works out the schedule off the main thread, and the TV gets an optimised, shrunk build (11 MB instead of 35 MB, starting in under half the time on the emulator).
- **Android's low-memory killer closes the clock service every few minutes while another app is in front**, and Android restarts it within a second or two each time (`Start proc ... for service KeeperService`). The alarm is the cover for those seconds while the screen is on. It stayed alive through the one-minute standby tests; the long standby test will show whether that holds.
- **An update during playback stops it**, and left the volume at the azan's level (8 instead of 5). The app tried to put it back from the background and the TV did not take it. The saved level is now kept until the TV has really taken it, and is retried when the app is next opened.
- After the update the owner's location was kept and Fajr was armed for 06:06.

### What this TV does

- TCL has two separate switches. `AUTO_START` covers restarts. `ASSOC_START` covers an app's own alarm starting it again. Both are needed and both are set by `scripts/install-tv.sh`.
- TCL closed the app one second after leaving it, so nothing may depend on staying in the background.
- The alarm reached the app 2.4 s late and playback began 2.1 s after that. The limit is 10 s.
- The volume scale is 0 to 100 and this household listens at about 5. The first test played at 33, which was far too loud. Default levels must start near the household's own level, not at a share of the maximum.
- **Alarms cannot wake this TV on time.** Only Android's own system packages keep wake-up alarms here. Ours was set as a wake-up alarm, but the TV listed it as `type=RTC`, which is held back while the screen is off. Google's apps are treated the same way. Android releases held alarms after about 2 minutes when the screen has been off briefly, 15 minutes after that, and up to an hour after 30 minutes (AOSP behaviour, only the first seen here). An azan overnight would therefore be missed.
- **A notification listener stays running.** With that access the app's process survived standby, where before TCL closed it within seconds. The app turns off every notification type and receives none.
- **The picture lags behind the wake.** The screen counts as on at once, but the backlight only starts to brighten about 4 s later. The owner missed the first 20-second test for this reason. When the app wakes the TV it now waits 5 s before the sound, so the opening words are not lost. Measured: sound 5.8 s after the due time, within the 10 s limit.
- **An app can turn the screen on.** TCL refused the wake lock (`intercept this startup`), but `turnScreenOn` on the activity worked: `Waking up from Asleep ... handleTurnScreenOn::com.azantime.tv`.
- **The processor stays on in standby almost all the time.** Statistics covering 45.9 days show 45.1 days awake, so about 18.5 hours asleep in total. The log also ran without a gap through the standby test. A process that is still alive could keep time itself, though not during those sleeps.
- Low Power Standby was not active when checked. The TV had been up for 29 days, so its normal standby keeps Android running.
- Idle screen timeout is 10 minutes and the sleep timeout about 19 minutes.

### First night (17 to 18 December 2026)

Fajr was due at 06:06:00 and played at 06:10:11. The azan and dua then played in full from standby and the TV was handed back. What the TV's own records show:

- **The clock service was not running, from about 21:41 until the update at 11:14 the next day.** Android had stopped reconnecting it. The app itself was started twice in that time (01:21 and 06:33, when the TV went to sleep with the app's screen on top) and both times came up without its clock.
- **Why Android gave up is not recorded**, because the TV's log had rolled over. No crash of the app is on record. The evening was very short of memory: two system apps stopped responding at 22:09 and 22:35. The likely path is that starting the app's process for the service timed out, Android took the service down, retried once ten seconds later, and after a second failure does not try again until something makes it look. That last rule was reproduced on a plain Android 14 emulator.
- **The processor does not sleep.** Running time and elapsed time since the last restart, 30 days earlier, differ by 6 ms. So a clock inside a live process is exact; the stay-awake lock is not what matters.
- **In a long standby the TV delivers held-back alarms once an hour.** Overnight they went out at 04:10, 05:10 and 06:10. Android's alarm manager marked Fajr due at 06:06:00.000 exactly and then held it, because the TV turns every app's alarm into the kind that waits (`delay_nonwakeup_alarms_while_screen_off=true`; the longest wait this TV has recorded is 1 h 28 min). Fajr was 4 minutes late only because 06:06 is close to 06:10. A prayer at another minute would have been up to an hour late and skipped.

### The fix (18 December 2026)

- **The app now reconnects its own clock.** Whenever any part of it runs, it checks a few seconds later that the clock service is running too, and every minute after that. If not, it switches a do-nothing part of itself on or off, which makes Android look at its listeners again and connect the missing one. The clock service itself is never switched off, since newer Android versions may take its access away for that.
- **A nudge every 15 minutes** starts the app again if the TV has closed it, puts the clock back, and arms the alarm again if Android no longer holds it. Android repeats the nudge by itself.
- **The readiness check tells the truth.** It used to say the clock was running whenever the access was granted. It now looks at the clock itself.
- Tested on the emulator by crashing the app until Android gave up on the service (16 times): opened once after that, the app noticed after 3 s and the clock was back 2 s later, before Android's own single retry.
- **The TV no longer holds alarms back.** With the app closed in a long standby, the nudge was itself held for up to an hour. The owner agreed to the TV-wide setting `device_config put alarm_manager delay_nonwakeup_alarms_while_screen_off false`, applied at 12:00 on 18 December and confirmed in the alarm manager's own state. `scripts/install-tv.sh` now sets it on TCL TVs and reports it. Whether it survives a restart and Google's settings sync is not known yet.

### A test run that reached the TV (18 December 2026, 11:47)

Gradle runs the on-device tests on every connected device, and the TV was still connected from the update. The tests erased the app's settings there, Gradle then removed the app, Al-Kahf stopped about 20 minutes in, and the volume was left at 60. Put right within four minutes: volume back to 8 with the volume key (the TV ignores a volume set over ADB), app reinstalled, the detected city confirmed, Dhuhr armed, recordings downloaded again. The owner's other choices and the history were lost. The tests now refuse to run unless `ANDROID_SERIAL` names an emulator.

## Google TV emulator, while taking screenshots (18 December 2026)

- **The radio screen crashed the app.** The saved copy of the Quran channel list was empty, most likely because the app was stopped in the middle of saving it, and reading it failed every time the radio was opened. On a TV that closes the app often this could happen for real. The lists are now saved beside the real file and swapped in, and a damaged copy is passed over in favour of the list inside the app. Two tests cover it.
