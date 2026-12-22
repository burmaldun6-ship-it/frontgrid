#!/usr/bin/env python3
"""Independent black-box Android audit: pick AWP, move with touch, toggle aim, fire."""
import io, os, runpy, subprocess, sys, time
from pathlib import Path
from PIL import Image, ImageChops
def out(s): print(s,flush=True)
d=runpy.run_path(sys.argv.pop(1))
g=d['verify_install'].__globals__
tap, shell, shot, read_ui, expect, locate, touch, cmd=map(g.get,['tap','shell','shot','read_ui','expect','locate','touch','command'])
serial=g['args'].serial
if not serial or not serial.startswith('emulator-'):
    raise SystemExit('Pass the serial of an isolated Android 7 emulator explicitly with --serial emulator-N.')
if shell('getprop','ro.kernel.qemu')!='1' or shell('getprop','ro.build.version.sdk')!='24':
    raise SystemExit('This multitouch QA helper only runs on an Android 7 / API 24 emulator.')
g['verify_install']()
home=g['open_home']()
if locate(home,'АРСЕНАЛ,',prefix=True): touch(home,'АРСЕНАЛ,',prefix=True)
else: touch(home,'АРСЕНАЛ' if locate(home,'АРСЕНАЛ') else '02 / АРСЕНАЛ')
ui=read_ui(); expect(ui,'АРСЕНАЛ • 48')
ui=g['list_item'](g['category'](ui,'Снайперские'),'AWP')
expect(ui,'МАГАЗИН •',prefix=True)
shot('01-awp-arsenal')
g['key'](4)
home=read_ui()
if locate(home,'АРСЕНАЛ, AWP,',prefix=True): expect(home,'АРСЕНАЛ, AWP,',prefix=True)
else: expect(home,'AWP',prefix=True)
shot('02-menu')
# Native controls: screen layout from the same accessibile Android home; dimensions updated by script.
touch(home,'НАЧАТЬ МАТЧ')
time.sleep(7.5)
ui=read_ui(); h=g['H']; w=g['W']
summary=expect(ui,'Состав',prefix=True)[0].get('content-desc','')
if 'Оружие: AWP,' not in summary: raise AssertionError(summary)
out('Equipped '+summary)
scale=min(w/954,h/502)
def aim(): tap(w-70*scale,h-250*scale)
def fire(): tap(w-69*scale,h-150*scale)
def move_async():
    return subprocess.Popen([g['args'].adb,'-s',serial,'shell','-n','CLASSPATH=/data/local/tmp/frontgrid-twofinger.jar',
      'app_process','/','TwoFinger',str(round(107*scale)),str(round(h-151*scale)),
      str(round(53*scale)),str(round(w-69*scale)),str(round(h-150*scale))],
      stdout=subprocess.PIPE,stderr=subprocess.PIPE, text=True)
# Use the horizontal line of the rendered reticle as a simple independent signal.
# It is not a measure of game hit angles; full ballistic checks are in the simulation suite.
def reticle(im):
    x,y=[i//2 for i in im.size]
    buf=im.convert('RGB')
    result=[]
    for direction in [-1,1]:
        pts=[]
        for dist in range(2,106):
            r,g,b=max((buf.getpixel((x+direction*dist,j)) for j in (y-1,y,y+1)),key=lambda rgb:sum(rgb))
            if r>=205 and g>=217 and b>=207 and max(r,g,b)-min(r,g,b)<=26:
                pts.append(dist)
        streaks=[]
        for p in pts:
            if streaks and p==streaks[-1][-1]+1:streaks[-1].append(p)
            else:streaks.append([p])
        viable=[s for s in streaks if 3<=len(s)<=15]
        result.append(viable)
    return [s[0] for s in result[0] if any(abs(s[0]-t[0])<4 for t in result[1])]
def frame(label):
    src=cmd('exec-out','screencap','-p',raw=True)
    im=Image.open(io.BytesIO(src)).convert('RGB')
    if im.width<im.height: im=im.transpose(Image.Transpose.ROTATE_90)
    im.save(Path(g['args'].out)/(label+'.png'))
    out(label+' reticle horizontal pair candidates: '+str(reticle(im)))
    return im
def live():
    end=time.monotonic()+120
    while time.monotonic()<end:
        src=cmd('exec-out','screencap','-p',raw=True)
        im=Image.open(io.BytesIO(src)).convert('RGB')
        if im.width<im.height: im=im.transpose(Image.Transpose.ROTATE_90)
        w0,h0=im.size
        # The prep phase has a broad amber Supply button at center; reticle alone is never this wide.
        region=[im.getpixel((round(w0*x),round(h0*.613))) for x in (.39,.42,.45,.56,.58,.61)]
        if sum(r>230 and 149<g<225 and b<150 for r,g,b in region)<4:
            return
        time.sleep(2)
    raise AssertionError('Round remained in preparation')
live()
frame('03-awp-standing')
aim();time.sleep(2.2); frame('04-awp-aimed-still')
p=move_async()
if p.stdout.readline().strip()!='MOVING': raise AssertionError(p.communicate(timeout=10))
time.sleep(.38); frame('05-awp-aimed-moving')
if p.stdout.readline().strip()!='FIRE_WITH_MOVEMENT': raise AssertionError(p.communicate(timeout=10))
time.sleep(.25); frame('06-awp-aimed-moving-fired')
nativeout,nativeerr=p.communicate(timeout=10)
if p.returncode!=0 or 'STOPPED' not in nativeout: raise AssertionError((p.returncode,nativeout,nativeerr))
time.sleep(3.0);frame('07-awp-aimed-recovered')
g['key'](4);ui=read_ui(); 
r=[n.get('text','') or n.get('content-desc','') for n in ui if n.get('text') or n.get('content-desc')]
out('After back: '+str(r))
