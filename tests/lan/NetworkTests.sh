#!/usr/bin/env bash
# Pure-Java LAN transport/regression probes. No online endpoint, Android emulator, APK or signer is used.
set -euo pipefail
cd "$(dirname "$0")/../.."
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
android="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo "Set ANDROID_SDK_ROOT to a local Android SDK" >&2; exit 2; }
src=app/src/main/java
dir="$src/com/dotstudio/frontgrid"
# Explicitly include LanWire.java (its private package codec also defines LanCommand).
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -sourcepath "$src" -cp "$android" -d "$work" \
    "$dir"/{LanHub,LanPeer,LanWire,LanRoomState,LanChatLine,LanArena,LanSimWorld}.java \
    tests/lan/NetworkRoomTest.java tests/lan/NetworkWireTest.java
java -cp "$work:$android" com.dotstudio.frontgrid.NetworkRoomTest
java -cp "$work:$android" com.dotstudio.frontgrid.NetworkWireTest
# The independent review found a delay from UI compose to network send. Exercise the
# production composer and the stage-dependent error rather than synthesizing either.
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -sourcepath "$src" -cp "$work:$android" -d "$work" \
    "$dir"/{LanChatDraft,LanScreens}.java tests/lan/ReviewRecheck.java
java -cp "$work:$android" com.dotstudio.frontgrid.ReviewRecheck
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -sourcepath "$src" -cp "$work:$android" -d "$work" tests/lan/ClosedRoomResultsTest.java
java -cp "$work:$android" com.dotstudio.frontgrid.ClosedRoomResultsTest
