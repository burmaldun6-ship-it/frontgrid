#!/usr/bin/env bash
# Minimal host geometry, icon and settings checks. No SDK, Gradle or network.
set -euo pipefail
cd "$(dirname "$0")/.."
j=(javac)
if ! command -v javac >/dev/null; then j=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
p=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
"${j[@]}" -encoding UTF-8 -sourcepath "$mock:app/src/main/java" -d "$out" "$p"/{TouchLayout,HudGlyph}.java tests/TouchPreset76Test.java "$mock"/android/content/*.java "$mock"/android/graphics/*.java
java -Djava.awt.headless=true -cp "$out" com.dotstudio.frontgrid.TouchPreset76Test
