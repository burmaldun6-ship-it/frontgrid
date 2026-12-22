#!/usr/bin/env bash
# Host check, no phone/Android runtime. Uses Android SDK types only to compile the real catalog.
# Usage: bash tests/m24-bot-benchmark.sh OUTPUT_DIR PATH_TO_EXTRACTED_0.6.1 [COUNTS]
set -euo pipefail
here=$(cd -- "$(dirname -- "$0")" && pwd)
root=$(cd -- "$here/.." && pwd)
if (($#<2||$#>3));then echo 'Usage: m24-bot-benchmark.sh OUTPUT_DIR PATH_TO_EXTRACTED_0.6.1 [COUNTS]' >&2;exit 2;fi
old=$(cd -- "$2" && pwd); mkdir -p -- "$1"; output=$(cd -- "$1" && pwd)
sizes=${3:-7,11,1}
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if command -v javac >/dev/null; then compiler=(javac); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}
jar="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
if [[ ! -f "$jar" ]];then echo "Set ANDROID_SDK_ROOT with Android API ${ANDROID_API:-35} installed." >&2;exit 2;fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
pkg=app/src/main/java/com/dotstudio/frontgrid
main=com.dotstudio.frontgrid.M24BotBenchmark
build(){
    local label=$1 base=$2 src="$2/$pkg" dst="$work/$1"
    mkdir -p "$dst"
    python3 - "$src/BotDirector.java" "$dst/BotDirector.java" <<'PY'
from pathlib import Path
import sys
a,b=map(Path,sys.argv[1:])
s=a.read_text()
assert s.count('// NPC_SHOT_BEFORE_PROBE')==s.count('// NPC_SHOT_PROBE')==1
b.write_text(s.replace('// NPC_SHOT_BEFORE_PROBE','int before=o.hp;')
              .replace('// NPC_SHOT_PROBE','M24BotBenchmark.npcShot(s,a,o,before);'))
PY
    local source=()
    for type in MapData MatchRoster Simulation ArenaSystems QuietModuleState TeamPlanner WeaponRhythm AimTuning Arsenal ExpeditionCatalog ExpeditionArt HeldWeaponArt SideProfileArt QuietModuleArt; do
        source+=("$src/$type.java")
    done
    "${compiler[@]}" -encoding UTF-8 -cp "$jar" -sourcepath "$base/app/src/main/java" -d "$dst" "${source[@]}" "$dst/BotDirector.java" "$here/BotFieldTest.java" "$here/M24BotBenchmark.java"
    java -cp "$dst:$jar" "$main" "$label" "$sizes" > "$output/$label.csv"
    echo "Wrote $output/$label.csv"
}
build old061 "$old"
if [[ ${BASELINE_ONLY:-0} != 1 ]]; then build release "$root"; fi
