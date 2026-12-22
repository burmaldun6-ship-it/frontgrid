"""Side-by-side QA of production Canvas replays (never native screenshots). Requires NumPy and Pillow."""
import argparse,csv,json,math,statistics
from itertools import combinations
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw,ImageFont

parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("before",type=Path);parser.add_argument("after",type=Path);parser.add_argument("out",type=Path)
ns=parser.parse_args()
ns.out.mkdir(exist_ok=True,parents=True)
branches=[ns.before,ns.after]
data=[list(csv.DictReader((d/"roster.csv").open())) for d in branches]
if data[0]!=data[1] or len(data[0])!=48:raise SystemExit("Roster or finish metadata changed")
roster=data[0]
checks=[{(int(r["slot"]),r["frame"],int(r["skin"])):r for r in csv.DictReader((d/"metrics.csv").open())}
        for d in branches]
sides=["profile","compact"];viewport=[640,1024,1280]
poses=[p+"-"+str(w) for p in ("hip","focus","aim") for w in viewport]
if any(len(x)!=48*2*len(sides+poses) for x in checks):raise SystemExit("Missing shape in a render matrix")

def art(b,i,frame,skin):
    m=roster[i]
    return Image.open(branches[b]/f'{i:02d}-{m["id"]}'/f'{frame}-{skin}.png').convert("RGBA")
def mask(im):
    return np.asarray(im)[:,:,3]>=132
def rect(a):
    y,x=np.nonzero(a)
    return int(x.min()),int(y.min()),int(x.max()+1),int(y.max()+1)
def iou(a,b):
    return float((a&b).sum()/(a|b).sum())
def normalized(a,upper=False):
    x,y,r,b=rect(a)
    if upper:b=y+max(8,int((b-y)*.62))
    a=a[y:b,x:r]
    h,w=a.shape
    scale=min(176/w,104/h)
    ww,hh=max(1,round(w*scale)),max(1,round(h*scale))
    r=np.asarray(Image.fromarray(a).resize((ww,hh),Image.Resampling.NEAREST),dtype=bool)
    o=np.zeros((112,184),dtype=bool);x=(184-ww)//2;y=(112-hh)//2;o[y:y+hh,x:x+ww]=r
    return o
def family(readbacks,frame,upper):
    a=[normalized(mask(art(readbacks,i,frame,0)),upper) for i in range(48)]
    edges=sorted([(iou(a[i],a[j]),i,j) for i,j in combinations(range(48),2)],reverse=True)
    near=[max(v for v,x,y in edges if x==i or y==i) for i in range(48)]
    return dict(median_nearest=statistics.median(near),pair=[round(edges[0][0],4),roster[edges[0][1]]["id"],roster[edges[0][2]]["id"]],
                at_90=sum(x>=.90 for x in near),unique=len({m.tobytes() for m in a}))

stats={}
rows=[]
for i in range(48):
    m=roster[i]
    row={"slot":i+1,"id":m["id"],"name":m["name"]}
    for frame in sides+poses:
        rgb_delta=[];same=[]
        for skin in (0,1):
            a=art(0,i,frame,skin);b=art(1,i,frame,skin)
            av,bv=np.asarray(a),np.asarray(b)
            rgb_delta.append(int(np.count_nonzero(np.any(av!=bv,axis=2))))
            same.append(iou(mask(a),mask(b)))
        if min(rgb_delta)<90:raise SystemExit(f"Appearance did not materially change: {m['id']} : {frame}")
        row[frame+"_lowest_rgba_pixel_change"]=min(rgb_delta)
        row[frame+"_alpha_iou"]=round(statistics.mean(same),4)
        counts=[int(c[(i,frame,0)]["solid_pixels"]) for c in checks]
        row[frame+"_area_change_pct"]=round(100*(counts[1]/counts[0]-1),2)
    rows.append(row)
for f in ("profile","hip-640","hip-1024","hip-1280","aim-640","aim-1024","aim-1280"):
    stats[f]={"before":family(0,f,f.startswith("hip")),"after":family(1,f,f.startswith("hip")),
              "median_area_pct":round(statistics.median(r[f+"_area_change_pct"] for r in rows),2),
              "min_changed_px_each_skin":min(r[f+"_lowest_rgba_pixel_change"] for r in rows)}
