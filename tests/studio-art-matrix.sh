#!/usr/bin/env bash
# Read exact source argument if given; does not mutate app or require Android.
set -euo pipefail
cd "$(dirname "$0")/.."
if (( $# < 1 || $# > 2 )); then echo "Usage: $0 ABSOLUTE_OUTPUT_DIRECTORY [SOURCE_DIRECTORY]" >&2; exit 2; fi
source_dir="$(cd "${2:-.}" && pwd)"
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
javac_cmd=(javac)
if ! command -v javac >/dev/null;then javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
pkg="$source_dir/app/src/main/java/com/dotstudio/frontgrid"
mock=tests/arsenal-probe-src
"${javac_cmd[@]}" -encoding UTF-8 -sourcepath "$source_dir/app/src/main/java:$mock" -d "$temp" \
    "$pkg"/{Arsenal,ScopeArt,RifleOpticArt,ReticleArt}.java "$mock"/android/graphics/*.java tests/StudioArtMatrix.java
java -Djava.awt.headless=true -cp "$temp" com.dotstudio.frontgrid.StudioArtMatrix "$1"

