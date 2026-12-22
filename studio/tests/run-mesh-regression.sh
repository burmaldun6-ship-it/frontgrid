#!/usr/bin/env bash
# Use an optional 0.7.4 source tree for the before comparison.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
root=${1:-$(cd "$here/../.." && pwd)}
shift || true
cd "$root"
if command -v javac >/dev/null; then compile=(javac); else compile=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
src=app/src/main/java/com/dotstudio/frontgrid
mapfile -t helpers < <(find tests/render-probe-src -type f -name '*.java')
"${compile[@]}" -encoding UTF-8 -sourcepath app/src/main/java -d "$out" tests/arsenal-probe-src/android/graphics/*.java "${helpers[@]}" \
    "$src/WorldRenderer.java" "$src/SmokeOcclusion.java" "$src/UtilityWorld.java" "$src/UtilityGuide.java" "$src/ArenaLandscape.java" "$src/MapData.java" "$src/Settings.java" "$src/MatchRoster.java" "$src/TeamBrand.java" "$src/MatchMode.java" \
    "$here/NpcHeldSeamTest.java"
java -cp "$out" com.dotstudio.frontgrid.NpcHeldSeamTest "$@"
java -cp "$out" com.dotstudio.frontgrid.NpcHeldMeshTest
if [[ "${1:-}" != --baseline && -f tests/render-probe-src/com/dotstudio/frontgrid/NpcSculptLodTest.java ]];then
    java -cp "$out" com.dotstudio.frontgrid.NpcSculptLodTest
fi
java -cp "$out" com.dotstudio.frontgrid.RendererProbe
