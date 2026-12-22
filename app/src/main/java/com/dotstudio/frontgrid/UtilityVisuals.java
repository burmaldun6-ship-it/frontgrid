package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** Local hand animation and identifiable readout. The airborne object and its trail are NOT HUD art. */
final class UtilityVisuals {
    private static final int DARK=0xff0e1821, SEAM=0xff304754, FABRIC=0xff476571, KNIT=0xff7c9a9e,
        LIGHT=0xffedfff6, PULSE=0xffffa43d, MIST=0xff61e7eb;
    private static final Typeface TEXT=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private static final String[] NAMES={"ИМПУЛЬС","ТУМАН"};

    private static final float[] SLEEVE={13,47,43,33,73,56,126,180,48,180,15,93,0,63};
    private static final float[] CUFF={5,54,31,38,51,50,59,65,21,86,5,72};
    private static final float[] PALM={-24,7,-4,-1,15,0,37,9,47,31,26,52,5,59,-16,44,-27,22};
    private static final float[] BACK={-12,31,10,26,30,17,40,28,21,45,3,50};
    private static final float[] THUMB={-29,3,-23,-1,-1,8,7,17,3,25,-20,17,-32,11};
    private static final float[] THUMB_OPEN={-46,-11,-41,-15,-28,-10,-15,2,-3,9,-3,18,-16,15,-36,1};
    private static final float[] POD={-32,-9,-18,-30,10,-34,31,-13,28,14,9,29,-17,27,-32,10};
    private static final float[] POD_FACE={-24,-10,-15,-23,8,-27,23,-12,21,9,6,20,-11,18,-24,7};

