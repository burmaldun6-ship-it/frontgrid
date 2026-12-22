#!/usr/bin/env bash
# Exact app art: transparent indexed side/held files and host contact sheets. No Android emulator.
set -euo pipefail
cd "$(dirname "$0")/.."
[[ $# = 1 ]] || { echo "Usage: $0 OUTPUT_DIR" >&2; exit 2; }
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
temp="$(mktemp -d)"
trap 'rm -rf -- "$temp"' EXIT
pkg=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
javac_cmd=(javac)
if ! command -v javac >/dev/null; then javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${javac_cmd[@]}" -encoding UTF-8 -sourcepath "app/src/main/java:$mock" -d "$temp" \
    "$pkg/Arsenal.java" "$mock"/android/graphics/*.java tests/roster-art-proof-src/com/dotstudio/frontgrid/RosterArtProof.java
java -Djava.awt.headless=true -cp "$temp" com.dotstudio.frontgrid.RosterArtProof "$1"
