#!/bin/bash
# Writes update.json, which the app reads to find new versions. Used by the GitHub build.
# Usage: describe-release.sh <version> <path to the APK>
set -euo pipefail
OUT=$(dirname "$2")
git log -1 --format=%B > "$OUT/notes.txt"
IFS=. read -r MAJOR MINOR PATCH <<< "$1"
jq -n --arg name "$1" --arg apk "$(basename "$2")" --rawfile notes "$OUT/notes.txt" \
  --arg sha256 "$(sha256sum "$2" | cut -d' ' -f1)" \
  --argjson size "$(stat -c %s "$2")" \
  --argjson code "$((10#$MAJOR * 10000 + 10#$MINOR * 100 + 10#${PATCH:-0}))" \
  '{versionCode: $code, versionName: $name, apk: $apk, size: $size, sha256: $sha256, notes: $notes}' > "$OUT/update.json"
cat "$OUT/update.json"
