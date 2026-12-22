#!/usr/bin/env bash
# Compares an ordinary centered first shot through real Game.spec/Simulation.step on all arenas.
set -euo pipefail
if (( $# < 1 || $# > 2 )); then echo 'Usage: tests/aim-entry.sh OUTPUT_DIR [PREVIOUS_SOURCE_DIR]' >&2; exit 2; fi
tests=$(cd "$(dirname "$0")" && pwd)
new=$(cd "$tests/.." && pwd)
out=$1
mkdir -p "$out"; out=$(cd "$out" && pwd)
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
android="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo 'Set ANDROID_SDK_ROOT to a local SDK'; exit 2; }
temp=$(mktemp -d)
trap 'rm -rf -- "$temp"' EXIT
measure(){
    local label=$1 path=$2 dest="$temp/$1"
    mkdir -p "$dest"
    javac -encoding UTF-8 -cp "$android" -d "$dest" "$path"/app/src/main/java/com/dotstudio/frontgrid/*.java "$tests/AimEntryComparison.java"
    java -cp "$dest:$android" com.dotstudio.frontgrid.AimEntryComparison "${map_limit[@]}" > "$out/$label.csv"
    echo "Wrote $out/$label.csv"
}
map_limit=()
# Older releases have only the three original maps. Compare exactly those when
# requested; without a baseline, cover every map in the selected build.
if [[ $# == 2 ]]; then map_limit=(3); fi
measure current "$new"
if [[ $# == 2 ]]; then measure previous "$(cd "$2" && pwd)"; fi
