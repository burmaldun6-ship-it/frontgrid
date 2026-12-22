#!/usr/bin/env bash
# Host checks. Args: exact old checkout (or empty to skip comparison), optional PNG path.
set -euo pipefail
cd "$(dirname "$0")/.."
base="$PWD"; prior="${1:-}"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
j=(javac)
if ! command -v javac >/dev/null; then j=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
pkg=app/src/main/java/com/dotstudio/frontgrid
mock="$base/tests/arsenal-probe-src"
compile(){
    local project=$1 target=$2; shift 2
    mkdir -p "$target"
    "${j[@]}" -encoding UTF-8 -sourcepath "$project/app/src/main/java:$mock" -d "$target" \
      "$project/$pkg/Simulation.java" "$project/$pkg/Arsenal.java" "$mock"/android/{content,graphics}/*.java "$@"
}
if [[ -n "$prior" ]]; then
    compile "$prior" "$work/old" "$base/tests/AimMovementProbe.java"
    echo "Baseline:"
    java -cp "$work/old" com.dotstudio.frontgrid.AimMovementProbe
fi
echo "Current:"
compile "$base" "$work/new" "$base/$pkg/ReticleArt.java" \
    "$base/tests/AimMovementProbe.java" "$base/tests/AimBurstTest.java" "$base/tests/AimReticleProbe.java"
java -cp "$work/new" com.dotstudio.frontgrid.AimMovementProbe verify
java -cp "$work/new" com.dotstudio.frontgrid.AimBurstTest
if [[ $# -ge 2 ]]; then
    java -Djava.awt.headless=true -cp "$work/new" com.dotstudio.frontgrid.AimReticleProbe "$2"
else
    java -Djava.awt.headless=true -cp "$work/new" com.dotstudio.frontgrid.AimReticleProbe
fi
