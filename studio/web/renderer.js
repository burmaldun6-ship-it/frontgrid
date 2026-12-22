/* CPU renderer for decorative game props; no external dependencies. */
(function(root){
"use strict";
const cache=new WeakMap(), maxPixels=850000;
let canvas,image,depth,surfaceU,surfaceV,surfaceM;
const clamp=(x,a,b)=>Math.max(a,Math.min(b,x));
const edge=(ax,ay,bx,by,x,y)=>(bx-ax)*(y-ay)-(by-ay)*(x-ax);
const top=(ax,ay,bx,by)=>by<ay||(by===ay&&bx>ax);
function normalized(mesh){
 let p=cache.get(mesh); if(p)return p;
 const src=mesh.pos, lo=[Infinity,Infinity,Infinity], hi=[-Infinity,-Infinity,-Infinity];
 for(let i=0;i<src.length;i++){let j=i%3;lo[j]=Math.min(lo[j],src[i]);hi[j]=Math.max(hi[j],src[i]);}
 const mid=lo.map((x,j)=>(x+hi[j])/2);let radius=0;
 for(let i=0;i<src.length;i+=3)radius=Math.max(radius,Math.hypot(src[i]-mid[0],src[i+1]-mid[1],src[i+2]-mid[2]));
 p=new Float32Array(src.length);for(let i=0;i<p.length;i++)p[i]=(src[i]-mid[i%3])/(radius||1);
 cache.set(mesh,p);return p;
}
// Bilinear in premultiplied alpha to avoid dark transparent fringes.
function sample(tex,u,v,out){
 const x=clamp(u,0,1)*(tex.width-1),y=clamp(v,0,1)*(tex.height-1),x0=Math.floor(x),y0=Math.floor(y),x1=Math.min(x0+1,tex.width-1),y1=Math.min(y0+1,tex.height-1);
 const fx=x-x0,fy=y-y0,t=tex.data,row=tex.width*4,i0=y0*row+x0*4,i1=y0*row+x1*4,i2=y1*row+x0*4,i3=y1*row+x1*4;
 const a=(1-fx)*(1-fy)*t[i0+3],b=fx*(1-fy)*t[i1+3],c=(1-fx)*fy*t[i2+3],d=fx*fy*t[i3+3],sum=a+b+c+d;
 out[3]=sum;if(sum>0)for(let j=0;j<3;j++)out[j]=(a*t[i0+j]+b*t[i1+j]+c*t[i2+j]+d*t[i3+j])/sum;
}
// Same illustration-space shader as Android's SculptFinish. No screen-space
// grain: the surface stays attached to every component when the camera turns.
const F=Math.fround,SIN=new Float32Array(256);
for(let i=0;i<256;i++)SIN[i]=Math.sin(i*Math.PI/128);
function hash2(x,y,seed){let h=(Math.imul(x,0x45d9f3b)+Math.imul(y,0x27d4eb2d)+seed)|0;h=Math.imul(h^(h>>>16),0x45d9f3b);return h^(h>>>16);}
function modf(v,p){v=F(v);p=F(p);return F(v-F(Math.floor(F(v/p))*p));}
function wave(v){return SIN[Math.floor(F(v))&255];}
function shadeSurface(rgb,mat,u,v,pattern,accent){
 let r=(rgb>>>16)&255,g=(rgb>>>8)&255,b=rgb&255,gain=1,mask=0,tone=0;
 const h=hash2(Math.floor(u*2.7),Math.floor(v*2.7),pattern)&31;
 switch(mat){
  case 5:{
   const fiber=F(F(F(v*F(.85))+F(F(.85)*wave(F(u*F(3.1)))))+F(F(.28)*wave(F(F(u*F(7.7))+F(v*F(1.1))))));
   const growth=modf(fiber,3.8);gain=F(F(.96)+F(F(.055)*wave(F(fiber*49))));
   if(growth<F(.34))gain=F(gain*F(.77));else if(growth<F(.62))gain=F(gain*F(1.08));
   tone=F((h-14)*F(.23));break;
  }
  case 3:case 4:{
   const t=F(u*F(.86)),a=modf(F(t+v),2.4),d=modf(F(t-v),2.4);
   gain=a<F(.4)||d<F(.4)?F(.88):a<F(.69)||d<F(.69)?F(1.09):1;tone=F((h-15)*F(.15));break;
  }
  case 6:case 7:{
   const scale=F(1+F((pattern%4)*F(.13))),xp=F(F(u*scale)+F(pattern*F(3.71))),yp=F(F(v*scale)+F(pattern*F(1.8)));let n;
   switch(pattern%6){
    case 0:n=modf(F(xp+F(F(.63)*yp)),26);mask=n<F(2.8)?F(.52):n>4&&n<F(4.64)?F(.8):0;break;
    case 1:n=modf(F(F(F(xp*F(.30))+yp)+F(3*wave(F(xp*F(5.7))))),15);mask=n<F(.6)?F(.86):n<2?F(.26):0;break;
    case 2:n=modf(F(xp-F(yp*F(.5))),20);mask=n<F(1.6)&&modf(yp,11)<8?F(.74):0;break;
    case 3:n=modf(F(F(xp*F(.65))+F(Math.abs(F(modf(F(yp+F(xp*F(.11))),14)-7))*F(.9))),24);mask=n<F(1.5)?F(.72):0;break;
    case 4:n=modf(F(xp+F(yp*F(.88))),35);mask=(n>2&&n<F(5.4))||(n>7&&n<F(7.7))?F(.65):0;break;
    default:n=modf(F(F(yp+F(F(.24)*xp))+F(F(3.3)*wave(F(xp*F(4.5))))),12);mask=n<F(.75)?F(.8):n<F(1.65)?F(.31):0;
   }
   if(mat===7)mask=F(mask*F(.53));tone=F((h-15)*F(.19));break;
  }
  case 10:gain=F(1+F(F(.09)*wave(F(F(u*F(6.2))+F(v*5)))));break;
  case 0:case 1:case 2:
   tone=F(F((hash2(Math.trunc(F(u*F(.4))),Math.trunc(F(v*F(3.8))),0)&7)-F(3.4))+F((h-16)*F(.11)));break;
  default:tone=F((h-15)*F(.08));
 }
 if(mask){r=Math.trunc(F(r+F(((accent>>>16&255)-r)*mask)));g=Math.trunc(F(g+F(((accent>>>8&255)-g)*mask)));b=Math.trunc(F(b+F(((accent&255)-b)*mask)));}
 r=clamp(Math.trunc(F(F(F(r*gain)+tone)+.5)),0,255);g=clamp(Math.trunc(F(F(F(g*gain)+tone)+.5)),0,255);b=clamp(Math.trunc(F(F(F(b*gain)+tone)+.5)),0,255);
 return(r<<16)|(g<<8)|b;
}
function renderProp(ctx,rect,mesh,skin,tex,view){
 view=view||{};
 const res=Math.min(clamp(Number(view.scale)||1,.5,1),Math.sqrt(maxPixels/Math.max(1,rect.w*rect.h)));
 const w=Math.max(1,Math.floor(rect.w*res)),h=Math.max(1,Math.floor(rect.h*res));
 if(!canvas)canvas=typeof OffscreenCanvas!=="undefined"?new OffscreenCanvas(w,h):ctx.canvas.ownerDocument.createElement("canvas");
 if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h;}
 const sc=canvas.getContext("2d");
 if(!image||image.width!==w||image.height!==h){image=sc.createImageData(w,h);depth=new Float32Array(w*h);}
 else image.data.fill(0);
 depth.fill(-Infinity);const data=image.data;
 const mode=view.mode||"paint",perspective=!!view.perspective,p=normalized(mesh),n=p.length/3,idx=mesh.idx,uv=mesh.uv,style=skin===1?1:0;
 const proc=!!(mode==="paint"&&!tex&&mesh.surfaceUV&&mesh.material&&mesh.finishes);
 const detail=view.detail!==false,textured=proc&&detail,rgb=proc&&mesh.high?mesh.high[style]:mesh.rgb[style],suv=mesh.surfaceUV;
 const flat=proc&&mesh.flat?mesh.flat[style]:null,finish=proc?mesh.finishes[style]:null;
 if(textured&&(!surfaceU||surfaceU.length!==w*h)){
  surfaceU=new Float32Array(w*h);surfaceV=new Float32Array(w*h);surfaceM=new Uint8Array(w*h);
 }
 const sx=new Float32Array(n),sy=new Float32Array(n),sz=new Float32Array(n),inv=new Float32Array(n);
 const yaw=(Number(view.yaw)||0)*Math.PI/180,pitch=(Number(view.pitch)||0)*Math.PI/180,c=Math.cos(yaw),s=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch);
 const camera=4.2;let maxX=0,maxY=0;
 // Camera at +X at zero yaw; +Z points right, +Y up.
 for(let i=0;i<n;i++){
  const x=p[3*i],y=p[3*i+1],z=p[3*i+2],rx=z*c-x*s,toward=x*c+z*s,ry=y*cp-toward*sp,rz=toward*cp+y*sp;
  const q=1/(camera-rz),f=perspective?camera*q:1;
  sx[i]=rx*f;sy[i]=ry*f;maxX=Math.max(maxX,Math.abs(sx[i]));maxY=Math.max(maxY,Math.abs(sy[i]));
  sz[i]=perspective?q:rz;inv[i]=perspective?q:1;
 }
 // Frame length against width, not height: a wide screen must not turn a long
 // prop back into a thumbnail. Apply the smallest necessary no-crop bound;
 // do not zoom in when the user turns it end-on. Zoom is explicitly user-controlled.
 const frame=Math.min(w*.465,w*.45/Math.max(.00001,maxX),h*.44/Math.max(.00001,maxY))*clamp(Number(view.zoom)||1,.2,4);
 for(let i=0;i<n;i++){sx[i]=w*.5+sx[i]*frame;sy[i]=h*.5-sy[i]*frame;}
 const fragments=new Map(),sampleColor=[0,0,0,0];let triangles=0;
 for(let k=0;k<idx.length;k+=3){
  let a=idx[k],b=idx[k+1],c0=idx[k+2];
  if(a>=n||b>=n||c0>=n)continue;
  let area=edge(sx[a],sy[a],sx[b],sy[b],sx[c0],sy[c0]);
  if(!Number.isFinite(area)||Math.abs(area)<1e-8)continue;
  if(area<0){const t=b;b=c0;c0=t;area=-area;}
  const ax=sx[a],ay=sy[a],bx=sx[b],by=sy[b],cx=sx[c0],cy=sy[c0];
  const x0=Math.max(0,Math.ceil(Math.min(ax,bx,cx)-.5)),x1=Math.min(w-1,Math.floor(Math.max(ax,bx,cx)-.5)),y0=Math.max(0,Math.ceil(Math.min(ay,by,cy)-.5)),y1=Math.min(h-1,Math.floor(Math.max(ay,by,cy)-.5));
  if(x0>x1||y0>y1)continue;triangles++;
  const e0=top(bx,by,cx,cy),e1=top(cx,cy,ax,ay),e2=top(ax,ay,bx,by);
  const kind=mesh.kind[k/3]||0,painted=mode==="paint"&&kind!==0&&tex&&tex.width&&tex.height;let shade=1;
  const fi=proc?(k/3)%mesh.material.length:0,mat=proc?mesh.material[fi]:0;
  if(mode==="paint"&&!proc){
   const ux=p[3*b]-p[3*a],uy=p[3*b+1]-p[3*a+1],uz=p[3*b+2]-p[3*a+2],vx=p[3*c0]-p[3*a],vy=p[3*c0+1]-p[3*a+1],vz=p[3*c0+2]-p[3*a+2];
   const nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
   const ll=Math.hypot(nx,ny,nz)||1; const facing=Math.abs((nx*c*cp+ny*sp+nz*s*cp)/ll);
   shade=tex?(kind===0?.73+.25*facing:(kind===2?.82:.94)+.06*facing):(.86+.25*facing+.10*Math.abs(ny)/ll);
  }
  for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){
   const px=x+.5,py=y+.5;
   let l0=edge(bx,by,cx,cy,px,py),l1=edge(cx,cy,ax,ay,px,py),l2=edge(ax,ay,bx,by,px,py);
   if(l0<0||l1<0||l2<0||(l0===0&&!e0)||(l1===0&&!e1)||(l2===0&&!e2))continue;
   l0/=area;l1/=area;l2/=area;
   const z=l0*sz[a]+l1*sz[b]+l2*sz[c0],i=y*w+x;
   if(z<=depth[i])continue;
   if(mode==="wire"){depth[i]=z;continue;}
   const wa=l0*inv[a],wb=l1*inv[b],wc=l2*inv[c0],sum=wa+wb+wc,f0=wa/sum,f1=wb/sum,f2=wc/sum;
   let r,g,bv,alpha=255;
   if(mode==="mask")r=g=bv=180;
   else if(painted){
    sample(tex,f0*uv[a*2]+f1*uv[b*2]+f2*uv[c0*2],f0*uv[a*2+1]+f1*uv[b*2+1]+f2*uv[c0*2+1],sampleColor);
    r=sampleColor[0];g=sampleColor[1];bv=sampleColor[2];alpha=sampleColor[3];if(alpha<.5)continue;
   }else if(proc&&!detail&&flat){
    r=flat[3*fi];g=flat[3*fi+1];bv=flat[3*fi+2];
   }else{
    r=f0*rgb[a*3]+f1*rgb[b*3]+f2*rgb[c0*3];g=f0*rgb[a*3+1]+f1*rgb[b*3+1]+f2*rgb[c0*3+1];bv=f0*rgb[a*3+2]+f1*rgb[b*3+2]+f2*rgb[c0*3+2];
   }
   if(textured){
    // Resolve the opaque Z first: detailed grain is evaluated only for the
    // exposed fragment, once, not repeatedly for every overlapping art slab.
    surfaceM[i]=mat;
    surfaceU[i]=f0*suv[a*2]+f1*suv[b*2]+f2*suv[c0*2];
    surfaceV[i]=f0*suv[a*2+1]+f1*suv[b*2+1]+f2*suv[c0*2+1];
    r=Math.floor(r+.5);g=Math.floor(g+.5);bv=Math.floor(bv+.5);
   }
   r*=shade;g*=shade;bv*=shade;
   if(alpha<254.5){
    let list=fragments.get(i);if(!list)fragments.set(i,list=[]);list.push([z,r,g,bv,alpha/255]);continue;
   }
   depth[i]=z;const o=i*4;data[o]=r;data[o+1]=g;data[o+2]=bv;data[o+3]=255;
  }
 }
 if(textured){
  const pattern=finish.pattern,accent=finish.accent;
  for(let i=0,o=0;i<w*h;i++,o+=4)if(data[o+3]){
   const q=shadeSurface((data[o]<<16)|(data[o+1]<<8)|data[o+2],surfaceM[i],surfaceU[i],surfaceV[i],pattern,accent);
   data[o]=(q>>>16)&255;data[o+1]=(q>>>8)&255;data[o+2]=q&255;
  }
 }
 // Order-independent transparent layers, clipped against the final opaque Z.
 for(const [i,list] of fragments){
  const o=i*4;list.sort((a,b)=>a[0]-b[0]);let A=data[o+3]/255,R=data[o]*A,G=data[o+1]*A,B=data[o+2]*A,last=-Infinity;
  for(const [z,r,g,bv,a] of list){if(z<=depth[i]||Math.abs(z-last)<1e-7)continue;R=r*a+R*(1-a);G=g*a+G*(1-a);B=bv*a+B*(1-a);A=a+A*(1-a);last=z;}
  if(A>0){data[o]=R/A;data[o+1]=G/A;data[o+2]=B/A;data[o+3]=255*A;}
 }
 if(mode==="wire"){
  const seen=new Set(),tolerance=perspective?.0017:.005;
  function line(a,b){
   if(a===b||a>=n||b>=n)return;const key=Math.min(a,b)*n+Math.max(a,b);if(seen.has(key))return;seen.add(key);
   const dx=sx[b]-sx[a],dy=sy[b]-sy[a],steps=Math.max(1,Math.ceil(Math.hypot(dx,dy)*1.35));
   for(let j=0;j<=steps;j++){const t=j/steps,x=Math.floor(sx[a]+dx*t),y=Math.floor(sy[a]+dy*t);if(x<0||x>=w||y<0||y>=h)continue;
    const i=y*w+x,z=sz[a]+(sz[b]-sz[a])*t;if(z+tolerance<depth[i])continue;
    const o=i*4;data[o]=143;data[o+1]=216;data[o+2]=230;data[o+3]=235;
   }
  }
  for(let k=0;k<idx.length;k+=3){line(idx[k],idx[k+1]);line(idx[k+1],idx[k+2]);line(idx[k+2],idx[k]);}
 }
 sc.putImageData(image,0,0);ctx.drawImage(canvas,rect.x,rect.y,rect.w,rect.h);
 return {triangles,width:w,height:h,procedural:textured};
}
root.renderProp=renderProp;if(typeof module!=="undefined"&&module.exports)module.exports={renderProp,shadeSurface};
})(typeof globalThis!=="undefined"?globalThis:this);
