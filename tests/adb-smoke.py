#!/usr/bin/env python3
"""Run native Frontgrid QA. Use the same retained shell / adb server as the test AVD."""
import argparse
import hashlib
import io
import os
from pathlib import Path
import re
import struct
import subprocess as sp
import sys
import time
import xml.etree.ElementTree as ET

try:
    from PIL import Image, ImageChops
except ImportError:
    Image = None

PACKAGE = "com.dotstudio.frontgrid"
ACTIVITY = PACKAGE + "/.MainActivity"
DEVICE_XML = "/sdcard/frontgrid-qa-window.xml"
MAPS = ("Медный разлом", "Док отлива", "Меридиан")
PRESETS = ("Минимум", "Низкий", "Средний", "Высокий", "Ультра")
GROUP_SAMPLES = (
    ("Оригиналы","Камертон","Капелла","Солнечный круг"),
    ("Пистолеты","2DesertEagle","Пара маяков","Солнечный перекос"),
    ("ПП","P90","Стеклянная мята","Пчелиная сеть"),
    ("Дробовики","Double Barrel",None,None),
    ("Автоматы","AK74-GP30",None,None),
    ("Снайперские","M24","Соль на синеве","Верхний лёд"),
    ("Пулемёты","Pecheneg",None,None),
)
P = argparse.ArgumentParser(description=__doc__)
P.add_argument("apk", type=Path, help="APK to compare by SHA-256 with the package already installed in the test AVD")
P.add_argument("--serial", help="adb device serial, defaults to ANDROID_SERIAL or adb auto-selection")
P.add_argument("--adb", default="adb", help="path to adb, if absent from PATH")
P.add_argument("--out", type=Path, default=Path("adb-smoke-output"), help="directory for internal QA captures")
P.add_argument("--sections", default="launch,bots,settings,arsenal,maps", help="comma-separated selection: launch,bots,settings,arsenal,maps,difficulty,shop,quiet,profiles")
P.add_argument("--round-timeout", type=int, default=0, help="seconds to wait for final arena round end, 0 to skip")
P.add_argument("--rotate-portrait",choices=("ccw","cw"),help="normalise swapped PNG output only; verify this orientation on the test device")
P.add_argument("--map-start-wait", type=int, default=9)
P.add_argument("--expect-default", action="store_true", help="check the default 7-bot preset on a fresh install")
P.add_argument("--activity-timeout", type=int, default=190, help="cold launch grace on CPU-only Android")
args = P.parse_args()
if args.serial: os.environ["ANDROID_SERIAL"] = args.serial
args.out.mkdir(parents=True, exist_ok=True)
sections = args.sections.split(",")
W, H = 960, 540

def command(*a, raw=False, timeout=30):
    p = sp.run([args.adb, *map(str,a)], capture_output=True, timeout=timeout)
    if p.returncode:
        raise RuntimeError(f"adb {a} returned {p.returncode}: {p.stderr.decode(errors='replace')} {p.stdout.decode(errors='replace')}")
    return p.stdout if raw else p.stdout.decode(errors="replace").strip()

def shell(*a, **kw): return command("shell", "-n", *a, **kw)
def tap(x, y): return shell("input", "tap", round(x), round(y))
def swipe(x, y, x1, y1, ms): return shell("input", "swipe", round(x), round(y), round(x1), round(y1), ms)
def key(k): return shell("input", "keyevent", k)
def say(s): print(s, flush=True)

def read_ui():
    global W,H
    err = None
    for _ in range(3):
        try:
            status = shell("uiautomator", "dump", "--compressed", DEVICE_XML, timeout=22)
            if "dumped" not in status: raise RuntimeError(status)
            nodes=list(ET.fromstring(command("exec-out","cat",DEVICE_XML,raw=True)).iter("node"))
            if nodes:
                edges=re.findall(r"\d+",nodes[0].get("bounds",""))
                if len(edges)==4:
                    l,t,r,b=map(int,edges)
                    if r-l>b-t>0:W,H=r-l,b-t
            return nodes
        except (RuntimeError, ValueError, ET.ParseError, sp.SubprocessError) as e:
            err = e
            time.sleep(.25)
    raise RuntimeError(f"uiautomator failed: {err}")

