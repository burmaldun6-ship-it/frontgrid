#!/usr/bin/env bash
# Host persistence check using the production Settings class and a SharedPreferences adapter.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
tempdir=$(mktemp -d)
trap 'rm -rf -- "$tempdir"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
javac -encoding UTF-8 -sourcepath app/src/main/java -d "$tempdir" "$prod/Settings.java" \
    "$mock"/android/{content,graphics}/*.java tests/SoloRosterPreferenceTest.java
java -cp "$tempdir" com.dotstudio.frontgrid.SoloRosterPreferenceTest
