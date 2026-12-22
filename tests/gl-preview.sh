#!/usr/bin/env bash
# Generates native GLES screenshots of the world (not Android's HUD or Activity).
set -euo pipefail
base=$(cd "$(dirname "$0")/.." && pwd)
checkout=$(cd "${1:-$base}" && pwd)
output="${2:-$base/screens-render}"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
tempdir=$(mktemp -d)
trap 'rm -rf -- "$tempdir"' EXIT
prod="$checkout/app/src/main/java/com/dotstudio/frontgrid"
helpers="$base/tests/render-probe-src"
mapfile -d '' -t stubs < <(find "$helpers" -type f -name '*.java' ! -name GLES20.java ! -name Matrix.java ! -name RendererProbe.java ! -name NpcHeldMeshTest.java -print0)
mapfile -d '' -t gles < <(find "$base/tests/gl-preview-src" -type f -name '*.java' -print0)
sources=("$prod/WorldRenderer.java" "$prod/MapData.java" "$prod/Settings.java" "$prod/MatchRoster.java")
[[ ! -f "$prod/ArenaLandscape.java" ]] || sources+=("$prod/ArenaLandscape.java")
[[ ! -f "$prod/UtilityWorld.java" ]] || sources+=("$prod/UtilityWorld.java")
[[ ! -f "$prod/UtilityGuide.java" ]] || sources+=("$prod/UtilityGuide.java")
cli=com.dotstudio.frontgrid.GlesPreview
if [[ "${3:-}" == "npc" ]]; then cli=com.dotstudio.frontgrid.NpcGlesPreview; fi
if [[ "${3:-}" == "smoke" ]]; then
 gles+=("$base/tests/gl-smoke-src/com/dotstudio/frontgrid/SmokeGlesPreview.java")
 cli=com.dotstudio.frontgrid.SmokeGlesPreview
fi
if [[ "${3:-}" == "range" ]]; then
 gles+=("$base/tests/gl-range-src/com/dotstudio/frontgrid/RangeGlesPreview.java")
 cli=com.dotstudio.frontgrid.RangeGlesPreview
fi
if [[ "${3:-}" == "utility" ]]; then
 for required in Simulation ArenaSystems BotDirector UtilityGesture WeaponRhythm; do sources+=("$prod/$required.java"); done
 [[ ! -f "$prod/TeamPlanner.java" ]] || sources+=("$prod/TeamPlanner.java")
 gles+=("$base/tests/gl-utility-src/com/dotstudio/frontgrid/UtilityGlesPreview.java")
 cli=com.dotstudio.frontgrid.UtilityGlesPreview
fi
javac -encoding UTF-8 -sourcepath "$checkout/app/src/main/java" -d "$tempdir" "$base"/tests/arsenal-probe-src/android/graphics/*.java "${stubs[@]}" "${gles[@]}" "${sources[@]}"
java -cp "$tempdir" "$cli" "$tempdir/world.gl.gz"
python3 "$base/tests/gl-preview-replay.py" "$tempdir/world.gl.gz" "$output"

