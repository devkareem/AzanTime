# Design

## Context

Greenfield repository. See proposal.md for motivation. The target is one TCL Smart TV Pro on Android 14, in the eastern United States (America/New_York).

Constraints found in research:

- Since Android 10 a background app cannot open a screen unless exempt. Holding `SYSTEM_ALERT_WINDOW` is a listed exemption ([Android docs](https://developer.android.com/guide/components/activities/background-starts)). The settings page for it can be missing on TVs, so it is granted over ADB.
- `setAlarmClock()` alarms are never adjusted and leave low-power modes to fire. Alarms are lost at shutdown ([Android docs](https://developer.android.com/develop/background-work/services/alarms)).
- TCL's `com.tcl.guard` kills background apps and blocks auto-start unless the `APP_AUTO_START` (or `AUTO_START`) app-op is allowed ([report](https://github.com/Seagey/couch-tv/issues/276)).
- On some TCL firmware a background foreground-service start is refused even with that app-op allowed ([report](https://github.com/Seagey/couch-tv/issues/332)).
- Reports from the same model and Android version ([#94](https://github.com/Seagey/couch-tv/issues/94), [#368](https://github.com/Seagey/couch-tv/issues/368), [#370](https://github.com/Seagey/couch-tv/issues/370)):
  - The app-op is named `AUTO_START`. No switch for it was found on the TV, so it is granted over ADB.
  - Confirmed on the owner's TV: a second app-op, `ASSOC_START`, must also be allowed, or TCL drops the app's own alarm once its process is closed.
  - Some units reset it to `ignore` at every restart, which blocks `BOOT_COMPLETED`. A US unit kept it and `SYSTEM_ALERT_WINDOW` through a power cut.
  - An app that declares a TV input is let through at boot; three owners confirmed this.
  - After a night in standby the log shows the TV "Asleep" with days of uptime, so Android keeps running and an alarm has a chance to fire.
- In Low Power Standby, wake locks are ignored and network access is disabled while the screen is off ([PowerManager](https://developer.android.com/reference/android/os/PowerManager)). Whether an alarm wakes this TV is not documented anywhere we found.
- ADB installs are reported as exempt from Google's 2026 developer verification ([Android Authority](https://www.androidauthority.com/how-to-bypass-android-developer-verification-sideloading-rules-3718002/)).

## Goals / Non-Goals

**Goals:**

- Work on time even if the app's process was killed hours earlier.
- Depend on as few vendor-controlled behaviours as possible.
- Prove the risky part on the real TV before building screens.

**Non-Goals:**

- Doing anything in the background beyond watching the clock.
- Supporting a TV that is unplugged or fully powered down.
- Play Store compliance.

## Decisions

**1. A clock service first, one exact alarm as backup.** The original plan was an alarm alone. On the owner's TV only system packages keep wake-up alarms, and every other app's alarm is held back while the screen is off: 2.5 minutes in a one-minute test, and up to an hour in standard Android. So `KeeperService` watches the clock. It is a notification listener, because Android keeps those running and the owner approved that access. Its manifest turns off every notification type and no code reads any. It holds a partial wake lock while an azan is armed, since this TV's processor does sleep occasionally. The next event is still armed with `setAlarmClock()`, and whichever notices first claims it, so it plays once. Alternatives: turning off `delay_nonwakeup_alarms_while_screen_off` for the whole TV, kept as the next fallback because it affects every app and an update could undo it; an accessibility service, rejected because it can control the TV and is reported to be switched off by a power cut; a foreground service, which TCL may refuse.

**1a. The app looks after its own clock service.** On the first night Android stopped reconnecting the service, most likely after its process failed to start in time on a TV that was out of memory, and Android retries that only once. The app ran twice that night without its clock, and Fajr fell to the alarm, which this TV releases once an hour in a long standby. So any part of the app that runs checks that the clock is running, and if not makes Android look again by switching a do-nothing component on or off. A repeating nudge every 15 minutes starts the app if the TV has closed it and arms the alarm again if Android lost it. Alternatives considered: a foreground service (needs a visible notification and is restarted by the same machinery that gave up), and asking Android directly to rebind (it ignores the request unless the app itself had asked to be unbound). The hour the TV may hold the nudge itself in standby is closed by a TV-wide setting that stops Android holding alarms back while the screen is off; the install script sets it on TCL TVs, with the owner's consent on this one.

**2. Play from a visible full-screen activity.** The alarm receiver opens `PlaybackActivity`, which owns the player. A visible activity needs no foreground service, which avoids the TCL refusal. `SYSTEM_ALERT_WINDOW` permits the launch. If the launch is blocked, an overlay window with its own player is the fallback. Alternative: a media foreground service, kept only as a second fallback.

**3. Interrupt through audio focus plus covering the screen.** Request permanent `AUDIOFOCUS_GAIN`; covering an app also makes video apps pause. Force-stopping other apps needs system privileges and is not attempted.

**4. Wake with the activity flags and a wake lock.** Use `setTurnScreenOn`, `setShowWhenLocked`, and a brief `ACQUIRE_CAUSES_WAKEUP` wake lock, with the `TURN_SCREEN_ON` permission declared. Returning to standby relies on releasing the screen; the spike determines whether the TV needs more.

**5. Target and minimum SDK 34.** It matches the one target TV and avoids Android 15's tighter background rules.

**6. Kotlin, Compose, Media3, SharedPreferences.** Plain Compose rather than the TV component library: the screens are drawn on a fixed 1920 by 1080 canvas where one dp is one design pixel, so they match the approved design on any TV and ignore its display and font settings. Every focusable item is one small component that reads its focus straight from the focus system. Storage is not DataStore: the alarm and restart receivers must read settings at once, which DataStore does not allow. Web wrappers were rejected because the hard parts are native.

**6a. An optimised build for the TV.** The `tv` build type is shrunk and optimised by R8 and is not debuggable; `scripts/install-tv.sh` builds and installs it. The TV has 1.9 GB of memory and stalled on the developer build when opened under load. Because a non-debuggable app cannot be inspected with `run-as`, the event log is written to the app's shared folder, where `adb` can read it. Emulator tests keep using the debug build.

**7. `com.batoulapps.adhan:adhan2` for times.** MIT-licensed, no dependencies, offline, with Umm al-Qura, Egyptian, Muslim World League, Karachi, Dubai, Kuwait, Qatar, Singapore, Turkey, Moonsighting and North America methods. Version 0.0.5 is used because later ones need Java 21 to test; what they fix is an edge case at the date line, and a test over all bundled cities shows no effect here.

**8. Location from the internet connection.** TVs have no GPS, and the owner's TV does not offer the postal code from its setup (no `"static"` location provider), so that source was dropped. One HTTPS request to GeoJS gives a city, with `ipwho.is` (no key, 1,000 requests a day) as backup. On the owner's connection GeoJS answered the right town, while `ipwho.is` placed it 26 km away. The service sees the home's public IP address, nothing else, and the app needs no location permission. The result is matched to a bundled list of 2,098 cities (GeoNames, CC BY 4.0, with Arabic names from Wikidata, CC0), which also serves manual choice. City-level accuracy is enough: the nearest big city instead of the exact town moves times by about one minute. The home network was seen to drop out for a moment during testing, so the first-run screen must retry before asking for a city.

**8a. ISNA as the default method in the US.** For 17 December 2026 it matches the published calendar of Ash-Shurah Islamic Center in Tampa to within a minute. Islamic Society of New Tampa appears to use 18 degrees for both Fajr and Isha, giving a Fajr about 14 minutes earlier, so the method stays easy to change.

**8b. Declare a placeholder TV input.** It does nothing except get the app past TCL's boot block, so the schedule is restored after a power cut. Written from the Android documentation, not copied.

**9. Stream everything large; keep only the chosen azan and dua.** Al-Kahf is 32 to 46 MB per reciter, so it is streamed on demand from `cdn.mp3quran.net/audio/<reciter>/r1/018.mp3`. Seeking works, so pause and resume after an azan do too. The chosen azan, Fajr azan and dua total about 6 MB and are kept, because the network can be asleep when the TV wakes at prayer time. What other projects do:
  - Quran Station plays 173 live channels, nearly all from `qurango.net`. A live channel joins mid-recitation, so it cannot start Al-Kahf at verse one.
  - Quran Tab packs 11 azans (about 7 MB) inside the extension and streams verses from `everyayah.com` and duas from `hisnmuslim.com`.
  - Afnon packs 16 azans in its APK and streams Quran radio.

  Azan and dua sources checked:
  - [Adhan Notifications, Internet Archive](https://archive.org/details/adhan.notifications): marked public domain by its uploader. Al-Qatami, Al-Hamathani, Al-Imadi, Hadj Slimane, Al-Afasy for Fajr, and the dua after the azan (30 seconds).
  - [Salaty](https://github.com/yassindaboussi/Salaty): Makkah and Madinah. [Azkar-App](https://github.com/AbdelrahmanBayoumi/Azkar-App): Muhammad Rifat. Both MIT for their code; neither states rights for the recordings.
  - [Hisn al-Muslim](https://www.hisnmuslim.com/audio/ar/25.mp3) was checked and left out: speech recognition shows it opens with the narrator's "and he says" and adds a phrase that is not in the text on screen.
  - Every recording was transcribed with speech recognition. All three Fajr recordings contain the Fajr phrase and none of the others do; the dua matches the screen's text word for word. One old recording, Muhammad Rifat's, could not be transcribed and rests on its source's label.
  - The app fetches the chosen recordings itself at first run, checks them against checksums recorded in `Catalog.kt`, and keeps trying until they are in place. Nothing is bundled.
  - Rejected: a CC0 library whose dua is computer-generated speech with a warning about mispronunciation.

**9a. Build our own app rather than adapt Afnon.** [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT) already opens an azan screen over other apps on a TCL with Android 12, which supports this approach. It differs where it matters here: its code deliberately skips the azan while the TV is asleep, Friday brings only a reminder about Al-Kahf, its documentation mentions no dua after the azan, it replaces the home screen, and it is listed as untested on Android 14. It relies on an accessibility service, which one report on the same TV model says is switched off by a power cut. Its techniques may be reused under its licence, with credit.

**9b. Two radio directories.** Quran channels come from mp3quran's public list (178 channels, Arabic names, hosted on `qurango.net`), plus national stations in Cairo, Saudi Arabia, Qatar and Nablus. Everything else comes from [Radio Browser](https://www.radio-browser.info), a free community directory of about 69,000 stations with no key. Three of its four server names returned errors during research and one worked, so the app tries each server and keeps the last good list. Streams are MP3, AAC or HLS, which Media3 plays.

**9c. Radio only while the app is showing, with redirects allowed.** Cairo's Quran radio hands its secure address on to a plain one, which the player refuses unless told otherwise, and Nablus broadcasts only over plain HTTP, so both are permitted for radio. Playing behind other apps needs a background service, which TCL's firmware may refuse or kill (decision 2). It can be added later if the TV tests show it is reliable.

**9d. Bundled photos, blended with two image layers.** The 20 photos at 1920 by 1080 take 7.8 MB. Only the current and next photo are in memory, since these TVs have about 2 GB. Photos come from Wikimedia Commons under public domain, CC0, CC BY or CC BY-SA, with credits in the app. Quran Tab's own images are not used. A fixed dark layer sits between photo and text, and a test measures the real photos against the real numbers: the lightest setting that keeps every word at 4.5 to 1 over all 20 is used, which is darker than the mock-up. Quran Tab bundles six and fetches more daily; bundling all of ours keeps the azan screen independent of the internet.

**9e. Volume follows the household.** The owner's TV runs from 0 to 100 and is normally at 5, so a fixed share of the maximum is far too loud. With no level chosen, an azan plays 1.4 times the current level and never below 8 percent; Fajr plays at the current level. The level and mute state are saved before raising, so they are restored even if the app is closed mid-azan.

**10. One state machine for a session.** Azan, dua, recitation and radio share one sequence, so priority, resume, volume restore and stop are handled in one tested place.

## Risks / Trade-offs

- [The clock service is closed, or the TV sleeps too deeply, during a long standby] → The 1-hour and 8-hour tests decide this. If it fails, try the TV-wide alarm setting in decision 1, then the TV's built-in power-on timer, then an external trigger such as a small always-on device sending a wake command.
- [TCL blocks the alarm receiver] → The install script grants the app-op, the placeholder input covers restarts, and readiness shows missed azans.
- [Grants made over ADB are lost if the TV restarts before Android saves them, confirmed on the emulator] → The install script forces them to storage.
- [A firmware update resets permissions] → Readiness detects what it can, and the install script can be rerun.
- [Some video apps keep playing sound after losing focus] → Covering the app normally pauses it; test the apps the household uses.
- [The clock service is closed for a second or two at a time by Android's low-memory killer, seen every few minutes on the TV while another app is in front] → Android restarts it at once, and the alarm covers the screen-on case. If the standby tests show gaps, run the clock in its own small process.
- [The clock service keeps the processor awake] → It holds a wake lock whenever an azan is armed, which is always. This TV's processor is awake about 98 percent of standby anyway; measure standby power if it matters.
- [Waking the house at Fajr] → Wake and volume are set per prayer, with a lower default volume for Fajr.
- [A streaming host changes its addresses or disappears] → Several reciters and a second host are listed in one updatable file, and readiness tests them.
- [A recording is not what its title says] → Every file is listened to in full before it is bundled; files are pinned by checksum.

## Migration Plan

Install with a script that connects over ADB, installs the APK, and grants the overlay permission and TCL app-op. Updating reruns the script. Rollback is uninstalling the app.
