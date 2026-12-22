#!/usr/bin/env bash
# Compare exact NPC actions in the shipping JVM core without Android or instrumentation in the APK.
# Usage: bash tests/bot-response.sh OUTPUT_DIR [path/to/extracted-0.4.0] [bot_counts]
set -euo pipefail
here=$(cd -- "$(dirname -- "$0")" && pwd)
root=$(cd -- "$here/.." && pwd)
if (( $# < 1 || $# > 3 )); then echo 'Usage: tests/bot-response.sh OUTPUT_DIR [0.4.0_source_dir] [bot_counts]' >&2; exit 2; fi
mkdir -p -- "$1"; output=$(cd -- "$1" && pwd)
old=; if [[ -n ${2:-} ]]; then old=$(cd -- "$2" && pwd); fi
sizes=${3:-7,11}
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if command -v javac >/dev/null; then compiler=(javac); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
pkg=app/src/main/java/com/dotstudio/frontgrid
main=com.dotstudio.frontgrid.BotCombatPlaytest
build(){
  local revision=$1 base=$2 src="$2/$pkg" dst="$tmp/$1"
  mkdir -p "$dst"
  python3 - "$src" "$dst" <<'PY'
from pathlib import Path
import re
import sys
src,dst=map(Path,sys.argv[1:])
bot=(src/'BotDirector.java').read_text()
if '        // NPC_SHOT_PROBE' in bot:
    bot=bot.replace('        // NPC_SHOT_BEFORE_PROBE','        int before=o.hp;')
    bot=bot.replace('        // NPC_SHOT_PROBE','        BotCombatPlaytest.attempt(s,a,o,before);')
else:
    pattern='        if(s.rng.nextFloat()<accuracy)s.hurt(o,8+s.rng.nextInt(8));'
    assert bot.count(pattern)==1, 'Expected one known 0.4.0 attempt site'
    bot=bot.replace(pattern,'        int before=o.hp;\n'+pattern+'\n        BotCombatPlaytest.attempt(s,a,o,before);')
(dst/'BotDirector.java').write_text(bot)
arena=(src/'ArenaSystems.java').read_text()
pattern='                sim.hurt(a,(int)(48*(1f-d/3.2f)));'
assert arena.count(pattern)==1, 'Expected one real Pulse damage site'
arena=arena.replace(pattern,pattern+'\n                BotCombatPlaytest.pulseDamage(sim,e);')
(dst/'ArenaSystems.java').write_text(arena)
PY
  local basefiles=("$src"/MapData.java "$src"/MatchRoster.java "$src"/Simulation.java "$src"/TeamPlanner.java "$src"/WeaponRhythm.java)
  for candidate in QuietModule PlayerAttachment AttachmentSpec PlayerMod MatchEconomy; do
      if [[ -f "$src/$candidate.java" ]]; then basefiles+=("$src/$candidate.java"); fi
  done
  "${compiler[@]}" -encoding UTF-8 -sourcepath "$base/app/src/main/java" -d "$dst" "${basefiles[@]}" "$dst/BotDirector.java" "$dst/ArenaSystems.java" "$here"/arsenal-probe-src/android/graphics/*.java "$here/BotCombatPlaytest.java"
  java -cp "$dst" "$main" "$revision" "$sizes" > "$output/$revision.csv"
  echo "Wrote $output/$revision.csv"
}
if [[ -n "$old" ]]; then build old040 "$old"; fi
if [[ ${BASELINE_ONLY:-0} != 1 ]]; then build release "$root"; fi
