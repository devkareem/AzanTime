# AzanTime · الأذان

An Arabic app for Google TV and Android TV that plays the azan at every prayer time, then the dua after it, over whatever the TV is showing, and wakes the TV from standby to do it. It also plays Surah Al-Kahf every Friday and has a radio for Quran channels and stations from around the world.

<p dir="rtl" align="right">
تطبيق عربي لتلفاز Google TV و Android TV يرفع الأذان في وقت كل صلاة ثم دعاء ما بعد الأذان، فوق أي شيء يعمل على التلفاز، ويوقظ التلفاز من وضع الاستعداد. ويشغّل سورة الكهف كل جمعة، وفيه إذاعات القرآن الكريم وإذاعات العالم.
</p>

![The home screen: today's prayer times on the sun's path](docs/screenshots/home.jpg)

No Google account, no Play Store, no ads, no tracking. You install it from a computer and it runs on the TV by itself.

## Screens

| | |
|---|---|
| ![The azan screen](docs/screenshots/azan.jpg) **The azan.** Opens by itself at prayer time over any app. | ![The dua screen](docs/screenshots/dua.jpg) **The dua.** Follows the azan, with its text on screen. |
| ![Surah Al-Kahf](docs/screenshots/kahf.jpg) **Surah Al-Kahf.** Every Friday, streamed, with three reciters to choose from. | ![The azan with another photo](docs/screenshots/azan-2.jpg) **Changing photos.** Mosques or nature, a new one every 30 seconds. |
| ![Quran radio channels](docs/screenshots/radio.jpg) **Quran radio.** About 180 channels, one per reciter, plus national Quran stations. | ![A station playing](docs/screenshots/radio-playing.jpg) **Now playing.** The radio steps aside for the azan and comes back after the dua. |
| ![World radio](docs/screenshots/radio-world.jpg) **World radio.** Search, filter by country, add a station by its address, keep favourites. | ![Choosing the azan](docs/screenshots/settings-azan.jpg) **Choice of azan.** Eight recordings, and a separate one for Fajr. |
| ![Per-prayer settings](docs/screenshots/settings-prayers.jpg) **Each prayer its own way.** On or off, wake the TV or not, volume, and a time adjustment. | ![Readiness check](docs/screenshots/settings-ready.jpg) **Is the TV ready?** A checklist, a one-minute test, and a log of every azan. |

## What it does

**Azan and dua**

- Calculates the five prayer times on the TV itself, with no internet needed after the first run
- Opens full screen at each prayer time and plays the azan, then the dua
- Pauses whatever was playing (YouTube, Netflix, live TV), and hands the TV back afterwards
- Turns the TV on from standby
- Eight azan recordings to choose from, and a separate Fajr azan with "الصلاة خير من النوم"
- Volume that follows your household: a little above where the TV is now, back to where it was afterwards
- The remote's Back button stops it at any moment

**Surah Al-Kahf on Fridays**

- Plays every Friday at a time you choose: an hour before Dhuhr, an hour after sunrise, or Thursday night after Isha
- Three reciters: Mishary Alafasy, Mohamed Siddiq El-Minshawi, Mahmoud Khalil Al-Hussary
- Streamed, so it takes no space on the TV
- Pauses for an azan and continues from the same second

**Radio**

- National Quran radio stations (Cairo, Saudi Arabia, Qatar, Nablus) and about 180 reciter channels
- Stations from around the world through the Radio Browser directory, with search and a country filter
- Add any station by its stream address
- Favourites

**Around it**

- Finds your city from the internet connection on first run, or pick from about 2,100 cities by name
- Calculation method suggested by country, and changeable. Hanafi Asr. Per-prayer time adjustments.
- Photos of mosques or nature behind the azan, the dua, the recitation and the radio, or a plain colour
- Hijri and Gregorian dates
- Western digits (0–9) by default, Eastern Arabic digits (٠–٩) as an option
- Use your own azan recording from a USB drive
- Everything is driven with the TV remote's arrows, OK and Back

## What you need