def norm(s): return " ".join(s.replace("●"," ").replace("‑","-").split())
def locate(nodes, label, prefix=False, kind=None):
    target = norm(label)
    for n in nodes:
        if kind and not n.get("class","").endswith(kind): continue
        strings = [norm(n.get(f,"")) for f in ("text","content-desc")]
        if not any((s.startswith(target) if prefix else s == target) for s in strings): continue
        v = tuple(map(int, re.findall(r"\d+", n.get("bounds",""))))
        if len(v)==4 and v[2]>v[0] and v[3]>v[1]: return n,v
    return None

def expect(nodes, label, **kw):
    m = locate(nodes, label, **kw)
    if not m:
        labels = sorted({n.get("text","") or n.get("content-desc","") for n in nodes if n.get("text") or n.get("content-desc")})
        raise AssertionError(f"Not visible: {label}; native labels: {labels}")
    return m

def touch(nodes, label, fraction=.5, **kw):
    _,(l,t,r,b) = expect(nodes,label,**kw)
    tap(l+(r-l)*fraction,(t+b)/2)

def shot(label, gameplay=False):
    global W, H
    png = command("exec-out","screencap","-p",raw=True)
    if png[:8] != b"\x89PNG\r\n\x1a\n": raise AssertionError(f"{label}: no Android screenshot")
    W,H=struct.unpack(">II",png[16:24])
    if W<H and args.rotate_portrait and Image:
        im=Image.open(io.BytesIO(png)).transpose(Image.Transpose.ROTATE_90 if args.rotate_portrait=="ccw" else Image.Transpose.ROTATE_270)
        W,H=im.size
        f=io.BytesIO();im.save(f,"PNG");png=f.getvalue()
    if W<=H:raise AssertionError(f"{label}: capture not in landscape: {W}x{H}; check --rotate-portrait")
    (args.out/(label+".png")).write_bytes(png)
    if not Image: return None
    im=Image.open(io.BytesIO(png)).convert("RGB")
    if gameplay:
        crop=im.crop((W*.28,H*.15,W*.70,H*.68)).resize((48,36))
        colors=crop.getcolors(2000)
        if colors is not None and len(colors)<8:
            raise AssertionError(f"{label}: center of the native 3D viewport appears blank ({len(colors)} colors)")
        return crop
    return im

def open_home(reset=True):
    if reset: shell("am","force-stop",PACKAGE,timeout=45)
    r = shell("am","start","-n",ACTIVITY,timeout=45)
    if "Error" in r:
        raise RuntimeError(f"Activity could not be requested: {r}")
    deadline=time.monotonic()+args.activity_timeout
    evidence=r
    while time.monotonic()<deadline:
        try:
            scene=shell("dumpsys","activity","activities",timeout=24)
            resumed=[line.strip() for line in scene.splitlines() if "ResumedActivity" in line]
            if resumed: evidence="; ".join(resumed[-3:])
            if not any(PACKAGE in line for line in resumed):
                time.sleep(2);continue
            nodes=read_ui()
            if locate(nodes,"НАЧАТЬ МАТЧ"):return nodes
            evidence="Frontgrid foreground, awaiting visible controls"
        except (RuntimeError, ValueError, ET.ParseError, sp.SubprocessError) as e:
            evidence=str(e)
        time.sleep(2)
    raise RuntimeError(f"Frontgrid controls not confirmed within {args.activity_timeout}s; observed: {evidence}")

def record(s):
    say("PASS " + s)

