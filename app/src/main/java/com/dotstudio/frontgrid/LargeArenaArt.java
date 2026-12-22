package com.dotstudio.frontgrid;

import com.dotstudio.frontgrid.WorldRenderer.Mesh;

/** Landscapes for the two large original game arenas. All ground contact follows MapData.
 * Overhead scenery clears the full arcade jump. Baked once; no shader, texture or online asset. */
final class LargeArenaArt {
    private static final float PI=(float)Math.PI,TAU=2*PI;
    private static final float[] LIME=rgb(0xd0d5a5), CELADON=rgb(0xa6c68b), MOSS=rgb(0x60875d),
        FERN=rgb(0x355d49), GLASS=rgb(0xa8cebd), MULLION=rgb(0x426760), SUN=rgb(0xffedb5),
        EARTH=rgb(0x77734e), TERRACOTTA=rgb(0xaf775d), IVORY=rgb(0xe0d5b9);
    private static final float[] ICE=rgb(0xdbe5e8), SNOW=rgb(0xc0d1d8), MINERAL=rgb(0x79919f),
        RAIL=rgb(0x465964), BRICK=rgb(0xa15a52), COPPER=rgb(0xc8825d),
        CAB=rgb(0x375667), SIGNAL=rgb(0xf5c993), FIR=rgb(0x3c5965), BLUE=rgb(0x7596b1);
    private static final float[] FACE={1.04f,.78f,.88f,.72f};
    private final MapData map;
    private final boolean garden;
    private final float[][] ground;
    private final int stride;
    final float[] zenith,horizon,fog;

    LargeArenaArt(MapData map,boolean garden){
        this.map=map;this.garden=garden;
        zenith=rgb(garden?0x79a89b:0x5277a4);
        horizon=rgb(garden?0xf3daa8:0xc2d5e6);
        fog=rgb(garden?0xa9b8a0:0xaebfd3);
        stride=map.width+1;
        ground=new float[stride*(map.height+1)][];
        for(int z=0;z<=map.height;z++)for(int x=0;x<=map.width;x++)ground[z*stride+x]=groundTone(x,z);
    }

