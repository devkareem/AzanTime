# Tasks

## 1. Project setup

- [x] 1.1 Create the Android TV project (Kotlin, Compose for TV, min and target SDK 34) and verify `./gradlew assembleDebug` succeeds
- [ ] 1.2 Add the list of voices and reciters with their addresses and checksums, and verify with a script that every address answers and the owner has listened to each azan and dua
- [x] 1.3 Create a Google TV emulator and verify the app appears in its launcher

## 2. Prove it on the real TV

- [x] 2.1 Build a minimal version (one exact alarm, full-screen activity, short sound) and verify on the emulator that it interrupts another app
- [x] 2.2 Write `scripts/install-tv.sh` (connect, install, grant overlay permission, `AUTO_START` and `ASSOC_START`, open the app once) and verify with `appops get` on the TV
- [ ] 2.3 On the TCL TV, verify the alarm over YouTube, on an HDMI input, on the home screen, and under the screensaver
- [ ] 2.4 On the TCL TV, verify the alarm after 2 minutes, 1 hour and 8 hours in standby
- [ ] 2.5 Add the placeholder TV input and verify an alarm still fires after unplugging the TV for 10 seconds without opening the app
- [x] 2.6 Keep a clock running in standby with notification access, with the alarm as backup, and verify a one-minute standby test on the TV plays within 10 seconds
- [ ] 2.7 Record the TV build, results and any fallback chosen in `docs/tv-findings.md`, and update design.md if a fallback is needed before continuing

## 3. Prayer times and scheduling

- [x] 3.1 Add prayer-time calculation with methods, Asr opinion and per-prayer shifts, and verify unit tests against published times for at least four cities
- [x] 3.2 Add automatic location from the internet connection with a backup service, and verify tests for each service failing
- [x] 3.3 Add the bundled city list with suggested methods and verify a test that every entry has valid coordinates and time zone
- [x] 3.4 Implement next-event selection (azan, Friday recitation, skip if over five minutes late) and verify unit tests for day, Friday and daylight-saving boundaries
- [x] 3.5 Re-arm after firing, restart, clock and settings changes, and verify with instrumented tests

## 4. Playback

- [ ] 4.1 Implement the session sequence (azan, dua, recitation, pause and resume, stop) and verify unit tests for every transition
- [ ] 4.2 Add audio focus, per-prayer volume and restore, and verify mute and volume return after playback
- [ ] 4.3 Build the azan and dua screens from the approved design and verify Back and Stop end playback
- [ ] 4.4 Keep the chosen azan, Fajr azan and dua on the TV and verify they play offline, stay under 15 MB, and replace the previous choice
- [ ] 4.5 Add USB recording import and verify a recording plays after the drive is removed

## 5. Friday Al-Kahf

- [ ] 5.1 Stream the recitation with reconnect and fallback reciters, and verify with the network off, slow to return, and one host blocked
- [ ] 5.2 Build the recitation screen and verify pause, resume, end, and azan interruption with resume
- [ ] 5.3 Verify it plays once per Friday window for each of the three start times

## 6. Radio

- [ ] 6.1 Load the Quran channel list and the world directory with server fallback and a saved copy, and verify with each server blocked
- [ ] 6.2 Build the channel list, country filter, search, favourites and add-by-address, and verify every control is reachable by remote and favourites survive a restart
- [ ] 6.3 Build the playing screen with reconnect and an unavailable message, and verify MP3, AAC and HLS stations
- [ ] 6.4 Verify an azan and the Friday recitation interrupt the radio and the same station returns afterwards

## 7. Changing backgrounds

- [ ] 7.1 Collect about 20 licensed photos with a credits file, and verify each licence at its source and a total under 10 MB
- [ ] 7.2 Build the blending photo background for azan, dua, recitation and radio, and verify on the TV that playback stays smooth and memory stays steady over a full recitation
- [ ] 7.3 Add an automated contrast check of text over every photo and verify all reach 4.5 to 1
- [ ] 7.4 Build the backgrounds settings and credits, and verify each choice applies to the next playback

## 8. Home, settings and readiness

- [ ] 8.1 Build the home screen and verify screenshots before Fajr, mid-afternoon and after Isha
- [ ] 8.2 Build the azan, prayers, Al-Kahf and location settings, and verify every control is reachable by remote and persists after restart
- [ ] 8.3 Add the first-run screen that retries the lookup, confirms the detected city, offers the city list, and keeps the accepted place, and verify a fresh install reaches a scheduled azan
- [ ] 8.4 Build readiness with permission checks, one-minute test and history, and verify a revoked permission is reported
- [ ] 8.5 Write `docs/install.md` covering developer options and the install script, and verify by following it on the TV

## 9. Final check on the TV

- [ ] 9.1 Run the app for seven days including a Friday, and verify the history shows every enabled azan and Al-Kahf on time
