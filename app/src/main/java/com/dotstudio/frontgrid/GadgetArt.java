package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Original outline glyphs for the two fictional arcade field gadgets. */
public final class GadgetArt {
    private GadgetArt() {}

    // Draws within the supplied radius; the caller owns the button background.
    public static void draw(Canvas c, Paint p, int type, float cx, float cy, float radius, int color) {
        if (radius <= 0f || (type != 0 && type != 1)) return;
        final Paint.Style style=p.getStyle();
        final Paint.Cap cap=p.getStrokeCap();
        final int oldColor=p.getColor();
        final float oldWidth=p.getStrokeWidth();
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1f,radius*.14f));
        final float ring=.86f*radius;
        if(type==0) {
            // A stepped waveform surrounded by two open arcs.
            c.drawArc(cx-ring,cy-ring,cx+ring,cy+ring,214f,112f,false,p);
            c.drawArc(cx-ring,cy-ring,cx+ring,cy+ring,34f,112f,false,p);
            c.drawLine(cx-radius*.49f,cy,cx-radius*.24f,cy,p);
            c.drawLine(cx-radius*.24f,cy,cx-radius*.04f,cy-radius*.31f,p);
            c.drawLine(cx-radius*.04f,cy-radius*.31f,cx+radius*.17f,cy+radius*.29f,p);
            c.drawLine(cx+radius*.17f,cy+radius*.29f,cx+radius*.39f,cy,p);
        } else {
            // Layered drifts, deliberately distinct even at monochrome icon size.
            c.drawCircle(cx,cy,ring,p);
            c.drawLine(cx-radius*.29f,cy-radius*.32f,cx+radius*.35f,cy-radius*.32f,p);
            c.drawLine(cx-radius*.5f,cy,cx+radius*.23f,cy,p);
            c.drawLine(cx-radius*.15f,cy+radius*.32f,cx+radius*.45f,cy+radius*.32f,p);
        }
        p.setStrokeWidth(oldWidth);
        p.setStrokeCap(cap);
        p.setStyle(style);
        p.setColor(oldColor);
    }
}
