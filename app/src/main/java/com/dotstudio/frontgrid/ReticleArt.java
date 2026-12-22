package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;

/** The marks come from the simulated direction envelope, not from weapon pose artwork. */
final class ReticleArt {
    private static final int LIGHT=0xfff0fff8, SHADOW=0xea111c22, DOT=0xff8cf5d9, HIT=0xfff9bb70;
    private static final int REFLEX_ARM=0xffffeed2, REFLEX_DOT=0xffffb95f;
    private ReticleArt(){}
    private static int mix(int a,int b,float f){
        int r=a>>16&255,g=a>>8&255,k=a&255;
        return 0xff000000|((r+Math.round(((b>>16&255)-r)*f))<<16)
                 |((g+Math.round(((b>>8&255)-g)*f))<<8)|(k+Math.round(((b&255)-k)*f));
    }
    static float gap(float focal,float tangent,float blend,boolean precision){
        // Minimum gap keeps subpixel first-shot cones usable, without inflating wide ones.
        float minimum=7.6f-blend*(precision?3.1f:1.55f);
        return Math.max(minimum,focal*tangent);
    }
    static void draw(Canvas c,Paint paint,float x,float y,float width,float height,
                     float horizontalFov,float zoom,float aimBlend,boolean precision,
                     float coneX,float coneY,boolean hit){
        draw(c,paint,x,y,width,height,horizontalFov,zoom,aimBlend,precision,coneX,coneY,hit,0);
    }
    static void draw(Canvas c,Paint paint,float x,float y,float width,float height,
                     float horizontalFov,float zoom,float aimBlend,boolean precision,
                     float coneX,float coneY,boolean hit,float reflex){
        float focus=Math.max(0,Math.min(1,aimBlend));
        int stroke=reflex>0?mix(LIGHT,REFLEX_ARM,reflex):LIGHT;
        int dot=reflex>0?mix(DOT,REFLEX_DOT,reflex):DOT;
        float optics=precision?focus:0;
        float focal=AimTuning.focal(width,horizontalFov,zoom);
        float gx=Math.min(width*.39f,gap(focal,coneX,focus,precision));
        float gy=Math.min(height*.38f,gap(focal,coneY,focus,precision));
        float length=7.4f+5.0f*optics;
        final Paint.Style style=paint.getStyle();
        final Paint.Cap cap=paint.getStrokeCap();
        final float oldWidth=paint.getStrokeWidth();
        final int oldColor=paint.getColor();
        paint.setStyle(Paint.Style.FILL);paint.setStrokeCap(Paint.Cap.ROUND);

        for(int d=-1;d<=1;d+=2){
            mark(c,paint,x+d*gx,y,x+d*(gx+length),y,2.30f,stroke);
            mark(c,paint,x,y+d*gy,x,y+d*(gy+length),2.30f,stroke);
            if(optics>.35f){
                // Small precision sight cross-ticks move with their parent marks.
                float tick=2.2f*optics;
                mark(c,paint,x+d*(gx+length-2),y-tick,x+d*(gx+length-2),y+tick,1.35f,LIGHT);
                mark(c,paint,x-tick,y+d*(gy+length-2),x+tick,y+d*(gy+length-2),1.35f,LIGHT);
            }
        }
        paint.setColor(SHADOW);c.drawCircle(x,y,2.4f,paint);
        paint.setColor(dot);c.drawCircle(x,y,1.52f,paint);
        if(hit)
            for(int dx=-1;dx<=1;dx+=2)for(int dy=-1;dy<=1;dy+=2)
                mark(c,paint,x+6*dx,y+6*dy,x+12*dx,y+12*dy,2.35f,HIT);
        paint.setColor(oldColor);paint.setStrokeWidth(oldWidth);paint.setStrokeCap(cap);paint.setStyle(style);
    }
    private static void mark(Canvas c,Paint p,float a,float b,float x,float y,float weight,int color){
        p.setColor(SHADOW);p.setStrokeWidth(weight+2.35f);c.drawLine(a,b,x,y,p);
        p.setColor(color);p.setStrokeWidth(weight);c.drawLine(a,b,x,y,p);
    }
}
