#!/usr/bin/env bash
# Focused new-arena host test on an exact source tree, no emulated game process required.
set -euo pipefail
cd "$(dirname "$0")/.."
fixture="$PWD/tests"
proj="$(realpath -e "${1:-.}")"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
p="$proj/app/src/main/java"
j=(javac)
if [[ -n "${JAVA_HOME:-}" ]];then PATH="$JAVA_HOME/bin:$PATH";fi
if ! command -v javac >/dev/null;then j=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
android="$sdk/platforms/android-${ANDROID_API:-35}/android.jar"
test -f "$android" || { echo "Set ANDROID_SDK_ROOT to a local SDK";exit 2; }
"${j[@]}" -encoding UTF-8 -cp "$android" -sourcepath "$p:$fixture" -d "$work" \
    "$fixture"/{ArenaLayoutTest,ArenaIdentityTest,BotFieldTest,LargeArenaContractTest}.java
for t in ArenaLayoutTest ArenaIdentityTest LargeArenaContractTest;do
    java -cp "$work:$android" "com.dotstudio.frontgrid.$t"
done
PYTHONDONTWRITEBYTECODE=1 python3 "$fixture/design-large-arenas.py" --verify "$p/com/dotstudio/frontgrid/MapData.java"