def verify_install():
    v=shell("getprop","ro.build.version.release")
    support=shell("getprop","ro.build.version.sdk")
    say(f"Android guest {v} (API {support}); adb serial {os.environ.get('ANDROID_SERIAL', '(default)')}")
    path=shell("pm","path",PACKAGE,timeout=40)
    install_path=next((x.removeprefix("package:") for x in path.splitlines() if x.endswith("/base.apk")),None)
    if not install_path: raise AssertionError(f"Frontgrid not installed: {path}")
    if args.apk:
        from_device=command("exec-out","cat",install_path,raw=True,timeout=60)
        if not from_device.startswith(b"PK"):
            raise AssertionError("PackageManager listed base.apk but Android did not return valid archive bytes")
        if hashlib.sha256(from_device).hexdigest()!=hashlib.sha256(args.apk.read_bytes()).hexdigest():
            raise AssertionError("PackageManager's base.apk does not match the reviewed local APK")
        record("APK SHA-256 matches installed base.apk")
    else:
        record("PackageManager reports installed base.apk")

def launch():
    ui=open_home()
    if args.expect_default:
        assert_bot_home(ui,7)
        record("fresh install starts with 7 bots (4×4)")
    shot("home")
    record("native launcher menu and landscape screenshot")

def settings():
    home=open_home()
    touch(home,"Графика и управление")
    ui=read_ui()
    expect(ui,"5 УРОВНЕЙ ГРАФИКИ")
    for preset in PRESETS:
        touch(ui,preset,kind="Button")
        ui=read_ui()
        n,_=expect(ui,preset,kind="Button")
        if not n.get("text","").lstrip().startswith("●"):
            raise AssertionError("preset did not become selected: "+preset)
    record("all five graphics presets applied")
    touch(ui,"Яркость",fraction=.83,kind="SeekBar")
    ui=read_ui()
    expect(ui,"Ручной режим")
    shot("settings")
    key(4)
    home=read_ui()
    expect(home,"Вручную")
    touch(home,"Графика и управление")
    ui=read_ui()
    expect(ui,"Ручной режим")
    record("manual brightness moved renderer to custom mode and was retained after reopening")
    touch(ui,"Минимум",kind="Button")
    key(4)

def bounds(node):
    q=tuple(map(int,re.findall(r"\d+",node.get("bounds",""))))
    return q if len(q)==4 and q[0]<q[2] and q[1]<q[3] else None

def viewport(nodes, cls, left=False):
    for n in nodes:
        if n.get("class","").rsplit(".",1)[-1]==cls:
            b=bounds(n)
            if b and (not left or b[0]<W*.2):return b
    raise AssertionError(f"No {cls} visible")

def open_arsenal():
    home=open_home()
    touch(home,"АРСЕНАЛ" if locate(home,"АРСЕНАЛ") else "02 / АРСЕНАЛ")
    ui=read_ui();expect(ui,"АРСЕНАЛ • 48")
    return ui

def category(ui,name):
    label="Категория: "+name+","
    # Check both directions: the selected class may have restored the rail at its right end.
    for direction in (1,1,-1,-1):
        m=locate(ui,label,prefix=True,kind="Button")
        if m:
            _,(l,t,r,b)=m
            if r-l>=20:tap((l+r)/2,(t+b)/2);return read_ui()
        l,t,r,b=viewport(ui,"HorizontalScrollView")
        x1=l+(r-l)*(.84 if direction>0 else .19);x2=l+(r-l)*(.19 if direction>0 else .84)
        swipe(x1,(t+b)/2,x2,(t+b)/2,390);ui=read_ui()
    touch(ui,label,prefix=True,kind="Button")
    return read_ui()

def list_item(ui,label):
    for _ in range(10):
        for n in ui:
            d=norm(n.get("content-desc",""))
            if n.get("clickable")=="true" and (d==label or d.startswith(label+",")):
                b=bounds(n)
                if b and b[3]-b[1]>=24:
                    l,t,r,bt=b;tap((l+r)/2,(t+bt)/2);return read_ui()
        l,t,r,b=viewport(ui,"ScrollView",left=True)
        swipe((l+r)/2,t+(b-t)*.83,(l+r)/2,t+(b-t)*.28,400);ui=read_ui()
    raise AssertionError("Clickable roster row didn't scroll into view: "+label)

