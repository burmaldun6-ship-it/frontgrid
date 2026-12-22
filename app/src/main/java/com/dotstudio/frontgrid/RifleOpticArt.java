package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** A short, open arcade viewfinder. It never masks, resizes or samples the arena. */
final class RifleOpticArt {
    private static final int CARBON=0xff121c24, DEEP=0xff080f18, BRIDGE=0xff263640,
        FACET=0xff3d545e, EDGE=0xff819a9d, LOWER=0xff50666f,
        GLASS=0x408ae5d8, GLASS_LIP=0x284edbbd, SIGNAL=0xffffc176, SIGNAL_DARK=0xffac7153;
    private static final float[] SHELL={-63,-32,-53,-44,-43,-48,43,-48,53,-44,63,-32,
        70,24,65,41,50,48,31,50,22,61,-22,61,-31,50,-50,48,-65,41,-70,24};
    // The opposite winding cuts a real transparent hole in the viewport-art hull.
    private static final float[] WINDOW={-56,22,-50,31,-39,34,39,34,50,31,56,22,
        51,-25,44,-35,37,-38,-37,-38,-44,-35,-51,-25};
    private static final float[] TOE={-32,40,32,40,33,49,26,61,17,61,13,91,-13,91,-17,61,-26,61,-33,49};
    private static final float[] TOE_TOP={-26,46,26,46,23,56,14,57,9,83,-9,83,-14,57,-23,56};
    private static final float[] TOE_INSET={-14,57,14,57,9,83,-9,83};
    private static final float[] HEEL={-42,37,42,37,50,43,42,47,-42,47,-50,43};
    private static final float[] LEFT_GLASS={-51,-24,-44,-35,-38,-38,-21,-38,-39,-34,-48,-23,-53,8};
    private static final float[] RIGHT_GLASS={47,27,54,20,50,-10,51,-3,56,22,50,31,35,34};
    private static final float[] L_CORNER={-67,24,-61,-19,-58,-19,-63,24,-59,37,-50,43,-51,47,-64,41};
    private static final float[] R_CORNER={62,-25,70,24,65,41,51,47,50,44,61,37,66,23};
    private static final float[] TOP_SHADE={-56,-39,-51,-45,-43,-48,43,-48,53,-44,56,-40,44,-42,-43,-42};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();

    static boolean supports(Arsenal.Weapon w){return w.group==Arsenal.RIFLE||"contour4".equals(w.id);}
    static float amount(boolean rifle,float focus,float reloadPhase){
        if(!rifle)return 0;
        float t=Math.max(0,Math.min(1,(focus-.10f)/.88f));
        float hold=1-.97f*(float)Math.sin(Math.PI*Math.max(0,Math.min(1,reloadPhase)));
        return t*t*(3-2*t)*hold;
    }
    private static int tint(int c,float a){return (Math.round((c>>>24)*a)<<24)|(c&0xffffff);}
    private static float unit(float x){return Math.max(0,Math.min(1,x));}

    void draw(Canvas c,float w,float h,float amount,float focus){
        if(amount<=.002f)return;
        c.save();
        // Keep the entire periphery untouched. The small prop settles onto the fixed aim center.
        float entry=1-unit(focus);
        c.translate(w*.5f+19f*entry,h*.5f+31f*entry+(1-amount)*13f);
        c.scale(.91f+.09f*amount,.91f+.09f*amount);
        p.setStyle(Paint.Style.FILL);
        poly(c,TOE,DEEP,amount);poly(c,TOE_TOP,FACET,amount);
        poly(c,TOE_INSET,BRIDGE,amount);
        path.rewind();contour(SHELL);contour(WINDOW);
        p.setColor(tint(CARBON,amount));c.drawPath(path,p);
        poly(c,TOP_SHADE,BRIDGE,amount);
        poly(c,L_CORNER,FACET,amount);poly(c,R_CORNER,BRIDGE,amount);
        poly(c,HEEL,LOWER,amount);

        // A light catching two edges of the glass, not a tint over the world in its center.
        poly(c,LEFT_GLASS,GLASS,amount);poly(c,RIGHT_GLASS,GLASS_LIP,amount);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(1.65f);p.setColor(tint(EDGE,amount));
        c.drawLine(-42,-45,42,-45,p);
        c.drawLine(-53,-39,-60,-30,p);c.drawLine(53,-39,60,-30,p);
        p.setStrokeWidth(1.45f);p.setColor(tint(LOWER,amount));
        c.drawLine(-38,49,-18,49,p);c.drawLine(38,49,18,49,p);
        p.setStrokeWidth(2.95f);p.setColor(tint(SIGNAL_DARK,amount));
        c.drawLine(-9,44,9,44,p);
        p.setStrokeWidth(1.85f);p.setColor(tint(SIGNAL,amount));
        c.drawLine(-7,43,7,43,p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    private void poly(Canvas c,float[] points,int color,float opacity){
        path.rewind();contour(points);p.setColor(tint(color,opacity));c.drawPath(path,p);
    }
    private void contour(float[] a){
        path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.close();
    }
}
