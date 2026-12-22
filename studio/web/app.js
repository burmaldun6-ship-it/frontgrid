/* Offline orchestration only. The game generator supplied every identity, mesh and painting. */
"use strict";
(()=>{
const $=id=>document.getElementById(id);
const db=JSON.parse($("catalog").textContent), items=db.items, map=new Map(items.map((x,i)=>[x.id,Object.assign(x,{index:i})]));
const lim=(x,a,b)=>Math.max(a,Math.min(b,x));
const def={yaw:-22,pitch:14,zoom:1,perspective:true};
const state={id:map.has("m24")?"m24":items[0].id,skin:0,view:"orbit",material:"paint",quality:3,compare:false,...def,frame:0,stats:null};
const images=new Map(),textures=new Map(),meshes=new Map();
const cv=$("stage"),ctx=cv.getContext("2d",{alpha:false}); let serial=0,promise=Promise.resolve(),stamp="";
let touch=null;
function button(id,on){$(id).setAttribute("aria-pressed",String(on));}
function bytes(s){return Uint8Array.from(atob(s),x=>x.charCodeAt(0));}
function modelMesh(item){
 if(meshes.has(item.id))return meshes.get(item.id);
 const x=item.mesh,uv=new Uint16Array(bytes(x.u).buffer);
 const m={pos:new Float32Array(bytes(x.p).buffer),uv:Float32Array.from(uv,k=>k/65535),rgb:[bytes(x.a),bytes(x.b)],idx:new Uint16Array(bytes(x.i).buffer),kind:bytes(x.k)};
 if(m.idx.length!==3*m.kind.length||m.pos.length!==m.rgb[0].length||m.pos.length!==m.rgb[1].length)throw Error("Некорректный блок модели: "+item.id);
 if(x.m){
  m.surfaceUV=new Float32Array(bytes(x.su).buffer);m.material=bytes(x.m);
  m.flat=[bytes(x.f0),bytes(x.f1)];
  if(x.h0||x.h1)m.high=[bytes(x.h0),bytes(x.h1)];
  m.finishes=item.skins.map(v=>({pattern:v.pattern,accent:Number.parseInt(v.accent.slice(1),16)}));
  if(!m.material.length||m.surfaceUV.length*3!==m.pos.length*2||m.kind.length%m.material.length||
     (m.kind.length/m.material.length!==1&&m.kind.length/m.material.length!==2)||
     m.flat.some(v=>v.length!==m.material.length*3)||(m.high&&m.high.some(v=>v.length!==m.pos.length))||
     m.finishes.length!==2||m.finishes.some(v=>!Number.isInteger(v.pattern)||!Number.isFinite(v.accent)))
     throw Error("Некорректная отделка: "+item.id);
 }
 meshes.set(item.id,m);return m;
}
function makeCanvas(w,h){let c=document.createElement("canvas");c.width=w;c.height=h;return c;}
function imageAsset(key){
 if(images.has(key)){let p=images.get(key);images.delete(key);images.set(key,p);return p;}
 const p=new Promise((res,rej)=>{const im=new Image();im.onload=()=>res(im);im.onerror=()=>rej(Error("Не прочитан встроенный рисунок №"+key));im.src="data:image/webp;base64,"+db.atlas[key];});
 images.set(key,p);if(images.size>24)images.delete(images.keys().next().value);return p;
}
const layers=new Map();
async function art(ref){
 const [w,h,x,y,i,base,patches]=db.refs[ref];
 if(i>=0)return {w,h,x,y,im:await imageAsset(i)};
 if(layers.has(ref)){const p=layers.get(ref);layers.delete(ref);layers.set(ref,p);return p;}
 const p=(async()=>{
   const [low,...blocks]=await Promise.all([art(base),...patches.map(v=>imageAsset(v[2]))]);
   const c=makeCanvas(w,h),g=c.getContext("2d");g.drawImage(low.im,low.x,low.y);
   for(let j=0;j<patches.length;j++){const [l,t]=patches[j],im=blocks[j];g.clearRect(l,t,im.width,im.height);g.drawImage(im,l,t);}
   return {w,h,x:0,y:0,im:c};
 })();layers.set(ref,p);if(layers.size>6)layers.delete(layers.keys().next().value);return p;
}
async function texture(ref){
 if(textures.has(ref)){const p=textures.get(ref);textures.delete(ref);textures.set(ref,p);return p;}
 const p=(async()=>{const r=await art(ref),c=makeCanvas(r.w,r.h),g=c.getContext("2d",{willReadFrequently:true});g.drawImage(r.im,r.x,r.y);return g.getImageData(0,0,r.w,r.h);})();
 textures.set(ref,p);if(textures.size>6)textures.delete(textures.keys().next().value);return p;
}
function selections(s){
 const item=map.get(s.id);if(!item)throw Error("Неизвестный предмет: "+s.id);
 const skin=item.skins[s.skin===1?1:0],q=db.quality[lim(s.quality|0,0,db.quality.length-1)];
 return {item,skin,q,views:skin.art?skin.art[q.detail?1:0]:null};
}
async function prepare(s){
 const {item,skin,q,views}=selections(s);
 if(s.view==="orbit")return {mesh:modelMesh(item),tex:null,skin,q};
 if(!views)throw Error("Этот ракурс есть в полной офлайн-студии.");
 return {ref:await art(views[s.view]),skin,q};
}
// Draw the same foreground from user UI, review sheet, and automated regression.
function drawArt(g,rect,s,a){
 if(s.view==="orbit")return renderProp(g,rect,a.mesh,s.skin,a.tex,{...s,mode:s.material,scale:a.q.scale,detail:!!a.q.detail});
 const r=a.ref;const fit=Math.min(rect.w/r.w,rect.h/r.h),x=rect.x+(rect.w-r.w*fit)/2,y=rect.y+(rect.h-r.h*fit)/2;
 g.imageSmoothingEnabled=true;g.imageSmoothingQuality="high";
 g.drawImage(r.im,x+r.x*fit,y+r.y*fit,r.im.width*fit,r.im.height*fit);
 return {width:r.w,height:r.h,triangles:0};
}
async function proof(opt={}){
 const s={...state,...opt};s.skin=lim(s.skin|0,0,1);
 const w=lim(Math.round(opt.width||600),16,2048),h=lim(Math.round(opt.height||360),16,1500),c=makeCanvas(w,h);
 const g=c.getContext("2d");drawArt(g,{x:0,y:0,w,h},s,await prepare(s));return c;
}
function stageBase(g,x,y,w,h,split=0){
 const grad=g.createLinearGradient(x,y,x+w,y+h);grad.addColorStop(0,"#29322c");grad.addColorStop(.62,"#202722");grad.addColorStop(1,"#19201d");g.fillStyle=grad;g.fillRect(x,y,w,h);
 g.strokeStyle="rgba(178,199,171,.082)";g.lineWidth=1;g.beginPath();const step=Math.max(24,Math.round(h/9));
 for(let k=x+w*.5%step;k<=x+w;k+=step){g.moveTo(Math.floor(k)+.5,y);g.lineTo(Math.floor(k)+.5,y+h);}
 for(let k=y+h*.5%step;k<=y+h;k+=step){g.moveTo(x,Math.floor(k)+.5);g.lineTo(x+w,Math.floor(k)+.5);}g.stroke();
 // Sparse physical register marks rather than a sight graphic.
 g.strokeStyle="rgba(197,218,191,.40)";g.beginPath();
 for(const [xx,yy,u,v] of [[x+12,y+12,1,1],[x+w-12,y+12,-1,1],[x+12,y+h-12,1,-1],[x+w-12,y+h-12,-1,-1]]){
  g.moveTo(xx,yy+7*v);g.lineTo(xx,yy);g.lineTo(xx+7*u,yy);
 }g.stroke();
}
function text(g,str,x,y,col,size,max){g.fillStyle=col;g.font=size+"px ui-monospace, SFMono-Regular, Consolas, monospace";g.fillText(str,x,y,max);}
const viewNames={orbit:"ОРБИТА / 3D",card:"АРСЕНАЛ / ПРОФИЛЬ",hip:"В РУКАХ / ОТ БЕДРА",ads:"В РУКАХ / ПРИЦЕЛ"};
const matNames={paint:"МАТЕРИАЛ И ФАКТУРА",npc:"ИГРОВЫЕ ЦВЕТА",mask:"СИЛУЭТ",wire:"СЕТКА"};
function paintPanel(g,r,s,a,crowded){
 g.save();g.beginPath();g.rect(r.x,r.y,r.w,r.h);g.clip();stageBase(g,r.x,r.y,r.w,r.h);
 const pad=r.w<265?9:15,head=r.h<180?19:31,foot=r.h<180?19:30;
 const fRect={x:r.x+pad*.4,y:r.y+head,w:r.w-pad*.8,h:Math.max(20,r.h-head-foot)};
 const rt=drawArt(g,fRect,s,a);
 text(g,(s.skin?"B":"A")+"  /  "+a.skin.name,r.x+pad,r.y+(head<25?14:22),s.skin?"#f5c378":"#c3e1cc",r.w<220?10:12,Math.max(15,r.w-2*pad));
 let desc=s.view==="orbit"?(crowded?matNames[s.material]:"3D  /  "+matNames[s.material]+"   ·   "+Math.round(s.yaw)+"° / "+Math.round(s.pitch)+"°"):viewNames[s.view];
 text(g,desc,r.x+pad,r.y+r.h-(foot<25?8:11),"#a8b4a8",r.w<220?9:11,r.w-2*pad);g.restore();return rt;
}
async function render(n){
 const s={...state},ss=s.compare?[{...s,skin:0},{...s,skin:1}]:[s];
 const arts=await Promise.all(ss.map(prepare));if(n!==serial)return;
 const b=cv.getBoundingClientRect();
 const dpr=Math.min(window.devicePixelRatio||1,1.45);
 const w=Math.max(80,Math.min(1760,Math.round(b.width*dpr))),h=Math.max(60,Math.min(925,Math.round(b.height*dpr)));
 if(cv.width!==w||cv.height!==h){cv.width=w;cv.height=h;}
 ctx.clearRect(0,0,w,h);let stats=null;
 // Very narrow viewports stack the paired panels instead of shrinking the model to a stripe.
 const vertical=s.compare&&b.width<455;
 for(let k=0;k<ss.length;k++){
  const r=ss.length===1?{x:0,y:0,w,h}:vertical?{x:0,y:Math.floor(h*k/2),w,h:Math.floor(h*(k+1)/2)-Math.floor(h*k/2)}:{x:Math.floor(w*k/2),y:0,w:Math.floor(w*(k+1)/2)-Math.floor(w*k/2),h};
  stats=paintPanel(ctx,r,ss[k],arts[k],s.compare);
 }
 if(s.compare){ctx.fillStyle="#596152";if(vertical)ctx.fillRect(0,Math.floor(h/2),w,1);else ctx.fillRect(Math.floor(w/2),0,1,h);}
 state.frame++;state.stats=stats;
 $("stats").textContent=s.view==="orbit"?selections(s).item.mesh.tri.toLocaleString("ru-RU")+" треуг. · "+stats.width+"×"+stats.height:stats.width+"×"+stats.height+" · Canvas";
 cv.setAttribute("aria-busy","false");$("shot").disabled=false;
}
function request(){
 const n=++serial;cv.setAttribute("aria-busy","true");$("shot").disabled=true;
 promise=new Promise((res,rej)=>requestAnimationFrame(()=>{if(n!==serial){res();return;}
  render(n).then(res,e=>{if(n===serial){cv.setAttribute("aria-busy","false");$("notice").textContent="Не удалось показать кадр: "+e.message;}rej(e);});
 }));promise.catch(()=>{});return promise;
}
function snapshot(){return {...state,stats:state.stats?{...state.stats}:null};}
Object.defineProperty(window,"frontgridStudio",{value:Object.freeze({get ready(){return promise;},snapshot,proof})});
function options(node,pairs){
 const frag=document.createDocumentFragment();for(const [v,t] of pairs){const o=document.createElement("option");o.value=v;o.textContent=t;frag.appendChild(o);}node.replaceChildren(frag);
}
function roster(){
 const group=$("group").value, str=($("filter").value||"").trim().toLocaleLowerCase("ru").replace(/м(?=\d)/g,"m");
 const pool=items.filter(it=>(!group||it.group===group)&&(!str||(it.name+" "+it.id).toLocaleLowerCase("ru").includes(str)));
 options($("model"),pool.map(it=>[it.id,it.name]));$("roster").replaceChildren();
 if(!pool.length){const p=document.createElement("p");p.className="nomatch";p.textContent="Совпадений нет. Измените запрос."; $("roster").appendChild(p);$("model").disabled=true;return;}
 $("model").disabled=false;
 if(!pool.some(x=>x.id===state.id)){state.id=pool[0].id;state.skin=0;}
 $("model").value=state.id;
 for(const it of pool){
  const el=document.createElement("button"),num=document.createElement("small");el.type="button";el.className="listrow";el.classList.toggle("on",it.id===state.id);el.dataset.id=it.id;
  num.textContent=String(it.index+1).padStart(2,"0");el.append(num,document.createTextNode(it.name));el.onclick=()=>choose(it.id);$("roster").appendChild(el);
 }
}
function controls(){
 const s=state,it=map.get(s.id);$("title").textContent=it.name;$("groupname").textContent="Мастерская моделей / "+it.group;$("index").textContent=String(it.index+1).padStart(2,"0")+" / "+items.length;
 if(stamp!==it.id){options($("skin"),it.skins.map((v,j)=>[j,(j?"B":"A")+" · "+v.name]));stamp=it.id;}
 $("skin").value=String(s.skin);$("skin").disabled=s.compare;$("model").value=s.id;$("view").value=s.view;$("material").value=s.material;$("quality").value=String(s.quality);
 button("compare",s.compare);cv.parentElement.classList.toggle("dual",s.compare);button("projection",s.perspective);$("projection").textContent=s.perspective?"Перспектива":"Ортография";
 const orbit=s.view==="orbit";
 for(const k of ["material","projection","rotateLeft","rotateRight","zoomIn","zoomOut","reset"])$(k).disabled=!orbit;
 $("zoomOut").disabled=!orbit||s.zoom<=.5001;$("zoomIn").disabled=!orbit||s.zoom>=2.5999;
 cv.style.cursor=orbit?"grab":"default";
 $("hint").textContent=orbit?(s.compare?"Одна камера для двух отделок.":"Потяните, чтобы повернуть. Колесо меняет масштаб."):(s.view==="ads"&&it.group==="Снайперские"?"Полный прицел: корпус не виден, как в игре.":s.view==="card"?"Игровая карточка арсенала.":"Игровая поза, нейтральный фон.");
 for(const el of $("roster").children)if(el.dataset.id)el.classList.toggle("on",el.dataset.id===s.id);
}
function update(){controls();request();}
function choose(id){if(!map.has(id))return;state.id=id;state.skin=0;Object.assign(state,def);$("notice").textContent="";update();}
function rotate(y,p){if(state.view!=="orbit")return;state.yaw=((state.yaw+y+540)%360)-180;state.pitch=lim(state.pitch+p,-88,88);request();}
function zoom(v){if(state.view!=="orbit")return;state.zoom=lim(state.zoom*v,.5,2.6);update();}
options($("group"),[["","Все группы"],...Array.from(new Set(items.map(x=>x.group))).map(x=>[x,x])]);
options($("quality"),db.quality.map((q,i)=>[i,q.name+" · "+Math.round(q.scale*100)+"%"]));
$("model").onchange=e=>choose(e.target.value);
$("group").onchange=$("filter").oninput=()=>{roster();update();};
$("skin").onchange=e=>{state.skin=+e.target.value;update();};
for(const id of ["view","material","quality"])$(id).onchange=e=>{state[id]=id==="quality"?+e.target.value:e.target.value;update();};
$("compare").onclick=()=>{state.compare=!state.compare;update();};
$("projection").onclick=()=>{state.perspective=!state.perspective;update();};
$("reset").onclick=()=>{Object.assign(state,def);update();};
$("rotateLeft").onclick=()=>rotate(-15,0);$("rotateRight").onclick=()=>rotate(15,0);
$("zoomOut").onclick=()=>zoom(1/1.17);$("zoomIn").onclick=()=>zoom(1.17);
cv.addEventListener("pointerdown",e=>{if(e.button!==0||state.view!=="orbit"||touch)return;touch={id:e.pointerId,x:e.clientX,y:e.clientY};cv.focus({preventScroll:true});cv.setPointerCapture(e.pointerId);});
cv.addEventListener("pointermove",e=>{if(!touch||touch.id!==e.pointerId)return;const x=e.clientX,y=e.clientY;rotate((x-touch.x)*.50,(y-touch.y)*.42);touch.x=x;touch.y=y;});
for(const t of ["pointerup","pointercancel","lostpointercapture"])cv.addEventListener(t,e=>{if(touch&&touch.id===e.pointerId)touch=null;});
cv.addEventListener("wheel",e=>{if(state.view==="orbit"){e.preventDefault();zoom(e.deltaY<0?1.085:1/1.085);}},{passive:false});
cv.addEventListener("keydown",e=>{if(state.view!=="orbit")return;const a={ArrowLeft:()=>rotate(-8,0),ArrowRight:()=>rotate(8,0),ArrowUp:()=>rotate(0,7),ArrowDown:()=>rotate(0,-7),"+":()=>zoom(1.1),"-":()=>zoom(1/1.1),Home:()=>{Object.assign(state,def);update();}};
 if(a[e.key]){e.preventDefault();a[e.key]();}});
$("shot").onclick=async()=>{
 const s={...state};await promise;const it=map.get(s.id),dest=makeCanvas(cv.width,cv.height+39),g=dest.getContext("2d");
 g.fillStyle="#151a16";g.fillRect(0,0,dest.width,dest.height);g.drawImage(cv,0,0);
 text(g,"ФРОНТ: СЕКТОР   /   "+it.name+"   ·   "+viewNames[s.view]+"   ·   "+(s.compare?"A + B":it.skins[s.skin].name),12,cv.height+25,"#e3e5d6",13,dest.width-24);
 dest.toBlob(blob=>{if(!blob){$("notice").textContent="Не удалось сохранить снимок.";return;}
 const name="Frontgrid-"+it.id+"-"+s.view+"-"+(s.compare?"AB":s.skin?"B":"A")+".png",url=URL.createObjectURL(blob),a=document.createElement("a");a.href=url;a.download=name;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),12000);$("notice").textContent="Снимок: "+name;
 },"image/png");
};
if(db.orbitOnly){
 for(const op of Array.from($("view").options))if(op.value!=="orbit")op.remove();
 $("view").disabled=true;
 $("viewInfo").textContent="Компактная версия: вся коллекция, обе отделки и свободная 3D-камера. Кадры арсенала и позы в руках доступны в полной версии.";
 $("edition").textContent="FRONTGRID / MODEL STUDIO · 3D";
}
roster();controls();request();
if(typeof ResizeObserver!=="undefined"){const observer=new ResizeObserver(()=>request());observer.observe(cv);}else window.addEventListener("resize",request);
})();