    private static float smooth(float t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
    private static int hue(int k){return k==ArenaSystems.MIST?MIST:PULSE;}
    private void poly(Canvas c,int color,float[] xy){
        path.reset();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
        path.close();p.setColor(color);c.drawPath(path,p);
    }
    private void finger(Canvas c,float x,float y,float a,float len){
        c.save();c.translate(x,y);c.rotate(a);
        p.setColor(DARK);c.drawRoundRect(-6,-len,6,9,5,5,p);
        p.setColor(FABRIC);c.drawRoundRect(-4,-len+2,4,5,4,4,p);
        p.setColor(KNIT);c.drawRoundRect(-3,-len+3,3,-len+9,2,2,p);
        p.setColor(SEAM);c.drawRect(-4,-5,4,-3,p);c.restore();
    }
    void drawHand(Canvas c,UtilityGesture g,float w,float h,int fov,float zoom){
        float focal=AimTuning.focal(w,fov,zoom);
        float px=w*.5f+focal*ArenaSystems.HAND_SIDE/ArenaSystems.HAND_FORWARD;
        float py=h*.5f+focal*ArenaSystems.HAND_DROP/ArenaSystems.HAND_FORWARD;
        float size=Math.max(.70f,Math.min(1.44f,focal*.050f/ArenaSystems.HAND_FORWARD/32f));
        boolean open=g.phase==UtilityGesture.OPEN;
        float flight=g.phase==UtilityGesture.SEND?smooth(g.elapsed/UtilityGesture.WINDUP):open?1f:0f;
        float recover=open?smooth(g.elapsed/UtilityGesture.RECOVERY):0f;
        float swing=(float)Math.sin(recover*Math.PI);
        float anchorX=px+(1-flight)*44*size+recover*114*size-swing*10*size;
        float anchorY=py+(1-flight)*36*size+recover*(h*.44f)-swing*17*size;
        c.save();c.translate(anchorX,anchorY);c.scale(size,size);
        c.rotate((1-flight)*12f-recover*12f);
        p.setStyle(Paint.Style.FILL);poly(c,DARK,SLEEVE);poly(c,FABRIC,CUFF);
        p.setColor(KNIT);c.drawRoundRect(22,65,37,68,1,1,p);
        if(open){
            finger(c,18,16,24,51);finger(c,30,18,40,49);finger(c,38,22,55,43);finger(c,41,31,71,31);
        }else{
            finger(c,17,-3,20,20);finger(c,28,3,39,19);finger(c,31,13,48,14);
        }
        poly(c,DARK,PALM);poly(c,SEAM,BACK);
        if(!open){
            poly(c,DARK,POD);poly(c,hue(g.kind),POD_FACE);
            p.setColor(SEAM);c.drawCircle(-1,-3,15,p);
            GadgetArt.draw(c,p,g.kind,-1,-3,11,LIGHT);
            p.setColor(LIGHT);c.drawRoundRect(-15,-24,2,-21,1,1,p);
        }
        poly(c,FABRIC,open?THUMB_OPEN:THUMB);
        c.restore();
    }

    static int stage(UtilityGesture g,ArenaSystems.Effect e){
        if(g.phase==UtilityGesture.HELD)return 1;
        if(g.phase==UtilityGesture.SEND)return 2;
        if(e==null)return 0;
        if(e.kind==ArenaSystems.CLOUD)return e.maxLife-e.life<1.10f?7:0;
        if(e.kind==ArenaSystems.WAVE)return 6;
        if(e.contactTime>0)return 4;
        return e.grounded?5:3;
    }
    static String label(int stage){
        switch(stage){
            case 1:return "В РУКЕ";case 2:return "БРОСОК";case 3:return "ПОЛЁТ";case 4:return "ОТСКОК";
            case 5:return "ОСТАНОВКА";case 6:return "ВОЛНА";case 7:return "ПОЛЕ РАСКРЫТО";default:return "";
        }
    }
    void drawReadout(Canvas c,UtilityGesture g,ArenaSystems a,float w,float h,long now,boolean guide){
        ArenaSystems.Effect e=a.playerEffect;int stage=stage(g,e);
        if(stage==0)return;
        int kind=stage<=2?g.kind:e.kind==ArenaSystems.CLOUD?ArenaSystems.MIST:e.kind==ArenaSystems.WAVE?ArenaSystems.PULSE:e.kind;
        float cx=w*.5f,cy=h-94f,half=102f;
        int color=hue(kind);
        float bar;
        String suffix="";
        if(stage<=2){bar=g.power(now);if(stage==1)suffix=" · СИЛА";}
        else if(stage<=5){
            bar=Math.max(0,Math.min(1,e.life/e.maxLife));int tenths=(int)Math.ceil(Math.max(0,e.life)*10);
            suffix=" · "+(tenths/10)+","+(tenths%10)+" с";
        }else bar=stage==6?Math.max(0,e.life/e.maxLife):Math.max(0,1-(e.maxLife-e.life)/1.10f);
        p.setStyle(Paint.Style.FILL);p.setColor(0xe5101b24);
        c.drawRoundRect(cx-half,cy-14,cx+half,cy+13,5,5,p);
        p.setColor(color);c.drawRoundRect(cx-half+2,cy-9,cx-half+5,cy+8,1,1,p);
        p.setTypeface(TEXT);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(12.5f);p.setColor(LIGHT);
        c.drawText(NAMES[kind]+"  /  "+label(stage)+suffix,cx,cy+3,p);
        p.setColor(SEAM);c.drawRoundRect(cx-half+10,cy+7,cx+half-10,cy+10,1,1,p);
        p.setColor(color);if(bar>.002f)c.drawRoundRect(cx-half+10,cy+7,cx-half+10+(half-10)*2*bar,cy+10,1,1,p);
        if(guide&&stage<=2){
            p.setColor(0xe5101b24);c.drawRoundRect(cx-66,cy-33,cx+66,cy-18,3,3,p);
            p.setTextSize(10f);p.setColor(0xffefd7fc);c.drawText("ПУНКТИР: ПРОГНОЗ",cx,cy-22,p);
        }
    }
}
