#!/usr/bin/env bash
# Real held-art Canvas calls replayed on host (not Android). 640×360 anchors match GameHud.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
javac_cmd=(javac)
if ! command -v javac >/dev/null; then javac_cmd=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${javac_cmd[@]}" -encoding UTF-8 -sourcepath "app/src/main/java:$mock" -d "$work" \
    "$prod"/{Arsenal,HeldWeaponArt}.java "$mock"/android/graphics/*.java \
    tests/held-view-probe-src/com/dotstudio/frontgrid/HeldViewArtTest.java
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.HeldViewArtTest "$@"
