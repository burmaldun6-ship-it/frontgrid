package com.dotstudio.frontgrid;

import com.dotstudio.frontgrid.WorldRenderer.Mesh;

/** Hand-built locations, baked into the renderer's existing static VBOs on map changes only.
 * Geometry above doors clears the game's playable height. Main silhouettes do not depend on decor.
 * All coordinates use the unmodified MapData collision grid; there are no texture/network assets. */
final class ArenaLandscape {
    final MapData map;
    final int theme;
    final float[] zenith,horizon,fog;
    private final float[][] ground;
    private final LargeArenaArt large;
    private final int stride;
    private static final float TAU=6.28318530718f, CX=22.5f,CZ=22.5f;
    private static final float[] DARK=rgb(0x29343b), IRON=rgb(0x445861), BONE=rgb(0xebd4ab),
        BRASS=rgb(0xc69b61), GOLD=rgb(0xffcd6e), SLATE=rgb(0x4d5270), NIGHT=rgb(0x222944),
        SEA=rgb(0x397d89), OCHRE=rgb(0xdb9652), CREAM=rgb(0xe6d4ad), ANODE=rgb(0xaf503e);
    private static final float[][] STRATA={rgb(0x915643),rgb(0xad684b),rgb(0xc88054),
        rgb(0xa85c42),rgb(0xe6ab74),rgb(0x99583e),rgb(0xd38c60),rgb(0xe5ac7a)};
    ArenaLandscape(MapData m) {
        map=m;
        theme=m==MapData.ALL[0]?0:m==MapData.ALL[1]?1:m==MapData.ALL[2]?2:m==MapData.ALL[3]?3:4;
        large=theme>=3?new LargeArenaArt(m,theme==3):null;
        if(large!=null){zenith=large.zenith;horizon=large.horizon;fog=large.fog;stride=0;ground=null;return;}
        zenith=theme==0?rgb(0x4d819e):theme==1?rgb(0x568b9e):rgb(0x17203e);
        horizon=theme==0?rgb(0xf6c48c):theme==1?rgb(0xc5dadd):rgb(0x647092);
        fog=theme==0?rgb(0xd8ad8d):theme==1?rgb(0x97b8bf):rgb(0x535c7e);
        stride=m.width+1;ground=new float[stride*(m.height+1)][];
        for(int z=0;z<=m.height;z++)for(int x=0;x<=m.width;x++)ground[z*stride+x]=groundTone(x,z);
    }
    private static float[] rgb(int c){return new float[]{((c>>>16)&255)/255f,((c>>>8)&255)/255f,(c&255)/255f};}
    private static float[] mul(float[] c,float k){return new float[]{c[0]*k,c[1]*k,c[2]*k};}
    private static float[] mix(float[] a,float[] b,float k){return new float[]{a[0]+(b[0]-a[0])*k,a[1]+(b[1]-a[1])*k,a[2]+(b[2]-a[2])*k};}
    private static float co(double f){return(float)Math.cos(f);}
    private static float si(double f){return(float)Math.sin(f);}
    private static float hypot(float x,float z){return(float)Math.hypot(x,z);}
    private static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
    private static int hash(int x,int z){int v=x*73856093^z*19349663;v=(v^(v>>>13))*1274126177;return (v^(v>>>16))&0x7fffffff;}
    private static final class V {
        final float x,y,z;
        V(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
        V plus(V o){return v(x+o.x,y+o.y,z+o.z);}
        V minus(V o){return v(x-o.x,y-o.y,z-o.z);}
        V times(float k){return v(x*k,y*k,z*k);}
        V cross(V o){return v(y*o.z-z*o.y,z*o.x-x*o.z,x*o.y-y*o.x);}
        V unit(){return times(1f/Math.max(.0001f,(float)Math.sqrt(x*x+y*y+z*z)));}
    }
    private static V v(float x,float y,float z){return new V(x,y,z);}
    private static void q(Mesh m,V a,V b,V c,V d,float[] col){m.quad(a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z,d.x,d.y,d.z,col);}
    private static void tri(Mesh m,V a,V b,V c,float[] col){m.tri(a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z,col);}
    private static void vert(Mesh m,V p,float[] c){m.vert(p.x,p.y,p.z,c[0],c[1],c[2]);}
    private static void gradient(Mesh m,V a,V b,V c,V d,float[] ca,float[] cb,float[] cc,float[] cd){
        vert(m,a,ca);vert(m,b,cb);vert(m,c,cc);vert(m,a,ca);vert(m,c,cc);vert(m,d,cd);
    }
    /** A beam has four lit sides and end caps, not a camera-facing stripe. */
    private static void beam(Mesh m,V a,V b,float radius,float[] color){
        V f=b.minus(a).unit(),r=f.cross(Math.abs(f.y)>.9f?v(0,0,1):v(0,1,0)).unit().times(radius),u=f.cross(r).unit().times(radius);
        V[] p={r.plus(u),u.minus(r),r.plus(u).times(-1),r.minus(u)};
        float[] k={1.04f,.78f,.61f,.9f};
        for(int i=0;i<4;i++){int j=(i+1)&3;q(m,a.plus(p[i]),b.plus(p[i]),b.plus(p[j]),a.plus(p[j]),mul(color,k[i]));}
        q(m,a.plus(p[0]),a.plus(p[1]),a.plus(p[2]),a.plus(p[3]),color);
        q(m,b.plus(p[0]),b.plus(p[1]),b.plus(p[2]),b.plus(p[3]),color);
    }
    private static void box(Mesh m,float x0,float y0,float z0,float x1,float y1,float z1,float[] c){
        V a=v(x0,y0,z0),b=v(x1,y0,z0),f=v(x1,y0,z1),d=v(x0,y0,z1),up=v(0,y1-y0,0);
        q(m,a,b,b.plus(up),a.plus(up),mul(c,1.04f));q(m,b,f,f.plus(up),b.plus(up),mul(c,.68f));
        q(m,f,d,d.plus(up),f.plus(up),mul(c,.73f));q(m,d,a,a.plus(up),d.plus(up),mul(c,.92f));
        q(m,a.plus(up),b.plus(up),f.plus(up),d.plus(up),mul(c,1.1f));
    }
    private static V ringPoint(float x,float y,float z,float r,float a){return v(x+r*co(a),y,z+r*si(a));}
    private static void ring(Mesh m,float x,float y,float z,float r,float w,int steps,float begin,float end,float[] col){
        for(int i=0;i<steps;i++){
            float a=begin+(end-begin)*i/steps,b=begin+(end-begin)*(i+1)/steps;
            q(m,ringPoint(x,y,z,r-w,a),ringPoint(x,y,z,r,a),ringPoint(x,y,z,r,b),ringPoint(x,y,z,r-w,b),col);
        }
    }
    private static void stripe(Mesh m,float x,float z,float x1,float z1,float y,float width,float[] c){
        float len=Math.max(.001f,hypot(x1-x,z1-z)),sx=(z1-z)*width/(2*len),sz=(x-x1)*width/(2*len);
        q(m,v(x+sx,y,z+sz),v(x1+sx,y,z1+sz),v(x1-sx,y,z1-sz),v(x-sx,y,z-sz),c);
    }
    private float[] groundTone(int x,int z) {
        float[] c;float light;
        if(theme==0){
            float wash=.5f+.5f*si(x*.15+z*.10+si(z*.19));
            c=mix(rgb(0xb2795b),rgb(0xd1a073),wash);
            light=1f+.027f*si(x*1.1+z*.47);
        }else if(theme==1){
            float deck=clamp((11.3f-z)*.9f,0,1);c=mix(rgb(0x626e70),rgb(0xa0aaa4),deck);
            light=.96f+.042f*si(x*.21-z*.12);
            if(z>=13&&z<=19)light*=.74f+.22f*clamp((float)Math.abs(si(x*.65))*2-.3f,0,1);
            // Diagonal architectural shadows cast by the two gantry ribs.
            if(z>1&&z<13)for(float origin:new float[]{20.3f,22.4f,35.9f,38f}){
                float band=Math.abs(x-.48f*z-origin);
                light*=.66f+.34f*clamp(band/.92f,0,1);
            }
        }else{
            float r=hypot(x-CX,z-CZ),pool=clamp((9f-r)/7f,0,1);
            c=mix(rgb(0x545e78),rgb(0xa9aac1),pool*.9f);
            float a=(float)Math.atan2(z-CZ,x-CX);
            light=.9f+.10f*co(4*a-.6)+.06f*co(r*.83);
        }
        // Soft directional occlusion shared by all four corners of neighbouring floor triangles.
        float dx=theme==0?-.75f:theme==1?-.82f:-.36f,dz=theme==0?-.62f:theme==1?.44f:-.89f;
        float shadow=0f;
        for(int j=1;j<=7;j++){
            float xx=x+dx*j*.68f,zz=z+dz*j*.68f;
            char t=map.tile((int)Math.floor(xx),(int)Math.floor(zz));
            if(t=='#'||(j<=2&&t=='o')){shadow=(8-j)/7f;break;}
        }
        if(theme==0){
            // The eroded stone bridge shades the broad path. Trace the elevated arch profile
            // against a fixed sun only when baking, never per frame or for simulation.
            for(int j=1;j<=16;j++){
                float h=j*.47f,xx=x-h*.65f,zz=z-h*.42f;
                if(Math.abs(xx-19.8f)>1.12f||h<2.8f)continue;
                float r=hypot(zz-17.85f,(h-2.86f)/.84f);
                if(r>3.1f&&r<4.96f){shadow=Math.max(shadow,.96f);break;}
            }
        }
        float[] shade=mix(c,theme==0?rgb(0x775e72):NIGHT,theme==0?.58f:.44f);
        return mix(mul(c,light),mul(shade,.77f*light),shadow*(theme==2?.43f:.79f));
    }
    private float high(int x,int z){
        if(theme==0)return Math.max(2.94f,3.98f+.84f*si(x*.30+z*.21)+.58f*co(x*.16-z*.22)+.26f*si(x*.40-z*.67));
        if(theme==1){
            if(z<=1)return -.42f;  // outside the collidable, waist-high quay parapet
            return z<=14?3.35f+.42f*(.5f+.5f*co(x*.55)):z<24?4.50f:3.85f+.38f*co(x*.42);
        }
        float r=hypot(x-CX,z-CZ);return r>20?4.05f+.40f*co(x*.33+z*.20):r>13?3.47f:4.22f;
    }
    void build(Mesh s,Mesh d,Mesh p,int x0,int z0,int x1,int z1){
        if(large!=null){large.build(s,d,p,x0,z0,x1,z1);return;}
        for(int z=z0;z<z1;z++)for(int x=x0;x<x1;x++){
            char tile=map.tile(x,z);int h=hash(x,z);
            // The eroded stone footprint is narrower than its collision tile at the edges.
            // Bedrock floor underneath prevents clear-colour cracks and floating boulder rims.
            if(theme==0&&(tile=='#'||tile=='o')){
                int at=z*stride+x;
                gradient(s,v(x,-.004f,z),v(x+1,-.004f,z),v(x+1,-.004f,z+1),v(x,-.004f,z+1),
                    ground[at],ground[at+1],ground[at+stride+1],ground[at+stride]);
            }
            if(tile!='#'&&tile!='o'){
                int at=z*stride+x;
                gradient(s,v(x,0,z),v(x+1,0,z),v(x+1,0,z+1),v(x,0,z+1),
                    ground[at],ground[at+1],ground[at+stride+1],ground[at+stride]);
                floorDetail(d,p,x,z,h);
                if(tile=='A'||tile=='B'){
                    float[] c=mix(ground[at],tile=='A'?rgb(0x7cd5b8):rgb(0xf4b976),.61f);
                    stripe(d,x+.20f,z+.31f,x+.47f,z+.21f,.010f,.042f,c);
                    stripe(d,x+.47f,z+.21f,x+.74f,z+.31f,.010f,.042f,c);
                }
            }else if(tile=='o')low(s,d,p,x,z,h);
            else{
                // Water and horizon are beyond the solid quay edge, never in the play field.
                if(theme==1&&z==0)continue;
                float[] top=theme==0?rgb(0xd6a77a):theme==1?(z<14?rgb(0xa5aaa0):IRON):SLATE;
                if(theme==0)q(s,stonePoint(x,z,high(x,z),1f),stonePoint(x+1,z,high(x+1,z),1f),
                    stonePoint(x+1,z+1,high(x+1,z+1),1f),stonePoint(x,z+1,high(x,z+1),1f),top);
                else q(s,v(x,high(x,z),z),v(x+1,high(x+1,z),z),v(x+1,high(x+1,z+1),z+1),v(x,high(x,z+1),z+1),top);
                for(int side=0;side<4;side++){
                    int nx=x+(side==1?1:side==3?-1:0),nz=z+(side==2?1:side==0?-1:0);
                    if(nx<0||nz<0||nx>=map.width||nz>=map.height||map.tile(nx,nz)=='#')continue;
                    float start=map.tile(nx,nz)=='o'?.90f:0f;
                    V a=edge(x,z,side,0,0,0),b=edge(x,z,side,1,0,0);
                    float ha=high((int)a.x,(int)a.z),hb=high((int)b.x,(int)b.z);
                    if(theme==0)rock(s,d,p,x,z,side,ha,hb,start);
                    else if(theme==1)facade(s,d,p,x,z,side,ha,hb,start);
                    else gallery(s,d,p,x,z,side,ha,hb,start);
                }
            }
        }
    }
    private static V edge(int x,int z,int side,float u,float y,float out){
        switch(side){
        case 0:return v(x+u,y,z-out);case 1:return v(x+1+out,y,z+u);
        case 2:return v(x+1-u,y,z+1+out);default:return v(x-out,y,z+1-u);
        }
    }
    private static void band(Mesh m,int x,int z,int side,float loA,float loB,float hiA,float hiB,float u,float t,float out0,float out1,float[] c){
        q(m,edge(x,z,side,u,loA,out0),edge(x,z,side,t,loB,out0),edge(x,z,side,t,hiB,out1),edge(x,z,side,u,hiA,out1),c);
    }
    private static void panel(Mesh m,int x,int z,int side,float u,float t,float lo,float hi,float depth,float[] c){
        if(hi>lo)band(m,x,z,side,lo,lo,hi,hi,u,t,depth,depth,c);
    }
    private static final float[] FACE_LIGHT={1.04f,.77f,.68f,.9f};
    private static float stoneBand(float f,V pt){return f+.040f*si(pt.x*.78+pt.z*.43+f*10)+.026f*si(pt.x*.26-pt.z*.66);}
    /** Shared lattice vertices are eroded toward the rock interior. Upper shelves can taper much
     * farther than knee-height ones; at the play plane the picking/collision outline stays close. */
    private V stonePoint(int x,int z,float y,float t){
        int dx=0,dz=0,n=0;
        for(int ox=-1;ox<=0;ox++)for(int oz=-1;oz<=0;oz++)if(map.tile(x+ox,z+oz)=='#'){
            dx+=ox<0?-1:1;dz+=oz<0?-1:1;n++;
        }
        if(n==4||n==0)return v(x,y,z);
        float len=Math.max(.1f,hypot(dx,dz)),nx=dx/len,nz=dz/len;
        float cap=t*t*t,erosion=.042f+.078f*t+.57f*cap;
        float shape=.65f+.35f*si(x*.67+z*.33+t*.9);
        float toe=.032f*si(x*.87-z*.62+t*14);
        float micro=.050f*si(x*1.17+z*.78+t*3.1)*(t+.13f);
        return v(x+nx*(erosion*(.74f+shape*.64f)+toe)-nz*micro,y,z+nz*(erosion*(.74f+shape*.64f)+toe)+nx*micro);
    }
    private static V between(V a,V b,float u){return a.plus(b.minus(a).times(u));}
    private void rock(Mesh s,Mesh d,Mesh p,int x,int z,int side,float ha,float hb,float base){
        V a=edge(x,z,side,0,0,0),b=edge(x,z,side,1,0,0);
        int xa=(int)a.x,za=(int)a.z,xb=(int)b.x,zb=(int)b.z;
        float[] levels={0,.17f,.31f,.46f,.51f,.69f,.77f,1f};
        V fromA=stonePoint(xa,za,base,base/ha),fromB=stonePoint(xb,zb,base,base/hb);
        V outward=edge(x,z,side,0,0,.012f).minus(a);
        float shadeFace=1f-FACE_LIGHT[side];
        for(int k=1;k<levels.length;k++){
            float ya=Math.max(base,k==levels.length-1?ha:ha*stoneBand(levels[k],a));
            float yb=Math.max(base,k==levels.length-1?hb:hb*stoneBand(levels[k],b));
            V toA=stonePoint(xa,za,ya,ya/ha),toB=stonePoint(xb,zb,yb,yb/hb);
            if(ya>fromA.y||yb>fromB.y){
                float bounce=.075f+.10f*(1-levels[k])+.48f*shadeFace;
                float[] c=mix(STRATA[k-1],rgb(0x725965),clamp(bounce,0,.35f));
                float la=FACE_LIGHT[side]*(1.02f+.068f*si(xa*.62+za*.91+k*.72));
                float lb=FACE_LIGHT[side]*(1.02f+.068f*si(xb*.62+zb*.91+k*.72));
                gradient(s,fromA,fromB,toB,toA,mul(c,la*(.94f+.05f*levels[k])),mul(c,lb*.96f),mul(c,lb*1.018f),mul(c,la*1.02f));
                if(k==3||k==5){
                    V pathA=toA.plus(outward),pathB=toB.plus(outward);
                    q(d,pathA.plus(v(0,-.045f,0)),pathB.plus(v(0,-.032f,0)),pathB,pathA,mul(c,Math.min(la,lb)*.77f));
                }
                // Broken, occasional fissures stay local; don't outline every cell as a panel.
                if(k==2&&hash(x,z)%4==0){
                    V tip=between(fromA,fromB,.38f).plus(outward),shoulder=between(toA,toB,.53f).plus(outward);
                    tri(p,tip,shoulder,shoulder.plus(v((b.x-a.x)*.052f,-.028f,(b.z-a.z)*.052f)),mul(c,la*.68f));
                }
            }
            fromA=toA;fromB=toB;
        }
    }
    private void facade(Mesh s,Mesh d,Mesh p,int x,int z,int side,float ha,float hb,float base){
        int q=z<15?0:z<24?1:2;float lit=FACE_LIGHT[side];
        float[] c=mul(q==0?rgb(0xb66b53):q==1?rgb(0x5b7982):rgb(0xa39e87),lit);
        band(s,x,z,side,base,base,ha,hb,0,1,0,0,c);
        panel(s,x,z,side,0,1,base,Math.max(base,.35f),.012f,mul(DARK,.9f));
        band(s,x,z,side,ha-.24f,hb-.24f,ha,hb,0,1,.021f,.032f,mul(CREAM,lit));
        if(q==0){
            for(int j=0;j<3;j++){float u=j/3f+.08f;
                panel(d,x,z,side,u,u+.043f,Math.max(.32f,base),Math.min(ha,hb)-.23f,.016f,mul(c,.79f));
                panel(p,x,z,side,u+.044f,u+.065f,Math.max(.32f,base),Math.min(ha,hb)-.23f,.012f,mul(c,1.1f));}
            if((x+z)%8==0)panel(d,x,z,side,.13f,.87f,.9f,1.14f,.023f,mul(CREAM,.80f));
        }else{
            panel(s,x,z,side,.03f,.97f,2.52f,3.04f,.010f,mul(IRON,.74f));
            panel(d,x,z,side,.09f,.91f,2.62f,2.96f,.019f,mul(rgb(0x9caeaa),lit));
            panel(p,x,z,side,.47f,.51f,2.56f,3.00f,.025f,DARK);
        }
    }
    private void gallery(Mesh s,Mesh d,Mesh p,int x,int z,int side,float ha,float hb,float base){
        float r=hypot(x+.5f-CX,z+.5f-CZ),light=FACE_LIGHT[side]*(.95f+.07f*co(r*.54));
        float[] c=mul(r<12?rgb(0xa3a5b7):rgb(0x8089a1),light);
        band(s,x,z,side,base,base,ha,hb,0,1,0,0,c);
        panel(s,x,z,side,0,1,base,Math.max(base,.31f),.015f,mul(SLATE,.77f));
        band(s,x,z,side,ha-.35f,hb-.35f,ha-.22f,hb-.22f,0,1,.020f,.026f,mul(BRASS,light));
        band(d,x,z,side,ha-.21f,hb-.21f,ha-.075f,hb-.075f,0,1,.018f,.031f,mul(NIGHT,1.25f));
        int a=hash(x,z);if(a%4==0){
            panel(d,x,z,side,.43f,.57f,Math.max(.32f,base),2.77f,.013f,mul(c,.74f));
            panel(p,x,z,side,.473f,.507f,1.43f,2.54f,.023f,mul(BONE,.9f));}
    }
    private void low(Mesh s,Mesh d,Mesh p,int x,int z,int h){
        if(theme==1&&z==1){
            box(s,x,-.48f,z,x+1f,.52f,z+1f,rgb(0x677c7f));s.flat(x,.526f,z,x+1,z+1,mul(CREAM,.85f));
            box(s,x,.79f,z+.43f,x+1,.89f,z+.53f,IRON);
            if(x%2==0)box(s,x+.12f,.52f,z+.37f,x+.27f,.92f,z+.59f,DARK);
            return;
        }
        if(theme==0){
            // Broken stone, not a reskinned cargo box. Low shelves stay fully inside blocked cells.
            boulder(s,x+.5f,z+.50f,.54f,.53f,.89f,8,h);
            if(h%2==0)boulder(d,x+.19f,z+.20f,.21f,.18f,.28f,6,h/17);
            return;
        }
        if(theme==1){
            float[] c=(z%3==0)?mul(OCHRE,.88f):rgb(0x667e7c);box(s,x,.01f,z,x+1,.88f,z+1,c);
            for(int side=0;side<4;side++){
                panel(d,x,z,side,.13f,.18f,.08f,.84f,.012f,DARK);panel(d,x,z,side,.82f,.87f,.08f,.84f,.012f,DARK);}
            s.flat(x+.1f,.891f,z+.13f,x+.9f,z+.87f,mul(c,1.1f));
        }else{
            box(s,x,0,z,x+1,.24f,z+1,SLATE);
            box(s,x+.05f,.24f,z+.05f,x+.95f,.77f,z+.95f,rgb(0x989baa));
            box(s,x,.77f,z,x+1,.89f,z+1,BONE);
            ring(d,x+.5f,.896f,z+.5f,.32f,.036f,10,0,TAU,BRASS);
        }
    }
    private static void boulder(Mesh m,float x,float z,float rx,float rz,float h,int n,int seed){
        V[] lo=new V[n],mid=new V[n],top=new V[n];
        float rot=(seed%311)*.017f,lean=.12f*rx*co(seed%16);
        for(int i=0;i<n;i++){
            float a=rot+i*TAU/n,w=.90f+.10f*co(i*2.7+seed%11),crest=.67f+.11f*co(i*1.8+seed%5);
            lo[i]=v(x+co(a)*rx*w,.003f,z+si(a)*rz*w);
            mid[i]=v(x+co(a)*rx*w*.95f,.33f*h+.04f*h*si(a),z+si(a)*rz*w*.95f);
            top[i]=v(x+lean+co(a)*rx*crest,h*(.87f+.09f*si(a+.9)),z+si(a)*rz*(crest-.1f));
        }
        for(int i=0;i<n;i++){
            int b=(i+1)%n;float l=.85f+.18f*co(rot+TAU*i/n+2.55);
            q(m,lo[i],lo[b],mid[b],mid[i],mul(STRATA[0],l));
            q(m,mid[i],mid[b],top[b],top[i],mul(STRATA[2],l));
            tri(m,top[i],top[b],v(x+lean,h,z),mul(STRATA[4],1.0f+.04f*co(i)));
        }
    }
    private void floorDetail(Mesh d,Mesh p,int x,int z,int h){
        if(theme==0){
            if(h%7==0&&(map.solid(x-1,z)||map.solid(x,z-1)||map.solid(x+1,z))){
                float px=x+.20f+(h%6)*.1f,pz=z+.17f+(h%5)*.11f;
                boulder(d,px,pz,.085f+(h%4)*.03f,.094f+(h%3)*.035f,.09f+((h/3)%4)*.027f,5,h);
            }
            if(h%4==0){float u=x+.15f+(h%8)*.047f,w=z+.17f+(h%11)*.043f;
                float[] col=mix(ground[z*stride+x],BONE,.26f);
                d.tri(u,.003f,w,u+.31f,.003f,w-.04f,u+.18f,.003f,w+.018f,col);
                if(h%3==0)p.tri(u+.11f,.004f,w+.1f,u+.40f,.004f,w+.075f,u+.27f,.004f,w+.136f,col);}
        }else if(theme==1){
            if(z==2||z==8){d.flat(x,.006f,z+.10f,x+1,z+.165f,mul(CREAM,.83f));}
            if(z>=13&&z<=19&&x%4==0)d.flat(x+.06f,.004f,z,x+.091f,z+1,mul(IRON,.83f));
            if(z==5&&x%4==0)d.flat(x+.15f,.006f,z+.37f,x+.76f,z+.46f,mul(CREAM,.87f));
            if(h%13==0){p.flat(x+.23f,.006f,z+.32f,x+.74f,z+.62f,rgb(0x48575a));
                for(int i=0;i<4;i++)p.flat(x+.28f+i*.108f,.009f,z+.34f,x+.32f+i*.108f,z+.60f,rgb(0x7b8583));}
        }else{
            float r=hypot(x+.5f-CX,z+.5f-CZ);
            if(h%13==0&&r>8){float a=x+.52f,b=z+.51f;
                d.tri(a,.005f,b-.09f,a+.065f,.005f,b,a,.005f,b+.09f,mul(BONE,.72f));
                d.tri(a,.005f,b-.09f,a-.065f,.005f,b,a,.005f,b+.09f,mul(BONE,.72f));}
            if(h%11==0)p.flat(x+.40f,.005f,z+.48f,x+.58f,z+.51f,mul(BRASS,.89f));
        }
    }
    void buildBackdrop(Mesh base,Mesh detail){
        if(large!=null){large.backdrop(base,detail);return;}
        if(theme==0)rift(base,detail);
        else if(theme==1)dock(base,detail);
        else meridian(base,detail);
    }

