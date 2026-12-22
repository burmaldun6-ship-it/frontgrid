#!/usr/bin/env python3
"""Build a network-free file; consumes actual Java art exports, never parses game source."""
from __future__ import annotations
import base64, hashlib, io, json, math, os, struct, sys
from pathlib import Path
from PIL import Image, ImageChops, features

def b64(b):
    return base64.b64encode(b).decode("ascii")

def indexed(path):
    # mesh.bin always contains the actual vertex stream used by NPC rendering.
    # An older export has no FGF1 companion: preserve its original packing byte
    # for byte. The sidecar carries true per-face material + UV for the new art.
    path=Path(path);raw=path.read_bytes()
    n,twin=struct.unpack_from(">I?",raw)
    if n<=0 or n%3 or n*18+5!=len(raw):raise ValueError(f"Bad vertex stream: {path}")
    vertices=list(struct.iter_unpack(">fff6B",raw[5:]))
    count=n//(2 if twin else 1)
    if count%3:raise ValueError("unpaired prop geometry")
    finish_file=path.with_name("finish.bin");faces=None
    if finish_file.is_file():
        f=finish_file.read_bytes()
        if len(f)<8:raise ValueError("truncated FGF1 surface")
        magic,nt=struct.unpack_from(">4sI",f)
        if magic!=b"FGF1" or nt!=count//3 or len(f)!=8+31*nt:
            raise ValueError(f"surface does not match NPC stream: {path}")
        faces=list(struct.iter_unpack(">7B6f",f[8:]))
        if any(v[0]>11 or not all(math.isfinite(x) for x in v[7:]) for v in faces):
            raise ValueError("invalid illustration material/UV")
    pos=bytearray();uv=bytearray();rgb0=bytearray();rgb1=bytearray()
    surfaceuv=bytearray();high0=bytearray();high1=bytearray()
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
            for j,(x,y,z,*rgb) in enumerate(tri):
                u=round((z-mn[2])/(mx[2]-mn[2])*65535);v=round((mx[1]-y)/(mx[1]-mn[1])*65535)
                q=struct.pack("<3f2H6B",x,y,z,u,v,*rgb)
                if faces is not None:
                    # Preserve UV exactly as calculated by the Java shader, including
                    # the different top-face projection at vertical/horizontal seams.
                    t=faces[offset//3];q+=struct.pack("<ff",t[7+2*j],t[8+2*j])
                    if twin:q+=bytes(vertices[count+offset+j][3:])
                if q not in unique:
                    key=len(unique)
                    if key>65535:raise ValueError("mesh exceeds 16-bit index space")
                    unique[q]=key;pos+=q[:12];uv+=q[12:16];rgb0+=q[16:19];rgb1+=q[19:22]
                    if faces is not None:
                        surfaceuv+=q[22:30]
                        if twin:high0+=q[30:33];high1+=q[33:36]
                indices+=struct.pack("<H",unique[q])
    assert len(kind)*6==len(indices) and 1 in kind and 0 in kind
    assert (2 in kind)==twin
    out=dict(p=b64(pos),u=b64(uv),a=b64(rgb0),b=b64(rgb1),i=b64(indices),k=b64(kind),tri=len(kind))
    if faces is not None:
        # The second instance shares the material and flat-colour arrays.
        out.update(su=b64(surfaceuv),m=b64(bytes(v[0] for v in faces)),
                   f0=b64(bytes(k for v in faces for k in v[1:4])),
                   f1=b64(bytes(k for v in faces for k in v[4:7])))
        if twin:out.update(h0=b64(high0),h1=b64(high1))
    return out

def pack(src: Path, dest: Path, orbit_only=False):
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
        has_surface="m" in item["mesh"]
        if any(("pattern" in skin)!=has_surface for skin in item["skins"]):
            raise ValueError(f"mismatched surface/finish metadata for {item['id']}")
        if has_surface and any(not isinstance(skin["pattern"],int) or len(skin["accent"])!=7 for skin in item["skins"]):
            raise ValueError(f"bad finish metadata for {item['id']}")
        if orbit_only:continue
        for j,s in enumerate(item["skins"]):
            s["art"]=[{},{}]
            for v in ("card","hip","ads"):
                with Image.open(d/f"{v}l{j}.png") as low,Image.open(d/f"{v}h{j}.png") as high:
                    a,b=layers(low.convert("RGBA"),high.convert("RGBA"))
                s["art"][0][v]=a;s["art"][1][v]=b
    data.update(refs=refs,atlas=atlas,v=3,orbitOnly=bool(orbit_only))
    if len(data["items"])!=48 or len({i["id"] for i in data["items"]})!=48:raise ValueError("catalog identity")
    template=(root/"web"/"studio.html").read_text()
    for path in ("renderer.js","app.js"):
        template=template.replace("/*@"+path+"*/",(root/"web"/path).read_text())
    template=template.replace('/*@catalog*/',json.dumps(data,ensure_ascii=False,separators=(",",":")).replace("<","\\u003c"))
    if "/*@" in template:raise ValueError("unfilled template slot")
    dest.parent.mkdir(parents=True,exist_ok=True)
    temp=dest.with_name(dest.name+".part");temp.write_text(template,encoding="utf-8");os.replace(temp,dest)
    print(f"{dest}: {dest.stat().st_size:,} bytes; {len(data['items'])} meshes; {len(atlas)} distinct lossless paintings.")
if __name__=="__main__":
    if len(sys.argv) not in (3,4) or (len(sys.argv)==4 and sys.argv[3]!="--orbit-only"):
        raise SystemExit("usage: pack.py EXPORT_DIRECTORY OUTPUT.html [--orbit-only]")
    pack(Path(sys.argv[1]),Path(sys.argv[2]),len(sys.argv)==4)
