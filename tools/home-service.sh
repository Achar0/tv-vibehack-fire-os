# shellcheck shell=bash
# The launcher's Home service on a Fire TV, for the scripts that turn it on or off. Source this file;
# $T must hold the adb address of the TV. Other apps' accessibility services stay as they are.
HOME_SERVICE=com.gathin.tvhome/com.gathin.tvhome.TvAccessibilityService

# The services of other apps, in Android's own format (separated by colons).
other_services() {
  adb -s "$T" shell settings get secure enabled_accessibility_services </dev/null | tr -d '\r' | tr ':' '\n' |
    { grep -vE '^(null)?$|^com\.gathin\.tvhome/' || true; } | paste -sd: -
}

home_service_off() {
  local others; others=$(other_services)
  if [ -n "$others" ]; then
    adb -s "$T" shell "settings put secure enabled_accessibility_services '$others'"
  else
    adb -s "$T" shell settings delete secure enabled_accessibility_services >/dev/null
  fi
}

# Installing an update stops the service, and writing the same list back does not start it again. A force stop also
# marks it as crashed, and the mark goes away only when Android sees the service leave the list. So: on, off, on.
home_service_on() {
  local others; others=$(other_services)
  local list="${others:+$others:}$HOME_SERVICE"
  adb -s "$T" shell "settings put secure enabled_accessibility_services '$list'"
  sleep 1
  home_service_off
  sleep 1
  adb -s "$T" shell "settings put secure enabled_accessibility_services '$list'"
  adb -s "$T" shell settings put secure accessibility_enabled 1
  for _ in $(seq 1 20); do
    [[ $(adb -s "$T" shell dumpsys activity services com.gathin.tvhome </dev/null) == *TvAccessibilityService* ]] && return 0
    sleep 0.5
  done
  echo "Fire OS did not start the Home service. Check it with: adb shell dumpsys accessibility" >&2
  return 1
}