    // COPPER RIFT. The gateway is a pierced, eroded piece of the ridge. No metal roof or panel kit.
    private void rift(Mesh m,Mesh d){
        final float gx=19.8f,gz=17.85f,spring=2.86f;
        final int count=13;
        V[][] front=new V[3][count+1],back=new V[3][count+1];
        for(int i=0;i<=count;i++){
            float a=(float)Math.PI*i/count;
            float inner=3.08f+.32f*si(2.86*a+.71)+.17f*co(4.7*a);
            float outer=4.86f+.36f*si(2.45*a-.38)+.18f*si(5.36*a);
            for(int j=0;j<3;j++){
                float r=j==0?inner:j==1?inner*.42f+outer*.58f:outer;
                float z=gz+co(a)*r,y=spring+si(a)*r*(j==2?.82f:.86f);
                float mid=gx+.32f*si(2*a+.13)+.18f*co(3*a);
                front[j][i]=v(mid-.86f-.12f*si(a*5+j*.7),y,z);
                back[j][i]=v(mid+.91f+.19f*co(3*a-j),y+.08f*si(a),z+.07f*co(a));
            }
        }
        for(int i=0;i<count;i++){
            float k=.93f+.10f*co(i*.56);
            for(int j=0;j<2;j++){
                float[] c=mul(j==0?STRATA[0]:STRATA[3],k);
                q(m,front[j][i],front[j][i+1],front[j+1][i+1],front[j+1][i],c);
                q(m,back[j][i],back[j+1][i],back[j+1][i+1],back[j][i+1],mul(c,.83f));
            }
            q(m,front[0][i],back[0][i],back[0][i+1],front[0][i+1],mul(STRATA[0],.70f+.13f*co(i*.39)));
            q(m,front[2][i],front[2][i+1],back[2][i+1],back[2][i],mul(STRATA[4],k));
            if(i%4!=3){
                V a=front[1][i],b=front[1][i+1];
                q(d,a.plus(v(-.012f,.02f,0)),b.plus(v(-.012f,.02f,0)),b.plus(v(-.015f,.075f,0)),a.plus(v(-.015f,.08f,0)),mul(STRATA[4],k*.94f));
            }
        }
        mesa(m,19.5f,13.3f,2.7f,1.9f,2.30f,3.33f,8,2);
        mesa(m,19.9f,22.5f,2.25f,1.54f,2.46f,3.12f,8,5);
        mesa(m,29.9f,9.3f,2.65f,1.85f,2.7f,4.76f,8,1);
        mesa(m,31.0f,9.3f,1.09f,1.18f,6.8f,1.93f,7,9);
        mesa(m,14.4f,10.4f,2.28f,1.88f,2.70f,2.84f,9,7);
        mesa(m,28.2f,26.8f,2.73f,1.83f,2.54f,3.17f,9,8);
        mesa(m,4.5f,5.1f,3.0f,2.75f,2.5f,4.2f,8,3);
        mesa(m,38.2f,33.6f,2.6f,2.2f,2.7f,4.0f,7,4);
        // Long, pale mineral veins, never a tiled floor with square panel outlines.
        for(int k=0;k<3;k++){
            float z=26.4f+k*.25f;
            for(int i=0;i<34;i++){
                float u=i+4,za=z-4.1f*si((u-6)*.13)+.24f*si(u*.71);
                float ub=u+1,zb=z-4.1f*si((ub-6)*.13)+.24f*si(ub*.71);
                stripe(d,u,za,ub,zb,.005f+k*.0006f,k==0?.09f:.028f,mix(map.floor,BONE,k==0?.32f:.43f));
            }
        }
    }
    private static void mesa(Mesh m,float x,float z,float rx,float rz,float y,float h,int n,int seed){
        float[] rr={1f,.88f,.71f,.73f,.57f},yy={0,.28f,.61f,.72f,1};
        V[][] pt=new V[5][n];
        for(int j=0;j<5;j++)for(int i=0;i<n;i++){
            float a=TAU*(i+.1f*si(seed*.7+i))/n,rad=rr[j]*(.88f+.12f*co(i*2.7+seed));
            pt[j][i]=v(x+co(a)*rx*rad+.13f*j,y+h*(yy[j]+(j==0?0:.036f*si(a*2+seed))),z+si(a)*rz*rad);
        }
        for(int j=0;j<4;j++)for(int i=0;i<n;i++){
            int b=(i+1)%n;float l=.83f+.18f*co(TAU*i/n+2.35);
            q(m,pt[j][i],pt[j][b],pt[j+1][b],pt[j+1][i],mul(STRATA[new int[]{1,3,4,6}[j]],l));
        }
        for(int i=0;i<n;i++)tri(m,pt[4][i],pt[4][(i+1)%n],v(x+.50f,y+h+.02f,z),STRATA[7]);
    }