def arsenal():
    ui=open_arsenal()
    for group,weapon,a,b in GROUP_SAMPLES:
        ui=list_item(category(ui,group),weapon)
        _,(l,t,r,bottom)=expect(ui,"МАГАЗИН •",prefix=True)
        if r-l<46 or bottom-t<7:raise AssertionError("Magazine/mode row is clipped: "+str((l,t,r,bottom)))
        if a and b:
            for skin in (b,a):
                touch(ui,skin,kind="Button");ui=read_ui()
                n,_=expect(ui,skin,kind="Button")
                if not n.get("text","").lstrip().startswith("●"):raise AssertionError("Skin didn't select: "+skin)
    shot("arsenal")
    key(4);home=read_ui();expect(home,"Pecheneg",prefix=True)
    record("all seven categories accessible; selected late rows and verified representative skin selections")
    
def quiet():
    ui=list_item(category(open_arsenal(),"Снайперские"),"M24")
    expect(ui,"МАГАЗИН •",prefix=True)
    key(4);home=read_ui()
    touch(home,"НАЧАТЬ МАТЧ")
    time.sleep(args.map_start_wait)
    ui=read_ui()
    def state(nodes):
        m=expect(nodes,"Состав",prefix=True)[0].get("content-desc","")
        if "Оружие: M24," not in m:raise AssertionError("M24 not equipped: "+m)
        if "глушитель: установлен" in m:return True
        if "глушитель: снят" in m:return False
        raise AssertionError("No stable module state: "+m)
    before=state(ui)
    shot("quiet-before",gameplay=True)
    scale=max(.42,min(W/954,H/502))
    densities=re.findall(r"density:\s*(\d+)",shell("wm","density"),re.I)
    density=float(densities[-1])/160 if densities else 1.0
    target=max(48,48*density/scale); edge=7+max(31,target*.5); cap=max(76,target+9)
    xy=(W-(5+edge+2*cap)*scale,(5+edge)*scale) # new top row, unmodified immersive layout
    tap(*xy);time.sleep(1.05)
    if state(read_ui())==before:raise AssertionError("Touch did not commit module transition")
    shot("quiet-after",gameplay=True)
    tap(*xy);time.sleep(1.05)
    if state(read_ui())!=before:raise AssertionError("Second touch did not reverse module transition")
    record("native module button changed state in both directions; stable endpoint screenshots captured")
    record("to verify animation itself, capture mid-transition frames and inspect separately")

def team_value(nodes):
    labels=[(n.get("content-desc","")+" "+n.get("text","")).strip() for n in nodes]
    for label in labels:
        m=re.search(r"Состав\s+([1-6])\s*[x×х]\s*([1-6])",label,re.IGNORECASE)
        if m: return tuple(map(int,m.groups()))
    raise AssertionError("No accessible in-match team composition; visible labels: "+str([p for p in labels if p]))

def assert_bot_home(home,count):
    choices=[n.get("text","")+" "+n.get("content-desc","") for n in home]
    if not any(re.search(rf"Боты:\s*{count}(?!\d)",lbl) for lbl in choices):
        raise AssertionError(f"Home did not reflect requested {count} bots: "+str([p for p in choices if p.strip()]))

def bots():
    # Test small, large and asymmetric teams without conflating guest-boot failures and game failures.
    for count,team in ((1,(1,1)),(11,(6,6)),(5,(3,3)),(6,(3,4))):
        home=open_home()
        touch(home,"Боты:",prefix=True)
        ui=read_ui()
        if count in (1,11,5):
            touch(ui,"Число ботов", fraction=.01 if count in (1,5) else .99, kind="SeekBar")
            ui=read_ui()
        if count in (5,6):
            for _ in range(4 if count==5 else 1):
                touch(ui,"+")
        touch(read_ui(),"ПОДТВЕРДИТЬ")
        home=read_ui()
        assert_bot_home(home,count)
        touch(home,"НАЧАТЬ МАТЧ")
        time.sleep(min(4,args.map_start_wait))
        shot("bots-"+str(count), gameplay=False)
        found=team_value(read_ui())
        if found!=team:
            raise AssertionError(f"{count} bots rendered {found[0]}×{found[1]}, expected {team[0]}×{team[1]}")
        record(f"{count} bots: home setting and Android match HUD confirm {found[0]}×{found[1]}")
    rebooted=open_home()
    assert_bot_home(rebooted,6)
    record("even bot count persisted after force-stop / native restart")

