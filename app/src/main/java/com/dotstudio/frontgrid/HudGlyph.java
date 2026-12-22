package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import static com.dotstudio.frontgrid.TouchLayout.*;

/** Original 24-unit line icons. Each symbol is built once, independent of OS font/emoji.
 * The live HUD and the layout editor draw the very same paths. */
final class HudGlyph {
    private static final Path[] INK=new Path[COUNT],SOLID=new Path[COUNT];
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    static {
        for(int i=0;i<COUNT;i++){INK[i]=new Path();SOLID[i]=new Path();}
        // Thumb stick and look area.
        oval(MOVE,12,12,8.5f,8.5f,false);oval(MOVE,12,12,3.8f,3.8f,true);
        stroke(LOOK,1.3f,12,4,8.8f,7.3f,6.6f,12,5.7f,16.7f,6.6f,20,8.8f,22.7f,12,20,15.2f,16.7f,17.4f,12,18.3f,7.3f,17.4f,4,15.2f,1.3f,12);
        oval(LOOK,12,12,3.1f,3.1f,true);
        // Fire is a spark, not a second crosshair. Aim uses open corner brackets.
        poly(FIRE,13.3f,1.6f,14.4f,8.3f,20.8f,4.2f,17.4f,10.7f,23,12,16.1f,14.1f,18,20.5f,12.7f,16.9f,8.8f,23,9.1f,15.7f,2.4f,17.7f,6.6f,12.2f,1,8.4f,8.3f,8.8f,7.7f,2.1f,11.1f,7.3f);
        stroke(AIM,4,9,4,5,8,5);stroke(AIM,16,5,20,5,20,9);
        stroke(AIM,20,15,20,19,16,19);stroke(AIM,8,19,4,19,4,15);oval(AIM,12,12,1.8f,1.8f,true);
        stroke(RELOAD,20.1f,9.4f,18.3f,6.1f,15.2f,4.2f,11.4f,3.7f,7.8f,4.7f,5.1f,7.2f,3.7f,10.6f,3.6f,13.9f,5.2f,17.3f,8.3f,19.5f,11.8f,20.3f,15.6f,19.6f,18.6f,17.4f);
        stroke(RELOAD,20.3f,3.7f,20.4f,9.6f,14.5f,9.6f);
        stroke(PULSE,1.6f,13.2f,6.6f,13.2f,9.5f,5.3f,13.4f,19.2f,16.1f,9.7f,17.5f,13.2f,22.4f,13.2f);
        stroke(MIST,3,12,3.6f,10,5.1f,8.7f,7,8.3f,8.2f,5.6f,10.3f,4.4f,13,4.4f,15.3f,5.6f,16.6f,8,18.5f,7.9f,20.1f,8.8f,21,10.2f,21,11.7f,20,13.3f,18.3f,14,7,14);
        stroke(MIST,3,17.3f,15,17.3f);stroke(MIST,7,20.5f,18,20.5f);
        stroke(QUIET,3,9.2f,7.2f,9.2f,12.2f,5.2f,12.2f,18.8f,7.2f,14.8f,3,14.8f,3,9.2f);
        stroke(QUIET,15.2f,9.3f,16.7f,10.7f,17.2f,12,16.7f,13.4f,15.2f,14.8f);
        stroke(QUIET,19.6f,8.1f,21,10.2f,21.5f,12,21,13.8f,19.6f,15.9f);
        stroke(MAP,2.2f,6.3f,8.2f,3.9f,15.7f,6.5f,21.8f,4,21.8f,17.7f,15.7f,20.1f,8.2f,17.5f,2.2f,20,2.2f,6.3f);
        stroke(MAP,8.2f,4.7f,8.2f,16.6f);stroke(MAP,15.7f,7.4f,15.7f,19.3f);
        poly(PAUSE,6.2f,4.5f,9.9f,4.5f,9.9f,19.5f,6.2f,19.5f);
        poly(PAUSE,14.1f,4.5f,17.8f,4.5f,17.8f,19.5f,14.1f,19.5f);
        // Compact hand with a direction arrow above it (mirrored for the left hand).
        stroke(HAND,4.5f,5.3f,19.5f,5.3f,16.3f,2.1f);stroke(HAND,19.5f,5.3f,16.3f,8.5f);
        stroke(HAND,7.8f,15,7.8f,11.2f,8.8f,10.3f,9.9f,11.2f,9.9f,14.1f,9.9f,9.6f,10.9f,8.7f,12,9.6f,12,14,12,10.2f,13,9.4f,14.1f,10.2f,14.1f,14.2f,14.1f,11.5f,15.2f,10.8f,16.3f,11.5f,16.3f,17.8f,14.6f,21,10.2f,21.1f,4.5f,16.2f,4.3f,15.1f,5.4f,14.3f,7.8f,15.9f);
        oval(JUMP,13.3f,3.6f,2.1f,2.1f,true);
        stroke(JUMP,3.3f,8.7f,7.2f,10.2f,10.5f,7.8f,13.1f,8.6f,15.5f,10.2f,19.3f,6.3f);
        stroke(JUMP,11.7f,8.6f,9.6f,14.3f,6.5f,17.3f,3.1f,16.8f);
        stroke(JUMP,9.6f,14.3f,14.4f,14.8f,17.3f,19.1f);stroke(JUMP,3,21.5f,8.9f,21.5f);
        oval(CROUCH,13.8f,5.6f,2.2f,2.2f,true);
        stroke(CROUCH,6.8f,13.7f,9.6f,9.3f,12.2f,9.1f,15.5f,12.3f,19.3f,12.7f);
        stroke(CROUCH,9.6f,9.3f,7.5f,14.2f,14.1f,15.8f,11.7f,19.5f,6,19.5f);
        stroke(CROUCH,7.8f,14.3f,5,17.1f,2.5f,19.5f);stroke(CROUCH,16.5f,20.4f,21,20.4f);
        stroke(OBJECTIVE,3.5f,14.8f,3.5f,19.6f,20.5f,19.6f,20.5f,14.8f);
        stroke(OBJECTIVE,12,3.5f,12,14.1f);stroke(OBJECTIVE,7.7f,10.4f,12,14.6f,16.3f,10.4f);
        stroke(BUY,2.2f,4.9f,5.2f,4.9f,7.7f,15.8f,18.2f,15.8f,21.2f,8.7f,6.6f,8.7f);
        oval(BUY,9.4f,19.5f,1.7f,1.7f,true);oval(BUY,17.1f,19.5f,1.7f,1.7f,true);
        stroke(PREV,14.9f,4.8f,7.5f,12,14.9f,19.2f);stroke(NEXT,9.1f,4.8f,16.5f,12,9.1f,19.2f);
    }
    private static void stroke(int id,float... v){points(INK[id],false,v);}
    private static void poly(int id,float... v){points(SOLID[id],true,v);}
    private static void points(Path path,boolean close,float[] v){
        path.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)path.lineTo(v[i],v[i+1]);if(close)path.close();
    }
    private static void oval(int id,float x,float y,float rx,float ry,boolean fill){
        Path path=fill?SOLID[id]:INK[id];int n=24;
        path.moveTo(x+rx,y);for(int i=1;i<n;i++){double a=i*Math.PI*2/n;path.lineTo(x+rx*(float)Math.cos(a),y+ry*(float)Math.sin(a));}path.close();
    }
    void draw(Canvas c,int id,float x,float y,float diameter,int color){draw(c,id,x,y,diameter,color,false,false);}
    void draw(Canvas c,int id,float x,float y,float diameter,int color,boolean mirror,boolean flip){
        c.save();c.translate(x,y);float s=diameter/24f;c.scale(mirror?-s:s,flip?-s:s);c.translate(-12,-12);
        brush.setColor(color);brush.setStyle(Paint.Style.FILL);c.drawPath(SOLID[id],brush);
        brush.setStyle(Paint.Style.STROKE);brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeWidth(id==HAND?1.45f:1.9f);
        c.drawPath(INK[id],brush);c.restore();
    }
}
