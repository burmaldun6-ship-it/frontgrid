package com.dotstudio.frontgrid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bakes a tiny premultiplied-edge sprite of the real mesh for an unchanged camera.
 * The moving HUD, scope effect, hands and animation stay vector/game driven; no baked
 * asset can go stale. Depth is tested per pixel (not a sorted stack of triangles). */
final class SculptView {
    // All values are plain art/depth coordinates. No mechanics contract.
    static final class Camera {
        float s,c,p,k,dist,gain,anchor;
        Camera(float yaw,float pitch,float distance,float scale,float anchorX){
            double a=Math.toRadians(yaw),b=Math.toRadians(pitch);
            s=(float)Math.sin(a);c=(float)Math.cos(a);p=(float)Math.sin(b);k=(float)Math.cos(b);
            dist=distance;gain=scale;anchor=anchorX;
        }
        float depth(float x,float y,float z){return -c*k*(x-anchor)+p*y-s*k*z;}
        float factor(float x,float y,float z){return dist==0?1:dist/(dist-depth(x,y,z));}
        float x(float x,float y,float z){return gain*(-s*(x-anchor)+c*z)*factor(x,y,z);}
        float y(float x,float y,float z){return -gain*(c*p*(x-anchor)+k*y+s*p*z)*factor(x,y,z);}
    }
    static final class Tile {
        final Bitmap image; final int w,h; final float left,top,scale;
        Tile(int[] rgba,int w,int h,float left,float top,float scale){
            image=Bitmap.createBitmap(rgba,w,h,Bitmap.Config.ARGB_8888);image.setDensity(Bitmap.DENSITY_NONE);
            this.w=w;this.h=h;this.left=left;this.top=top;this.scale=scale;
        }
        void paint(Canvas c,Paint p){
            c.save();c.scale(1/scale,1/scale);c.drawBitmap(image,left,top,p);c.restore();
        }
    }
    private static final LinkedHashMap<Long,Tile> CACHE=new LinkedHashMap<>(32,.75f,true);
    private static int used;
    private static synchronized Tile cached(long key,int slot,int style,boolean detail,boolean silhouette,boolean echo,Camera q,float res){
        Tile t=CACHE.get(key);if(t!=null)return t;
        t=raster(slot,style,detail,silhouette,echo,q,res);CACHE.put(key,t);used+=t.w*t.h;
        Iterator<Map.Entry<Long,Tile>> it=CACHE.entrySet().iterator();
        while(used>1480000&&CACHE.size()>1&&it.hasNext()){Tile gone=it.next().getValue();used-=gone.w*gone.h;it.remove();}
        return t;
    }
    private static final Paint BITMAP_PAINT=new Paint(Paint.ANTI_ALIAS_FLAG);
    static{BITMAP_PAINT.setFilterBitmap(true);}
    private static int argb(float r,float g,float b){return 0xff000000|((int)(r+.5f)<<16)|((int)(g+.5f)<<8)|(int)(b+.5f);}
    static Tile raster(int slot,int style,boolean detail,boolean silhouette,boolean echo,Camera camera,float res){
        final float destScale=res;final int ss=detail&&!silhouette?2:1;
        res*=ss;PropSculpt.Model m=PropSculpt.model(slot);int n=m.faces.length;
        float[] vx=new float[3*n],vy=new float[3*n],vz=new float[3*n],one=new float[3*n];
        float lx=1e6f,rx=-lx,ty=lx,by=-lx;
        for(int i=0;i<n;i++){
            PropSculpt.Face f=m.faces[i];
            for(int j=0;j<3;j++){int t=3*i+j;PropSculpt.Pt pp=j==0?f.a:j==1?f.b:f.c;
                float z=camera.depth(pp.x,pp.y,pp.z),factor=camera.dist==0?1f:camera.dist/(camera.dist-z);
                float x=camera.gain*(-camera.s*(pp.x-camera.anchor)+camera.c*pp.z)*factor*res;
                float y=-camera.gain*(camera.c*camera.p*(pp.x-camera.anchor)+camera.k*pp.y+camera.s*camera.p*pp.z)*factor*res;
                vx[t]=x;vy[t]=y;vz[t]=camera.dist==0?z:factor;one[t]=factor;
                lx=Math.min(lx,x);rx=Math.max(rx,x);ty=Math.min(ty,y);by=Math.max(by,y);
            }
        }
        int left=((int)Math.floor(lx/ss)-2)*ss,top=((int)Math.floor(ty/ss)-2)*ss;
        int w=((int)Math.ceil(rx/ss)+2)*ss-left,h=((int)Math.ceil(by/ss)+2)*ss-top;
        if(w<=0||h<=0||w*h>3600000)throw new IllegalStateException("prop screen bounds "+w+"×"+h);
        int[] pixels=new int[w*h];float[] depth=new float[w*h];Arrays.fill(depth,-Float.MAX_VALUE);
        final int[] col=m.colors[style];
        final Arsenal.Skin skin=Arsenal.ALL[slot].skins[style];
        for(int i=0;i<n;i++){
            int t=i*3;
            float ax=vx[t]-left,ay=vy[t]-top,bx=vx[t+1]-left,by0=vy[t+1]-top,cx=vx[t+2]-left,cy=vy[t+2]-top;
            float area=(bx-ax)*(cy-ay)-(by0-ay)*(cx-ax);if(Math.abs(area)<1e-7f)continue;
            int xlo=Math.max(0,(int)Math.ceil(Math.min(ax,Math.min(bx,cx))-.5));
            int xhi=Math.min(w-1,(int)Math.floor(Math.max(ax,Math.max(bx,cx))-.5));
            int ylo=Math.max(0,(int)Math.ceil(Math.min(ay,Math.min(by0,cy))-.5));
            int yhi=Math.min(h-1,(int)Math.floor(Math.max(ay,Math.max(by0,cy))-.5));
            float inv=1/area,udx=(by0-cy)*inv,vdx=(cy-ay)*inv,udy=(cx-bx)*inv,vdy=(ax-cx)*inv;
            int a=detail?col[t]:m.flat[style][i],b=detail?col[t+1]:a,cc=detail?col[t+2]:a;
            int flat=a;boolean same=a==b&&a==cc;
            if(echo){flat=PropSculpt.blend(a,0xff29343a,.17f);a=flat;b=PropSculpt.blend(b,0xff29343a,.17f);cc=PropSculpt.blend(cc,0xff29343a,.17f);}
            if(silhouette){same=true;flat=0xffe6eceb;}
            float za=vz[t],zb=vz[t+1],zc=vz[t+2],fa=one[t],fb=one[t+1],fc=one[t+2];
            int ar=a>>16&255,ag=a>>8&255,ab=a&255,br=b>>16&255,bg=b>>8&255,bb=b&255,cr=cc>>16&255,cg=cc>>8&255,cb=cc&255;
            PropSculpt.Face face=m.faces[i];
            float ua=SculptFinish.u(m,face.a),ub=SculptFinish.u(m,face.b),uc=SculptFinish.u(m,face.c);
            float va=SculptFinish.v(m,face,face.a),vb=SculptFinish.v(m,face,face.b),vc=SculptFinish.v(m,face,face.c);
            boolean texture=detail&&!silhouette;
            for(int y=ylo;y<=yhi;y++){
                float xx=xlo+.5f-cx,yy=y+.5f-cy;
                float u=udx*xx+udy*yy,v=vdx*xx+vdy*yy;
                for(int x=xlo,k0=y*w+xlo;x<=xhi;x++,k0++,u+=udx,v+=vdx){
                    float l=1-u-v;if(u<-.00006f||v<-.00006f||l<-.00006f)continue;
                    float z=u*za+v*zb+l*zc;if(z<depth[k0])continue;
                    depth[k0]=z;if(same&&!texture){pixels[k0]=flat;continue;}
                    float p=u*fa,q=v*fb,r=l*fc,den=1/(p+q+r);p*=den;q*=den;r*=den;
                    int rgb=same?flat:argb(p*ar+q*br+r*cr,p*ag+q*bg+r*cg,p*ab+q*bb+r*cb);
                    pixels[k0]=texture?SculptFinish.shade(rgb,face.material,p*ua+q*ub+r*uc,p*va+q*vb+r*vc,skin.pattern,skin.accent):rgb;
                }
            }
        }
        if(ss==1)return new Tile(pixels,w,h,left,top,res);
        // 4 coverage samples at actual artwork edges; leave transparent colour
        // unassociated until Bitmap takes ownership and premultiplies once.
        int dw=w/2,dh=h/2;int[] down=new int[dw*dh];
        for(int y=0;y<dh;y++)for(int x=0;x<dw;x++){
            int at=2*y*w+2*x,k=0,r=0,g=0,b=0;
            for(int j=0;j<2;j++)for(int i=0;i<2;i++){int c=pixels[at+j*w+i];
                if((c>>>24)==0)continue;k++;r+=(c>>>16)&255;g+=(c>>>8)&255;b+=c&255;}
            if(k!=0)down[y*dw+x]=((k*255+2)/4)<<24|((r+k/2)/k)<<16|((g+k/2)/k)<<8|(b+k/2)/k;
        }
        return new Tile(down,dw,dh,left*.5f,top*.5f,destScale);
    }
    static Camera hip(int slot,float aim,float localLength,int pair){
        PropSculpt.Model m=PropSculpt.model(slot);RosterArt.Figure f=RosterArt.figure(slot);
        float a=aim,angle=(f.compact?38:33)+(slot==4?13:0)+(StudioPropProfiles.of(f).yaw-1f)*12f;
        angle=angle*(1-a)+1.2f*a+pair*(8-3*a);
        float pitch=(slot==4?21:f.compact?31f:34f)*(1-a)+33*a;
        return new Camera(angle,pitch,190,localLength/(m.xmax-m.xmin)*((slot==4?2.45f:f.compact?1.97f:2.08f)*(1-a)+1.58f*a),gripX(slot));
    }
    // Camera anchors belong to the illustration, never to the simulation.
    static final float[] GRIP={21,35,32,31,22,30,29,32,31,26,33,23,29,31,31,30,34,35,33,33,35,54,55,34,33,33,33,34,29,29,15,30,18,40,50,42,41,33,35,20,23,21,20,22,18,15,21,26};
    static final float[] SUPPORT={0,78,70,70,0,72,66,75,60,63,63,62,61,65,60,66,63,63,66,67,68,71,71,63,56,64,70,70,59,64,57,69,67,74,80,77,78,70,0,0,0,0,0,0,0,0,0,0};
    static float gripX(int slot){return GRIP[slot];}
    static final float[] HAND_Y={-27,-14,-11,-11,-18,-12,-10,-13,-5.6f,-7.3f,-11.8f,-9.3f,-9.8f,-11.4f,-10.1f,-11,-11.3f,-10.4f,-11.7f,-12,-11.3f,-10,-11,-10.7f,-10.6f,-11.3f,-11.8f,-10.8f,-5.5f,-5,-15,-12,-24,-18,-23,-12,-18,-19,-25,-30,-28,-29,-29,-31,-29,-31,-29,-30};
    static final float[] FORE_Y={0,-6,-3.5f,-6,0,-4,-3,-4.5f,-4.3f,-3.6f,-2.3f,-2.5f,-4.2f,-3.5f,-2.5f,-3.3f,-2.3f,-3,-2.9f,-2.9f,-3,-8.5f,-3.1f,-2.8f,-2.8f,-2.7f,-8.4f,-8.2f,-3.4f,-3,-6,-4,-22,-4,-18,-9,-3,-14,0,0,0,0,0,0,0,0,0,0};
    static float handY(int slot,boolean fore){return fore?FORE_Y[slot]:HAND_Y[slot];}
    static void held(Canvas c,int slot,int style,float aim,float len,int pair,boolean detail,boolean far,float ox,float oy){
        Camera q=hip(slot,aim,len,pair);
        // Only eleven mesh bakes per finish/hand/LOD. Reproject the cached
        // silhouette along its axis between bins so the real-time zoom, hands
        // and muzzle animation remain continuous rather than jumping 10 times.
        int phase=(int)(Math.min(1,Math.max(0,aim))*10+.5f);
        Camera shot=hip(slot,phase/10f,len,pair);
        long key=((long)phase<<26)|((long)(pair+1)<<17)|((long)slot<<7)|(style<<5)|(detail?4:0)|(far?2:0)|1;
        Tile t=cached(key,slot,style,detail,false,far,shot,phase==0||phase==10?1.65f:1.03f);
        c.save();c.translate(ox,oy);
        if(Math.abs(aim-phase/10f)>.00001f){
            float tip=PropSculpt.model(slot).xmax;
            float ax=shot.x(tip,0,0),ay=shot.y(tip,0,0),bx=q.x(tip,0,0),by=q.y(tip,0,0);
            float old=(float)Math.toDegrees(Math.atan2(ay,ax)),now=(float)Math.toDegrees(Math.atan2(by,bx));
            float length=(float)Math.hypot(ax,ay);
            c.rotate(now);c.scale(length>1?(float)Math.hypot(bx,by)/length:1f,q.gain/shot.gain);c.rotate(-old);
        }
        t.paint(c,BITMAP_PAINT);c.restore();
    }
    static Camera cardCamera(boolean neutral){return new Camera(neutral?-90:-82,neutral?0:8,0,1,50);}
    static void card(Canvas c,Paint p,int slot,int style,float left,float top,float width,float height,boolean detail,boolean quiet,boolean neutral){
        if(width<14||height<14)return;
        RosterArt.Figure f=RosterArt.figure(slot);
        Camera cam=cardCamera(neutral);long key=0x5c00000000000000L|((long)slot<<7)|(style<<5)|(detail?4:0)|(neutral?2:0);
        // Pixel-perfect silhouette uses a true side camera; the painted card has subtle 3/4 lighting.
        Tile t=cached(key,slot,style,detail,neutral,false,cam,6f);
        float xl=t.left/t.scale,xr=(t.left+t.w)/t.scale,yt=t.top/t.scale,yb=(t.top+t.h)/t.scale;
        float ox=f.twin?12.5f:0,oy=f.twin?-12:0;
        boolean module=quiet&&Arsenal.ALL[slot].supportsQuietModule&&!neutral;
        float ex=module?13:0;
        float k=Math.min(width*(f.compact?.77f:.855f)/(xr+ox+ex-xl),height*.856f/(yb-yt-oy));
        c.save();c.translate(left+width*.5f-k*(xl+xr+ox+ex)*.5f,top+height*.5f-k*(yt+yb+oy)*.5f);c.scale(k,k);
        if(f.twin){c.save();c.translate(ox,oy);t.paint(c,BITMAP_PAINT);c.restore();}
        t.paint(c,BITMAP_PAINT);
        if(module){
            PropSculpt.Model m=PropSculpt.model(slot);
            int color=p.getColor();float stroke=p.getStrokeWidth();Paint.Style st=p.getStyle();Paint.Cap cp=p.getStrokeCap();boolean aa=p.isAntiAlias();
            c.save();c.translate(cam.x(m.xmax,0,0),cam.y(m.xmax,0,0));c.rotate(90);c.scale(.21f,.21f);
            QuietModuleArt.draw(c,p,0,0,true,QuietModuleState.IDLE,0,detail);c.restore();
            p.setColor(color);p.setStrokeWidth(stroke);p.setStyle(st);p.setStrokeCap(cp);p.setAntiAlias(aa);
        }
        c.restore();
    }
    private SculptView(){}
}
