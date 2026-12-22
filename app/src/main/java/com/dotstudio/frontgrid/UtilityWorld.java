package com.dotstudio.frontgrid;

/** Gameplay geometry, submitted with normal world depth on every preset, not a screen indicator.
 * All coordinates come from the simulated object, including history retained before a rebound. */
final class UtilityWorld {
    private static final float[] CASE={.09f,.12f,.18f}, EDGE={.96f,.99f,1f},
        HOT={1,.52f,.12f}, GOLD={1,.82f,.40f}, ICE={.20f,.94f,.99f}, PALE={.65f,1,.97f},
        HOT_TAIL={.91f,.38f,.06f}, ICE_TAIL={.18f,.61f,.72f};
    private static final float[] FORECAST={.96f,.71f,1f}, GUIDE_INK={.24f,.13f,.29f};
    private static final float TAU=6.2831853f;
    private UtilityWorld(){}
    private static float clamp(float x,float l,float h){return Math.max(l,Math.min(h,x));}
    static void pod(WorldRenderer.Mesh m,Game.EffectView e,Game.Frame f){
        float ex=f.x-e.x,ey=1.56f-e.y,ez=f.z-e.z;
        float distance=(float)Math.sqrt(ex*ex+ey*ey+ez*ez);
        float r=.052f+.091f*clamp((distance-.69f)/2.5f,0f,1f);
        boolean mist=e.kind==1;float[] tone=mist?ICE:HOT,light=mist?PALE:GOLD;
        float a=(e.maxLife-e.life)*(mist?5.4f:7.6f),top=e.y+r*(mist?.93f:1.04f),bottom=e.y-r*.89f;
        int n=mist?8:6;
        // Two shaded shoulders, a thick contrast seam and a turning light band.
        for(int i=0;i<n;i++){
            float u=a+i*TAU/n,v=a+(i+1)*TAU/n;
            float ax=r*(float)Math.cos(u),az=r*(float)Math.sin(u),bx=r*(float)Math.cos(v),bz=r*(float)Math.sin(v);
            float x=e.x,y=e.y,z=e.z;
            m.tri(x,top,z,x+ax,y+r*.24f,z+az,x+bx,y+r*.24f,z+bz,i%3==0?EDGE:(i%3==1?light:tone));
            m.quad(x+ax,y+r*.24f,z+az,x+bx,y+r*.24f,z+bz,x+bx*1.03f,y-r*.05f,z+bz*1.03f,
                x+ax*1.03f,y-r*.05f,z+az*1.03f,CASE);
            m.quad(x+ax*1.03f,y-r*.05f,z+az*1.03f,x+bx*1.03f,y-r*.05f,z+bz*1.03f,
                x+bx*.92f,y-r*.39f,z+bz*.92f,x+ax*.92f,y-r*.39f,z+az*.92f,i%2==0?EDGE:tone);
            m.tri(x+bx*.92f,y-r*.39f,z+bz*.92f,x+ax*.92f,y-r*.39f,z+az*.92f,x,bottom,z,i%2==0?tone:CASE);
        }
        float[] trail=e.trail;
        if(trail!=null){
            for(int i=0;i<trail.length;i+=3){
                int j=i+3;float bx=j<trail.length?trail[j]:e.x,by=j<trail.length?trail[j+1]:e.y,bz=j<trail.length?trail[j+2]:e.z;
                float t=(i+3f)/trail.length;float width=.009f+.027f*t;
                ribbon(m,trail[i],trail[i+1],trail[i+2],bx,by,bz,f.x,1.56f,f.z,width,
                    t>.82f?light:mist?ICE_TAIL:HOT_TAIL);
            }
        }
        if(e.contactTime>0){
            float q=clamp(1-e.contactTime/.23f,0,1);
            halo(m,e.contactX,e.contactY,e.contactZ,f.x,f.z,.12f+.25f*q,.033f*(1-q*.65f),8,light);
        }
    }

    static void forecast(WorldRenderer.Mesh m,UtilityGuide guide,Game.Frame f){
        for(int i=1;i<guide.count;i++){
            int a=i-1;float x=guide.x(a),y=guide.y(a),z=guide.z(a);
            float dx=guide.x(i)-x,dy=guide.y(i)-y,dz=guide.z(i)-z;
            float len=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
            if(len<.019f)continue;
            // Color-neutral lilac dashes point forward, unlike each pod's solid colored trail.
            float from=(i==1?.40f:.14f),to=.77f;
            float mx=x+dx*.5f-f.x,my=y+dy*.5f-f.y,mz=z+dz*.5f-f.z;
            float depth=(float)Math.sqrt(mx*mx+my*my+mz*mz);
            // Keep the near-hand portion from growing into a large screen-space block.
            float w=clamp(depth*.0068f,.0045f,.031f);
            float border=clamp(depth*.0032f,.0028f,.012f);
            ribbon(m,x+dx*from,y+dy*from,z+dz*from,x+dx*to,y+dy*to,z+dz*to,
                f.x,f.y,f.z,w+border,GUIDE_INK);
            ribbon(m,x+dx*from,y+dy*from,z+dz*from,x+dx*to,y+dy*to,z+dz*to,
                f.x,f.y,f.z,w,FORECAST);
        }
        for(int i=1;i<guide.count;i++){
            int note=guide.note(i);
            if(note==0)continue;
            float x=guide.x(i),y=guide.y(i),z=guide.z(i);
            boolean end=(note&UtilityGuide.END)!=0;
            if((note&UtilityGuide.RESTING)!=0)floorGuide(m,x,y-.083f,z,.25f);
            else halo(m,x,y,z,f.x,f.z,end?.15f:.092f,end?.028f:.022f,end?8:4,FORECAST);
        }
    }

