#!/usr/bin/env bash
# Exact offline + LAN HUD draw methods and real persisted TouchLayout. Host pixel adapter,
# no Android APK, socket or emulator. Optional SOURCE_ROOT allows a frozen baseline comparison.
set -euo pipefail
cd "$(dirname "$0")/../.."
source_root="$(realpath -e "${1:-.}")"
stage="$(mktemp -d)"
trap 'rm -rf -- "$stage"' EXIT
base=tests/arsenal-probe-src
probe=tests/fullmap-probe-src
src="$source_root/app/src/main/java/com/dotstudio/frontgrid"
# Reuse the same graphics/compositing adapter as the existing offline full-map tests. Supply
# only the three Android API additions needed to drive the LAN HUD on this fixed test canvas.
cp -R "$probe/android" "$stage/"
python3 - "$stage/android" <<'PY'
from pathlib import Path
import sys
a=Path(sys.argv[1])
def extend(path,anchor,extra):
    path=a/path;s=path.read_text();assert s.count(anchor)==1, anchor
    path.write_text(s.replace(anchor,extra+'\n'+anchor))
extend('view/View.java',' public View(Context c){}',' public int getWidth(){return 960;} public int getHeight(){return 540;}')
extend('view/KeyEvent.java',' private final int repeat;',' public static final int KEYCODE_T=48,KEYCODE_CTRL_LEFT=113,KEYCODE_CTRL_RIGHT=114;')
extend('graphics/Canvas.java','    public void drawBitmap(Bitmap b,float x,float y,Paint p){','''    public void drawBitmap(Bitmap b,Object src,RectF dst,Paint p){
        if(src!=null)throw new AssertionError("This test expects the full source bitmap");
        int saved=save(); translate(dst.l,dst.t);
        scale((dst.r-dst.l)/b.image.getWidth(),(dst.b-dst.t)/b.image.getHeight());
        drawBitmap(b,0,0,p);restoreToCount(saved);
    }''')
PY
compiler=(javac)
if ! command -v javac >/dev/null;then compiler=(java -m jdk.compiler/com.sun.tools.javac.Main);fi
"${compiler[@]}" -encoding UTF-8 -sourcepath "$source_root/app/src/main/java" -d "$stage/classes" \
   "$src"/{GameHud,LanMatchHud,LanArena}.java "$base"/android/content/*.java "$base"/android/graphics/{Matrix,RadialGradient,Shader}.java \
   $(find "$stage/android" -name '*.java' -print) "$probe/com/dotstudio/frontgrid/FixtureHost.java" \
   tests/lan/hud-opacity-probe/com/dotstudio/frontgrid/HudOpacityProbe.java
java -Djava.awt.headless=true -cp "$stage/classes" com.dotstudio.frontgrid.HudOpacityProbe
