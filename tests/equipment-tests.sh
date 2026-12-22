#!/usr/bin/env bash
# Runs against the actual game state and renders the exact WAVs the Android loader uses.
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
if [[ "${3:-}" == baseline ]]; then
    "${j[@]}" -encoding UTF-8 -cp "$android" -d "$work" "$prod"/*.java "$base/tests/SoundReportProbe.java"
    java -cp "$work:$android" com.dotstudio.frontgrid.SoundReportProbe "$2" baseline
else
    "${j[@]}" -encoding UTF-8 -cp "$android" -d "$work" "$prod"/*.java "$base/tests/"{ArmorTest,SoundReportProbe}.java
    java -cp "$work:$android" com.dotstudio.frontgrid.ArmorTest
    java -cp "$work:$android" com.dotstudio.frontgrid.SoundReportProbe "${@:2}"
fi