    // TIDE DOCK. Real open water and a ship are outside the playable rail. Two gantries, not rows of identical crates.
    private void dock(Mesh m,Mesh d){
        m.flat(-45f,-.41f,-48f,map.width+44f,1.4f,SEA);
        for(int n=0;n<136;n++){
            int k=hash(n,7);float x=-16+(k%834)*.1f,z=-.4f-((k/131)%285)*.1f,len=.40f+((k/13)%48)*.09f;
            stripe(d,x,z,x+len,z+.046f,.0f-.393f,.035f+((k/17)%4)*.025f,mix(SEA,rgb(0xb2d4d0),.12f+((k/19)%7)*.035f));
        }
        vessel(m,d);
        crane(m,d,18.95f,5.87f);
        crane(m,d,33.75f,7.24f);
        shed(m,d,4,14,13.45f,20.45f);
        shed(m,d,21,26,12.35f,19.75f);
        shed(m,d,32,38,12.45f,18.75f);
        // The quay on the inland bank: rail flangeways and a wide unbroken caution margin.
        for(int n=1;n<map.width-1;n++){
            for(float z:new float[]{3.38f,4.33f}){
                m.flat(n,.005f,z,n+1,.0f+z+.048f,mul(IRON,.74f));
                d.flat(n,.007f,z+.011f,n+1,z+.021f,mul(BONE,.79f));
            }
            if(n%2==0)stripe(d,n+.12f,2.05f,n+.48f,2.40f,.012f,.095f,OCHRE);
        }
        for(int i=0;i<9;i++){
            float x=5f+i*5.7f;box(m,x,.51f,1.19f,x+.28f,1.00f,1.51f,DARK);
            box(d,x-.10f,.92f,1.12f,x+.37f,1.04f,1.56f,IRON);
        }
    }
    private static void crane(Mesh m,Mesh d,float x,float top){
        float front=1.38f,back=11.44f;
        for(int end=0;end<2;end++){
            float xx=x+end*2.35f;float lean=(end==0?.35f:-.35f);
            for(int side=0;side<2;side++){
                float z=side==0?front:back;
                beam(m,v(xx,.48f,z),v(xx+lean,top-.30f,z),.17f,OCHRE);
                box(m,xx-.29f,.42f,z-.32f,xx+.29f,.94f,z+.32f,IRON);
                beam(d,v(xx,.92f,z),v(xx+.07f,1.62f,z),.185f,mul(DARK,.9f));
            }
            beam(m,v(xx+lean,top,front-3.85f),v(xx+lean,top,back+.67f),.19f,OCHRE);
            beam(m,v(xx+lean,top+.73f,front-3.75f),v(xx+lean,top+.73f,back+.27f),.073f,GOLD);
            for(int j=0;j<9;j++){
                float za=front-3.72f+j*1.52f;
                beam(m,v(xx+lean,top+(j%2==0?.73f:0),za),v(xx+lean,top+(j%2==0?0:.73f),za+1.52f),.055f,OCHRE);
            }
        }
        for(float z:new float[]{front,back}){
            beam(m,v(x,top-.35f,z),v(x+2.35f,top-.35f,z),.13f,IRON);
            beam(d,v(x,.83f,z),v(x+2.23f,top-.55f,z),.065f,OCHRE);
        }
        float trolley=front-1.6f;
        box(m,x+.27f,top-.39f,trolley-.47f,x+2.1f,top+.23f,trolley+.52f,IRON);
        for(float u:new float[]{x+.63f,x+1.78f})beam(m,v(u,top-.35f,trolley),v(u,top-2.2f,trolley),.026f,DARK);
        box(m,x+.38f,top-2.35f,trolley-.34f,x+1.97f,top-2.15f,trolley+.31f,OCHRE);
    }
    private static void shed(Mesh m,Mesh d,float x0,float x1,float z0,float z1){
        // Northlight teeth: underside is visible, the vertical glazed side faces the opening.
        for(float x=x0;x<x1;x+=3f){
            float next=Math.min(x+3,x1);
            q(m,v(x,3.94f,z0),v(next,5.02f,z0),v(next,5.02f,z1),v(x,3.94f,z1),rgb(0x63767b));
            q(m,v(next,3.94f,z0),v(next,5.02f,z0),v(next,5.02f,z1),v(next,3.94f,z1),rgb(0xbbcfcb));
            beam(m,v(next,3.90f,z0),v(next,3.90f,z1),.072f,IRON);
            for(float z=z0+.5f;z<z1;z+=1.67f)beam(d,v(next,3.95f,z),v(next,4.97f,z),.035f,IRON);
        }
    }
    private static void vessel(Mesh m,Mesh d){
        float[][] outline={{4,-10.60f},{7,-9.10f},{31,-9.10f},{37,-10.50f},{31,-13.00f},{7,-13.00f}};
        V center=v(20,1.48f,-11.20f);
        for(int i=0;i<outline.length;i++){
            float[] a=outline[i],b=outline[(i+1)%outline.length];
            V pa=v(a[0],1.47f,a[1]),pb=v(b[0],1.47f,b[1]);
            q(m,v(a[0],-.38f,a[1]),v(b[0],-.38f,b[1]),pb,pa,mul(DARK,.9f+(i%3)*.06f));
            q(d,v(a[0],.94f,a[1]+.014f),v(b[0],.94f,b[1]+.014f),v(b[0],1.06f,b[1]+.014f),v(a[0],1.06f,a[1]+.014f),BONE);
            tri(m,pa,pb,center,rgb(0x7d8178));
        }
        box(m,8.0f,1.46f,-12.60f,11.38f,3.53f,-9.85f,rgb(0xc8cdc1));
        box(m,8.32f,3.52f,-12.32f,10.72f,4.27f,-9.96f,DARK);
        box(m,8.15f,4.26f,-12.40f,10.99f,4.42f,-9.82f,CREAM);
        for(int i=0;i<4;i++){float x=13.0f+3.42f*i;
            box(m,x,1.47f,-12.40f,x+3.19f,i==1?3.9f:2.73f,-9.58f,i%2==0?ANODE:IRON);
            for(int t=0;t<6;t++)box(d,x+.20f+t*.5f,1.51f,-9.61f,x+.24f+t*.5f,i==1?3.86f:2.68f,-9.55f,i%2==0?mul(ANODE,.78f):DARK);}
    }

