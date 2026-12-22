#!/usr/bin/env bash
# No device, network or signing key needed. The SDK jar is used to link the original catalog.
set -euo pipefail
cd "$(dirname "$0")/../.."
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
jar="${ANDROID_JAR:-$sdk/platforms/android-${ANDROID_API:-35}/android.jar}"
if [[ ! -f "$jar" ]]; then echo "Set ANDROID_SDK_ROOT or ANDROID_JAR" >&2; exit 2; fi
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
compiler=(javac)
if ! command -v javac >/dev/null; then compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${compiler[@]}" -encoding UTF-8 -cp "$jar" -sourcepath app/src/main/java -d "$out" tests/lan/ArenaMatchTest.java
java -cp "$out:$jar" com.dotstudio.frontgrid.ArenaMatchTest
