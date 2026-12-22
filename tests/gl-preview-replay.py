#!/usr/bin/env python3
"""Replay WorldRenderer GLES commands in a real headless Mesa GLES2 context. This is not Android UI."""
import base64
import ctypes as C
import gzip
import os
from pathlib import Path
import struct
import sys
import zlib

os.environ.setdefault("EGL_PLATFORM", "surfaceless")
os.environ.setdefault("LIBGL_ALWAYS_SOFTWARE", "1")
os.environ.setdefault("MESA_GLES_VERSION_OVERRIDE", "2.0")

P, I, U, B, F, S = C.c_void_p, C.c_int, C.c_uint, C.c_ubyte, C.c_float, C.c_char_p
egl = C.CDLL("libEGL.so.1")
gl = C.CDLL("libGLESv2.so.2")
main_dir = Path(sys.argv[2])
main_dir.mkdir(parents=True, exist_ok=True)

def bind(obj, name, returns, *argtypes):
    proc = getattr(obj, name)
    proc.restype, proc.argtypes = returns, argtypes
    return proc

def e(name, ret, *argtypes): return bind(egl, "egl" + name, ret, *argtypes)
def g(name, ret, *argtypes): return bind(gl, "gl" + name, ret, *argtypes)

display = e("GetDisplay",P,P)(None)
a,b=I(),I()
if not display or not e("Initialize",U,P,P,P)(display,C.byref(a),C.byref(b)):
    raise SystemExit("Could not initialize headless EGL")
assert e("BindAPI",U,U)(0x30a0)
attrs=(I*15)(0x3033,1,0x3040,4,0x3024,8,0x3023,8,0x3022,8,0x3021,8,0x3025,16,0x3038)
config=P(); count=I()
assert e("ChooseConfig",U,P,P,P,I,P)(display,attrs,C.byref(config),1,C.byref(count)) and count.value>0
buffer=e("CreatePbufferSurface",P,P,P,P)(display,config,(I*5)(0x3057,800,0x3056,450,0x3038))
ctx=e("CreateContext",P,P,P,P,P)(display,config,None,(I*3)(0x3098,2,0x3038))
assert buffer and ctx and e("MakeCurrent",U,P,P,P,P)(display,buffer,buffer,ctx)

shader=g("CreateShader",U,U)
program=g("CreateProgram",U)
source=g("ShaderSource",None,U,I,P,P)
compile_shader=g("CompileShader",None,U)
shader_iv=g("GetShaderiv",None,U,U,P)
shader_log=g("GetShaderInfoLog",None,U,I,P,P)
prog_iv=g("GetProgramiv",None,U,U,P)
prog_log=g("GetProgramInfoLog",None,U,I,P,P)
link=g("LinkProgram",None,U)
attrib=g("GetAttribLocation",I,U,S)
uniform=g("GetUniformLocation",I,U,S)
attach=g("AttachShader",None,U,U)
genbuf=g("GenBuffers",None,I,P)
delbuf=g("DeleteBuffers",None,I,P)
bindbuf=g("BindBuffer",None,U,U)
buffer_data=g("BufferData",None,U,C.c_ssize_t,P,U)
u1=g("Uniform1f",None,I,F)
u3=g("Uniform3f",None,I,F,F,F)
u3v=g("Uniform3fv",None,I,I,P)
um4=g("UniformMatrix4fv",None,I,I,B,P)
ptr=g("VertexAttribPointer",None,U,I,U,B,I,P)
geterr=g("GetError",U)
read=g("ReadPixels",None,I,I,I,I,U,U,P)
finish=g("Finish",None)
getstr=g("GetString",S,U)
print("Actual GL renderer:",getstr(0x1F01).decode(),"|",getstr(0x1F02).decode())
ids={0:0}; memory={}; width,height=0,0
control_pixels={}
simple = {}
def map_simple(op,name,typ,uses_id=False):
    simple[op]=(g(name,None,*typ),typ,uses_id)
for op,name in (("cleard","ClearDepthf"),):map_simple(op,name,(F,))
for op,name in (("clear","Clear"),("depthfunc","DepthFunc"),("enable","Enable"),("disable","Disable")):map_simple(op,name,(U,))
for op,name in (("delshader","DeleteShader"),("delprogram","DeleteProgram"),("use","UseProgram"),("attribon","EnableVertexAttribArray"),("attriboff","DisableVertexAttribArray")):map_simple(op,name,(U,),True)
map_simple("depthmask","DepthMask",(B,))
map_simple("blend","BlendFunc",(U,U))
map_simple("offset","PolygonOffset",(F,F))
map_simple("viewport","Viewport",(I,I,I,I))
map_simple("draw","DrawArrays",(U,I,I))