(ns.out/"summary.json").write_text(json.dumps(stats,ensure_ascii=False,indent=2))
with (ns.out/"all-48-metrics.csv").open("w") as f:
    w=csv.DictWriter(f,fieldnames=rows[0].keys());w.writeheader();w.writerows(rows)

def crop_for(frame):
    r=[table[(i,frame,skin)] for table in checks for i in range(48) for skin in (0,1)]
    if frame=="profile":return 0,0,int(r[0]["w"]),int(r[0]["h"])
    return (min(int(q["left"]) for q in r)-8,max(0,min(int(q["top"]) for q in r)-8),
            max(int(q["right"]) for q in r)+8,int(r[0]["h"]))
primary=["profile","hip-1024","aim-1024"]
crops={frame:crop_for(frame) for frame in primary}
fonts=Path("/usr/share/fonts/truetype/dejavu")
def typeat(size,bold=False):return ImageFont.truetype(str(fonts/("DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf")),size)
def text(d,at,s,size=17,fill="#e1ebe8",bold=False):
    d.text(at,s,font=typeat(size,bold),fill=fill)
def tile(canvas,pos,b,i,f,skin,w,h):
    layer=Image.new("RGBA",(w,h),"#24353f" if f=="profile" else "#596b72")
    a=art(b,i,f,skin).crop(crops[f])
    a.thumbnail((w-10,h-6),Image.Resampling.LANCZOS)
    layer.alpha_composite(a,((w-a.width)//2,(h-a.height)//2))
    canvas.paste(layer.convert("RGB"),pos)
pages=[]
for block in range(0,48,6):
    out=Image.new("RGB",(1572,1356),"#101a23");d=ImageDraw.Draw(out)
    top=108; spl=201; rowh=78; step=252; cellw=241
    text(d,(24,18),"ФРОНТ: СЕКТОР   /   48 МОДЕЛЕЙ",31,bold=True)
    text(d,(25,60),f"0.7.1 → 0.7.2    ·    {block+1:02d}–{block+6:02d} из 48    ·    Хостовый рендер; не кадры Android",
         16,"#a6bdc4")
    labels=["ПРОФИЛЬ · БЫЛО","ПРОФИЛЬ · СТАЛО","В РУКАХ · БЫЛО","В РУКАХ · СТАЛО",
            "НАВЕДЕНИЕ¹ · БЫЛО","НАВЕДЕНИЕ¹ · СТАЛО"]
    for k,s in enumerate(labels):
        text(d,(24+k*step,90),s,15,"#9de2d1",True)
    for n in range(6):
        i=block+n;m=roster[i];y=top+n*spl
        d.line((24,y+31,1538,y+31),fill="#3b4e56",width=1)
        text(d,(24,y+4),f'{i+1:02d}  {m["name"]}',20,bold=True)
        text(d,(423,y+8),"Отделки сверху вниз:  "+m["skin0"]+"  /  "+m["skin1"],14,"#afd0d0")
        for skin in (0,1):
            for f,frame in enumerate(primary):
                for b in (0,1):
                    tile(out,(24+(f*2+b)*step,y+35+skin*(rowh+4)),b,i,frame,skin,cellw,rowh)
    text(d,(24,1326),"¹ Геометрия без накладной оптики и интерфейса. Обе версии в одинаковом масштабе внутри каждого ракурса.",
         14,"#a6bdc4")
    out.save(ns.out/f"compare-{block+1:02d}-{block+6:02d}.png")
    pages.append(out)
pages[0].save(ns.out/"Frontgrid-48-art-before-after.pdf",save_all=True,append_images=pages[1:],resolution=150)
print("PASS: 48 entries × 2 skins × 11 measured views; full A/B sheets and paired metrics.")
for f,v in stats.items():
    print(f,"median alpha nearest",round(v["before"]["median_nearest"]*100,1),"→",
          round(v["after"]["median_nearest"]*100,1),"%, median occupied area",v["median_area_pct"],"%, nearest",v["after"]["pair"])

