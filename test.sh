#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
android="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
if [[ ! -f "$android" ]]; then echo "Set ANDROID_SDK_ROOT to a local SDK with the specified platform"; exit 2; fi
out="$(mktemp -d)"
trap 'rm -rf -- "$out"' EXIT
src=app/src/main/java/com/dotstudio/frontgrid
javac -encoding UTF-8 -cp "$android" -d "$out" "$src"/*.java \
 tests/SimulationSmokeTest.java tests/ArsenalSmokeTest.java tests/BotRosterTest.java tests/ArenaLayoutTest.java tests/BotDirectorTest.java tests/ArenaSystemsTest.java tests/BotFieldTest.java tests/BotDutyTest.java tests/ArsenalCombatTest.java tests/ArenaIdentityTest.java tests/CatalogEconomyTest.java tests/BotResponseTest.java tests/BotPressureTest.java tests/SpectatorCameraTest.java tests/MatchModesTest.java tests/NpcLoadoutTest.java tests/SmokeOcclusionTest.java tests/PulseBalanceTest.java tests/SoloRosterTest.java tests/AiTierTest.java tests/WideBalancedRoundTest.java tests/StanceSimulationTest.java tests/ReloadFireTest.java tests/SpatialAudioTest.java
java -cp "$out:$android" com.dotstudio.frontgrid.SimulationSmokeTest
java -cp "$out:$android" com.dotstudio.frontgrid.ArsenalSmokeTest

java -cp "$out:$android" com.dotstudio.frontgrid.BotRosterTest

java -cp "$out:$android" com.dotstudio.frontgrid.ArenaLayoutTest
java -cp "$out:$android" com.dotstudio.frontgrid.BotDirectorTest
java -cp "$out:$android" com.dotstudio.frontgrid.ArenaSystemsTest

java -cp "$out:$android" com.dotstudio.frontgrid.BotFieldTest
java -cp "$out:$android" com.dotstudio.frontgrid.BotDutyTest
java -cp "$out:$android" com.dotstudio.frontgrid.ArsenalCombatTest

java -cp "$out:$android" com.dotstudio.frontgrid.ArenaIdentityTest
java -cp "$out:$android" com.dotstudio.frontgrid.CatalogEconomyTest
java -cp "$out:$android" com.dotstudio.frontgrid.BotResponseTest
java -cp "$out:$android" com.dotstudio.frontgrid.BotPressureTest
java -cp "$out:$android" com.dotstudio.frontgrid.SpectatorCameraTest
java -cp "$out:$android" com.dotstudio.frontgrid.MatchModesTest
java -cp "$out:$android" com.dotstudio.frontgrid.SmokeOcclusionTest
java -cp "$out:$android" com.dotstudio.frontgrid.NpcLoadoutTest
java -cp "$out:$android" com.dotstudio.frontgrid.PulseBalanceTest
java -cp "$out:$android" com.dotstudio.frontgrid.ReloadFireTest
java -cp "$out:$android" com.dotstudio.frontgrid.SoloRosterTest
java -cp "$out:$android" com.dotstudio.frontgrid.StanceSimulationTest
java -cp "$out:$android" com.dotstudio.frontgrid.SpatialAudioTest
java -cp "$out:$android" com.dotstudio.frontgrid.AiTierTest
java -cp "$out:$android" com.dotstudio.frontgrid.WideBalancedRoundTest
