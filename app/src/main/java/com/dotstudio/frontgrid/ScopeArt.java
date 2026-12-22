package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** A fictional in-game viewfinder. Composited between the world/viewmodel and the HUD. */
final class ScopeArt {
    private static final float[] STOPS={0,.59f,.646f,.704f,.768f,.856f,1f};
    private static final int[] SHADE={0x00080f15,0x00080f15,0x18080f15,0x66080f15,
        0xb4080f15,0xc5080f15,0xd6080f15};
    private static final int HOUSING=0xef0a121a, EDGE=0xff4a656e, RIDGE=0xff243944,
        INNER=0xff668782, TICK=0xd2d4eee5, DARK=0xd20b1922;
    private static final float TAU=(float)(Math.PI*2);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arcPath=new Path();
    private final Matrix glassMatrix=new Matrix();
    private final RadialGradient glass=new RadialGradient(0,0,1.42f,SHADE,STOPS,Shader.TileMode.CLAMP);

    static float amount(boolean precision,float aimBlend){
        if(!precision)return 0;
        float t=Math.max(0,Math.min(1,(aimBlend-.07f)/.92f));
        return t*t*(3-2*t);
    }
    static float radius(float w,float h,float amount){
        return Math.min(w*.31f,h*.408f)*(1.075f-.075f*amount);
    }
    private static int tint(int color,float amount){
        return (Math.round((color>>>24)*amount)<<24)|(color&0xffffff);
    }
    void draw(Canvas c,float w,float h,float fov,float zoom,float focus,
              float coneX,float coneY,float opacity){
        if(opacity<=.002f)return;
        float x=w*.5f,y=h*.5f,r=radius(w,h,opacity);
        glassMatrix.setScale(r,r);glassMatrix.postTranslate(x,y);glass.setLocalMatrix(glassMatrix);
        p.setStyle(Paint.Style.FILL);p.setColor(0xffffffff);p.setAlpha(Math.round(opacity*255));
        p.setShader(glass);c.drawRect(0,0,w,h,p);p.setShader(null);

        // Dark housing with a fine, cool inner lip rather than a hard black screen crop.
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        ring(c,x,y,r+7.5f,15f,HOUSING,opacity);
        ring(c,x,y,r+14.2f,1.9f,RIDGE,opacity);
        ring(c,x,y,r+.65f,1.8f,INNER,opacity);
        arc(c,x,y,r+10,.10f,.69f,1.55f,EDGE,opacity);
        arc(c,x,y,r+10,.81f,.15f,1.55f,EDGE,opacity);
        arc(c,x,y,r+4.4f,.55f,.08f,1.05f,EDGE,opacity);
        arc(c,x,y,r+4.4f,.98f,.15f,1.05f,EDGE,opacity);

        // Long frame references are subordinate to the actual live center markers.
        // Leave more room between those references as the sampled aiming cone opens.
        float focal=AimTuning.focal(w,fov,zoom);
        float gx=Math.min(w*.39f,ReticleArt.gap(focal,coneX,focus,true));
        float gy=Math.min(h*.38f,ReticleArt.gap(focal,coneY,focus,true));
        for(int d=-1;d<=1;d+=2){
            etching(c,x,y,d,0,r,gx,opacity);
            etching(c,x,y,0,d,r,gy,opacity);
        }
        p.setStyle(Paint.Style.FILL);
    }
    private void ring(Canvas c,float x,float y,float r,float width,int col,float opacity){
        p.setColor(tint(col,opacity));p.setStrokeWidth(width);c.drawCircle(x,y,r,p);
    }
    private void arc(Canvas c,float x,float y,float r,float start,float length,float width,int col,float opacity){
        arcPath.rewind();
        int n=Math.max(3,Math.round(length*43));
        for(int i=0;i<=n;i++){
            float a=(start+i*length/n)*TAU;
            float px=x+r*(float)Math.cos(a),py=y+r*(float)Math.sin(a);
            if(i==0)arcPath.moveTo(px,py);else arcPath.lineTo(px,py);
        }
        p.setColor(tint(col,opacity));p.setStrokeWidth(width);c.drawPath(arcPath,p);
    }
    private void etching(Canvas c,float x,float y,int dx,int dy,float r,float gap,float opacity){
        float from=Math.max(r*.39f,gap+22),to=r*.80f;
        if(from>=to-5)return;
        rule(c,x+from*dx,y+from*dy,x+to*dx,y+to*dy,1.25f,opacity*.83f);
        for(int i=0;i<3;i++){
            float a=r*(.48f+i*.133f);
            if(a<from+5||a>to+1)continue;
            float px=x+a*dx,py=y+a*dy,half=i==2?5.0f:3.85f;
            rule(c,px-dy*half,py-dx*half,px+dy*half,py+dx*half,1.15f,opacity*.70f);
        }
        float tip=r*.845f;
        rule(c,x+tip*dx-dy*3.4f,y+tip*dy-dx*3.4f,x+tip*dx+dy*3.4f,y+tip*dy+dx*3.4f,1.45f,opacity*.78f);
    }
    private void rule(Canvas c,float x,float y,float a,float b,float width,float opacity){
        p.setColor(tint(DARK,opacity));p.setStrokeWidth(width+1.6f);c.drawLine(x,y,a,b,p);
        p.setColor(tint(TICK,opacity));p.setStrokeWidth(width);c.drawLine(x,y,a,b,p);
    }
}
