#!/usr/bin/env bash
# Host tests; optional output is a proof sheet, not a native Android capture.
set -euo pipefail
cd "$(dirname "$0")/.."
j=(javac)
if ! command -v javac >/dev/null; then j=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
"${j[@]}" -encoding UTF-8 -sourcepath "app/src/main/java:$mock" -d "$work" \
    "$prod"/{Simulation,Arsenal,Settings}.java "$mock"/android/{content,graphics}/*.java \
    tests/{UtilityGuideTest,HeldHandProbe}.java
java -cp "$work" com.dotstudio.frontgrid.UtilityGuideTest
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.HeldHandProbe "$@"
