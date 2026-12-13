#!/usr/bin/env bash
# Spring only scans the package of your @SpringBootApplication class (and below). If your main class is NOT in
# com.spatialaudio.audioconverter, run this once so all HoloSound code moves into YOUR package:
#
#   tools/rename-package.sh com.spatialaudio.audio_converter
#
set -euo pipefail
NEW="${1:?usage: rename-package.sh <your.base.package>}"
OLD="com.spatialaudio.audioconverter"
[ "$NEW" = "$OLD" ] && { echo "already $OLD"; exit 0; }
cd "$(dirname "$0")/.."
OLD_DIR="src/main/java/${OLD//.//}"
NEW_DIR="src/main/java/${NEW//.//}"
[ -d "$OLD_DIR" ] || { echo "nothing to do: $OLD_DIR not found"; exit 1; }
mkdir -p "$NEW_DIR"
cp -R "$OLD_DIR"/. "$NEW_DIR"/
rm -rf "$OLD_DIR"
# remove now-empty parent dirs of the old package
rmdir -p "$(dirname "$OLD_DIR")" 2>/dev/null || true
grep -rl "$OLD" src tools 2>/dev/null | xargs -r sed -i "s/${OLD//./\\.}/$NEW/g"
echo "Moved to $NEW"