def select_difficulty(home, name):
    touch(home,"Боты:",prefix=True)
    ui=read_ui()
    if not locate(ui,name,kind="Button"):
        swipe(W*.81,H*.77,W*.81,H*.34,470)
        ui=read_ui()
    touch(ui,name,kind="Button")
    selected=read_ui()
    n,_=expect(selected,name,kind="Button")
    if not n.get("text","").lstrip().startswith("●"):
        raise AssertionError("difficulty not selected: "+name)
    touch(selected,"ПОДТВЕРДИТЬ")
    done=read_ui()
    if not any(n.get("text","").startswith("Боты:") and name in n.get("text","") for n in done):
        raise AssertionError("difficulty not shown in match menu: "+name)
    return done

def difficulty():
    for name in ("Лёгкая","Обычная","Сложная"):
        select_difficulty(open_home(),name)
    restarted=open_home()
    if not any(n.get("text","").startswith("Боты:") and "Сложная" in n.get("text","") for n in restarted):
        raise AssertionError("difficulty did not survive native restart")
    record("all three difficulty choices and persistence after restarting Android Activity")

def shop():
    home=open_home()
    touch(home,"НАЧАТЬ МАТЧ")
    time.sleep(.8)
    key(30)
    ui=read_ui()
    expect(ui,"Кредиты: 5000")
    ui=category(ui,"Пулемёты")
    if not locate(ui,"Взять Pecheneg, 12000",prefix=True,kind="Button"):
        l,t,r,b=viewport(ui,"ScrollView",left=True)
        swipe((l+r)/2,t+(b-t)*.88,(l+r)/2,t+(b-t)*.25,390);ui=read_ui()
    touch(ui,"Взять Pecheneg, 12000",prefix=True,kind="Button");ui=read_ui()
    expect(ui,"Не хватает кредитов: 7000 кр.")
    expect(ui,"Кредиты: 5000")
    ui=category(ui,"Пистолеты")
    touch(ui,"Взять PM, 300",prefix=True,kind="Button");ui=read_ui()
    expect(ui,"Кредиты: 4700");expect(ui,"Экипировано: PM")
    touch(ui,"Купить Импульс",prefix=True,kind="Button")
    ui=read_ui()
    expect(ui,"Кредиты: 4460");expect(ui,"Запас: 2 / 2")
    expect(ui,"Импульс: полный запас",kind="Button")
    touch(ui,"Купить Туман",prefix=True,kind="Button")
    ui=read_ui()
    expect(ui,"Кредиты: 4280");expect(ui,"Туман: полный запас",kind="Button")
    shot("supply")
    touch(ui,"ВЕРНУТЬСЯ В МАТЧ")
    time.sleep(args.map_start_wait)
    key(36) # H / mist
    key(35) # G / pulse
    shot("arena-utility",gameplay=True)
    team_value(read_ui())
    record("native shop debits credits and updates the kit; match resumes and both utility inputs sent")

def profiles():
    samples=[]
    for preset in PRESETS:
        home=open_home()
        touch(home,"Графика и управление")
        ui=read_ui()
        if not locate(ui,preset,kind="Button"):
            swipe(W*.14,H*.67,W*.14,H*.26,370)
            ui=read_ui()
        touch(ui,preset,kind="Button")
        key(4)
        home=read_ui()
        touch(home,"НАЧАТЬ МАТЧ")
        time.sleep(2.3)
        key(4)
        ui=read_ui()
        touch(ui,"Настройки",kind="Button")
        ui=read_ui()
        row,_=expect(ui,"Последний кадр:",prefix=True)
        matched=re.search(r"(\d+)\s*×\s*(\d+)\s*px\s*·\s*(\d+)",row.get("text",""))
        if not matched:
            raise AssertionError("Frame metrics unreadable: "+row.get("text",""))
        w,h,tri=map(int,matched.groups())
        samples.append((preset,w,h,tri))
        shot("profile-"+str(len(samples)))
    if any(b[1]*b[2]<=a[1]*a[2] for a,b in zip(samples,samples[1:])):
        raise AssertionError("Native render pixel counts did not grow: "+str(samples))
    record("native frame render dimensions at all 5 quality presets: "+str(samples))

