#!/usr/bin/env bash
# Replay identical input controllers in real game Simulation; never writes game state.
# Usage: bash tests/ai-tier-benchmark.sh OUT_DIR [BASELINE_0_7_2]
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/.." && pwd)
out=${1:?output directory required}
mkdir -p "$out"; out=$(cd "$out" && pwd)
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
jar="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$jar" ]] || { echo 'Set ANDROID_SDK_ROOT with Android API 35'; exit 2; }
t=$(mktemp -d)
trap 'rm -rf -- "$t"' EXIT
pkg=app/src/main/java/com/dotstudio/frontgrid
main=com.dotstudio.frontgrid.M24BotBenchmark
build(){
    local label=$1 base=$2
    local dst="$t/$label" src="$base/$pkg"
    mkdir -p "$dst"
    python3 - "$src/BotDirector.java" "$dst/BotDirector.java" <<'PY'
from pathlib import Path
import sys
a,b=map(Path,sys.argv[1:])
s=a.read_text()
assert s.count('// NPC_SHOT_BEFORE_PROBE')==s.count('// NPC_SHOT_PROBE')==1
b.write_text(s.replace('// NPC_SHOT_BEFORE_PROBE','int before=o.hp;')
              .replace('// NPC_SHOT_PROBE','M24BotBenchmark.npcShot(s,a,o,before);'))
PY
    local files=()
    for f in "$src"/*.java; do [[ "$f" == "$src/BotDirector.java" ]] || files+=("$f"); done
    javac -encoding UTF-8 -cp "$jar" -d "$dst" "${files[@]}" "$dst/BotDirector.java" \
      "$here/BotFieldTest.java" "$here/M24BotBenchmark.java" "$here/AiTierPlaytest.java"
}
build current "$root"
java -cp "$t/current:$jar" com.dotstudio.frontgrid.AiTierPlaytest tiers-balanced 7,11 balanced >"$out/tiers-balanced.csv"
java -cp "$t/current:$jar" com.dotstudio.frontgrid.AiTierPlaytest tiers-solo 3,7,11 solo >"$out/tiers-solo.csv"
if [[ $# -ge 2 ]]; then
    old=$(cd "$2" && pwd)
    build baseline "$old"
    java -cp "$t/baseline:$jar" "$main" repeat 7,11,1 >"$out/baseline-legacy.csv"
    java -cp "$t/current:$jar" "$main" repeat 7,11,1 >"$out/current-legacy.csv"
    # Allow appended maps without weakening the exact check on the three originals.
    awk -F, 'NR==1 || $2<3' "$out/current-legacy.csv" >"$out/current-original-maps.csv"
    cmp "$out/baseline-legacy.csv" "$out/current-original-maps.csv"
    echo 'Original Easy/Ordinary/Hard telemetry is byte-identical.'
fi
python3 - "$out" <<'PYREPORT'
from collections import defaultdict
import csv
from pathlib import Path
import sys
out=Path(sys.argv[1])
with (out/'tiers-summary.tsv').open('w',encoding='utf-8') as fp:
    print('format\tmap\tdifficulty\tgames\thits_per_open_minute',file=fp)
    for name in ('solo','balanced'):
        g=defaultdict(list)
        for row in csv.DictReader((out/f'tiers-{name}.csv').open()):
            g['all',row['difficulty']].append(row)
            g[row['map'],row['difficulty']].append(row)
        rates={}
        for (m,tier), rows in sorted(g.items()):
            seconds=sum(float(r['open_view_sec']) for r in rows)
            hits=sum(int(r['amber_hits_to_player']) for r in rows)
            rate=60*hits/seconds if seconds else 0
            rates[m,tier]=rate
            print(f'{name}\t{m}\t{tier}\t{len(rows)}\t{rate:.2f}',file=fp)
        maps={m for m,tier in g} if name=='solo' else {'all'}
        for m in maps:
            if not (rates[m,'2']<rates[m,'3']<rates[m,'4']):
                raise AssertionError(f'No measured difficulty progression: {name}, map {m}')
print('PASS: aggregate progression in both formats and progression on each Solo map.')
PYREPORT
wc -l "$out"/tiers-*.csv
