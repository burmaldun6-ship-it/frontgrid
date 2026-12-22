#!/usr/bin/env python3
"""Build a network-free file; consumes actual Java art exports, never parses game source."""
from __future__ import annotations
import base64, hashlib, io, json, math, os, struct, sys
from pathlib import Path
from PIL import Image, ImageChops, features

def b64(b):
    return base64.b64encode(b).decode("ascii")

def indexed(path):
    raw=path.read_bytes()
    n,twin=struct.unpack_from(">I?",raw)
    assert n>0 and n%3==0 and n*(12+6)+5==len(raw)
    vertices=list(struct.iter_unpack(">fff6B",raw[5:]))
    count=n//(2 if twin else 1); assert count%3==0
    pos=bytearray();uv=bytearray();rgb0=bytearray();rgb1=bytearray()
    indices=bytearray();kind=bytearray();unique={}
    for begin in range(0,n,count):
        chunk=vertices[begin:begin+count]
        mx=[max(v[k] for v in chunk) for k in range(3)]
        mn=[min(v[k] for v in chunk) for k in range(3)]
        assert all(a>b for a,b in zip(mx,mn))
        cx=(mx[0]+mn[0])/2
        for offset in range(0,len(chunk),3):
            tri=chunk[offset:offset+3]
            face=all(v[0]>cx for v in tri) or all(v[0]<cx for v in tri)
            kind.append((2 if twin and begin==0 else 1) if face else 0)
            for x,y,z,*rgb in tri:
                u=round((z-mn[2])/(mx[2]-mn[2])*65535);v=round((mx[1]-y)/(mx[1]-mn[1])*65535)
                q=struct.pack("<3f2H6B",x,y,z,u,v,*rgb)
                if q not in unique:
                    unique[q]=len(unique);pos+=q[:12];uv+=q[12:16];rgb0+=q[16:19];rgb1+=q[19:22]
                indices+=struct.pack("<H",unique[q])
    assert len(unique)<=65535 and len(kind)*6==len(indices) and 1 in kind and 0 in kind
    assert (2 in kind)==twin
    return dict(p=b64(pos),u=b64(uv),a=b64(rgb0),b=b64(rgb1),i=b64(indices),k=b64(kind),tri=len(kind))

def pack(src: Path, dest: Path):
    if not features.check("webp"):raise RuntimeError("Pillow with lossless WebP support required")
    root=Path(__file__).parent
    data=json.loads((src/"catalog.json").read_text())
    atlas=[]; lookup={}; refs=[];known_refs={}
    def tile(crop):
        sig=(crop.size,hashlib.sha256(crop.tobytes()).digest())
        if sig not in lookup:
            b=io.BytesIO();crop.save(b,format="WEBP",lossless=True,method=6,exact=True)
            lookup[sig]=len(atlas);atlas.append(b64(b.getvalue()))
        return lookup[sig]
    def reference(key):
        if key not in known_refs:
            known_refs[key]=len(refs);refs.append(key)
        return known_refs[key]
    def layers(low,high):
        # Preserve the exact source pixels. The two game detail levels differ in
        # only a few decals. Reuse the base canvas and replace only changed tiles.
        bbox=low.getchannel("A").getbbox()
        if not bbox:raise ValueError("blank game layer")
        w,h=low.size; assert (w,h)==high.size
        base=reference((w,h,bbox[0],bbox[1],tile(low.crop(bbox))))
        diff=ImageChops.difference(low,high).split()
        mask=ImageChops.lighter(ImageChops.lighter(diff[0],diff[1]),ImageChops.lighter(diff[2],diff[3]))
        boundary=mask.getbbox()
        if not boundary:return base,base
        patches=[];x0,y0,x1,y1=boundary
        for y in range(y0,y1,96):
            for x in range(x0,x1,96):
                rect=(x,y,min(x+96,x1),min(y+96,y1));small=mask.crop(rect).getbbox()
                if not small:continue
                l,t,r,b=small;bounds=(x+l,y+t,x+r,y+b)
                patches.append((bounds[0],bounds[1],tile(high.crop(bounds))))
        return base,reference((w,h,0,0,-1,base,tuple(patches)))
    for item in data["items"]:
        d=src/item["id"];item["mesh"]=indexed(d/"mesh.bin")
        for j,s in enumerate(item["skins"]):
            s["art"]=[{},{}]
            for v in ("face","card","hip","ads"):
                with Image.open(d/f"{v}l{j}.png") as low,Image.open(d/f"{v}h{j}.png") as high:
                    a,b=layers(low.convert("RGBA"),high.convert("RGBA"))
                s["art"][0][v]=a;s["art"][1][v]=b
    data.update(refs=refs,atlas=atlas,v=1)
    if len(data["items"])!=48 or len({i["id"] for i in data["items"]})!=48:raise ValueError("catalog identity")
    template=(root/"web"/"studio.html").read_text()
    for path in ("renderer.js","app.js"):
        template=template.replace("/*@"+path+"*/",(root/"web"/path).read_text())
    template=template.replace('/*@catalog*/',json.dumps(data,ensure_ascii=False,separators=(",",":")).replace("<","\\u003c"))
    if "/*@" in template:raise ValueError("unfilled template slot")
    dest.parent.mkdir(parents=True,exist_ok=True)
    temp=dest.with_name(dest.name+".part");temp.write_text(template,encoding="utf-8");os.replace(temp,dest)
    print(f"{dest}: {dest.stat().st_size:,} bytes; {len(data['items'])} meshes; {len(atlas)} distinct lossless paintings.")
if __name__=="__main__":pack(Path(sys.argv[1]),Path(sys.argv[2]))
