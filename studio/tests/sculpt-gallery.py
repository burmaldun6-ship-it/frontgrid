#!/usr/bin/env python3
"""Comparative PDF and six-model PNG from TWO complete, genuine StudioExport runs.

    python3 studio/tests/sculpt-gallery.py --old old/export --new new/export --out deliverables
    # Add --qa-dir work/qa for the visual contact sheets and provenance/check results.
Requires Pillow, ReportLab, PyMuPDF, NumPy, Node, and the project's studio/pack.py + web/renderer.js.
The PNG inputs and the game mesh are never modified. No artwork is synthesized by this script.
"""
from __future__ import annotations

import argparse, base64, hashlib, importlib.util, io, json, math, os, re, shutil, subprocess, sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw
import numpy as np
from reportlab.lib import colors
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen.canvas import Canvas
try:
    import pymupdf as fitz
except ImportError:
    import fitz

W, H = 560, 840
M, IN = 27, 506
INK, MUTED, ACCENT = '#1c302c', '#475d55', '#176952'
PAPER, STOCK, LINE = '#f8f6f0', '#e7eae3', '#bdc7ba'
DARK, LIGHT, MINT = '#172d29', '#f4f4e9', '#b9e8ca'
F, B, Q = 'FGSans','FGBold','FGMono'
ANCHORS = ('quartz7','m24','ak47','m249','p90','glock')
FAMILIES = (
    ('M24, Scout и AWP', ('m24','scout','awp')),
    ('P228, Glock и P99', ('p228','glock','p99')),
    ('P90, MP5 и MP7A1', ('p90','mp5','mp7a1')),
    ('M4 и AK', ('m4a4','ak47','hk416','ak74m')),
    ('Варианты M4 и AK', ('m4a1-m203','ak74-gp30','ak12')),
    ('Парные модели', ('duo-mac10','duo-infinity','duo-deserteagle')),
    ('Winchester и M4Super90', ('winchester','m4super90','spas12')),
)
STUDIO=Path(__file__).resolve().parents[1]
# This adapter returns the exact RGBA emitted by the project's renderer. Mesh attributes
# come directly from the SAME indexed() function used by the standalone studio.
# NPC mode uses the original vertex colours, not the studio-only painted-side material.
NODE=r"""
const fs=require("fs"),{renderProp}=require(process.argv[1]);
global.OffscreenCanvas=class{
 constructor(w,h){this.width=w;this.height=h;}
 getContext(){return {createImageData:(w,h)=>({width:w,height:h,data:new Uint8ClampedArray(w*h*4)}),putImageData:im=>{this.result=im;}}}
};
const x=JSON.parse(fs.readFileSync(0,'utf8')),m=x.mesh;
const bytes=s=>Uint8Array.from(Buffer.from(s,'base64'));
const uv=new Uint16Array(bytes(m.u).buffer);
const mesh={pos:new Float32Array(bytes(m.p).buffer),uv:Float32Array.from(uv,k=>k/65535),rgb:[bytes(m.a),bytes(m.b)],idx:new Uint16Array(bytes(m.i).buffer),kind:bytes(m.k)};
if(mesh.idx.length!==3*mesh.kind.length||mesh.pos.length!==mesh.rgb[0].length)throw Error('invalid mesh');
if(m.m){
 mesh.surfaceUV=new Float32Array(bytes(m.su).buffer);mesh.material=bytes(m.m);
 mesh.flat=[bytes(m.f0),bytes(m.f1)];if(m.h0||m.h1)mesh.high=[bytes(m.h0),bytes(m.h1)];
 mesh.finishes=x.skins.map(v=>({pattern:v.pattern,accent:Number.parseInt(v.accent.slice(1),16)}));
 if(mesh.surfaceUV.length*3!==mesh.pos.length*2||!mesh.material.length||mesh.kind.length%mesh.material.length)throw Error('invalid surface');
}
const ctx={drawImage:c=>{process.stdout.write(Buffer.from(c.result.data))}};
renderProp(ctx,{x:0,y:0,w:x.w,h:x.h},mesh,0,null,{scale:1,mode:'npc',perspective:true,yaw:x.yaw,pitch:x.pitch,zoom:1});
"""

