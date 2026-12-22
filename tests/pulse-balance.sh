#!/usr/bin/env bash
# Exact old/new host balance and in-game HUD touch check (no Android emulator needed).
set -euo pipefail
root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$root"
checkout="$(realpath -e "${1:-.}")"
mode="${2:-}"
j=(javac)
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
if ! command -v javac >/dev/null;then j=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
tmp="$(mktemp -d)"
trap 'rm -rf -- "$tmp"' EXIT
base="$checkout/tests/arsenal-probe-src"
probe="$checkout/tests/fullmap-probe-src"
source="$checkout/app/src/main/java"
mapfile -t adapters < <(find "$probe/android" -name '*.java' -print | sort)
"${j[@]}" -encoding UTF-8 -sourcepath "$source" -d "$tmp"   "$source/com/dotstudio/frontgrid/GameHud.java"   "$base"/android/content/*.java "$base"/android/graphics/{Matrix,RadialGradient,Shader}.java   "${adapters[@]}" "$probe/com/dotstudio/frontgrid/FixtureHost.java"   tests/PulseBalanceTest.java tests/pulse-touch-probe-src/com/dotstudio/frontgrid/PulseTouchBalanceProbe.java
java -Djava.awt.headless=true -cp "$tmp" com.dotstudio.frontgrid.PulseBalanceTest "$mode"
java -Djava.awt.headless=true -cp "$tmp" com.dotstudio.frontgrid.PulseTouchBalanceProbe "$mode"
