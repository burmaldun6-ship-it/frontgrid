package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Art-only display models. Artist coordinates have no units or relationship to a
 * manufactured object. The three illustrations (arsenal, HUD, world) share one
 * opaque exterior mesh, material IDs, vertex light and finish masks.
 */
final class PropSculpt {
    static final int IRON=0,GUNMETAL=1,STEEL=2,GRIP=3,RUBBER=4,WOOD=5,PAINT=6,PAINT_DARK=7,STRIPE=8,LIGHT=9,GLASS=10,BRASS=11;
    static final int ROUND=0,BEVEL=1;
    private static final Model[] CACHE=new Model[48];
    static synchronized Model model(int slot) {
        Model old=CACHE[slot]; if(old!=null)return old;
        return CACHE[slot]=make(slot,false);
    }
    // NPCs cache a packed stream, not another retained tree of faces. A distant NPC
    // must not force a full HUD/arsenal model into memory. Reuse an existing full
    // model when possible, but don't populate the HUD cache on behalf of the world.
    static synchronized Model worldModel(int slot,boolean detailed) {
        Model old=detailed?CACHE[slot]:null;
        return old!=null?old:make(slot,!detailed);
    }
    private static Model make(int slot,boolean lite) {
        Builder b=new Builder(slot,lite);
        if(slot>=32) CompactSculpt.build(slot,b);
        else if(slot>=8&&slot<28) LongSculpt.build(slot,b);
        else HouseSculpt.build(slot,b);
        return new Model(slot,b);
    }
    static final class Pt {
        final float x,y,z;
        Pt(float x,float y,float z){this.x=x;this.y=y;this.z=z;}
    }
    static final class Face {
        final Pt a,b,c; final int material; final float nx,ny,nz;
        Face(Pt a,Pt b,Pt c,int m,float x,float y,float z){this.a=a;this.b=b;this.c=c;material=m;nx=x;ny=y;nz=z;}
    }
    static final class Builder {
        final ArrayList<Face> faces=new ArrayList<>(560);
        final int slot;final boolean lite;int solids;
        float sourceLo=Float.POSITIVE_INFINITY,sourceHi=Float.NEGATIVE_INFINITY;
        Builder(int s){this(s,false);}
        Builder(int s,boolean lite){slot=s;this.lite=lite;}
        private void sourceX(float lo,float hi){sourceLo=Math.min(sourceLo,lo);sourceHi=Math.max(sourceHi,hi);}
        void face(int mat,Pt a,Pt b,Pt c){
            float ux=b.x-a.x,uy=b.y-a.y,uz=b.z-a.z,vx=c.x-a.x,vy=c.y-a.y,vz=c.z-a.z;
            float x=uy*vz-uz*vy,y=uz*vx-ux*vz,z=ux*vy-uy*vx;
            float n=(float)Math.sqrt(x*x+y*y+z*z);
            if(n<.0000005f)return;
            faces.add(new Face(a,b,c,mat,x/n,y/n,z/n));
        }
        void quad(int m,Pt a,Pt b,Pt c,Pt d){face(m,a,b,c);face(m,a,c,d);}
        void box(int m,float x0,float y0,float x1,float y1,float d){
            block(m,0,d,x0,y0,x1,y0,x1,y1,x0,y1);
        }
        void panel(int m,float z,float d,float...xy){block(m,z,d,xy);}
        void rod(int m,float x0,float y0,float x1,float y1,float r,float d){
            float dx=x1-x0,dy=y1-y0,len=(float)Math.hypot(dx,dy);
            if(len<.002)return;
            float u=-dy/len*r,v=dx/len*r;
            block(m,0,d,x0+u,y0+v,x1+u,y1+v,x1-u,y1-v,x0-u,y0-v);
        }
        void disc(int m,float x,float y,float z,float rx,float ry,float d){
            if(lite&&rx*ry<4.2f){sourceX(x-rx,x+rx);return;}
            int n=lite?8:12; float[] p=new float[n*2];
            for(int i=0;i<n;i++){double a=i*Math.PI*2/n;p[i*2]=x+(float)Math.cos(a)*rx;p[i*2+1]=y+(float)Math.sin(a)*ry;}
            block(m,z,d,p);
        }
        private static float turn(Pt a,Pt b,Pt c){return (b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);}
        // Ear clipping retains concave stocks, grips and negative spaces. Adjacent component
        // polygons share their rings by reference, including bevel/cap edges.
        void cap(int mat,Pt[] p,boolean reverse){
            int n=p.length;int[] order=new int[n];for(int i=0;i<n;i++)order[i]=i;
            while(n>3){
                int pick=-1;
                for(int i=0;i<n;i++){
                    int pre=(i+n-1)%n,nxt=(i+1)%n;Pt a=p[order[pre]],b=p[order[i]],c=p[order[nxt]];
                    if(turn(a,b,c)<1e-6f)continue;
                    boolean occupied=false;
                    for(int j=0;j<n;j++){
                        if(j==pre||j==i||j==nxt)continue;
                        Pt v=p[order[j]];
                        if(turn(a,b,v)>=-1e-6f&&turn(b,c,v)>=-1e-6f&&turn(c,a,v)>=-1e-6f){occupied=true;break;}
                    }
                    if(!occupied){pick=i;break;}
                }
                if(pick<0)throw new IllegalArgumentException("Invalid decorative outline in "+slot+" component "+solids+" vertices "+n);
                Pt a=p[order[(pick+n-1)%n]],b=p[order[pick]],c=p[order[(pick+1)%n]];
                if(reverse)face(mat,c,b,a);else face(mat,a,b,c);
                System.arraycopy(order,pick+1,order,pick,n-pick-1);n--;
            }
            if(reverse)face(mat,p[order[2]],p[order[1]],p[order[0]]);
            else face(mat,p[order[0]],p[order[1]],p[order[2]]);
        }
        void block(int m,float z,float half,float...xy){
            if(half<=0||xy.length<6||xy.length%2!=0)throw new IllegalArgumentException("empty shape "+slot);
            int n=0;float[] p=new float[xy.length];
            for(int i=0;i<xy.length;i+=2){
                if(n>0&&xy[i]==p[n*2-2]&&xy[i+1]==p[n*2-1])continue;
                p[n*2]=xy[i];p[n*2+1]=xy[i+1];n++;
            }
            if(n>2&&p[0]==p[(n-1)*2]&&p[1]==p[(n-1)*2+1])n--;
            // Strip intermediate collinear points (they are intentionally not corners).
            boolean changed;
            do{changed=false;for(int i=0;i<n&&n>3;i++){int j=(i+1)%n,k=(i+2)%n;
                float ux=p[2*j]-p[2*i],uy=p[2*j+1]-p[2*i+1],vx=p[2*k]-p[2*j],vy=p[2*k+1]-p[2*j+1];
                if(Math.abs(ux*vy-uy*vx)<1e-5f&&ux*vx+uy*vy>=0){
                    System.arraycopy(p,2*(j+1),p,2*j,2*(n-j-1));n--;changed=true;break;
                }} }while(changed);
            float area=0,cx=0,cy=0,lo=Float.MAX_VALUE,hi=-lo,bt=lo,tp=-lo;
            for(int i=0;i<n;i++){int k=(i+1)%n;float x=p[2*i],y=p[2*i+1];
                area+=x*p[2*k+1]-y*p[2*k];cx+=x;cy+=y;lo=Math.min(lo,x);hi=Math.max(hi,x);bt=Math.min(bt,y);tp=Math.max(tp,y);}
            if(Math.abs(area)<1e-4f)throw new IllegalArgumentException("flat decorative shape "+slot+" #"+solids);
            if(lite){
                sourceX(lo,hi);
                float size=Math.abs(area)*.5f;
                // Thin local relief is sub-pixel at NPC distance. Keep robust widths
                // and major skin fields. A cheek that stays only needs its outer face.
                boolean cheek=z!=0&&half<=.91f;
                if((cheek&&size<27f)||((m==STRIPE||m==LIGHT||m==BRASS)&&size<9f))return;
                n=liteOutline(p,n);
                Pt[] front=new Pt[n],back=cheek?null:new Pt[n];
                float zf=cheek?z+Math.copySign(half,z):z+half;
                for(int i=0;i<n;i++){int k=area>0?i:n-1-i;
                    front[i]=new Pt(p[2*k],p[2*k+1],zf);
                    if(!cheek)back[i]=new Pt(p[2*k],p[2*k+1],z-half);
                }
                if(cheek){cap(m,front,z<0);}
                else{
                    for(int i=0;i<n;i++){int j=(i+1)%n;quad(m,back[i],back[j],front[j],front[i]);}
                    cap(m,back,true);cap(m,front,false);
                }
                solids++;return;
            }
            cx/=n;cy/=n;float bevel=Math.min(half*.29f,.42f);
            float shrink=1-Math.min(.085f,bevel*2/Math.max(1,Math.min(hi-lo,tp-bt)));
            Pt[][] rings=new Pt[4][n];
            for(int i=0;i<n;i++){int k=area>0?i:n-1-i;float x=p[2*k],y=p[2*k+1],u=cx+(x-cx)*shrink,v=cy+(y-cy)*shrink;
                rings[0][i]=new Pt(u,v,z-half); rings[1][i]=new Pt(x,y,z-half+bevel);
                rings[2][i]=new Pt(x,y,z+half-bevel); rings[3][i]=new Pt(u,v,z+half);
            }
            for(int j=0;j<3;j++)for(int i=0;i<n;i++){int k=(i+1)%n;quad(m,rings[j][i],rings[j][k],rings[j+1][k],rings[j+1][i]);}
            cap(m,rings[0],true);cap(m,rings[3],false);solids++;
        }
        // Remove a corner only when it is close to the finite chord between its
        // neighbours. Deep notches, holes formed between masses, and ends survive.
        private static int liteOutline(float[] p,int n){
            while(n>4){
                int pick=-1;float best=.50f*.50f;
                for(int i=0;i<n;i++){int a=(i+n-1)%n,c=(i+1)%n;
                    float x=p[2*a],y=p[2*a+1],dx=p[2*c]-x,dy=p[2*c+1]-y,d=dx*dx+dy*dy;
                    if(d<1e-8f)continue;
                    float u=((p[2*i]-x)*dx+(p[2*i+1]-y)*dy)/d;
                    if(u<0||u>1)continue;
                    float ex=p[2*i]-(x+u*dx),ey=p[2*i+1]-(y+u*dy),err=ex*ex+ey*ey;
                    if(err<best){best=err;pick=i;}
                }
                if(pick<0)break;
                System.arraycopy(p,2*(pick+1),p,2*pick,2*(n-pick-1));n--;
            }
            return n;
        }
        // Stations retain both ends and every shoulder where the top, bottom or
        // depth deviate visibly from a straight interpolation of neighbours.
        private static void keyStations(float[] s,boolean[] key,int a,int end){
            if(end<=a+1)return;
            int k=a*4,e=end*4,idx=-1;float top=.58f;
            for(int i=a+1;i<end;i++){int j=i*4;
                float mix=(s[j]-s[k])/Math.max(.00001f,s[e]-s[k]);
                float y=s[k+1]+mix*(s[e+1]-s[k+1])-s[j+1];
                float h=s[k+2]+mix*(s[e+2]-s[k+2])-s[j+2];
                float d=s[k+3]+mix*(s[e+3]-s[k+3])-s[j+3];
                float err=Math.max(Math.abs(d),Math.max(Math.abs(y+h),Math.abs(y-h)));
                if(err>top){top=err;idx=i;}
            }
            if(idx>=0){key[idx]=true;keyStations(s,key,a,idx);keyStations(s,key,idx,end);}
        }
        static final float[] LRY={1,.5f,-.5f,-1,-.5f,.5f},LRZ={0,1,1,0,-1,-1};
        static final float[] LBY={1,1,-1,-1},LBZ={-.94f,.94f,.94f,-.94f};
        static final float[] RY={1,.8660254f,.5f,0,-.5f,-.8660254f,-1,-.8660254f,-.5f,0,.5f,.8660254f};
        static final float[] RZ={0,.5f,.8660254f,1,.8660254f,.5f,0,-.5f,-.8660254f,-1,-.8660254f,-.5f};
        static final float[] BY={1,1,.64f,-.64f,-1,-1,-.64f,.64f};
        static final float[] BZ={-.66f,.66f,1,1,.66f,-.66f,-1,-1};
        void loft(int m,int type,float...s){loftAt(m,type,0,s);}
        void loftAt(int m,int type,float z,float... s){
            if(s.length<8||s.length%4!=0)throw new IllegalArgumentException("array of art stations");
            float[] ay=type==ROUND?(lite?LRY:RY):(lite?LBY:BY);
            float[] az=type==ROUND?(lite?LRZ:RZ):(lite?LBZ:BZ);int n=ay.length;
            boolean[] key=null;
            if(lite){
                sourceX(s[0],s[s.length-4]);
                if(s.length==8&&s[4]-s[0]<1.9f&&Math.max(s[2],s[6])<1.6f&&s[0]>2&&s[4]<98)return;
                key=new boolean[s.length/4];key[0]=key[key.length-1]=true;keyStations(s,key,0,key.length-1);
            }
            Pt[] previous=null;
            for(int k=0;k<s.length;k+=4){
                if(s[k+2]<=0||s[k+3]<=0||(k>0&&s[k]<s[k-4]))throw new IllegalArgumentException("unordered/empty decorative stations slot "+slot);
                if(key!=null&&!key[k/4])continue;
                Pt[] current=new Pt[n];
                for(int j=0;j<n;j++)current[j]=new Pt(s[k],s[k+1]+ay[j]*s[k+2],z+az[j]*s[k+3]);
                if(previous==null){for(int j=1;j<n-1;j++)face(m,current[0],current[j+1],current[j]);}
                else{for(int j=0;j<n;j++){int t=(j+1)%n;quad(m,previous[j],previous[t],current[t],current[j]);}}
                if(k+4==s.length){for(int j=1;j<n-1;j++)face(m,current[0],current[j],current[j+1]);}
                previous=current;
            }
            solids++;
        }
    }
    static final class Model {
        final int slot,solids;final Face[] faces;final float xmin,xmax,ymin,ymax,zmin,zmax,sourceLo,sourceHi;
        final int[][] colors;final int[][] flat;
        Model(int slot,Builder b){
            this.slot=slot;solids=b.solids;faces=b.faces.toArray(new Face[0]);colors=new int[2][faces.length*3];flat=new int[2][faces.length];
            float xl=9999,xh=-9999,yl=9999,yh=-9999,zl=9999,zh=-9999;
            for(int i=0;i<faces.length;i++){
                Face f=faces[i];Pt[] arr={f.a,f.b,f.c};
                for(int k=0;k<3;k++){
                    Pt p=arr[k];xl=Math.min(xl,p.x);xh=Math.max(xh,p.x);yl=Math.min(yl,p.y);yh=Math.max(yh,p.y);zl=Math.min(zl,p.z);zh=Math.max(zh,p.z);
                    for(int s=0;s<2;s++)colors[s][i*3+k]=pigment(f,p,Arsenal.ALL[slot].skins[s],true,slot);
                }
                for(int s=0;s<2;s++)flat[s][i]=pigment(f,f.a,Arsenal.ALL[slot].skins[s],false,slot);
            }
            xmin=xl;xmax=xh;ymin=yl;ymax=yh;zmin=zl;zmax=zh;
            sourceLo=b.lite?b.sourceLo:xl;sourceHi=b.lite?b.sourceHi:xh;
        }
    }
    static int blend(int a,int b,float t){
        int r=(int)((a>>16&255)*(1-t)+(b>>16&255)*t+.5f),g=(int)((a>>8&255)*(1-t)+(b>>8&255)*t+.5f),v=(int)((a&255)*(1-t)+(b&255)*t+.5f);
        return 0xff000000|r<<16|g<<8|v;
    }
    private static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
    static int channel(int x){return Math.min(255,Math.max(0,x));}
    private static int pigment(Face f,Pt p,Arsenal.Skin s,boolean detail,int slot){
        int mat=f.material,c;float spec=.09f;
        switch(mat){
            case IRON:c=0xff4a555d;spec=.23f;break;
            case GUNMETAL:c=0xff607079;spec=.35f;break;
            case STEEL:c=0xffa0b0b4;spec=.52f;break;
            case GRIP:c=0xff454949;spec=.035f;break;
            case RUBBER:c=0xff31383d;spec=.025f;break;
            case WOOD:c=0xffaa7343;spec=.09f;break;
            case PAINT:c=blend(s.base,s.accent,.20f);spec=.25f;break;
            case PAINT_DARK:c=blend(s.base,0xff293a41,.19f);spec=.2f;break;
            case STRIPE:c=s.accent;spec=.30f;break;
            case GLASS:c=blend(0xff3f989d,s.accent,.33f);spec=.6f;break;
            case BRASS:c=0xffbc955a;spec=.39f;break;
            default:c=0xffcbd4ce;spec=.42f;
        }
        if(detail&&(mat==PAINT||mat==PAINT_DARK)){
            int group=s.pattern%6;float t=p.x*.05f+p.y*(group%2==0?.09f:-.095f)+s.pattern*.47f;
            float mark=group==0?(float)Math.sin(t*1.9):group==1?(float)Math.sin(t+.72f*Math.sin(p.y*.35)):
                group==2?(float)Math.cos(t*2.35+p.z*.55f):group==3?(float)Math.cos(t*1.8+p.x*.03*p.y*.06):
                group==4?(float)Math.sin(t*2.4+Math.sin(p.x*.22f)): (float)Math.cos(t*2.1-p.y*.16f);
            c=blend(c,mark>.10?s.accent:0xff16232a,clamp(Math.abs(mark)*.34f,0,.34f));
        }
        if(detail&&mat==WOOD){float streak=(float)Math.sin(p.x*.31f+.48f*Math.sin(p.y*.26f)+p.y*.84f);
            c=blend(c,streak>0?0xffdda367:0xff593925,Math.abs(streak)*.23f);}
        // Stable atelier lighting: cool rim, light from the upper rear, unlit deep underside.
        float z=Math.abs(f.nz);float key=Math.max(0,-.30f*f.nx+.80f*f.ny+.53f*z);
        float sky=.5f+.5f*f.ny,base=.55f+.51f*key+.21f*sky;
        float glint=spec*(float)Math.pow(clamp(-.23f*f.nx+.65f*f.ny+.73f*z,0,1),7);
        int r=channel((int)((c>>16&255)*base+glint*116)),g=channel((int)((c>>8&255)*base+glint*129)),bl=channel((int)((c&255)*base+glint*137));
        return 0xff000000|r<<16|g<<8|bl;
    }
    private PropSculpt(){}
}
