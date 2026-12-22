#!/usr/bin/env bash
# Build the one-file offline studio. No Android SDK, emulator, browser server or network is needed.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; root="$(cd "$here/.." && pwd)"
out="${1:-$root/build/Frontgrid-Studio.html}"
mkdir -p "$(dirname "$out")"; out="$(cd "$(dirname "$out")" && pwd)/$(basename "$out")"
scratch="$(mktemp -d)"; trap 'rm -rf -- "$scratch"' EXIT
cd "$root"
javac_cmd=(javac)
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
if ! command -v javac >/dev/null;then javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
"${javac_cmd[@]}" -encoding UTF-8 -sourcepath app/src/main/java:tests/arsenal-probe-src:tests/render-probe-src \
    -d "$scratch/classes" tests/arsenal-probe-src/android/graphics/*.java tests/render-probe-src/android/content/*.java \
    studio/src/com/dotstudio/frontgrid/StudioExport.java
java -Djava.awt.headless=true -cp "$scratch/classes" com.dotstudio.frontgrid.StudioExport "$scratch/export"
python3 studio/pack.py "$scratch/export" "$out"