    // MERIDIAN. Rings, hollow-vaulted portals and an open oculus; no flat facility ceiling.
    private void meridian(Mesh m,Mesh d){
        for(float r:new float[]{4.8f,7.1f,12.2f,14.1f,18.9f,20.2f}){
            ring(m,CX,.006f,CZ,r,.112f,56,0,TAU,mix(SLATE,BRASS,.65f));
            ring(d,CX,.008f,CZ,r+.19f,.032f,56,0,TAU,mix(SLATE,BONE,.66f));
        }
        for(int i=0;i<48;i++){
            float a=TAU*i/48,lo=i%4==0?5.90f:6.42f;
            q(d,ringPoint(CX,.011f,CZ,lo,a-.004f),ringPoint(CX,.011f,CZ,6.80f,a-.005f),
                ringPoint(CX,.011f,CZ,6.80f,a+.005f),ringPoint(CX,.011f,CZ,lo,a+.004f),BRASS);
        }
        dome(m,d);
        for(int a:new int[]{-92,-5,93,185})portal(m,d,(float)Math.toRadians(a),9.35f,2.57f,2.94f);
        for(int a:new int[]{-93,-39,23,91,143,198})portal(m,d,(float)Math.toRadians(a),16.50f,3.32f,2.88f);
        orbit(m,CX,4.99f,CZ,2.23f,.078f,.49f,.95f,BRASS);
        orbit(m,CX,4.99f,CZ,1.85f,.066f,-.87f,1.18f,BONE);
        orbit(m,CX,4.99f,CZ,2.56f,.049f,.22f,.13f,mul(BRASS,.89f));
        orb(m,CX,4.99f,CZ,.54f,rgb(0xeee2be));
        orb(d,CX+2.09f,5.43f,CZ-.51f,.20f,rgb(0x9ccbdb));
        for(int k=0;k<54;k++){
            int seed=hash(k,153);float a=TAU*k/54,r=5+(seed%160)*.1f;
            float x=CX+co(a)*r,z=CZ+si(a)*r,y=10.4f+(seed%11)*.4f;
            float sz=.032f+(seed%8)*.0042f;
            tri(d,v(x-sz,y,z),v(x+sz,y,z),v(x,y+sz*2,z),BONE);
        }
    }
    private static void dome(Mesh m,Mesh d){
        int n=28;float[] radius={10.37f,8.87f,6.71f,3.48f},y={3.86f,5.85f,7.37f,8.28f};
        for(int i=0;i<n;i++){float a=TAU*i/n,b=TAU*(i+1)/n;
            for(int j=0;j<3;j++){
                V a0=ringPoint(CX,y[j],CZ,radius[j],a),b0=ringPoint(CX,y[j],CZ,radius[j],b);
                V a1=ringPoint(CX,y[j+1],CZ,radius[j+1],a),b1=ringPoint(CX,y[j+1],CZ,radius[j+1],b);
                // Open slits split the opaque dome into petals. The hole above the orrery really is open.
                if(i%7!=0&&i%7!=6)q(m,a0,b0,b1,a1,mix(NIGHT,SLATE,.31f+.26f*co(a+.55)+j*.09f));
                if(i%2==0)beam(m,a0,a1,.078f,mix(SLATE,BONE,.26f));
                if(j>=1)beam(d,a1,b1,.034f,mix(BRASS,SLATE,.42f));
            }
        }
        ring(m,CX,8.28f,CZ,3.59f,.24f,42,0,TAU,BONE);
    }
    private static V portalPoint(float a,float radial,float tangent,float y){
        return v(CX+co(a)*radial-si(a)*tangent,y,CZ+si(a)*radial+co(a)*tangent);
    }
    private static void portal(Mesh m,Mesh d,float a,float radial,float clear,float base){
        int steps=12;
        for(int i=0;i<steps;i++){
            float t=3.141593f*i/steps,u=3.141593f*(i+1)/steps;
            float span=clear+.31f;
            V a0=portalPoint(a,radial-.32f,clear*co(t),base+clear*.70f*si(t));
            V b0=portalPoint(a,radial-.32f,clear*co(u),base+clear*.70f*si(u));
            V a1=portalPoint(a,radial-.32f,span*co(t),base+span*.85f*si(t));
            V b1=portalPoint(a,radial-.32f,span*co(u),base+span*.85f*si(u));
            V rear=v(co(a)*.64f,0,si(a)*.64f);
            q(m,a0,b0,b1,a1,mix(BRASS,BONE,i%3==0?.70f:.57f));q(m,a1,b1,b1.plus(rear),a1.plus(rear),mul(BONE,.91f));
            q(m,a0,b0,b0.plus(rear),a0.plus(rear),mul(BRASS,.73f));q(m,a0.plus(rear),b0.plus(rear),b1.plus(rear),a1.plus(rear),BONE);
            beam(d,a1.plus(rear.times(.46f)),b1.plus(rear.times(.46f)),.029f,mul(BRASS,1.13f));
        }
        for(int side=-1;side<=1;side+=2){
            V t=portalPoint(a,radial,(clear+.17f)*side,base);
            // Above the playable plane: these ornaments cannot create invisible waist-height barriers.
            beam(m,t,t.plus(v(0,.35f,0)),.23f,BONE);
        }
    }
    private static void orbit(Mesh m,float x,float y,float z,float r,float w,float az,float tilt,float[] c){
        V last=null;
        for(int i=0;i<=36;i++){
            float a=TAU*i/36,xx=r*co(a),zz=r*si(a)*co(tilt),yy=r*si(a)*si(tilt);
            V now=v(x+xx*co(az)-zz*si(az),y+yy,z+xx*si(az)+zz*co(az));
            if(last!=null)beam(m,last,now,w,c);last=now;
        }
    }
    private static void orb(Mesh m,float x,float y,float z,float r,float[] c){
        V top=v(x,y+r,z),bottom=v(x,y-r,z);
        for(int i=0;i<10;i++){float a=TAU*i/10,b=TAU*(i+1)/10;
            V a0=ringPoint(x,y,z,r,a),b0=ringPoint(x,y,z,r,b);
            tri(m,top,a0,b0,mul(c,.91f+.14f*co(a)));tri(m,bottom,b0,a0,mul(c,.70f+.12f*co(a)));}
    }
}
