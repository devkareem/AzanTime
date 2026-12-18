#!/usr/bin/env bash
# Installs the app on the TV and grants what TCL and Android do not offer in the TV's menus.
#   scripts/install-tv.sh 192.168.1.50          a TV on the same Wi-Fi
#   scripts/install-tv.sh 192.168.1.50:37123    with a port, for Wireless debugging
#   scripts/install-tv.sh emulator-5554         an emulator or USB device
#   scripts/install-tv.sh 192.168.1.50 --quiet  update without opening the app on the TV
# Safe to run again at any time, for example after a TV update resets a permission.
set -euo pipefail

APP=com.azantime.tv
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT/app/build/outputs/apk/tv/app-tv.apk"
ADB="$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")"
TARGET="${1:-}"
QUIET="${2:-}"

[ -n "$TARGET" ] || { echo "Give the TV's IP address, for example: scripts/install-tv.sh 192.168.1.50"; exit 1; }
[ -x "$ADB" ] || { echo "adb was not found. Install Android Studio's platform tools."; exit 1; }
# A fresh clone has no local.properties, so point Gradle at the usual SDK folder unless one is already set.
if [ -z "${ANDROID_HOME:-}" ] && [ ! -f "$ROOT/local.properties" ]; then
  for sdk in "$HOME/Library/Android/sdk" "$HOME/Android/Sdk"; do
    [ -d "$sdk" ] && export ANDROID_HOME="$sdk" && break
  done
fi
echo "Building the app..."
(cd "$ROOT" && ./gradlew -q :app:assembleTv) || exit 1

if [[ "$TARGET" =~ ^[0-9.]+(:[0-9]+)?$ ]]; then
  [[ "$TARGET" == *:* ]] || TARGET="$TARGET:5555"
  echo "Connecting to $TARGET. If the TV asks to allow debugging, choose Allow."
  "$ADB" connect "$TARGET" >/dev/null || true
  for _ in $(seq 1 30); do
    [ "$("$ADB" -s "$TARGET" get-state 2>/dev/null || true)" = device ] && break
    sleep 2
  done
fi
[ "$("$ADB" -s "$TARGET" get-state 2>/dev/null || true)" = device ] || {
  echo "Could not reach $TARGET. Check the address, that USB or Wireless debugging is on, and that you chose Allow."; exit 1; }

tv() { "$ADB" -s "$TARGET" shell "$@" </dev/null; }

echo "TV: $(tv getprop ro.product.manufacturer) $(tv getprop ro.product.model), Android $(tv getprop ro.build.version.release)"
echo "Build: $(tv getprop ro.build.fingerprint)"
"$ADB" -s "$TARGET" install -r "$APK" >/dev/null && echo "Installed."

tv appops set "$APP" SYSTEM_ALERT_WINDOW allow
# TCL's own two switches. Auto start covers restarts; associated start covers the app's own alarm waking it once TCL
# has closed it. The names depend on the firmware, and other brands have neither.
for op in AUTO_START APP_AUTO_START ASSOC_START APP_ASSOC_START; do tv appops set "$APP" "$op" allow >/dev/null 2>&1 || true; done
# Keeps the app's clock running in standby. The app turns off every notification type, so it receives none.
tv cmd notification allow_listener "$APP/$APP.KeeperService"
# TCL turns every app's alarm into the kind Android may hold back while the screen is off, by up to an hour, so an
# azan in standby could be late or skipped. This tells Android not to hold alarms back. It applies to every app on the
# TV, and a TV software update may reset it. To undo:
#   adb shell device_config delete alarm_manager delay_nonwakeup_alarms_while_screen_off
if [[ "$(tv getprop ro.product.manufacturer)" == *TCL* ]]; then
  tv device_config put alarm_manager delay_nonwakeup_alarms_while_screen_off false >/dev/null 2>&1 || true
fi
# Android saves these grants to storage only later, so a power cut soon after installing would lose them.
tv appops write-settings >/dev/null
# Opened once so Android delivers restart events to it. An update of an app that was opened before does not need
# that, and --quiet leaves the TV alone, as when someone is watching it.
if [ "$QUIET" = "--quiet" ]; then echo "Not opened. Open the app on the TV when convenient."
else tv am start -n "$APP/.MainActivity" >/dev/null; fi

echo
echo "Permissions now in place:"
OPS="$(tv appops get "$APP" 2>/dev/null || true)"
ok=0
if grep -q 'SYSTEM_ALERT_WINDOW: allow' <<<"$OPS"; then echo "  yes  appear over other apps"; else echo "  NO   appear over other apps"; ok=1; fi
if [[ "$(tv getprop ro.product.manufacturer)" == *TCL* ]]; then
  if grep -qE '(APP_)?AUTO_START: allow' <<<"$OPS"; then echo "  yes  start after a restart (TCL)"; else echo "  NO   start after a restart (TCL)"; ok=1; fi
  if grep -qE '(APP_)?ASSOC_START: allow' <<<"$OPS"; then echo "  yes  start for its own alarm (TCL)"; else echo "  NO   start for its own alarm (TCL)"; ok=1; fi
  if tv dumpsys alarm | grep -q 'delay_nonwakeup_alarms_while_screen_off=false'; then echo "  yes  alarms on time in standby (TCL)"; else echo "  NO   alarms on time in standby (TCL)"; ok=1; fi
fi
sleep 2 # Android writes this setting a moment after the command returns.
if tv settings get secure enabled_notification_listeners | grep -q "$APP/"; then echo "  yes  clock kept running in standby"; else echo "  NO   clock kept running in standby"; ok=1; fi
if tv dumpsys tv_input | grep -q "$APP/.PlaceholderInputService"; then echo "  yes  restart after a power cut helper"; else echo "  NO   restart after a power cut helper"; ok=1; fi
exit $ok