def game_button(dx,dy):
    scale=max(.42,min(W/954,H/502))
    tap(W-dx*scale,H-dy*scale)

def maps():
    last_crop = None
    for i,name in enumerate(MAPS,1):
        home=open_home()
        touch(home,"Выбрать карту")
        ui=read_ui()
        touch(ui,name,prefix=True)
        ui=read_ui()
        if not any(norm(n.get("content-desc","")).startswith(norm(name)) and n.get("content-desc","").endswith("выбрана") for n in ui):
            raise AssertionError("map not selected: "+name)
        touch(ui,"ПОДТВЕРДИТЬ")
        ui=read_ui()
        expect(ui,name,prefix=True)
        touch(ui,"НАЧАТЬ МАТЧ")
        time.sleep(args.map_start_wait)
        crop=shot("arena-"+str(i), gameplay=True)
        if crop is not None and last_crop is not None:
            if ImageChops.difference(crop,last_crop).getbbox() is None: raise AssertionError("map image is identical to prior map")
        last_crop=crop
        activity=shell("dumpsys","activity","activities")
        if not any(PACKAGE in line and "ResumedActivity" in line for line in activity.splitlines()):
            raise AssertionError("Android Activity isn't resumed in arena "+name)
        swipe(W*.16,H*.82,W*.16,H*.65,650)
        swipe(W*.63,H*.45,W*.72,H*.49,420)
        game_button(70,250) # aim
        game_button(69,150) # fire
        shot("arena-"+str(i)+"-controls", gameplay=True)
        game_button(166,151) # reload
        key(4)
        ui=read_ui()
        expect(ui,"Пауза")
        record(name+": selected, native 3D view captured, touch movement/look/aim/fire/reload inputs sent, stable pause shown")
        if i != len(MAPS) or not args.round_timeout:
            touch(ui,"В меню")
            expect(read_ui(),"НАЧАТЬ МАТЧ"); continue
        touch(ui,"ПРОДОЛЖИТЬ")
        record("resumed last arena from pause")
        deadline=time.monotonic()+args.round_timeout
        while time.monotonic()<deadline:
            ui=read_ui()
            if locate(ui,"РАУНД ЗАВЕРШЁН") or locate(ui,"МАТЧ ЗАВЕРШЁН"):
                shot("round-result")
                touch(ui,"Следующий раунд")
                time.sleep(3)
                shot("new-round", gameplay=True)
                record("native round finished with result and next round started");break
            time.sleep(6)
        else:
            raise AssertionError(f"no native round results confirmed in {args.round_timeout}s")

def main():
    verify_install()
    failures=[]
    methods={"launch":launch,"bots":bots,"settings":settings,"arsenal":arsenal,"maps":maps,"difficulty":difficulty,"shop":shop,"quiet":quiet,"profiles":profiles}
    for sec in sections:
        try:
            methods[sec]()
        except (RuntimeError, AssertionError, sp.SubprocessError) as e:
            failures.append(sec)
            say(f"FAIL {sec}: {e}")
            try: shot("failure-"+sec)
            except Exception: pass
    try:
        log=command("logcat","-d","-t","1800","AndroidRuntime:E","OpenGLRenderer:E","Shader:E","*:S",timeout=30)
        (args.out/"android-runtime-errors.txt").write_text(log)
        if "FATAL EXCEPTION" in log and PACKAGE in log:
            failures.append("frontgrid-android-runtime-crash")
            say("FAIL AndroidRuntime contains a fatal error for Frontgrid")
    except (RuntimeError, sp.SubprocessError) as e:
        say(f"Diagnostic log unavailable: {e}")
    say("FINISHED "+str({"failures":failures}))
    return bool(failures)

if __name__=="__main__":
    sys.exit(main())

