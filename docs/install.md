# Installing on the TV

Everything is done from a Mac on the same Wi-Fi as the TV. No Google account is needed.

## Once, on the TV

1. Settings → System → About. Press OK on **Android TV OS build** seven times, until it says you are a developer.
2. Settings → System → Developer options. Turn on **USB debugging**.
3. Settings → Network & Internet. Note the TV's IP address.

## On the Mac

You need Android Studio (for its SDK and `adb`) and Java 17.

    scripts/install-tv.sh 192.168.1.50

The script builds the app first. Add `--quiet` to update without opening the app on the TV, for example while someone is watching it. Do not update while an azan is playing: installing stops it.

The first time, the TV asks whether to allow debugging from this computer. Tick **Always allow** and choose **Allow**.

The script installs the app and grants what the TV's own menus do not offer:

| Permission | Why |
|---|---|
| Appear over other apps | So the azan can open over whatever is playing |
| Notification access | Android keeps the app's clock running in standby. The app turns off every notification type and receives none. |
| TCL auto start and associated start | So TCL's software lets the app start after a restart and for its own alarm |
| Alarms on time in standby (TCL only) | TCL holds every app's alarms back while the screen is off, by up to an hour. This TV-wide setting stops that, for all apps. A TV software update may reset it; run the script again. |

It ends with a list that should read **yes** on every line. It is safe to run again at any time, and running it is also how to update the app or to repair it after a TV software update.

## First run

Open **الأذان** from the TV's apps. It finds your city from the internet connection and shows today's prayer times. Press **هذا موقعي** if it is right, or choose another city.

Then open الإعدادات → الجاهزية and press **جرّب الأذان بعد دقيقة**. Turn the TV off with the remote. It should turn itself on a minute later and play the azan and the dua.

## Afterwards

Turn **USB debugging** off again if you like. The app keeps working. You will need it on again to update.

To remove the app: Settings → Apps → الأذان → Uninstall. On a TCL, the alarm setting stays as the script left it; to put it back:

    adb shell device_config delete alarm_manager delay_nonwakeup_alarms_while_screen_off

## If something does not play

Open الإعدادات → الجاهزية. Every line should have a green tick; a yellow one says what to do. **السجل** lists what happened to each recent azan.

`tools/check_sources.sh` checks that every recording's address still works.
