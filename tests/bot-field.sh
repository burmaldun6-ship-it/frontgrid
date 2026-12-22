#!/usr/bin/env bash
# Pure JVM, no Android SDK or network. Always writes to an explicit output directory.
# Usage: bash tests/bot-field.sh OUTPUT_DIR [path/to/extracted-0.3.1-sources]
set -euo pipefail
here=$(cd -- "$(dirname -- "$0")" && pwd)
root=$(cd -- "$here/.." && pwd)
if (( $# < 1 || $# > 2 )); then echo 'Usage: bash tests/bot-field.sh OUTPUT_DIR [0.3.1_source_dir]' >&2; exit 2; fi
mkdir -p -- "$1"; output=$(cd -- "$1" && pwd)
old=; if [[ $# == 2 ]]; then old=$(cd -- "$2" && pwd); fi
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if command -v javac >/dev/null; then compiler=(javac); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
pkg=app/src/main/java/com/dotstudio/frontgrid
main=com.dotstudio.frontgrid.BotFieldTest

build(){
  local name=$1 board=$2 engine=$3 ai=$4 wire=$5 extra=$6
  local dst="$tmp/$name" sim="$engine/$pkg/Simulation.java"
  mkdir -p "$dst"
  # For the 2x2 experiment copy only the 0.3.1 constructor wiring. Pin-aware AI
  # can therefore run on authored new boards without changing any old game rules.
  if [[ "$wire" == pins ]]; then
    sim="$dst/Simulation.java"
    sed 's/new BotDirector(this,difficulty)/new BotDirector(this,difficulty,new int[][]{{map.routePin(0,-1),map.routePin(0,1)},{map.routePin(1,-1),map.routePin(1,1)}})/' "$engine/$pkg/Simulation.java" > "$sim"
    grep -q 'map.routePin(0,-1)' "$sim"
  fi
  # Historic 0.3.1 had no player sound snapshots. Give only the cross-version
  # Simulation copy a silent cue (zero radius); never mutate either original tree.
  if [[ "$ai" != "$engine" ]] && grep -q 's.lastPlayerNoiseSeq' "$ai/$pkg/BotDirector.java" && ! grep -q 'int lastPlayerNoiseSeq' "$sim"; then
    sed '/final BotDirector director;/a\    int lastPlayerNoiseSeq;\n    float playerNoiseRadius,playerNoiseX,playerNoiseZ;' "$sim" > "$dst/SimCue.java"
    mv -- "$dst/SimCue.java" "$dst/Simulation.java"
    sim="$dst/Simulation.java"
  fi
  local files=("$board/$pkg/MapData.java" "$engine/$pkg/MatchRoster.java" "$engine/$pkg/ArenaSystems.java" "$sim" "$ai/$pkg/BotDirector.java" "$here/BotFieldTest.java")
  if [[ -f "$engine/$pkg/WeaponRhythm.java" ]]; then files+=("$engine/$pkg/WeaponRhythm.java"); fi
  if [[ -f "$ai/$pkg/TeamPlanner.java" ]]; then files+=("$ai/$pkg/TeamPlanner.java"); fi
  if [[ "$extra" == duties ]]; then files+=("$here/BotDutyTest.java"); fi
  "${compiler[@]}" -encoding UTF-8 -sourcepath "$engine/app/src/main/java" -d "$dst" "$here"/arsenal-probe-src/android/graphics/*.java "${files[@]}"
}
measure(){
  java -cp "$tmp/$1" "$main" telemetry "$1" > "$output/$1.csv"
  java -cp "$tmp/$1" "$main" telemetry "$1" 7 > "$output/${1}-4x4.csv"
  echo "Wrote $output/$1.csv and ${1}-4x4.csv"
}
build release "$root" "$root" "$root" stock duties
java -cp "$tmp/release" "$main"
java -cp "$tmp/release" "$main" rosters
java -cp "$tmp/release" com.dotstudio.frontgrid.BotDutyTest
measure release
if [[ -n "$old" ]]; then
  build old031 "$old" "$old" "$old" stock no
  if java -cp "$tmp/old031" "$main" > "$tmp/red.txt" 2>&1; then
    echo 'Unexpectedly green on the supplied 0.3.1 baseline' >&2; exit 1
  fi
  grep -F 'both outer lanes must contain moving NPCs' "$tmp/red.txt" >/dev/null
  echo 'Confirmed: identical motion regression is RED on 0.3.1'
  measure old031
  build oldAI-newMaps "$root" "$old" "$old" stock no; measure oldAI-newMaps
  build newAI-oldMaps "$old" "$old" "$root" stock no; measure newAI-oldMaps
  build newAI-newMaps "$root" "$old" "$root" pins no; measure newAI-newMaps
fi