    private static void floorGuide(WorldRenderer.Mesh m,float x,float y,float z,float radius){
        for(int i=0;i<8;i++){
            float a=i*TAU/8,b=(i+.65f)*TAU/8;
            float ax=(float)Math.cos(a),az=(float)Math.sin(a),bx=(float)Math.cos(b),bz=(float)Math.sin(b);
            float r0=radius-.041f;
            m.quad(x+ax*r0,y,z+az*r0,x+ax*radius,y,z+az*radius,x+bx*radius,y,z+bz*radius,
                x+bx*r0,y,z+bz*r0,FORECAST);
        }
    }

    private static void ribbon(WorldRenderer.Mesh m,float x,float y,float z,float x1,float y1,float z1,
                         float ex,float ey,float ez,float width,float[] c){
        float dx=x1-x,dy=y1-y,dz=z1-z;
        if(dx*dx+dy*dy+dz*dz<.000018f)return;
        float vx=ex-x,vy=ey-y,vz=ez-z;
        float rx=dy*vz-dz*vy,ry=dz*vx-dx*vz,rz=dx*vy-dy*vx;
        float d=(float)Math.sqrt(rx*rx+ry*ry+rz*rz);
        if(d<.0001f){rx=1;ry=rz=0;d=1;}
        rx*=width/d;ry*=width/d;rz*=width/d;
        m.quad(x-rx,y-ry,z-rz,x+rx,y+ry,z+rz,x1+rx,y1+ry,z1+rz,x1-rx,y1-ry,z1-rz,c);
    }

    // Camera-facing incidence ping in world units; a hidden corner still occludes it.
    private static void halo(WorldRenderer.Mesh m,float x,float y,float z,float ex,float ez,float r,float w,int n,float[] c){
        float dx=x-ex,dz=z-ez,d=Math.max(.001f,(float)Math.hypot(dx,dz)),rx=dz/d,rz=-dx/d;
        for(int i=0;i<n;i++){
            float a=i*TAU/n,b=(i+.72f)*TAU/n,ca=(float)Math.cos(a),sa=(float)Math.sin(a),
                cb=(float)Math.cos(b),sb=(float)Math.sin(b),ri=r-w;
            m.quad(x+rx*ca*r,y+sa*r,z+rz*ca*r,x+rx*cb*r,y+sb*r,z+rz*cb*r,
                x+rx*cb*ri,y+sb*ri,z+rz*cb*ri,x+rx*ca*ri,y+sa*ri,z+rz*ca*ri,c);
        }
    }

    private static void crest(WorldRenderer.Mesh m,float x,float y,float z,float r,float h,float turn){
        // A volumetric waveform with ink on one face: compact and localized, never a screen flash.
        for(int i=0;i<6;i++){
            float a=turn+i*TAU/6,b=turn+(i+1)*TAU/6;
            float ax=x+r*(float)Math.cos(a),az=z+r*(float)Math.sin(a);
            float bx=x+r*(float)Math.cos(b),bz=z+r*(float)Math.sin(b);
            float shoulder=y+h*.33f;
            m.tri(x,y,z,ax,shoulder,az,bx,shoulder,bz,i%2==0?CASE:HOT);
            m.tri(ax,shoulder,az,x,y+h,z,bx,shoulder,bz,
                i%4==0?CASE:i%4==1?EDGE:i%4==2?GOLD:HOT);
        }
    }

    static void wave(WorldRenderer.Mesh m,Game.EffectView e,Game.Frame f,float grow){
        float reach=e.radius*(.10f+.90f*grow),height=Math.max(.10f,e.y-.064f);
        // Four lower bars and a tall central beat rise from the contact, then fold away.
        float rise=clamp(grow/.14f,0,1),fold=1-clamp((grow-.40f)/.38f,0,1);
        float beat=(.32f+.68f*rise)*(fold*fold*(3-2*fold));
        if(beat>.03f){
            crest(m,e.x,height,e.z,.26f*beat,1.43f*beat,.35f+grow*.6f);
            for(int i=0;i<4;i++){
                float a=i*TAU/4+.43f,spread=.40f+.16f*rise;
                crest(m,e.x+spread*(float)Math.cos(a),height,e.z+spread*(float)Math.sin(a),
                    .145f*beat,(i%2==0?.79f:.58f)*beat,a);
            }
        }
        // The bright sidewall has vertical area at eye level, unlike a flat decal.
        int n=24;
        for(int i=0;i<n;i++){
            float a=i*TAU/n,b=(i+.87f)*TAU/n,ca=(float)Math.cos(a),sa=(float)Math.sin(a),
                cb=(float)Math.cos(b),sb=(float)Math.sin(b);
            float inner=reach*(.73f+.12f*grow),top=height+.12f+.35f*(1-grow);
            m.quad(e.x+ca*reach,height,e.z+sa*reach,e.x+cb*reach,height,e.z+sb*reach,
                e.x+cb*inner,top,e.z+sb*inner,e.x+ca*inner,top,e.z+sa*inner,i%3==0?GOLD:HOT);
        }
        halo(m,e.x,height+.12f+.37f*grow,e.z,f.x,f.z,.15f+.74f*grow,.07f*(1-grow*.45f),12,EDGE);
    }
}
