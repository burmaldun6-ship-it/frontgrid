#!/usr/bin/env bash
# Real Arsenal.drawHeldPreview on host Canvas, exact current and optional 0.6.0; no device actions.
set -euo pipefail
if (( $# < 1 || $# > 2 )); then echo 'Usage: tests/armory-wide-probe.sh OUTPUT_DIR [0.6.0_SOURCE_DIR]' >&2; exit 2; fi
tests=$(cd "$(dirname "$0")" && pwd)
checkout=$(cd "$tests/.." && pwd)
out=$1
mkdir -p "$out"; out=$(cd "$out" && pwd)
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
temp=$(mktemp -d)
trap 'rm -rf -- "$temp"' EXIT
compiler=(javac)
if ! command -v javac >/dev/null; then compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
render(){
    local label=$1 path=$2 verify=$3 dest="$temp/$1"
    mkdir -p "$dest"
    local src="$path/app/src/main/java" mock="$tests/arsenal-probe-src"
    "${compiler[@]}" -encoding UTF-8 -sourcepath "$src:$mock" -d "$dest" \
      "$src/com/dotstudio/frontgrid/Arsenal.java" "$mock"/android/graphics/*.java \
      "$tests/armory-wide-probe-src/com/dotstudio/frontgrid/ArmoryWideProbe.java"
    java -Djava.awt.headless=true -cp "$dest" com.dotstudio.frontgrid.ArmoryWideProbe "$verify" > "$out/$label.csv"
    echo "Wrote $out/$label.csv"
}
if [[ $# == 2 ]]; then render previous "$(cd "$2" && pwd)" observe; fi
render current "$checkout" "${ARMORY_OBSERVE_ONLY:-verify}"
