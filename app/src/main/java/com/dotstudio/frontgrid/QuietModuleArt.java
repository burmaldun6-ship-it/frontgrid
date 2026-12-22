package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Nontechnical vector art: a faceted game token with a glowing stripe, not a real-world device. */
final class QuietModuleArt {
    private static final int INK=0xff121b26, SHADE=0xff263943, MID=0xff385765,
        FOAM=0xff6c969a, PALE=0xffddfff2, MINT=0xff81eed2, AQUA=0xff39bda9, DARK_TEAL=0xff277d78;
    private static final ThreadLocal<Path> PATH=new ThreadLocal<Path>(){
        @Override protected Path initialValue(){return new Path();}
    };

    private QuietModuleArt(){}
    private static float smooth(float u){u=Math.min(1,Math.max(0,u));return u*u*(3-2*u);}
    private static float time(float t,float a,float b){return smooth((t-a)/(b-a));}
    static float pose(int transition,float t){
        if(transition==QuietModuleState.IDLE)return 0;
        return time(t,0,.24f)*(1-time(t,.72f,1));
    }
    static void draw(Canvas c,Paint p,float tipX,float tipY,boolean installed,int transition,float progress,boolean detail){
        if(!installed&&transition==QuietModuleState.IDLE)return;
        final Paint.Style oldStyle=p.getStyle();
        final int oldColor=p.getColor();
        final boolean wasAA=p.isAntiAlias();
        p.setAntiAlias(true);p.setStyle(Paint.Style.FILL);
        if(transition==QuietModuleState.IDLE){
            c.save();c.translate(tipX,tipY);token(c,p,detail);c.restore();
        }else{
            float t=transition==QuietModuleState.REMOVE?1-progress:progress;
            // Purely graphic motion: a sidewards sweep, a small turn and a recoiling silhouette.
            float rise=time(t,.015f,.33f), meet=time(t,.28f,.73f);
            float x=tipX-(1-meet)*(79+28*rise), y=tipY+(1-meet)*(295-221*rise);
            float turn=(1-meet)*(30+14*rise);
            float handShow=time(t,.015f,.17f)*(1-time(t,.63f,.99f));
            float handFall=(1-handShow)*86;
            if(handShow>.01f){
                c.save();
                c.translate(x-9-(1-handShow)*19,y-22+handFall);
                c.rotate(turn+11);gauntlet(c,p,detail);c.restore();
            }
            c.save();c.translate(x,y);c.rotate(turn);token(c,p,detail);c.restore();
            if(t>.62f&&t<.84f){ // small on-model interface confirmation, never a screen flash
                float pulse=time(t,.62f,.70f)*(1-time(t,.74f,.84f));
                p.setColor((Math.round(pulse*190)<<24)|(MINT&0x00ffffff));
                c.drawCircle(tipX,tipY-1,4+10*pulse,p);
            }
        }
        p.setStyle(oldStyle);p.setColor(oldColor);p.setAntiAlias(wasAA);
    }
    static void flash(Canvas c,Paint p,float x,float y,boolean detail){
        final Paint.Style oldStyle=p.getStyle();
        final int oldColor=p.getColor();
        p.setStyle(Paint.Style.FILL);c.save();c.translate(x,y-65);c.scale(.70f,.70f);
        poly(c,p,0xcb62dec1,-15,-2,-6,-6,-4,-16,3,-12,9,-18,11,-7,15,-2,7,3,-8,3);
        poly(c,p,PALE,-6,0,-2,-4,0,-10,5,-4,6,0,2,2);
        if(detail){p.setColor(0xa6aeffe0);c.drawCircle(-10,-8,1.3f,p);c.drawCircle(8,-16,1.4f,p);}
        c.restore();p.setStyle(oldStyle);p.setColor(oldColor);
    }
    private static void token(Canvas c,Paint p,boolean detail){
        poly(c,p,INK,-16,4,-21,-9,-18,-46,-10,-61,5,-65,18,-54,22,-31,17,-11,11,4);
        poly(c,p,SHADE,-13,-6,-16,-42,-6,-58,7,-59,16,-50,17,-32,12,-7,7,-2,-8,-2);
        poly(c,p,MID,-12,-12,-13,-42,-6,-56,2,-55,0,-15,-4,-5);
        poly(c,p,DARK_TEAL,4,-57,16,-49,17,-34,11,-33,3,-44,-1,-50);
        poly(c,p,AQUA,-8,-40,-3,-49,2,-51,9,-43,12,-35,7,-31,1,-37,-3,-39,-9,-33);
        poly(c,p,MINT,-9,-21,-5,-26,4,-29,12,-27,10,-22,5,-23,-2,-21,-7,-17);
        poly(c,p,PALE,-8,-41,-3,-50,2,-53,7,-55,12,-52,3,-48,-1,-44,-4,-39);
        if(detail){
            poly(c,p,FOAM,-11,-10,-8,-14,-2,-17,1,-14,-6,-11,-9,-8);
            poly(c,p,MID,7,-8,12,-18,11,-12,7,-5,2,-2);
            p.setColor(MINT);c.drawCircle(6,-35,2,p);
            p.setColor(FOAM);c.drawCircle(5,-9,1.35f,p);
        }
    }
    private static void gauntlet(Canvas c,Paint p,boolean detail){
        poly(c,p,INK,-29,-10,-18,-23,0,-27,9,-22,7,-10,-6,-3,9,3,14,15,-2,32,-27,49,-42,70,
            -71,81,-82,62,-55,32,-48,11);
        poly(c,p,SHADE,-21,-11,-13,-18,-2,-21,4,-18,0,-12,-11,-7,-16,3,-10,10,5,12,4,19,-18,37,-31,40,-43,23);
        poly(c,p,MID,-36,27,-29,18,-22,16,-12,19,-13,28,-24,36,-32,37);
        poly(c,p,DARK_TEAL,-75,59,-54,37,-45,35,-34,49,-37,60,-66,72);
        poly(c,p,FOAM,-58,44,-49,39,-40,48,-42,52,-50,47,-56,50);
        poly(c,p,MINT,-61,49,-55,46,-46,53,-50,55,-55,51,-60,53);
        if(detail)poly(c,p,MID,-67,56,-63,53,-51,61,-55,64);
    }
    private static void poly(Canvas c,Paint p,int color,float... xy){
        Path path=PATH.get();path.rewind();path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        path.close();p.setColor(color);c.drawPath(path,p);
    }
}