- A TV or box running **Android TV / Google TV 14 or newer**
- A computer on the same Wi-Fi with [Android Studio](https://developer.android.com/studio) (for the Android SDK and `adb`) and Java 17. The install script is a bash script, written and tested on macOS.
- About 15 minutes

The app has been built for and tested on a TCL Google TV (Android 14). TCL's software blocks apps from starting themselves, so the install script grants a few TCL permissions. On other brands those steps are skipped harmlessly, but the app has not been tested there. See [Status](#status).

## Install

**On the TV, once**

1. Settings → System → About. Press OK on **Android TV OS build** seven times, until it says you are a developer.
2. Settings → System → Developer options. Turn on **USB debugging**.
3. Settings → Network & Internet. Note the TV's IP address.

**On the computer**

```bash
git clone https://github.com/devkareem/AzanTime.git
```

```bash
cd AzanTime
```

```bash
scripts/install-tv.sh 192.168.1.50
```

Use your TV's own address in the last command. The first time, the TV asks whether to allow debugging from this computer: tick **Always allow** and choose **Allow**.

The script builds the app, installs it, and grants what the TV's menus do not offer:

| Permission | Why |
|---|---|
| Appear over other apps | So the azan can open over whatever is playing |
| Notification access | Android keeps the app's clock running in standby. The app turns off every notification type and reads none. |
| TCL auto start and associated start | So TCL's software lets the app start after a restart and for its own alarm |
| Alarms on time in standby (TCL only) | TCL holds every app's alarms back while the screen is off, by up to an hour. This TV-wide setting stops that, for all apps. A TV software update may reset it; run the script again. |

It ends with a checklist that should read **yes** on every line. Run it again at any time to update the app or to repair it after a TV software update. Add `--quiet` to update without opening the app on the TV.

**First run**

1. Open **الأذان** from the TV's apps.
2. It finds your city and shows today's prayer times. Press **هذا موقعي** if it is right, or choose another city.
3. Open الإعدادات → الجاهزية and press **جرّب الأذان بعد دقيقة**. Turn the TV off with the remote. A minute later it should turn itself on and play the azan and the dua.

On first run the app downloads the azan and dua recordings you chose (a few megabytes) and keeps them on the TV, so the azan plays even when the internet is down.

More detail, and what to do if something does not play, is in [docs/install.md](docs/install.md).

## How it works

- **Prayer times** come from the open-source [Adhan](https://github.com/batoulapps/adhan-kotlin) library, on the TV.
- **A small clock service** watches for the next prayer, with one exact Android alarm as a backup. Whichever notices first plays the azan, and the other stands down. This is what makes it work in standby, where TVs delay ordinary alarms.
- **The azan screen** is a full-screen activity that turns the screen on and takes audio focus, which is how other apps know to pause.
- **Recordings** are fetched once from public sources and checked against a fingerprint before use. **Recitation and radio are streamed** and never stored.
- **Your location** is looked up once from your internet connection (city level), then kept on the TV. There are no accounts and no analytics; the app only contacts the sources listed under [Credits and licences](#credits-and-licences).

The reasoning behind each decision is in the [technical design](openspec/changes/build-azan-tv-app/design.md), and what was learned on a real TV is in [docs/tv-findings.md](docs/tv-findings.md).

## Status

This is a young project, built for one household's TV and shared in case it is useful to others.

| | |
|---|---|
| Tested | 93 unit tests and 20 on-device tests. Every feature run by hand on a Google TV emulator (Android 14). On a TCL Google TV: the azan over YouTube and from standby. Fajr after a night in standby played, 4 minutes late; the fix for that is in and waiting for its second night. |
| Not yet tested | Recovery after a power cut, HDMI inputs, the screensaver, a real USB drive, any TV brand other than TCL |
| Known limits | Android 14 or newer only. Arabic interface only. Installed from a computer, not from an app store. |

If you try it on another TV, an issue saying what worked and what did not is very welcome.

## Development

```bash
./gradlew testDebugUnitTest
```

```bash
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest
```

```bash
tools/check_sources.sh
```

The first runs the unit tests on your computer. The second needs a running emulator and refuses to run on anything else, because it erases the app's settings and removes the app. The third checks that every recording address still answers and still matches its fingerprint.

| Folder | What is in it |
|---|---|
| `app/` | The app. Kotlin, Jetpack Compose, Media3. |
| `testplayer/` | A stand-in for a video app, for testing takeover on an emulator |
| `scripts/` | The install script |
| `tools/` | Builds the city list, checks the recording sources |
| `docs/` | Install guide, TV findings, screenshots |
| `openspec/` | The plan this was built from: proposal, design, specs and tasks |

The project was planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec). To check the plan (needs Node 22 or newer):

```bash
npx @fission-ai/openspec@2.4.1 validate build-azan-tv-app --strict
```

## Credits and licences

The code is under the [MIT licence](LICENSE). Other people's work that comes with it keeps its own licence:

| What | From | Licence |
|---|---|---|
| Prayer time calculation | [Adhan](https://github.com/batoulapps/adhan-kotlin) by Batoul Apps | MIT |
| Playback | [AndroidX Media3](https://github.com/androidx/media) | Apache 2.0 |
| Photos | Wikimedia Commons. Each photo's author and licence is in [credits.json](app/src/main/assets/photos/credits.json) and in the app under الإعدادات → الخلفيات. | CC BY, CC BY-SA, CC0 or public domain, per photo |
| Fonts | Reem Kufi, IBM Plex Sans Arabic, Amiri | SIL Open Font License |
| City list | [GeoNames](https://www.geonames.org), with Arabic names from Wikidata | CC BY 4.0 and CC0 |
| Quran radio channels and recitation | [mp3quran.net](https://www.mp3quran.net) | Streamed from their servers |
| World radio directory | [Radio Browser](https://www.radio-browser.info) | Public community directory |
| Location lookup | GeoJS and ipwho.is | Public services |

Azan and dua recordings are **not** part of this repository. The app downloads them on the TV from public sources, listed in [Catalog.kt](app/src/main/java/com/azantime/tv/audio/Catalog.kt). They belong to their reciters and publishers.
