#!/usr/bin/env bash
# Production Settings and selection with the same host SharedPreferences adapter as roster tests.
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
tempdir=$(mktemp -d)
trap 'rm -rf -- "$tempdir"' EXIT
prod=app/src/main/java/com/dotstudio/frontgrid
mock=tests/arsenal-probe-src
javac -encoding UTF-8 -sourcepath app/src/main/java -d "$tempdir" "$prod"/{Settings,ArenaSelection}.java \
  "$mock"/android/{content,graphics}/*.java tests/ArenaDifficultyPreferenceTest.java
java -cp "$tempdir" com.dotstudio.frontgrid.ArenaDifficultyPreferenceTest
