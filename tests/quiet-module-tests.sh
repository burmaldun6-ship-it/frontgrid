#!/usr/bin/env bash
# Standalone simulator/WAV test followed by an independent low and Ultra vector raster probe.
set -euo pipefail
base=$(cd "$(dirname "$0")/.." && pwd)
checkout=$(cd "${1:-$base}" && pwd)
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
android="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo "Set ANDROID_SDK_ROOT and ANDROID_API"; exit 2; }
j=(javac)
if ! command -v javac >/dev/null; then j=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
prod="$checkout/app/src/main/java/com/dotstudio/frontgrid"
probe="$base/tests/arsenal-probe-src"
mkdir -p "$work/runtime" "$work/vector"
"${j[@]}" -encoding UTF-8 -cp "$android" -d "$work/runtime" "$prod"/*.java "$base/tests/QuietModuleTest.java"
java -cp "$work/runtime:$android" com.dotstudio.frontgrid.QuietModuleTest
"${j[@]}" -encoding UTF-8 -sourcepath "$checkout/app/src/main/java:$probe" -d "$work/vector" \
    "$prod"/{Arsenal,Settings,WeaponRhythm,QuietModuleState,QuietModuleArt}.java \
    "$probe"/android/{content,graphics}/*.java "$base/tests/quiet-module-probe-src/com/dotstudio/frontgrid/QuietModuleArtTest.java"
if [[ $# -ge 2 ]]; then
    java -Djava.awt.headless=true -cp "$work/vector" com.dotstudio.frontgrid.QuietModuleArtTest "$2"
else
    java -Djava.awt.headless=true -cp "$work/vector" com.dotstudio.frontgrid.QuietModuleArtTest
fi
