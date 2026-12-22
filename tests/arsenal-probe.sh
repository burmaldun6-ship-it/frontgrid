#!/usr/bin/env bash
# Color-neutral vector raster checks and versioned settings with no SDK, Android VM or GPU.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
probe=tests/arsenal-probe-src
javac_cmd=(javac)
if ! command -v javac >/dev/null; then javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${javac_cmd[@]}" -encoding UTF-8 -sourcepath "app/src/main/java:$probe" -d "$work" \
    "$prod"/{Arsenal,ExpeditionArt,ExpeditionCatalog,QuietModuleArt,QuietModuleState,WeaponRhythm,Settings}.java "$probe"/android/{content,graphics}/*.java \
    "$probe"/com/dotstudio/frontgrid/*.java
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.ArsenalArtTest "$@"
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.ArsenalPrefsTest