    private static float[] rgb(int c){return new float[]{((c>>>16)&255)/255f,((c>>>8)&255)/255f,(c&255)/255f};}
    private static float[] mul(float[] c,float f){return new float[]{c[0]*f,c[1]*f,c[2]*f};}
    private static float[] mix(float[] a,float[] b,float f){
        return new float[]{a[0]+(b[0]-a[0])*f,a[1]+(b[1]-a[1])*f,a[2]+(b[2]-a[2])*f};
    }
    private static float clamp(float a,float l,float r){return Math.max(l,Math.min(r,a));}
    private static float sin(double a){return (float)Math.sin(a);}
    private static float cos(double a){return (float)Math.cos(a);}
    private static int seed(int x,int z){
        int q=(x*73856093)^(z*19349663);q=(q^q>>>13)*1274126177;return (q^q>>>16)&0x7fffffff;
    }
    private static final class V {
        final float x,y,z;
        V(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
        V plus(V o){return v(x+o.x,y+o.y,z+o.z);}
        V sub(V o){return v(x-o.x,y-o.y,z-o.z);}
        V mul(float k){return v(x*k,y*k,z*k);}
        V cross(V o){return v(y*o.z-z*o.y,z*o.x-x*o.z,x*o.y-y*o.x);}
        V unit(){return mul(1/Math.max(.0001f,(float)Math.sqrt(x*x+y*y+z*z)));}
    }
    private static V v(float x,float y,float z){return new V(x,y,z);}
    private static void point(Mesh m,V v,float[] c){m.vert(v.x,v.y,v.z,c[0],c[1],c[2]);}
    private static void q(Mesh m,V a,V b,V c,V d,float[] col){
        m.quad(a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z,d.x,d.y,d.z,col);
    }
    private static void tri(Mesh m,V a,V b,V c,float[] col){m.tri(a.x,a.y,a.z,b.x,b.y,b.z,c.x,c.y,c.z,col);}
    private static void blend(Mesh m,V a,V b,V c,V d,float[] p0,float[] p1,float[] p2,float[] p3){
        point(m,a,p0);point(m,b,p1);point(m,c,p2);point(m,a,p0);point(m,c,p2);point(m,d,p3);
    }
    private static void box(Mesh m,float x0,float y0,float z0,float x1,float y1,float z1,float[] col){
        V a=v(x0,y0,z0),b=v(x1,y0,z0),c=v(x1,y0,z1),d=v(x0,y0,z1),up=v(0,y1-y0,0);
        q(m,a,b,b.plus(up),a.plus(up),col);q(m,b,c,c.plus(up),b.plus(up),mul(col,.72f));
        q(m,c,d,d.plus(up),c.plus(up),mul(col,.86f));q(m,d,a,a.plus(up),d.plus(up),mul(col,.79f));
        q(m,a.plus(up),b.plus(up),c.plus(up),d.plus(up),mul(col,1.08f));
    }
    /** Rectangular tube only around large scenery seams; never drawn in cell-sized repetitions. */
    private static void girder(Mesh m,V a,V b,float radius,float[] c){
        V f=b.sub(a).unit(),r=f.cross(Math.abs(f.y)>.92f?v(0,0,1):v(0,1,0)).unit().mul(radius),u=f.cross(r).unit().mul(radius);
        V[] p={r.plus(u),u.sub(r),r.plus(u).mul(-1),r.sub(u)};
        for(int i=0;i<4;i++){int j=(i+1)&3;
            q(m,a.plus(p[i]),b.plus(p[i]),b.plus(p[j]),a.plus(p[j]),mul(c,FACE[i]));}
        q(m,a.plus(p[0]),a.plus(p[1]),a.plus(p[2]),a.plus(p[3]),c);
        q(m,b.plus(p[0]),b.plus(p[1]),b.plus(p[2]),b.plus(p[3]),c);
    }
    private static void ribbon(Mesh m,float x,float z,float tx,float tz,float y,float w,float[] c){
        float len=Math.max(.001f,(float)Math.hypot(tx-x,tz-z)),dx=(tz-z)*w/(2*len),dz=(x-tx)*w/(2*len);
        q(m,v(x+dx,y,z+dz),v(tx+dx,y,tz+dz),v(tx-dx,y,tz-dz),v(x-dx,y,z-dz),c);
    }
    private static V edge(int x,int z,int side,float u,float y,float out){
        switch(side){
            case 0:return v(x+u,y,z-out);
            case 1:return v(x+1+out,y,z+u);
            case 2:return v(x+1-u,y,z+1+out);
            default:return v(x-out,y,z+1-u);
        }
    }
    private static void panel(Mesh m,int x,int z,int side,float u,float v,float lo,float hi,float depth,float[] c){
        if(hi>lo)q(m,edge(x,z,side,u,lo,depth),edge(x,z,side,v,lo,depth),
                    edge(x,z,side,v,hi,depth),edge(x,z,side,u,hi,depth),c);
    }
    private static float trackZ(float x){return 48.4f-.472f*x+.75f*sin((x-10)*.084f);}
    private float[] groundTone(int x,int z){
        float sunlight=.57f+.13f*sin(x*.13+z*.16)+.14f*sin(x*.22-z*.13);
        float shade=0;
        for(int k=1;k<=4;k++){
            int u=(int)Math.floor(x-k*.61f),w=(int)Math.floor(z+(garden?1:-1)*k*.47f);
            if(map.tile(u,w)=='#'){shade=.66f*(5-k)/4f;break;}
        }
        if(garden){
            float avenue=clamp(1f-Math.abs(z-27.5f+2.1f*sin(x*.14f))/.90f,0,1);
            float[] c=mix(mix(EARTH,LIME,sunlight),IVORY,avenue*.48f);
            return mix(c,mul(FERN,1.20f),shade*.39f);
        }
        float bed=clamp(1f-Math.abs(z-trackZ(x))*.33f,0,1);
        float[] c=mix(mix(MINERAL,ICE,sunlight+.18f),RAIL,bed*.46f);
        return mix(c,mul(RAIL,1.27f),shade*.45f);
    }
    private float cap(int x,int z){
        if(garden){
            // A section-dependent roof line; joint corners are shared by both adjacent cells.
            if(x>30&&x<43)return 2.71f+.18f*cos(x*.65f+z*.48f);
            if(z<16||z>38)return 3.78f+.37f*cos(z*.14f+x*.12f);
            return 3.25f+.18f*sin(x*.35f+z*.12f);
        }
        if(z<14||z>42)return 3.56f+.25f*cos(x*.21f+z*.36f);
        return (x<35?3.50f:3.74f)+.28f*sin(z*.44f+x*.14f);
    }
    private boolean rim(int x,int z){
        return map.tile(x-1,z)!='#'||map.tile(x+1,z)!='#'||map.tile(x,z-1)!='#'||map.tile(x,z+1)!='#';
    }
    void build(Mesh s,Mesh d,Mesh p,int x0,int z0,int x1,int z1){
        // The large terrains use one fine layer per drawn chunk, not a second sparse pass.
        Mesh fine=d;
        for(int z=z0;z<z1;z++)for(int x=x0;x<x1;x++){
            char tile=map.tile(x,z);int h=seed(x,z),at=z*stride+x;
            if(tile!='#'&&tile!='o'){
                blend(s,v(x,0,z),v(x+1,0,z),v(x+1,0,z+1),v(x,0,z+1),
                    ground[at],ground[at+1],ground[at+stride+1],ground[at+stride]);
                floorArt(d,fine,x,z,h);
            }else if(tile=='o'){
                if(garden)planter(s,d,x,z,h);else parcel(s,d,x,z,h);
            }else{
                // No high roofs filling the outside void. Batched chunks keep the large layout cheap.
                if(!rim(x,z))continue;
                float a=cap(x,z),b=cap(x+1,z),c=cap(x+1,z+1),e=cap(x,z+1);
                q(s,v(x,a,z),v(x+1,b,z),v(x+1,c,z+1),v(x,e,z+1),
                    garden?mix(LIME,MOSS,.50f):mix(ICE,MINERAL,.29f));
                for(int side=0;side<4;side++){
                    int nx=x+(side==1?1:side==3?-1:0),nz=z+(side==2?1:side==0?-1:0);
                    if(nx<0||nz<0||nx>=map.width||nz>=map.height||map.tile(nx,nz)=='#')continue;
                    float lo=map.tile(nx,nz)=='o'?.90f:0;
                    V u=edge(x,z,side,0,0,0),w=edge(x,z,side,1,0,0);
                    float hiA=cap((int)u.x,(int)u.z),hiB=cap((int)w.x,(int)w.z);
                    if(garden)conservatory(s,d,fine,x,z,side,lo,hiA,hiB,h);
                    else stationWall(s,d,fine,x,z,side,lo,hiA,hiB,h);
                }
            }
        }
    }
    private void conservatory(Mesh s,Mesh d,Mesh p,int x,int z,int side,float low,float a,float b,int h){
        float strength=FACE[side];
        boolean brick=x<20&&z>32||x>48&&z<17;
        float[] material=brick?mix(TERRACOTTA,IVORY,.45f):mix(GLASS,MOSS,.39f+.045f*(h%3));
        q(s,edge(x,z,side,0,low,0),edge(x,z,side,1,low,0),
            edge(x,z,side,1,b,0),edge(x,z,side,0,a,0),mul(material,strength));
        panel(s,x,z,side,0,1,low,Math.max(low,.60f),.011f,mul(IVORY,strength*.87f));
        if(!brick){
            panel(s,x,z,side,.03f,.97f,1.18f,2.52f,.014f,mul(GLASS,strength*.82f));
            panel(s,x,z,side,0,1,2.45f,2.55f,.021f,mul(MULLION,strength));
            panel(s,x,z,side,.07f,.146f,.65f,Math.min(a,b)-.16f,.023f,mul(MULLION,strength));
            if(h%3==0)
                q(p,edge(x,z,side,.29f,2.43f,.017f),edge(x,z,side,.42f,2.44f,.017f),
                    edge(x,z,side,.92f,1.21f,.017f),edge(x,z,side,.78f,1.21f,.017f),mul(LIME,strength*.88f));
        }else{
            panel(d,x,z,side,0,1,1.68f,1.75f,.020f,mul(IVORY,strength*.86f));
            if(h%3==0)panel(d,x,z,side,.09f,.64f,1.04f,1.60f,.018f,mul(TERRACOTTA,strength*.66f));
        }
    }
    private void stationWall(Mesh s,Mesh d,Mesh p,int x,int z,int side,float low,float a,float b,int h){
        float light=FACE[side];
        boolean depot=x<43&&z>15&&z<40;
        float[] main=depot?mix(BRICK,COPPER,.18f+.06f*(h%4)):mix(MINERAL,SNOW,.45f+.074f*(h%3));
        q(s,edge(x,z,side,0,low,0),edge(x,z,side,1,low,0),
            edge(x,z,side,1,b,0),edge(x,z,side,0,a,0),mul(main,light));
        panel(s,x,z,side,0,1,low,Math.max(low,.56f),.016f,mul(RAIL,light));
        float top=Math.min(a,b);
        panel(s,x,z,side,0,1,top-.25f,top-.15f,.024f,mul(SNOW,light*.90f));
        int pos=side%2==0?x:z;
        if(pos%4!=3){
            panel(s,x,z,side,.09f,.91f,1.50f,2.60f,.013f,mul(CAB,light*.77f));
            panel(d,x,z,side,.16f,.84f,1.67f,2.43f,.020f,mul(depot?MINERAL:BLUE,light*.93f));
            if(pos%4==0)panel(p,x,z,side,.18f,.82f,1.77f,1.85f,.022f,mul(SNOW,light));
        }else panel(d,x,z,side,0,1,1.64f,1.72f,.015f,mul(depot?COPPER:SNOW,light));
    }
    private void floorArt(Mesh d,Mesh p,int x,int z,int h){
        if(garden){
            if(((x+2*z)%7)==0){
                float[] c=mix(ground[z*stride+x],IVORY,.33f);
                ribbon(d,x+.10f,z+.74f,x+.65f,z+.51f,.005f,.036f,c);
            }
            if(h%19==0){
                float u=x+.23f+(h%7)*.07f,w=z+.31f+(h%4)*.06f;
                tri(p,v(u,.008f,w),v(u+.21f,.008f,w-.03f),v(u+.12f,.008f,w+.10f),MOSS);
                tri(p,v(u+.06f,.009f,w+.13f),v(u+.27f,.009f,w+.06f),v(u+.19f,.009f,w+.20f),CELADON);
            }
        }else if(Math.abs(z+.5f-trackZ(x+.5f))>2.7f&&h%14==0){
            float[] c=mix(ground[z*stride+x],SNOW,.58f);
            tri(d,v(x+.05f,.008f,z+.77f),v(x+.75f,.008f,z+.51f),v(x+.92f,.008f,z+.80f),c);
            if(h%3==0)ribbon(p,x+.17f,z+.47f,x+.65f,z+.29f,.009f,.044f,mul(MINERAL,.88f));
        }
    }
    private static void planter(Mesh s,Mesh d,int x,int z,int h){
        box(s,x,0,z,x+1,.63f,z+1,IVORY);
        box(s,x+.07f,.63f,z+.07f,x+.93f,.89f,z+.93f,mix(TERRACOTTA,EARTH,.40f));
        for(int j=0;j<3;j++){
            float u=x+.23f+j*.23f,w=z+.29f+(h%4)*.08f;
            tri(s,v(u-.10f,.887f,w),v(u+.09f,.885f,w+.13f),v(u+.06f,1.03f,w-.02f),FERN);
            tri(s,v(u-.09f,.892f,w),v(u+.04f,1.03f,w-.02f),v(u+.06f,.885f,w-.14f),CELADON);
        }
    }
    private static void parcel(Mesh s,Mesh d,int x,int z,int h){
        float[] tint=h%4==0?BRICK:MINERAL;
        box(s,x,0,z,x+1,.80f,z+1,tint);
        box(s,x+.035f,.80f,z+.035f,x+.965f,.895f,z+.965f,SNOW);
        for(int side=0;side<4;side++){
            panel(d,x,z,side,.14f,.22f,.13f,.77f,.011f,mul(RAIL,.83f));
            panel(d,x,z,side,.77f,.86f,.13f,.77f,.012f,mul(RAIL,.83f));
        }
    }
    void backdrop(Mesh s,Mesh d){
        if(garden)gardenSky(s,d);else railYard(s,d);
    }
    private void gardenSky(Mesh s,Mesh d){
        // Raised, split-rib conservatories: two nearby entries and a pavilion over the court.
        greenhouse(s,d,11.8f,27.0f,6.6f,3.93f,2.14f,1);
        greenhouse(s,d,13.4f,27.0f,9.1f,4.14f,3.35f,2);
        greenhouse(s,d,21.3f,27.6f,8.35f,4.12f,3.0f,1);
        greenhouse(s,d,34.4f,27.1f,9.1f,4.23f,4.85f,3);
        greenhouse(s,d,43.0f,26.8f,9.1f,4.23f,4.65f,3);
        greenhouse(s,d,58.7f,25.9f,8.2f,4.19f,3.13f,2);
        bridgeSlats(d,21.3f,34.4f,27.1f,8.3f,4.17f,3.04f);
        bridgeSlats(d,34.4f,43.0f,27.0f,9.12f,4.23f,4.65f);
        bridgeSlats(d,43.0f,58.7f,26.4f,8.3f,4.17f,3.11f);

        // Dark tree crowns and suspended copper lanterns give silhouettes at either detail tier.
        treeOnSolid(s,d,22,14,2.25f,4.1f,7);treeOnSolid(s,d,26,12,1.9f,3.7f,4);
        treeOnSolid(s,d,21,38,2.34f,4.95f,1);treeOnSolid(s,d,25,42,1.82f,3.90f,5);
        treeOnSolid(s,d,46,13,2.20f,3.65f,2);treeOnSolid(s,d,54,14,2.50f,4.55f,9);
        treeOnSolid(s,d,46,39,2.20f,4.62f,4);treeOnSolid(s,d,53,41,2.50f,3.70f,3);
        treeOnSolid(s,d,34,21,1.22f,2.93f,7);treeOnSolid(s,d,37,33,1.31f,2.85f,3);

        for(int sign:new int[]{-1,1}){
            float west=sign<0?6.6f:64.2f;
            for(int i=0;i<5;i++){
                float x=west-sign*i*.81f,xx=west-sign*(i+1)*.81f;
                floorLine(s,x,25.9f+.25f*sin(i*.64f),xx,25.9f+.25f*sin((i+1)*.64f),.084f,FERN);
                floorLine(s,x,29.3f-.25f*sin(i*.64f),xx,29.3f-.25f*sin((i+1)*.64f),.066f,TERRACOTTA);
            }
        }
        float cx=map.relayX+.5f,cz=map.relayZ+.5f;
        floorSeal(s,cx,cz,3.45f,.13f,24,mix(EARTH,SUN,.67f));
        floorSeal(d,cx,cz,4.12f,.07f,24,mix(LIME,SUN,.33f));
        for(int j=0;j<12;j++){
            float a=j*TAU/12;
            floorLine(d,cx+3.45f*cos(a),cz+3.45f*sin(a),cx+3.88f*cos(a),cz+3.88f*sin(a),.12f,SUN);
        }
        lantern(s,35.9f,6.70f,25.8f);lantern(s,38.8f,6.30f,29.3f);
        lantern(s,42.70f,6.46f,25.7f);lantern(s,34.7f,5.55f,29.9f);
    }
    private static V arch(float x,float z,float y,float span,float rise,float a){
        return v(x,y+rise*sin(a),z+span*cos(a));
    }
    private void greenhouse(Mesh s,Mesh d,float x,float z,float span,float y,float rise,int grade){
        final int n=10;
        float thickness=grade==3?.155f:.127f;
        for(int i=0;i<n;i++){
            float a=PI*i/n,b=PI*(i+1)/n;
            V from=arch(x,z,y,span,rise,a),to=arch(x,z,y,span,rise,b);
            girder(s,from,to,thickness,i%2==0?MULLION:FERN);
            // Double sides are spaced apart: panels are actual thick beams, not a cut-out sticker.
            if(grade>=2){
                V pa=arch(x+.35f,z,y+.11f,span-.15f,rise+.15f,a);
                V pb=arch(x+.35f,z,y+.11f,span-.15f,rise+.15f,b);
                girder(s,pa,pb,.056f,CELADON);
                if(i%2==0)girder(d,from,pa,.046f,IVORY);
            }
        }
        for(int sign:new int[]{-1,1}){
            float qz=z+sign*span;
            int ix=(int)x,iz=(int)qz;
            // Do not place an invented post at floor height in any walkable cell.
            if(map.tile(ix,iz)=='#'){
                float hat=cap(ix,iz)-.04f;
                girder(s,v(x,hat,qz),v(x,y,qz),thickness*1.6f,MULLION);
            }else{
                girder(s,v(x,y-.05f,qz-sign*.38f),v(x,y+.12f,qz+sign*.40f),.11f,MULLION);
            }
        }
        girder(d,v(x,y+rise+.10f,z-1.10f),v(x,y+rise+.10f,z+1.10f),.049f,SUN);
    }
    private static void bridgeSlats(Mesh d,float l,float r,float z,float span,float y,float rise){
        for(int i:new int[]{1,3,7,9}){
            float a=PI*i/10,b=a+.13f,step=(r-l)/5f;
            for(int j=0;j<5;j++)if((i+j)%3!=0){
                float x=l+step*j,x1=x+step*.78f;
                q(d,arch(x,z,y,span,rise,a),arch(x1,z,y,span,rise,a),arch(x1,z,y,span,rise,b),
                    arch(x,z,y,span,rise,b),mix(GLASS,LIME,.36f));
            }
        }
    }
    private void treeOnSolid(Mesh s,Mesh d,int tx,int tz,float size,float height,int seed){
        if(map.tile(tx,tz)!='#')return;
        float x=tx+.51f,z=tz+.52f,y=cap(tx,tz)-.08f;
        girder(s,v(x,y,z),v(x+.26f,y+height*.56f,z-.21f),.12f,EARTH);
        crown(s,x,z,y+height*.45f,size,height*.56f,seed);
        crown(s,x+size*.46f,z-size*.31f,y+height*.65f,size*.63f,height*.47f,seed+7);
        crown(d,x-size*.50f,z+size*.35f,y+height*.48f,size*.57f,height*.41f,seed+21);
    }
    private static void crown(Mesh m,float x,float z,float y,float span,float rise,int seed){
        for(int i=0;i<7;i++){
            float a=i*TAU/7+seed*.28f,b=(i+1)*TAU/7+seed*.28f;
            V p=v(x+span*cos(a),y+rise*.44f,z+span*.85f*sin(a)),
                q=v(x+span*cos(b),y+rise*.45f,z+span*.85f*sin(b));
            tri(m,p,q,v(x+span*.14f,y+rise,z-span*.18f),mix(MOSS,CELADON,.20f+.15f*cos(a)));
            tri(m,q,p,v(x,y,z),mix(FERN,MOSS,.39f+.17f*sin(a)));
        }
    }
    private static void lantern(Mesh s,float x,float y,float z){
        girder(s,v(x,y,z),v(x,y-1.25f,z),.045f,MULLION);
        box(s,x-.24f,y-1.37f,z-.24f,x+.24f,y-1.24f,z+.24f,TERRACOTTA);
        box(s,x-.18f,y-1.65f,z-.18f,x+.18f,y-1.38f,z+.18f,SUN);
        box(s,x-.20f,y-1.71f,z-.20f,x+.20f,y-1.64f,z+.20f,TERRACOTTA);
    }

