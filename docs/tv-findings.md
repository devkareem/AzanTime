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
| Standby: 1 hour, 8 hours | |
| Unplugged for 10 seconds, app not opened | |
| Does the screen go back to standby by itself, and after how long | |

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