def raw(s):return base64.b64decode(s)
def arr(s):return C.create_string_buffer(raw(s))
def verify(obj,mode,query,report):
    ok=I();query(obj,mode,C.byref(ok))
    if not ok.value:
        text=C.create_string_buffer(8192);report(obj,8192,None,text)
        raise AssertionError(text.value.decode(errors="replace"))

def png_chunk(tag,b):
    return struct.pack(">I",len(b))+tag+b+struct.pack(">I",zlib.crc32(tag+b)&0xffffffff)

def save_png(name,w,h):
    finish(); buf=(B*(w*h*4))();read(0,0,w,h,0x1908,0x1401,buf)
    err=geterr()
    if err:raise AssertionError(f"OpenGL error 0x{err:x} on {name}")
    pixels=bytes(buf); rows=b"".join(b"\0"+pixels[y*w*4:(y+1)*w*4] for y in range(h-1,-1,-1))
    fractions=len(set(zip(pixels[::4],pixels[1::4],pixels[2::4])))
    if fractions<20:raise AssertionError(f"{name} unexpectedly blank: {fractions} colors")
    if name.startswith("utility-"):
        scenario,stage=name.rsplit("-",1)
        if stage=="control":control_pixels[scenario]=pixels
        else:
            control=control_pixels[scenario]
            changed=sum(
                abs(pixels[i]-control[i])+abs(pixels[i+1]-control[i+1])+abs(pixels[i+2]-control[i+2])>54
                for yy in range(h//6,5*h//6) for i in range((yy*w+w//6)*4,(yy*w+5*w//6)*4,4)
            )
            if changed<14:raise AssertionError(f"{name}: weak world-space effect ({changed} changed pixels)")
            print(f"{name}: {changed} high-contrast changed pixels vs identical camera")
    file=main_dir/(name+".png")
    file.write_bytes(b"\x89PNG\r\n\x1a\n"+png_chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,6,0,0,0))+
        png_chunk(b"IDAT",zlib.compress(rows,6))+png_chunk(b"IEND",b""))
    print(f"{file.name}: {w}×{h}, {fractions} colors")
    return file

with gzip.open(sys.argv[1],"rt",encoding="ascii") as trace:
    for line in trace:
        op,*v=line.split()
        if op in simple:
            fn,types,logical_id=simple[op]
            params=[(float(x) if typ is F else int(x)) for typ,x in zip(types,v)]
            if logical_id:params[0]=ids[params[0]]
            fn(*params);continue
        if op=="shader":ids[int(v[0])]=shader(int(v[1]))
        elif op=="program":ids[int(v[0])]=program()
        elif op=="attach":attach(ids[int(v[0])],ids[int(v[1])])
        elif op=="source":
            data=(S*1)(raw(v[1]));source(ids[int(v[0])],1,data,None)
        elif op=="compile":
            s=ids[int(v[0])];compile_shader(s);verify(s,0x8b81,shader_iv,shader_log)
        elif op=="link":
            p=ids[int(v[0])];link(p);verify(p,0x8b82,prog_iv,prog_log)
        elif op in ("attrib","uniform"):
            ids[int(v[1])]=(attrib if op=="attrib" else uniform)(ids[int(v[0])],raw(v[2]))
        elif op=="genbuf":
            n=U();genbuf(1,C.byref(n));ids[int(v[0])]=n.value
        elif op=="delbuf":
            n=U(ids.pop(int(v[0])));delbuf(1,C.byref(n))
        elif op=="bind":bindbuf(int(v[0]),ids[int(v[1])])
        elif op=="data":
            blob=arr(v[3]) if len(v)>3 else None;buffer_data(int(v[0]),int(v[1]),blob,int(v[2]))
        elif op=="u1":u1(ids[int(v[0])],float(v[1]))
        elif op=="u3":u3(ids[int(v[0])],*map(float,v[1:]))
        elif op=="u3v":u3v(ids[int(v[0])],int(v[1]),arr(v[2]))
        elif op=="um4":um4(ids[int(v[0])],int(v[1]),int(v[2]),arr(v[3]))
        elif op in ("point","pointbuf"):
            logical=int(v[0])
            if op=="pointbuf":memory[logical]=arr(v[5]);p=memory[logical]
            else:p=P(int(v[5]))
            ptr(ids[logical],*map(int,v[1:5]),p)
        elif op=="frame":save_png(v[0],int(v[1]),int(v[2]))
        else:raise AssertionError("Unexpected GLES trace command: "+op)

