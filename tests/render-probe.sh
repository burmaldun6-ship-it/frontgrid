#!/usr/bin/env bash
# CPU-only scene-budget test. Mock GLES submits no GPU or Android frames.
# Validates real mesh inputs, actual draw-command counts and graphics preset deltas.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
find tests/render-probe-src -type f -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 \
    -sourcepath app/src/main/java -d "$work" tests/arsenal-probe-src/android/graphics/*.java \
    "$prod/WorldRenderer.java" "$prod/SmokeOcclusion.java" "$prod/UtilityWorld.java" "$prod/UtilityGuide.java" "$prod/ArenaLandscape.java" "$prod/MapData.java" "$prod/Settings.java" "$prod/MatchRoster.java" "$prod/TeamBrand.java" "$prod/MatchMode.java"
java -cp "$work" com.dotstudio.frontgrid.RendererProbe
java -cp "$work" com.dotstudio.frontgrid.NpcHeldMeshTest
