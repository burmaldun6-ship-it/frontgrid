#!/usr/bin/env bash
# Production Arsenal side preview renderer, tested at Android card sizes on a headless Canvas adapter.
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
    "$prod"/{Arsenal,SideProfileArt}.java "$mock"/android/graphics/*.java \
    tests/side-profile-probe-src/com/dotstudio/frontgrid/SideProfileProbe.java
java -Djava.awt.headless=true -cp "$work" com.dotstudio.frontgrid.SideProfileProbe "$@"
