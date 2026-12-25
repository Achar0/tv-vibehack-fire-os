#!/usr/bin/env bash
# Keep the launcher that is on the Fire TV now, to be able to go back to it after an update.
# Usage: TV_HOST=<fire-tv-ip> tools/save-firetv.sh [folder]   (default: ~/firetv-rollback/<date and time>)
# To go back: TV_HOST=<fire-tv-ip> <folder>/rollback-firetv.sh
set -euo pipefail
cd "$(dirname "$0")"
T="${TV_HOST:?set TV_HOST to the Fire TV IP address}"; [[ $T == *:* ]] || T="$T:5555"
DIR="${1:-$HOME/firetv-rollback/$(date +%F-%H%M)}"

adb connect "$T" >/dev/null
apk=$(adb -s "$T" shell pm path com.gathin.tvhome | tr -d '\r' | sed -n 's/^package://p')
[ -n "$apk" ] || { echo "The launcher is not on $T."; exit 1; }
mkdir -p "$DIR"
adb -s "$T" pull "$apk" "$DIR/launcher.apk" >/dev/null
(cd "$DIR" && sha256sum launcher.apk > launcher.apk.sha256)
for key in screensaver_components screensaver_enabled; do
  echo "$key=$(adb -s "$T" shell settings get secure "$key" | tr -d '\r')"
done > "$DIR/settings-before.txt"
cp rollback-firetv.sh "$DIR/"
echo "Saved. To go back: TV_HOST=$TV_HOST $DIR/rollback-firetv.sh"
