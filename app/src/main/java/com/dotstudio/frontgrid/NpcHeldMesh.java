package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.TreeSet;

/** Depth-tested nonfunctional deck art for every existing catalog kit. Shares the
 * first-person shape weights, while keeping the NPC hand pose and all game values fixed. */
final class NpcHeldMesh {
    private static final float ART_Y=.00160f;
    private static final Shape[] MODELS=models();
    private NpcHeldMesh(){}

    private static final class Edge {
        final float ax,ay,bx,by,lo,hi,slope;
        Edge(float ax,float ay,float bx,float by){
            this.ax=ax;this.ay=ay;this.bx=bx;this.by=by;
            lo=Math.min(ax,bx);hi=Math.max(ax,bx);
            slope=hi==lo?0:(by-ay)/(bx-ax);
        }
        float at(float x){return ay+(x-ax)*slope;}
    }
    private static final class Shape {
        final float[] vertices;
        final float[][] pigment;
        final boolean twin,compact;
        Shape(RosterArt.Figure f,Arsenal.Weapon w){
            twin=f.twin;compact=f.compact;
            if(!f.id.equals(w.id))throw new IllegalStateException("NPC art order: "+w.id);
            ArrayList<Edge> lines=new ArrayList<>(62);
            TreeSet<Float> cuts=new TreeSet<>();
            contour(f.outs,lines,cuts);contour(f.holes,lines,cuts);
            // Within a slab the even/odd intervals are linear. Split crossings too
            // so that this agrees with the Canvas silhouette for decorative holes.
            for(int i=0;i<lines.size();i++)for(int j=0;j<i;j++){
                Edge a=lines.get(i),b=lines.get(j);
                float low=Math.max(a.lo,b.lo),high=Math.min(a.hi,b.hi),delta=a.slope-b.slope;
                if(high<=low||Math.abs(delta)<.00001f)continue;
                float cross=low+(b.at(low)-a.at(low))/delta;
                if(cross>low+.0001f&&cross<high-.0001f)cuts.add(cross);
            }
            Draft d=new Draft(f,w);
            ArrayList<Edge> hits=new ArrayList<>(12);
            float left=cuts.first();
            for(float right:cuts){
                if(right-left<.00005f)continue;
                final float middle=(left+right)*.5f;
                hits.clear();
                for(Edge e:lines)if(e.lo<middle&&middle<e.hi)hits.add(e);
                hits.sort(Comparator.comparingDouble(e->e.at(middle)));
                for(int n=0;n+1<hits.size();n+=2){
                    Edge lo=hits.get(n),hi=hits.get(n+1);
                    float a=lo.at(left),b=lo.at(right),c=hi.at(right),e=hi.at(left);
                    // Each side face is the original solid mask, not a rectangle.
                    if(hi.at(middle)-lo.at(middle)<.00005f)continue;
                    d.quad(left,a,1,right,b,1,right,c,1,left,e,1,0f);
                    d.quad(left,e,-1,right,c,-1,right,b,-1,left,a,-1,0f);
                }
                left=right;
            }
            // Join equally tapered front/back faces at the shape and at its holes.
            for(Edge e:lines)if(e.ax!=e.bx||e.ay!=e.by)
                d.quad(e.ax,e.ay,-1,e.bx,e.by,-1,e.bx,e.by,1,e.ax,e.ay,1,
                    (e.ay+e.by)*.5f<=f.tipY?.36f:-.36f);
            vertices=d.finish();
            pigment=new float[w.skins.length][6];
            for(int i=0;i<w.skins.length;i++){
                tint(w.skins[i].base,pigment[i],0);
                tint(w.skins[i].accent,pigment[i],3);
            }
        }
        private static void tint(int rgb,float[] out,int at){
            out[at]=((rgb>>>16)&255)/255f;out[at+1]=((rgb>>>8)&255)/255f;out[at+2]=(rgb&255)/255f;
        }
    }
    private static final class Draft {
        private float[] data=new float[1800];
        private int size;
        private final RosterArt.Figure f;
        private final StudioPropProfiles.Shape sculpture;
        private final float thick;
        Draft(RosterArt.Figure f,Arsenal.Weapon w){
            this.f=f;sculpture=StudioPropProfiles.of(f);
            thick=f.compact?.054f:w.group==Arsenal.SUPPORT?.087f:w.group==Arsenal.SMG?.075f:.067f;
        }
        void vertex(float artX,float artY,int side,float band){
            if(size+5>data.length)data=java.util.Arrays.copyOf(data,data.length*2);
            float fraction=(artX-f.lo)/(f.hi-f.lo);
            float taper=1f-.53f*Math.max(0,(fraction-.36f)/.64f);
            float highlight=Math.max(0f,Math.min(1f,(f.tipY+14-artY)/58f));
            float panel=Math.max(0,1.0f-Math.abs(fraction-sculpture.panel)*7.0f);
            // The profile is visibly not a constant-width sheet; narrow raised pieces and
            // low bands draw depth while leaving the gold hand contacts in the established pose.
            float raised=StudioPropProfiles.clamp((f.tipY-artY-26f)/55f,0f,.42f);
            data[size++]=side*thick*taper*sculpture.mass(fraction)*(1f-raised);
            data[size++]=NpcLoadout.TIP_Y-(artY-f.tipY)*ART_Y;
            data[size++]=NpcLoadout.carryZ(f,artX);
            data[size++]=(1f+.34f*band)*(.74f+.27f*highlight+.08f*panel);
            data[size++]=.075f+highlight*.31f+panel*.23f+Math.max(0,band)*.25f;
        }
        void tri(float ax,float ay,int as,float bx,float by,int bs,float cx,float cy,int cs,float band){
            float ux=bx-ax,uy=by-ay,us=bs-as,vx=cx-ax,vy=cy-ay,vs=cs-as;
            if(Math.abs(ux*vy-uy*vx)+Math.abs(ux*vs-us*vx)+Math.abs(uy*vs-us*vy)<.00001f)return;
            vertex(ax,ay,as,band);vertex(bx,by,bs,band);vertex(cx,cy,cs,band);
        }
        void quad(float ax,float ay,int as,float bx,float by,int bs,float cx,float cy,int cs,
                  float dx,float dy,int ds,float band){
            tri(ax,ay,as,bx,by,bs,cx,cy,cs,band);
            tri(ax,ay,as,cx,cy,cs,dx,dy,ds,band);
        }
        float[] finish(){return java.util.Arrays.copyOf(data,size);}
    }
    private static void contour(float[][] polygons,ArrayList<Edge> lines,TreeSet<Float> cuts){
        for(float[] p:polygons)for(int i=0;i<p.length;i+=2){
            int n=(i+2)%p.length;
            cuts.add(p[i]);lines.add(new Edge(p[i],p[i+1],p[n],p[n+1]));
        }
    }
    private static Shape[] models(){
        Shape[] data=new Shape[Arsenal.ALL.length];
        for(int i=0;i<data.length;i++)data[i]=new Shape(RosterArt.figure(i),Arsenal.ALL[i]);
        return data;
    }
    static boolean hasSecond(int slot){return MODELS[slot].twin;}
    static boolean compact(int slot){return MODELS[slot].compact;}
    static void append(WorldRenderer.Mesh mesh,int slot,int style,float x,float z,float yaw,float bob){
        Shape arm=MODELS[slot];
        float c=(float)Math.cos(Math.toRadians(yaw)),s=(float)Math.sin(Math.toRadians(yaw));
        if(arm.twin)draw(mesh,arm,style,x,z,c,s,-NpcLoadout.HOLD_X,bob+.018f,-.044f,.82f);
        draw(mesh,arm,style,x,z,c,s,NpcLoadout.HOLD_X,bob,0,1f);
    }
    private static void draw(WorldRenderer.Mesh mesh,Shape arm,int style,float x,float z,float c,float s,
                             float side,float bob,float toward,float exposure){
        float[] data=arm.vertices,t=arm.pigment[style];
        float sx=x+side*c+toward*s,sz=z-side*s+toward*c;
        for(int i=0;i<data.length;i+=5){
            float u=data[i],y=data[i+1]+bob,v=data[i+2];
            float light=data[i+3]*exposure,mix=data[i+4];
            mesh.vert(sx+u*c+v*s,y,sz-u*s+v*c,
                light*(t[0]+(t[3]-t[0])*mix),
                light*(t[1]+(t[4]-t[1])*mix),
                light*(t[2]+(t[5]-t[2])*mix));
        }
    }
}