    private void railYard(Mesh s,Mesh d){
        // Frosted scenery silhouettes outside the playable boundary.
        for(int i=0;i<7;i++){
            float x=3+i*12f,z=-8-(i%3)*3.9f;
            ridge(s,x,z,10.8f,8.2f,8+2.5f*sin(i*.88f),i%2==0?BLUE:MINERAL);
            ridge(s,x+5f,map.height+9+(i%3)*2f,11.3f,10f,7.1f+3.2f*cos(i*.61f),mix(BLUE,SNOW,.25f));
        }
        for(int i=0;i<14;i++){
            float x=2+i*5.40f,z=(i%2==0?-2f:map.height+2.9f);
            fir(s,x,z,4.0f+(i%4)*.66f,FIR);
            if(i%2==0)fir(d,x+1.6f,z+.80f,3.7f+(i%3)*.52f,MINERAL);
        }

        // Two rails are painted slightly above the exact ground, so no collision is implied.
        for(int i=4;i<74;i++){
            float x=i+.02f,tx=i+.97f,za=trackZ(x),zb=trackZ(tx);
            for(float q:new float[]{-1.08f,-.41f,.59f,1.26f})
                floorLine(s,x,za+q,tx,zb+q,.075f,mineralLine(q));
            if(i%2==0)floorLine(d,i+.48f,trackZ(i+.48f)-1.51f,i+.48f,trackZ(i+.48f)+1.55f,.145f,mul(RAIL,.93f));
        }
        // Offset platform approaches, suspended signal bridge and long orange depot cap.
        railPortal(s,d,14.4f,trackZ(14.4f)-.15f,3.80f,4.22f,true);
        railPortal(s,d,42.1f,trackZ(42.1f)+.03f,4.3f,4.37f,true);
        railPortal(s,d,62.3f,trackZ(62.3f)-.55f,3.8f,4.27f,false);
        carriageOnSolid(s,d,18,21,26,23);
        carriageOnSolid(s,d,55,12,60,14);
        shedRoof(s,d,21,30,27,34);
        shedRoof(s,d,48,36,55,40);
        shedRoof(s,d,63,29,67,34);

        float cx=map.relayX+.5f,cz=map.relayZ+.5f;
        for(int side=0;side<4;side++){
            double a=PI*.5*side+.10f;
            float ax=cx+(float)Math.cos(a)*3.5f,az=cz+(float)Math.sin(a)*3.5f;
            float bx=cx+(float)Math.cos(a+1.10f)*3.5f,bz=cz+(float)Math.sin(a+1.10f)*3.5f;
            floorLine(d,ax,az,bx,bz,.14f,SIGNAL);
        }
    }
    private static float[] mineralLine(float q){return q<0?mul(RAIL,.82f):mix(RAIL,MINERAL,.30f);}
    private static void ridge(Mesh s,float x,float z,float w,float span,float h,float[] c){
        V p=v(x-w,.06f,z+span),q=v(x+w,.06f,z+span),a=v(x-w*.27f,h*.62f,z-.12f*span),
            b=v(x+w*.15f,h,z),d=v(x+w*.57f,h*.57f,z+.06f*span);
        tri(s,p,a,b,mul(c,.72f));tri(s,p,b,q,c);tri(s,b,d,q,mul(c,1.10f));
        tri(s,a,v(x-w*.06f,h*.73f,z+.015f),b,mix(c,SNOW,.52f));
        tri(s,b,v(x+w*.22f,h*.77f,z+.15f),d,mix(c,SNOW,.77f));
    }
    private static void fir(Mesh s,float x,float z,float h,float[] c){
        float r=.36f*h;
        for(int layer=0;layer<3;layer++){
            float y=h*(.18f+layer*.22f),w=r*(1f-layer*.23f);
            for(int i=0;i<5;i++){
                float a=i*TAU/5,b=(i+1)*TAU/5;
                tri(s,v(x+w*cos(a),y,z+w*sin(a)),v(x+w*cos(b),y,z+w*sin(b)),
                    v(x,y+h*.38f,z),mul(c,.79f+.076f*i));
            }
        }
    }
    private void railPortal(Mesh s,Mesh d,float x,float z,float span,float y,boolean rust){
        float[] c=rust?COPPER:MINERAL;
        // Cantilever support bases are only added to tiles which already stop movement.
        for(int i=-1;i<=1;i+=2){
            float qz=z+span*i;
            if(map.tile((int)x,(int)qz)=='#')
                girder(s,v(x,cap((int)x,(int)qz)-.1f,qz),v(x,y+.37f,qz),.17f,c);
            girder(s,v(x,y,qz),v(x+.48f,y+.72f,qz-i*.52f),.10f,c);
        }
        girder(s,v(x,y,z-span),v(x,y,z+span),.16f,c);
        girder(s,v(x+.48f,y+.75f,z-span+.60f),v(x+.48f,y+.75f,z+span-.60f),.072f,MINERAL);
        for(int i=0;i<5;i++){
            float p=z-span+.72f+i*(span*2-1.55f)/5f;
            girder(d,v(x,y+.07f,p),v(x+.47f,y+.73f,p+span*.22f),.065f,CAB);
        }
        for(int i=-1;i<=1;i+=2)box(s,x-.19f,y-.672f,z+i*.68f-.23f,x+.19f,y-.19f,z+i*.68f+.23f,CAB);
        for(int i=-1;i<=1;i+=2)box(s,x-.21f,y-.53f,z+i*.68f-.147f,x+.20f,y-.34f,z+i*.68f+.147f,SIGNAL);
    }
    private void carriageOnSolid(Mesh s,Mesh d,int x0,int z0,int x1,int z1){
        int tx=(x0+x1)/2,tz=(z0+z1)/2;
        if(map.tile(tx,tz)!='#')return;
        float y=cap(tx,tz)-.08f;
        box(s,x0,y,z0,x1,y+1.23f,z1,CAB);
        box(s,x0+.15f,y+1.23f,z0+.13f,x1-.15f,y+1.50f,z1-.13f,SNOW);
        for(int i=x0;i<x1-1;i+=2){
            box(s,i+.28f,y+.65f,z0-.015f,i+1.74f,y+1.11f,z0+.025f,BLUE);
            box(s,i+.28f,y+.65f,z1-.025f,i+1.74f,y+1.11f,z1+.015f,MINERAL);
        }
        box(d,x0,y+.34f,z0-.013f,x1,y+.42f,z0+.014f,COPPER);
        box(d,x0,y+.34f,z1-.014f,x1,y+.42f,z1+.013f,COPPER);
    }
    private void shedRoof(Mesh s,Mesh d,float x0,float z0,float x1,float z1){
        int tx=(int)((x0+x1)*.5f),tz=(int)((z0+z1)*.5f);
        if(map.tile(tx,tz)!='#')return;
        float y=cap(tx,tz)-.16f;
        for(int j=0;j<3;j++){
            float xa=x0+(x1-x0)*j/3f,xb=x0+(x1-x0)*(j+1)/3f;
            float crest=xb-(xb-xa)*.22f;
            q(s,v(xa,y,z0),v(crest,y+1.24f,z0),v(crest,y+1.24f,z1),v(xa,y,z1),SNOW);
            q(s,v(crest,y+1.24f,z0),v(xb,y,z0),v(xb,y,z1),v(crest,y+1.24f,z1),CAB);
            tri(s,v(xa,y,z0),v(xb,y,z0),v(crest,y+1.24f,z0),BRICK);
            tri(s,v(xb,y,z1),v(xa,y,z1),v(crest,y+1.24f,z1),mul(BRICK,.82f));
            girder(d,v(crest,y+1.29f,z0),v(crest,y+1.29f,z1),.05f,ICE);
        }
    }

