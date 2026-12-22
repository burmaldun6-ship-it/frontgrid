#!/usr/bin/env bash
# Production GameHud, map renderer and simulation compiled with small host Android adapters.
# The pause/result Activity / EGL / Android dispatcher still need native UI smoke testing.
set -euo pipefail
root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$root"
out="${1:-.check/fullmap}"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
base="tests/arsenal-probe-src"
probe="tests/fullmap-probe-src"
source_root="$(realpath -e "${2:-.}")"
src="$source_root/app/src/main/java/com/dotstudio/frontgrid"
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
j=(javac)
if ! command -v javac >/dev/null;then j=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
"${j[@]}" -encoding UTF-8 -sourcepath "$source_root/app/src/main/java" -d "$tmp" "$src"/{GameHud,FullMapGesture,MapOverlayArt}.java \
   "$base"/android/content/*.java "$base"/android/graphics/{Matrix,RadialGradient,Shader}.java \
   $(find "$probe" -name '*.java' -print)
java -Djava.awt.headless=true -cp "$tmp" com.dotstudio.frontgrid.FullMapInputAndVisualTest "$out"


java -Djava.awt.headless=true -cp "$tmp" com.dotstudio.frontgrid.UtilityExclusiveTest