def fonts():
    families=(
      ('/usr/share/fonts/truetype/artifacts/ibm-plex-sans/IBMPlexSans_400Regular.ttf','/usr/share/fonts/truetype/artifacts/ibm-plex-sans/IBMPlexSans_700Bold.ttf'),
      ('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf','/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'),
      (r'C:\Windows\Fonts\arial.ttf',r'C:\Windows\Fonts\arialbd.ttf'),
    )
    reg=Path(os.environ['GALLERY_FONT']) if os.environ.get('GALLERY_FONT') else None
    bold=Path(os.environ['GALLERY_FONT_BOLD']) if os.environ.get('GALLERY_FONT_BOLD') else None
    if not (reg and bold):
        for a,b in families:
            if Path(a).is_file() and Path(b).is_file(): reg,bold=Path(a),Path(b);break
    if not (reg and reg.is_file() and bold and bold.is_file()):
        raise RuntimeError('Set GALLERY_FONT and GALLERY_FONT_BOLD to Cyrillic TrueType font files.')
    mono=Path('/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf')
    for key,v in ((F,reg),(B,bold),(Q,mono if mono.is_file() else reg)):
        pdfmetrics.registerFont(TTFont(key,str(v)))

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def from_png(path):
    with Image.open(path) as src:
        if src.format!='PNG' or src.mode!='RGBA': raise ValueError(f'not an RGBA game PNG: {path}')
        img=src.copy()
    if not img.getchannel('A').getbbox():raise ValueError(f'empty render: {path}')
    return img

def union(boxes):
    bs=[b for b in boxes if b]
    if not bs: raise ValueError('empty crop')
    return min(b[0] for b in bs),min(b[1] for b in bs),max(b[2] for b in bs),max(b[3] for b in bs)

def expand(b,size,n=2):
    return max(0,b[0]-n),max(0,b[1]-n),min(size[0],b[2]+n),min(size[1],b[3]+n)