    private boolean free(float x,float z){return !map.solid((int)Math.floor(x),(int)Math.floor(z));}
    private void floorLine(Mesh m,float x,float z,float tx,float tz,float width,float[] c){
        // Sample actual ground; retain contiguous visible mark and leave holes around walls/covers.
        int n=Math.max(2,(int)Math.ceil(Math.hypot(tx-x,tz-z)*3));
        int start=-1;
        for(int i=0;i<n;i++){
            float t=(i+.5f)/n,xx=x+(tx-x)*t,zz=z+(tz-z)*t;
            if(free(xx,zz)){if(start<0) start=i;}
            else if(start>=0){inkRun(m,x,z,tx,tz,width,c,start/(float)n,i/(float)n);start=-1;}
        }
        if(start>=0)inkRun(m,x,z,tx,tz,width,c,start/(float)n,1);
    }
    private static void inkRun(Mesh m,float x,float z,float tx,float tz,float width,float[] c,float a,float b){
        ribbon(m,x+(tx-x)*a,z+(tz-z)*a,x+(tx-x)*b,z+(tz-z)*b,.012f,width,c);
    }
    private void floorSeal(Mesh m,float x,float z,float r,float w,int n,float[] c){
        for(int i=0;i<n;i++){
            float a=i*TAU/n,b=(i+1)*TAU/n;
            floorLine(m,x+r*cos(a),z+r*sin(a),x+r*cos(b),z+r*sin(b),w,c);
        }
    }
}
