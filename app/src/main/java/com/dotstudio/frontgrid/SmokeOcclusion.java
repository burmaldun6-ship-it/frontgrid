package com.dotstudio.frontgrid;

import java.util.Arrays;

/**
 * Optical interior of the game's decorative mist, used only while composing the world frame.
 * Never changes the arena, the HUD hit feedback, AI sight, or any projectile trajectory.
 */
final class SmokeOcclusion {
    private static final float LOW=.10f, KNEE=.40f, BODY=.93f;
    private static final float DENSE_LENGTH=.21f, NONE=-1f;
    private static final int WIDTH=5;
    private float[] cores=new float[WIDTH*6];
    private int count;
    private float xEye,yEye,zEye;

    void reset(float x,float y,float z){xEye=x;yEye=y;zEye=z;count=0;}

    static float visualRadius(float radius,float life,float maxLife){
        return Math.max(.10f,radius*(.16f+.84f*unit((maxLife-life)/.64f)));
    }
    static boolean hasGroundSkirt(float height,float drawnRadius){
        return height+.66f-.58f*drawnRadius<=.75f;
    }
    private static float unit(float n){return Math.max(0,Math.min(1,n));}
    private static float smooth(float n){float s=unit(n);return s*s*(3-2*s);}

    void add(float x,float y,float z,float radius,float life,float maxLife){
        if(!(radius>0&&life>0&&maxLife>=life))return;
        // Match the visible expansion/decay, but use an inset core rather than the
        // decorative wisps. Very young, dissipating or sideways wisps aren't opaque.
        float drawn=visualRadius(radius,life,maxLife);
        float fill=smooth((maxLife-life-.22f)/.42f)*smooth((life-.16f)/.47f);
        float core=drawn*.87f*fill;
        if(core<.13f)return;
        if((count+1)*WIDTH>cores.length)cores=Arrays.copyOf(cores,cores.length*2);
        int i=count++*WIDTH;
        cores[i]=x;cores[i+1]=z;cores[i+2]=core*core;
        cores[i+3]=hasGroundSkirt(y,drawn)?-.02f:y+.66f-.54f*drawn;
        cores[i+4]=y+.66f+.54f*drawn;
    }

    boolean hidesActor(float x,float z){
        // Submit or omit the character as one silhouette, including its ground cue.
        // On a raised spectator camera also consider the lower silhouette, not just chest height.
        return hidesPoint(x,BODY,z)||(hidesPoint(x,LOW,z)&&hidesPoint(x,KNEE,z));
    }
    boolean hidesPoint(float x,float y,float z){
        if(count==0)return false;
        float dx=x-xEye,dy=y-yEye,dz=z-zEye;
        float h=dx*dx+dz*dz,full=h+dy*dy;
        for(int i=0;i<count*WIDTH;i+=WIDTH)
            if(entry(i,xEye,yEye,zEye,dx,dy,dz,h,full)>=0)return true;
        return false;
    }

    /** Visible prefix of a cosmetic world trace; the hook never moves its real hit/end. */
    float traceFraction(float ax,float ay,float az,float bx,float by,float bz){
        if(count==0)return 1f;
        if(hidesPoint(ax,ay,az))return 0f;
        float dx=bx-ax,dy=by-ay,dz=bz-az,h=dx*dx+dz*dz,full=h+dy*dy;
        float end=1f;
        for(int i=0;i<count*WIDTH;i+=WIDTH){
            float n=entry(i,ax,ay,az,dx,dy,dz,h,full);
            if(n>=0)end=Math.min(end,n);
        }
        // A trace can also pass behind a cloud as seen by this camera without ever
        // physically crossing its volume. Do not let the far cue shine through it.
        float clear=0;
        for(int i=1;i<=12;i++){
            float t=end*i/12f;
            if(hidesPoint(ax+dx*t,ay+dy*t,az+dz*t)){
                for(int j=0;j<5;j++){
                    float mid=(clear+t)*.5f;
                    if(hidesPoint(ax+dx*mid,ay+dy*mid,az+dz*mid))t=mid;
                    else clear=mid;
                }
                return clear;
            }
            clear=t;
        }
        return end;
    }

    private float entry(int i,float x,float y,float z,float dx,float dy,float dz,float h,float full){
        float ox=x-cores[i],oz=z-cores[i+1],rad2=cores[i+2],lo=0,hi=1;
        if(h<1e-8f){
            if(ox*ox+oz*oz>=rad2)return NONE;
        }else{
            float projection=ox*dx+oz*dz;
            float discriminant=projection*projection-h*(ox*ox+oz*oz-rad2);
            if(discriminant<=0)return NONE;
            float span=(float)Math.sqrt(discriminant);
            lo=Math.max(lo,(-projection-span)/h);
            hi=Math.min(hi,(-projection+span)/h);
        }
        if(Math.abs(dy)<.00001f){
            if(y<cores[i+3]||y>cores[i+4])return NONE;
        }else{
            float a=(cores[i+3]-y)/dy,b=(cores[i+4]-y)/dy;
            lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));
        }
        float length=hi-lo;
        return length>0&&length*length*full>=DENSE_LENGTH*DENSE_LENGTH?lo:NONE;
    }
}
