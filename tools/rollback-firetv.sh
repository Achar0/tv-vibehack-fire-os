#!/usr/bin/env bash
# Put the Fire TV back on the launcher it had before an update. Run it from the folder that tools/save-firetv.sh made:
#   TV_HOST=<fire-tv-ip> ./rollback-firetv.sh
# Works offline. Same package, key and versionCode, so `install -r` works in both directions.
set -euo pipefail
cd "$(dirname "$0")"
: "${TV_HOST:?set TV_HOST to the Fire TV IP address, e.g. TV_HOST=192.168.1.50 $0}"
T="$TV_HOST"; [[ $T == *:* ]] || T="$T:5555"
SVC=com.gathin.tvhome/com.gathin.tvhome.TvAccessibilityService

APK=launcher.apk
sha256sum -c "$APK.sha256" >/dev/null || { echo "$APK is missing or damaged: not installing."; exit 1; }

adb connect "$T" >/dev/null
adb -s "$T" install -r "$APK"
for permission in ACCESS_FINE_LOCATION WRITE_SECURE_SETTINGS READ_LOGS; do   # an older build may not ask for them all
  adb -s "$T" shell pm grant com.gathin.tvhome android.permission.$permission 2>/dev/null || true
done

# The screensaver the TV had then; without that file, Fire OS's own.
if [ -f settings-before.txt ]; then
  while IFS='=' read -r key value; do
    if [ "$value" = "null" ] || [ -z "$value" ]; then
      adb -s "$T" shell settings delete secure "$key" </dev/null >/dev/null || true
    else
      adb -s "$T" shell settings put secure "$key" "$value" </dev/null || true
    fi   # (without </dev/null, adb would read the rest of the file)
  done < settings-before.txt
else
  echo "No settings-before.txt: resetting the screensaver to Fire OS's default."
  adb -s "$T" shell settings delete secure screensaver_components >/dev/null || true
fi

# A reinstall unbinds the Home service: take it out of Android's list and put it back, without touching
# other apps' services. (tools/home-service.sh does the same; this script must work away from the repo.)
others=$(adb -s "$T" shell settings get secure enabled_accessibility_services | tr -d '\r' | tr ':' '\n' |
  { grep -vE '^(null)?$|^com\.gathin\.tvhome/' || true; } | paste -sd: -)
if [ -n "$others" ]; then
  adb -s "$T" shell "settings put secure enabled_accessibility_services '$others'"
else
  adb -s "$T" shell settings delete secure enabled_accessibility_services >/dev/null
fi
sleep 1
adb -s "$T" shell "settings put secure enabled_accessibility_services '${others:+$others:}$SVC'"
adb -s "$T" shell settings put secure accessibility_enabled 1
for _ in $(seq 1 20); do
  [[ $(adb -s "$T" shell dumpsys accessibility) == *"Enabled services:"*"$SVC"* ]] && break
  sleep 0.5
done
sleep 1
adb -s "$T" shell am start -n com.gathin.tvhome/.MainActivity >/dev/null
echo "The earlier launcher is back. Press Home on the remote to check."
