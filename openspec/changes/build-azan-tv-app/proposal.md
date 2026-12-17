# Proposal

## Why

The household wants the azan to be heard from the living-room TCL Google TV at every prayer time, without anyone opening an app or keeping a phone nearby. The azan apps found in research rely on casting from a phone or a smart speaker; none was confirmed to run on the TV itself, interrupt what is playing, and wake it from standby.

## What Changes

- A new Arabic, right-to-left Google TV app, installed manually over ADB. No Google account, store listing, server or analytics.
- Prayer times calculated on the TV. The location is found automatically once and can be changed; after that no internet is needed.
- At each enabled prayer, the app comes to the front, stops other audio, plays the chosen azan, then the dua after the azan.
- The same happens when the TV is idle or in standby. A TV that is unplugged or fully powered down cannot be woken by any app.
- Every Friday, Surah Al-Kahf plays automatically at a chosen time. If an azan falls due, the recitation pauses and then resumes.
- Live radio: Quran channels, stations worldwide, search and favourites. Radio gives way to the azan and returns afterwards.
- Full-screen photos of mosques or nature that change while an azan, dua, recitation or radio station plays.
- Settings for azan voice, a separate Fajr azan, volume and wake behaviour per prayer, dua, Al-Kahf, location and calculation.
- A readiness page that shows which TV permissions are in place and runs a real test azan.

Out of scope for this change: Play Store release, phone companion app, iqama timers, Ramadan features, verse-by-verse highlighting, other surahs on demand, radio behind other apps or with the screen off.

## Capabilities

### New Capabilities

- `prayer-times`: calculating the five daily prayer times on the TV for a chosen place and method.
- `azan-playback`: playing the azan and the dua that follows, including voices, volume and stopping.
- `tv-takeover`: interrupting whatever the TV is doing, waking it from standby, and handing it back.
- `friday-kahf`: the automatic weekly recitation of Surah Al-Kahf.
- `radio`: finding and playing live radio stations.
- `playback-backgrounds`: the changing photos behind the azan, Quran and radio.
- `app-settings`: the Arabic home and settings screens, operated by remote.
- `tv-readiness`: checking and proving that the TV will let the app run on time.

### Modified Capabilities

None.

## Impact

- New Android TV project in this repository. There is no existing code.
- Dependencies: an open-source prayer-time library and Android's media and TV interface libraries.
- The TV owner enables developer options once, and installs from a computer over ADB with a script that also grants the permissions.
- Audio: azan and dua recordings and the recitation come from public collections. Al-Kahf is streamed and never stored. Only the chosen azan, Fajr azan and dua are kept, about 6 MB. Recordings stay out of the repository because most carry no clear licence for the recording itself.
