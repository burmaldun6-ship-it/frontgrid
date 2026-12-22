#!/usr/bin/env bash
# Host tests. Optional first argument: PNG contact sheet of the actual pod/wave mesh, NOT Android footage.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
android="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo "Set ANDROID_SDK_ROOT and ANDROID_API"; exit 2; }
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
javac -encoding UTF-8 -cp "$android" -d "$work" "$prod"/*.java tests/UtilityFlightTest.java
java -Djava.awt.headless=true -cp "$work:$android" com.dotstudio.frontgrid.UtilityFlightTest "$@"
