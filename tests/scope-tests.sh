#!/usr/bin/env bash
# Host/Mesa composition and live aim measurements, never a substitute for Android screenshots.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
j=(javac)
if ! command -v javac >/dev/null; then j=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
"${j[@]}" -encoding UTF-8 -sourcepath "app/src/main/java:$mock" -d "$work" \
    "$prod"/{Simulation,Arsenal,ReticleArt,ScopeArt}.java "$mock"/android/{content,graphics}/*.java \
    tests/{AimMovementProbe,AimBurstTest,ScopeProbe}.java
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.ScopeProbe "$@"