def held_bounds(im):
    """Union of all substantial foreground components. Only selects a rectangle;
    even small HUD marks INSIDE that rectangle remain unchanged in the original image."""
    a=im.getchannel('A').point([0 if n<6 else 255 for n in range(256)])
    # Foreground in the held export is normally one shape, plus disconnected HUD ticks.
    # Work on reduced occupancy; preserve separated hands/paired objects.
    hw,hh=(max(1,s//2) for s in im.size)
    m=a.resize((hw,hh),Image.Resampling.BOX).point([0]+[255]*255)
    components=[]
    while m.getbbox():
        _,t,_,_=m.getbbox()
        x=m.crop((0,t,hw,t+1)).getbbox()[0]
        ImageDraw.floodfill(m,(x,t),127)
        part=m.point([255 if n==127 else 0 for n in range(256)])
        box=part.getbbox()
        if box is None: raise ValueError('failed connected component')
        components.append((part.histogram()[255],box));m.paste(0,mask=part)
    largest=max(k for k,_ in components)
    boxes=[box for area,box in components if area>=max(28,largest*.002)]
    x,y,r,b=union(boxes)
    sx,sy=im.width/hw,im.height/hh
    return expand((math.floor(x*sx),math.floor(y*sy),math.ceil(r*sx),math.ceil(b*sy)),im.size,6)

def diff_record(a,b):
    if a.size!=b.size:raise ValueError('incompatible registration')
    old,new=np.asarray(a),np.asarray(b)
    # Ignore invisible RGB: this is a report of what can actually be seen.
    aa,bb=old[:,:,3]>24,new[:,:,3]>24
    active=aa|bb
    d=(np.abs(old.astype(np.int16)-new.astype(np.int16)).max(axis=2)>12)&active
    return {'changedVisiblePct':round(100*np.count_nonzero(d)/max(1,np.count_nonzero(active)),2),
            'outlineIoU':round(float(np.count_nonzero(aa&bb))/max(1,np.count_nonzero(active)),4)}

def npc_render(modelpath, skins, pack, cache):
    w,h,yaw,pitch=620,276,-30,18
    code=STUDIO/'web'/'renderer.js';faces=modelpath.with_name('finish.bin')
    key=hashlib.sha256(modelpath.read_bytes()+(faces.read_bytes() if faces.is_file() else b'')+code.read_bytes()+(STUDIO/'pack.py').read_bytes()+(STUDIO/'web'/'app.js').read_bytes()+json.dumps(skins,sort_keys=True).encode()+f'v4:{w}:{h}:{yaw}:{pitch}'.encode()).hexdigest()
    f=(cache/f'{key}.png') if cache else None
    if f and f.is_file():return from_png(f)
    data=json.dumps(dict(mesh=pack.indexed(modelpath),skins=skins,w=w,h=h,yaw=yaw,pitch=pitch),separators=(',',':')).encode()
    ret=subprocess.run([shutil.which('node') or 'node','-e',NODE,str(code)],input=data,stdout=subprocess.PIPE,check=True)
    if len(ret.stdout)!=w*h*4:raise ValueError('wrong raster length: '+str(modelpath))
    im=Image.frombytes('RGBA',(w,h),ret.stdout)
    b=im.getchannel('A').getbbox()
    if not b or min(b[0],b[1],w-b[2],h-b[3])<=0:raise ValueError('blank/clipped orbital view: '+str(modelpath))
    if f:im.save(f)
    return im

def read_all(old,new,qa,layout):
    old_rows=json.loads((old/'catalog.json').read_text(encoding='utf-8'))['items']
    new_rows=json.loads((new/'catalog.json').read_text(encoding='utf-8'))['items']
    ids=[x['id'] for x in new_rows]
    if len(ids)!=48 or len(set(ids))!=48 or [x['id'] for x in old_rows]!=ids or not all(isinstance(x,str) and re.fullmatch(r'[a-z0-9][a-z0-9-]*',x) for x in ids):raise ValueError('exactly 48 matching, valid catalogue IDs are required')
    spec=importlib.util.spec_from_file_location('fg_exact_packer',STUDIO/'pack.py')
    module=importlib.util.module_from_spec(spec);sys.dont_write_bytecode=True;spec.loader.exec_module(module)
    cache=None
    if qa:cache=qa/'orbit-cache';cache.mkdir(parents=True,exist_ok=True)
    out=[];checks=[]
    for i,(before,after) in enumerate(zip(old_rows,new_rows),1):
        id=after['id'];d0=old/id;d1=new/id
        if before['name']!=after['name'] or len(after['skins'])!=2:raise ValueError('catalogue or skins differ: '+id)
        files=[d0/'cardh0.png',d1/'cardh0.png',d1/'cardh1.png',d1/'hiph0.png']
        c0,c1,b1,hand=map(from_png,files)
        if c0.size!=c1.size or c0.size!=b1.size:raise ValueError(f'no common profile coordinate space: {id}')
        shared=expand(union(v.getchannel('A').getbbox() for v in (c0,c1,b1)),c0.size,2)
        hb=held_bounds(hand)
        if hb[2]-hb[0]>hand.width*.82 and not id.startswith('duo-'):
            raise ValueError('held crop unexpectedly includes near-full HUD width: '+id)
        orbit=npc_render(d1/'mesh.bin',after['skins'],module,cache);orbbox=expand(orbit.getchannel('A').getbbox(),orbit.size,2)
        stats=diff_record(c0,c1)
        if not layout and stats['changedVisiblePct']<.1:raise ValueError('old/new profile indistinguishable: '+id)
        if diff_record(c1,b1)['changedVisiblePct']<.1: raise ValueError('second finish missing: '+id)
        item=dict(after,slot=i,old=c0.crop(shared),new=c1.crop(shared),alt=b1.crop(shared),
                  hand=hand.crop(hb),orbit=orbit.crop(orbbox))
        out.append(item)
        checks.append(dict(id=id,**stats,sharedProfileRectangle=shared,sourceProfileSize=c1.size,
                           sharedSourcePixelsPerPlatePoint=round(1/min(415/(shared[2]-shared[0]),117/(shared[3]-shared[1])),3),
                           handRectangle=hb,sourceHandSize=hand.size,npcRectangle=orbbox,
                           orbitCamera={'yaw':-30,'pitch':18,'mode':'npc','perspective':True},
                           hashes={**{k:sha(p) for k,p in zip(('oldA','newA','newB','handA','mesh'),[*files,d1/'mesh.bin'])},
                                   **({'faceMaterialUV':sha(d1/'finish.bin')} if (d1/'finish.bin').is_file() else {})}))
        if i%12==0:print(f'Loaded {i}/48 game exports',flush=True)
    return out,checks

class Sheet:
    def __init__(self,c,w,h):
        self.c=c;self.w=w;self.h=h
    def bg(self,col=PAPER):self.rect(0,0,self.w,self.h,col)
    def rect(self,x,t,w,h,fill,stroke=None,lw=.6):
        c=self.c;c.setFillColor(colors.HexColor(fill));c.setLineWidth(lw)
        if stroke:c.setStrokeColor(colors.HexColor(stroke))
        c.rect(x,self.h-t-h,w,h,stroke=int(bool(stroke)),fill=1)
    def rule(self,x1,t,x2,col=LINE,lw=.7):
        c=self.c;c.setStrokeColor(colors.HexColor(col));c.setLineWidth(lw);c.line(x1,self.h-t,x2,self.h-t)
    def txt(self,x,t,s,pt=11,font=F,col=INK,align='left',maxw=None):
        s=str(s)
        if maxw and pdfmetrics.stringWidth(s,font,pt)>maxw:pt*=maxw/pdfmetrics.stringWidth(s,font,pt)
        c=self.c;c.setFillColor(colors.HexColor(col));c.setFont(font,pt)
        getattr(c,{'left':'drawString','right':'drawRightString','center':'drawCentredString'}[align])(x,self.h-t-pt*.78,s)
    def im(self,im,x,t,w,h,align='center',base='center'):
        scale=min(w/im.width,h/im.height);rw,rh=im.width*scale,im.height*scale
        x+=0 if align=='left' else w-rw if align=='right' else (w-rw)/2
        t+=0 if base=='top' else h-rh if base=='bottom' else (h-rh)/2
        self.c.drawImage(ImageReader(im),x,self.h-t-rh,rw,rh,mask='auto')
    def link(self,x,t,w,h,key):
        self.c.linkRect('',key,(x,self.h-t-h,x+w,self.h-t),relative=0,thickness=0)
    def page_end(self,demo):
        if demo:
            self.rect(0,self.h-12,self.w,12,'#952b35')
            self.txt(self.w/2,self.h-10,'ТЕСТ ВЁРСТКИ • ДВЕ КОПИИ ИСХОДНОГО ЭКСПОРТА',7,B,'#ffffff','center')
        self.c.showPage()

def head(s,text,num,total):
    s.bg();s.txt(M,20,'ФРОНТ: СЕКТОР',10,B,INK);s.txt(M+106,20,'/   '+text,9,F,MUTED)
    s.txt(W-M,20,f'{num:02d} / {total:02d}',8.5,Q,MUTED,'right');s.rule(M,40,W-M)

def footer(s,left='К оглавлению',right='Мастерская моделей'):
    s.rule(M,815,W-M);s.txt(M,822,left,9,F,ACCENT);s.txt(W-M,822,right,8.5,F,MUTED,'right')
    s.link(M,815,100,24,'index')

def dual_profile(s,it,x,t,w,h,key,label,light=True):
    # Same profile framing on ALL three model-page plates, colour-registered and not normalized separately.
    s.rect(x,t,w,h,STOCK)
    s.txt(x+12,t+12,label,9,B,ACCENT if key!='old' else MUTED)
    s.im(it[key],x+75,t+(h-117)/2,415,117)
    if not light:s.rule(x+12,t+h-10,x+24,ACCENT,1.3)

def cover(s,ref,demo,versions=None):
    c=s.c;c.bookmarkPage('cover');c.addOutlineEntry('Атлас игровых моделей','cover',level=0)
    s.bg(DARK);s.txt(M,24,'ФРОНТ: СЕКТОР',12,B,LIGHT);s.txt(W-M,25,'МАСТЕРСКАЯ МОДЕЛЕЙ',9,F,MINT,'right');s.rule(M,47,W-M,'#577169')
    s.txt(M,73,'ГРАФИКА ИГРЫ  /  СРАВНИТЕЛЬНЫЙ АТЛАС',10,B,MINT)
    s.txt(M-2,100,'До и после',48,B,LIGHT)
    s.txt(M,171,'48 предметов в арсенале, руках игрока и мире игры.',15,F,LIGHT)
    s.txt(M,200,'На примере '+ref['name'],10,B,MINT)
    if versions:s.txt(W-M,200,'Версии игры: '+versions[0]+' → '+versions[1],10,B,MINT,'right',maxw=280)
    s.rect(M,222,IN,226,STOCK)
    for i,(k,lbl) in enumerate((('old','ДО'),('new','ПОСЛЕ'))):
        t=222+113*i;s.txt(M+12,t+12,lbl,9,B,MUTED);s.im(ref[k],M+71,t+8,416,97)
    s.rule(M+12,335,W-M-12,LINE,.75)
    s.txt(M,475,'Как читать листы',24,B,LIGHT)
    legend=(
      ('01','Профиль арсенала','Кадры игрового рендера карточки. «До» и «После» показывают','одну отделку A в одинаковой рамке. Для отделки B рамка та же.'),
      ('02','В руках игрока','Увеличенный фрагмент игрового HUD от первого лица, без прицела.','Нижний срез совпадает с краем исходного кадра, когда модель его касается.'),
      ('03','Предмет у бота','Трёхмерная геометрия и цвета NPC, показанные на орбите мастерской.','Персонажа, карты и освещения уровня в этой панели нет.'),
    )
    for n,(ix,title,a,b) in enumerate(legend):
        t=528+n*76;s.txt(M,t,ix,11,Q,MINT);s.txt(M+42,t-2,title,15,B,LIGHT)
        s.txt(M+42,t+20,a,10.6,F,LIGHT,maxw=458);s.txt(M+42,t+35,b,10.6,F,LIGHT,maxw=458)
    s.rule(M,753,W-M,'#577169')
    s.txt(M,762,'Кадр арсенала: 800 × 300. Кадр в руках: 960 × 520. Это настольный экспорт, не запись с телефона.',10,F,MINT,maxw=505)
    s.txt(M,779,'Виды и разные модели вписаны отдельно: это не сравнение физических размеров.',10,F,MINT,maxw=505)
    s.txt(M,802,'Открыть оглавление  ›',13,B,LIGHT);s.link(M,796,225,28,'index')
    s.page_end(demo)

def contents(s,items,total,demo):
    c=s.c;c.bookmarkPage('index');c.addOutlineEntry('Оглавление','index',level=0)
    head(s,'ОГЛАВЛЕНИЕ',2,total);s.txt(M,60,'Каталог',36,B)
    s.txt(M,115,'Нажмите на название, чтобы открыть его лист. Справа указан номер страницы.',12,F,MUTED,maxw=505)
    cols=(M,M+259)
    for j in range(2):
        subset=items[24*j:24*j+24];x=cols[j];t=151;g=None
        for it in subset:
            if it['group']!=g:
                g=it['group'];s.rule(x,t+2,x+244,LINE);s.txt(x,t+9,g.upper(),9,B,ACCENT)
                t+=28
            idx=it['slot'];s.txt(x,t+1,f'{idx:02d}',8,Q,MUTED);s.txt(x+24,t-1,it['name'],12,B,maxw=181)
            s.txt(x+244,t+1,f'{idx+2:02d}',8.5,Q,MUTED,'right');s.link(x,t-3,244,19,'m-'+it['id']);t+=19
        if t>=743:raise ValueError('index overflow')
    s.rule(M,747,W-M);s.txt(M,758,'Сравнение близких моделей',17,B)
    s.txt(M,784,'Семь листов: профили и виды в руках рядом. Открыть  ›',11,F,ACCENT)
    s.link(M,750,500,53,'family-0');footer(s,'Оглавление', '48 моделей  /  7 сравнительных листов');s.page_end(demo)

def model_page(s,it,total,group_start,demo):
    c=s.c;id=it['id'];n=it['slot'];c.bookmarkPage('m-'+id)
    if group_start:c.bookmarkPage('g-'+id);c.addOutlineEntry(it['group'],'g-'+id,level=0,closed=True)
    c.addOutlineEntry(it['name'],'m-'+id,level=1)
    head(s,'КАТАЛОГ',n+2,total)
    s.txt(M,57,f'{n:02d} / 48',10,Q,ACCENT);s.txt(W-M,56,it['group'].upper(),10,B,MUTED,'right')
    s.txt(M-1,76,it['name'],37,B,maxw=503)
    s.txt(M,125,'Профиль арсенала',14,B);s.txt(W-M,128,'Отделка A / '+it['skins'][0]['name'],10,F,MUTED,'right',maxw=280)
    dual_profile(s,it,M,148,IN,134,'old','ДО')
    dual_profile(s,it,M,288,IN,134,'new','ПОСЛЕ',False)
    s.txt(M,443,'В руках игрока',14,B);s.txt(M+300,443,'Предмет у бота',14,B)
    s.txt(M,463,'Фрагмент игрового кадра · A',9.5,F,MUTED)
    s.txt(M+300,463,'3D · штатный цвет NPC · A',9.5,F,MUTED)
    s.rect(M,481,290,156,STOCK);s.rect(M+300,481,206,156,STOCK)
    s.im(it['hand'],M+8,490,274,147,base='bottom');s.im(it['orbit'],M+306,488,194,142)
    s.txt(M,653,'Вторая отделка',14,B);s.txt(W-M,655,'Отделка B / '+it['skins'][1]['name'],10,F,MUTED,'right',maxw=290)
    dual_profile(s,it,M,678,IN,130,'alt','ПОСЛЕ')
    footer(s,right='До, после и отделка B: общая рамка профиля.');s.page_end(demo)

def family(s,by,fam,i,total,demo):
    title,ids=fam;n=51+i;c=s.c;c.bookmarkPage(f'family-{i}')
    if i==0:c.bookmarkPage('families');c.addOutlineEntry('Сравнительные листы','families',level=0,closed=True)
    c.addOutlineEntry(title,f'family-{i}',level=1)
    head(s,'СРАВНИТЕЛЬНЫЕ ЛИСТЫ',n,total)
    s.txt(M,58,f'СЕРИЯ  {i+1:02d} / {len(FAMILIES):02d}',10,B,ACCENT);s.txt(M,82,title,31,B,maxw=503)
    s.txt(M,133,'После обновления, отделка A. Нажмите на название, чтобы открыть лист модели.',11,F,MUTED,maxw=505)
    s.txt(M,161,'АРСЕНАЛ',9,B,ACCENT);s.txt(M+301,161,'В РУКАХ · ФРАГМЕНТ',9,B,ACCENT)
    top=185;step=math.floor(594/len(ids))
    for j,id in enumerate(ids):
        it=by[id];t=top+j*step;s.rule(M,t,W-M);s.txt(M,t+11,f'{it["slot"]:02d}',9,Q,MUTED)
        s.txt(M+24,t+7,it['name'],16,B);s.link(M,t,500,33,'m-'+id)
        h=step-47;s.rect(M,t+34,291,h,STOCK);s.rect(M+301,t+34,205,h,STOCK)
        s.im(it['new'],M+6,t+39,279,h-10);s.im(it['hand'],M+307,t+39,193,h-5,base='bottom')
    footer(s,right='Каждый вид вписан отдельно.');s.page_end(demo)

def poster(itlist,demo,versions=None):
    w,h=840,1142;stream=io.BytesIO();c=Canvas(stream,pagesize=(w,h),pageCompression=1,invariant=1,lang='ru-RU');s=Sheet(c,w,h)
    s.bg(PAPER);s.rect(0,0,w,135,DARK)
    s.txt(30,18,'ФРОНТ: СЕКТОР',13,B,LIGHT);s.txt(w-30,20,'АТЛАС ИГРОВЫХ МОДЕЛЕЙ   /   06',10,B,MINT,'right')
    s.txt(28,53,'Шесть моделей: до и после',37,B,LIGHT,maxw=w-58)
    s.txt(30,108,'Один ракурс арсенала и одна отделка для каждой пары.',13,F,MINT)
    s.txt(30,151,'ПРЕЖНИЙ ПРОФИЛЬ'+('  /  '+versions[0] if versions else ''),11,B,MUTED);s.txt(427,151,'НОВЫЙ ПРОФИЛЬ'+('  /  '+versions[1] if versions else ''),11,B,ACCENT)
    for j,it in enumerate(itlist):
        t=181+j*151;s.rule(30,t,w-30);s.txt(30,t+9,f'{it["slot"]:02d} / 48',9,Q,MUTED);s.txt(92,t+3,it['name'],22,B)
        s.txt(w-30,t+9,it['group'],11,F,MUTED,'right')
        for k,key in enumerate(('old','new')):
            x=30+k*397;s.rect(x,t+34,383,110,STOCK);s.im(it[key],x+8,t+38,367,102)
    s.rule(30,1093,w-30);s.txt(30,1109,'Кадры игрового рендера. Внутри пары масштаб одинаков, разные модели вписаны отдельно.',11,F,MUTED)
    s.page_end(demo);c.save();stream.seek(0)
    with fitz.open(stream=stream.getvalue(),filetype='pdf') as pdf:
        return pdf[0].get_pixmap(matrix=fitz.Matrix(1.7,1.7),alpha=False).tobytes('png')

def qa_sheets(items,qa,demo):
    # Working sheets contain real assets at comparable sizes for visual review. Not a shipping substitute.
    w,h=1200,1004;cols=[(18,225,'old','Старый профиль'),(251,225,'new','Новый профиль'),
                          (484,230,'hand','В руках, крупно'),(722,225,'alt','Вторая отделка'),(955,225,'orbit','NPC / орбита')]
    for j in range(0,len(items),6):
        z=io.BytesIO();c=Canvas(z,pagesize=(w,h),pageCompression=1,invariant=1,lang='ru-RU');s=Sheet(c,w,h)
        s.bg();s.txt(18,14,'Проверка моделей / '+f'{j+1:02d}–{j+6:02d}',23,B)
        for x,cw,key,lbl in cols:s.txt(x,54,lbl,13,B,ACCENT)
        for i,it in enumerate(items[j:j+6]):
            t=80+i*151;s.rule(18,t,w-18);s.txt(18,t+5,f'{it["slot"]:02d} / {it["name"]}',16,B)
            s.txt(w-18,t+8,it['group'],11,F,MUTED,'right')
            for x,cw,key,_ in cols:s.rect(x,t+30,cw,113,STOCK);s.im(it[key],x+4,t+34,cw-8,105)
        s.page_end(demo);c.save()
        with fitz.open(stream=z.getvalue(),filetype='pdf') as doc:doc[0].get_pixmap(alpha=False).save(qa/f'review-{j//6+1:02d}.png')

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--old',type=Path,required=True);p.add_argument('--new',type=Path,required=True)
    p.add_argument('--out',type=Path,required=True);p.add_argument('--qa-dir',type=Path);p.add_argument('--layout-test',action='store_true',help='allow identical exports and watermark every page')
    p.add_argument('--versions',nargs=2,metavar=('OLD','NEW'),help='optional confirmed release labels, for cover and poster')
    p.add_argument('--anchors',nargs=6,default=ANCHORS,metavar='MODEL-ID')
    a=p.parse_args();fonts();a.out.mkdir(parents=True,exist_ok=True)
    if a.qa_dir:a.qa_dir.mkdir(parents=True,exist_ok=True)
    items,checks=read_all(a.old,a.new,a.qa_dir,a.layout_test);by={it['id']:it for it in items};total=2+len(items)+len(FAMILIES)
    if len(set(a.anchors))!=6 or any(k not in by for k in a.anchors):raise ValueError('six distinct catalogue IDs needed as anchors')
    pdf=a.out/'Frontgrid-Model-Atlas.pdf';png=a.out/'Frontgrid-Models-Before-After.png'
    buffer=io.BytesIO();c=Canvas(buffer,pagesize=(W,H),pageCompression=1,invariant=1,lang='ru-RU')
    c.setTitle('Фронт: Сектор • Атлас игровых моделей');c.setAuthor('Мастерская «Фронт: Сектор»')
    c.setSubject('48 моделей и 96 отделок; сравнение подлинных кадров арсенала, вида в руках и геометрии NPC.')
    s=Sheet(c,W,H);cover(s,by['p90'],a.layout_test,a.versions);contents(s,items,total,a.layout_test)
    for j,it in enumerate(items):model_page(s,it,total,j==0 or it['group']!=items[j-1]['group'],a.layout_test)
    for i,f in enumerate(FAMILIES):family(s,by,f,i,total,a.layout_test)
    c.save();pb=buffer.getvalue();post=poster([by[x] for x in a.anchors],a.layout_test,a.versions)
    with fitz.open(stream=pb,filetype='pdf') as book:
        assert len(book)==total
        assert 'Оглавление' in [t[1] for t in book.get_toc()]
        def page_target(link):
            # ReportLab's internal Fit links may be decoded as named page strings
            # (one-based) or ordinary GOTO destinations (zero-based) by MuPDF.
            if link['kind']==fitz.LINK_GOTO:return int(link['page'])
            if link['kind']==fitz.LINK_NAMED and str(link.get('page','')).isdigit():return int(link['page'])-1
            return -1
        toc_links=book[1].get_links()
        if len(toc_links)<49:raise ValueError('incomplete table of contents')
        for i,it in enumerate(items):
            page=book[2+i];links=page.get_links()
            if it['name'] not in page.get_text() or not any(page_target(link)==1 for link in links):
                raise ValueError('unreadable/non-navigable model page: '+it['id'])
            if page_target(toc_links[i])!=2+i:raise ValueError('wrong table-of-contents target: '+it['id'])
            if len(page.get_images())<(4 if a.layout_test else 5):raise ValueError('missing model-view panel: '+it['id'])
        for page in book:
            if any(not (0<=page_target(link)<total) for link in page.get_links()):raise ValueError('non-internal or broken link found')
            if any(x[0]<-1 or x[1]<-1 or x[2]>W+1 or x[3]>H+1 for x in page.get_text('words')):raise ValueError('text outside page '+str(page.number+1))
        if a.qa_dir:
            for ix in (0,1,2,10,37,43,49,*range(50,total)):
                book[ix].get_pixmap(matrix=fitz.Matrix(1.22,1.22),alpha=False).save(a.qa_dir/f'page-{ix+1:02d}.png')
    with Image.open(io.BytesIO(post)) as proof:assert proof.width>1200 and proof.height>1700
    for path,b in ((pdf,pb),(png,post)):
        tmp=path.with_suffix(path.suffix+'.part');tmp.write_bytes(b);os.replace(tmp,path)
    if a.qa_dir:
        qa_sheets(items,a.qa_dir,a.layout_test)
        (a.qa_dir/'gallery-provenance.json').write_text(json.dumps({'layoutTest':a.layout_test,'items':checks,'pages':total,'posterIds':list(a.anchors),'versions':a.versions},ensure_ascii=False,indent=2),encoding='utf-8')
    print(f'{pdf}: {len(pb):,} bytes, {total} pages, 48 linked model cards; {png}: {len(post):,} bytes.')

if __name__=='__main__':main()
