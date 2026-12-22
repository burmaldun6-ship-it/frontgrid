"use strict";
const assert=require("node:assert/strict");
// Isolated canvas mock: read back exactly what the CPU renderer emits.
class Canvas {
 constructor(w,h){this.width=w;this.height=h;}
 getContext(){return {
  createImageData:(w,h)=>({width:w,height:h,data:new Uint8ClampedArray(w*h*4)}),
  putImageData:i=>{this.output={...i,data:new Uint8ClampedArray(i.data)};}
 };}
}
global.OffscreenCanvas=Canvas;
const {renderProp}=require("../web/renderer.js");
const pos=[],rgb=[],uv=[],idx=[],kind=[];
function quad(x,side,color,k,reverse=false){
 const b=pos.length/3;
 for(const [y,z,u,v] of [[side,-side,0,0],[side,side,1,0],[-side,side,1,1],[-side,-side,0,1]]){
  pos.push(x,y,z);rgb.push(...color);uv.push(u,v);
 }
 idx.push(...(reverse?[b,b+2,b+1,b,b+3,b+2]:[b,b+1,b+2,b,b+2,b+3]));kind.push(k,k);
}
function mesh(){return {pos:new Float32Array(pos),rgb:[new Uint8Array(rgb),new Uint8Array(rgb.map(x=>255-x))],uv:new Float32Array(uv),idx:new Uint16Array(idx),kind:new Uint8Array(kind)};}
function render(m,view={},tex=null,skin=0){
 let out,drawRect;const ctx={drawImage:(c,...r)=>{out=c.output;drawRect=r;}};
 const ret=renderProp(ctx,{x:10,y:15,w:240,h:170},m,skin,tex,{mode:"npc",...view});
 assert.deepEqual(drawRect,[10,15,240,170]);assert.equal(out.width,ret.width);assert.equal(out.height,ret.height);
 return {out,ret,pix:(x,y)=>Array.from(out.data.slice((x+y*out.width)*4,(x+y*out.width)*4+4))};
}
quad(.35,1,[200,20,10],1);quad(-.35,1,[10,30,220],2,true);
const m=mesh();
for(const perspective of [true,false]){
 let f=render(m,{perspective});assert.deepEqual(f.pix(120,85),[200,20,10,255]);
 f=render(m,{perspective,yaw:180});assert.deepEqual(f.pix(120,85),[10,30,220,255]);
 f=render(m,{perspective},null,1);assert.deepEqual(f.pix(120,85),[55,235,245,255]);
 f=render(m,{perspective,mode:"mask"});assert.deepEqual(f.pix(120,85),[180,180,180,255]);
 // At every tested orbit, any rendered sample is strictly inside the frame.
 for(const yaw of [0,30,70,100,150,180,220,270,330])for(const pitch of [-70,-35,0,35,70]){
  const {out,pix}=render(m,{perspective,yaw,pitch});
  for(let x=0;x<out.width;x++){assert.equal(pix(x,0)[3],0);assert.equal(pix(x,out.height-1)[3],0);}
  for(let y=0;y<out.height;y++){assert.equal(pix(0,y)[3],0);assert.equal(pix(out.width-1,y)[3],0);}
 }
}
// The texture has transparent corners and a central red area.
const t={width:3,height:3,data:new Uint8ClampedArray(36)};
for(let i=0;i<36;i+=4)t.data.set([240,50,10,0],i);
t.data.set([240,50,10,255],16);
let a=render(m,{mode:"paint"},t);
assert.equal(a.pix(120,85)[3],255);assert.equal(a.pix(1,1)[3],0);
// Find a paint-softened pixel well within the opaque mesh mask, independent of fit.
const opaqueMask=render(m,{mode:"mask"});
let softened=0;
for(let y=8;y<a.out.height-8;y++)for(let x=8;x<a.out.width-8;x++)
 if(opaqueMask.pix(x,y)[3]===255&&a.pix(x,y)[3]<100)softened++;
assert(softened>100);
// Single transparent face leaves a true hole, partial coverage blends over transparency.
const one={...m,idx:m.idx.slice(0,6),kind:m.kind.slice(0,2)};
const clear={width:1,height:1,data:new Uint8ClampedArray([255,0,0,0])};
a=render(one,{mode:"paint"},clear);assert.deepEqual(a.pix(120,85),[0,0,0,0]);
const half={width:1,height:1,data:new Uint8ClampedArray([255,0,0,128])};
a=render(one,{mode:"paint"},half);assert.deepEqual(a.pix(120,85),[255,0,0,128]);
a=render(m,{mode:"paint"},half);assert(a.pix(120,85)[3]>=190&&a.pix(120,85)[3]<=193);
// Back-only diagonal is occluded by an opaque front quad in wire mode.
const reversed={...m,idx:new Uint16Array([0,1,2,0,2,3,4,7,5,5,7,6])};
const wire=render(reversed,{mode:"wire"});assert.equal(wire.pix(145,60)[3],0);
const scaled=render(m,{scale:.5});assert.equal(scaled.ret.width,120);assert.equal(scaled.ret.height,85);
console.log("PASS raster: two-sided occlusion, skin RGB, mask, 90 frame orbits, paint alpha and hidden wire, scale");
