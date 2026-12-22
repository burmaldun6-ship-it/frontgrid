#!/usr/bin/env bash
# Host proof: uses the exact production PCM and the gains passed to native SoundPool.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
android="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo "Set ANDROID_SDK_ROOT and ANDROID_API"; exit 2; }
j=(javac)
if ! command -v javac >/dev/null;then j=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
tmp="$(mktemp -d)"
trap 'rm -rf -- "$tmp"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
"${j[@]}" -encoding UTF-8 -cp "$android" -d "$tmp" "$prod"/*.java tests/SpatialAudioTest.java
java -Djava.awt.headless=true -cp "$tmp:$android" com.dotstudio.frontgrid.SpatialAudioTest "$@"
