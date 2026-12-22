package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.SharedPreferences;

/** Geometry shared by the live HUD, its hit testing and the editor. All persisted centres are
 * fractions of the safe viewport, not display pixels. -1 retains the original edge anchor. */
final class TouchLayout {
    static final int MOVE=0,LOOK=1,FIRE=2,AIM=3,RELOAD=4,PULSE=5,MIST=6,QUIET=7,MAP=8,
        PAUSE=9,HAND=10,JUMP=11,CROUCH=12,OBJECTIVE=13,BUY=14,PREV=15,NEXT=16,COUNT=17;
    static final int MIN_SIZE=60,MAX_SIZE=170,MIN_ALPHA=15;
    static final String[] NAMES={"Джойстик","Зона обзора","Огонь","Прицел","Перезарядка","Импульс",
        "Туман","Глушитель","Карта","Пауза","Смена руки","Прыжок","Приседание","Установить / отключить",
        "Снабжение","Предыдущий союзник","Следующий союзник"};
    private static final String[] KEYS={"move","look","fire","aim","reload","pulse","mist","quiet","map","pause",
        "hand","jump","crouch","objective","supply","watchPrev","watchNext"};
    private final SharedPreferences prefs;
    private final float[] nx=new float[COUNT],ny=new float[COUNT];
    final float[] factor=new float[COUNT],alpha=new float[COUNT],x=new float[COUNT],y=new float[COUNT],
        baseX=new float[COUNT],baseY=new float[COUNT],halfX=new float[COUNT],halfY=new float[COUNT],actual=new float[COUNT];
    float left,top,right,bottom,w,h;
    private float minTarget=48;
    // The paint coordinates remain stable; defaults are resolved against the usable rectangle.
    private final float[] homeX=new float[COUNT],homeY=new float[COUNT];
    TouchLayout(Context context){
        prefs=context.getSharedPreferences("frontgrid_settings_v1",Context.MODE_PRIVATE);
        load();
    }
    static float hudScale(float width,float height){return Math.max(.42f,Math.min(width/954f,height/502f));}
    static float glyphSize(int i){
        switch(i){case MOVE:return 52;case FIRE:return 39;case PAUSE:return 26;case MAP:return 34;
            case HAND:return 29;case PREV:case NEXT:return 35;default:return 30;}
    }
    static boolean rect(int i){return i==LOOK||i==MAP||i==PAUSE||i==HAND||i>=OBJECTIVE;}
    static boolean conditional(int i){return i==QUIET||i>=OBJECTIVE;}
    private static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    private static float checked(float v,float a,float b,float fallback){
        return Float.isNaN(v)||Float.isInfinite(v)?fallback:clamp(v,a,b);
    }
    void load(){
        for(int i=0;i<COUNT;i++){
            String k="touch2."+KEYS[i]+".";
            nx[i]=checked(prefs.getFloat(k+"x",-1),-1,1,-1);ny[i]=checked(prefs.getFloat(k+"y",-1),-1,1,-1);
            if(nx[i]<0||ny[i]<0)nx[i]=ny[i]=-1;
            factor[i]=checked(prefs.getFloat(k+"size",1),MIN_SIZE/100f,MAX_SIZE/100f,1);
            alpha[i]=checked(prefs.getFloat(k+"alpha",1),MIN_ALPHA/100f,1,1);
        }
        resolve();
    }
    void store(){
        SharedPreferences.Editor e=prefs.edit();
        for(int i=0;i<COUNT;i++){
            String k="touch2."+KEYS[i]+".";
            e.putFloat(k+"x",nx[i]).putFloat(k+"y",ny[i]).putFloat(k+"size",factor[i]).putFloat(k+"alpha",alpha[i]);
        }
        e.apply();
    }
    void frame(float width,float height,float l,float t,float r,float b,float mapH,float watchW,float watchH){
        frame(width,height,l,t,r,b,mapH,watchW,watchH,48);
    }
    void frame(float width,float height,float l,float t,float r,float b,float mapHeight,float watchWidth,float watchHeight,float minTap){
        w=Math.max(1,width);h=Math.max(1,height);
        minTarget=Math.max(48,minTap);
        left=Math.min(w*.42f,Math.max(0,l)+5);top=Math.min(h*.42f,Math.max(0,t)+5);
        right=w-Math.min(w*.42f,Math.max(0,r)+5);bottom=h-Math.min(h*.42f,Math.max(0,b)+5);

        set(MOVE,107,h-151,55,55);
        set(LOOK,left+(right-left)*.66f,(top+bottom)*.5f,(right-left)*.34f,(bottom-top)*.5f);
        set(FIRE,w-69,h-150,52,52);set(AIM,w-70,h-250,39,39);set(RELOAD,w-166,h-151,37,37);
        set(PULSE,w-179,h-251,35,35);set(MIST,w-250,h-251,35,35);set(QUIET,w-68,h-346,34,34);
        set(MAP,79,15+mapHeight*.5f,64,mapHeight*.5f);
        set(PAUSE,w-40,40,31,29);set(HAND,w-112,41,33,27);
        set(JUMP,w-162,h-348,36,36);set(CROUCH,w-245,h-348,36,36);
        set(OBJECTIVE,w*.5f,h-94,48,31);set(BUY,w*.5f,h*.5f+62.5f,54,24);
        set(PREV,w*.5f-132-watchWidth*.5f,h-24-watchHeight*.5f,watchWidth*.5f,watchHeight*.5f);
        set(NEXT,w*.5f+132+watchWidth*.5f,h-24-watchHeight*.5f,watchWidth*.5f,watchHeight*.5f);
        float cx=(left+right)*.5f,mid=(top+bottom)*.5f;
        float cap=Math.max(76,minTarget+9),edge=7+Math.max(31,minTarget*.5f);
        home(MAP,left+74,top+10+halfY[MAP]);
        home(PAUSE,right-edge,top+edge);home(HAND,right-edge-cap,top+edge);
        home(QUIET,right-edge-2*cap,top+edge);
        home(MOVE,left+99,bottom-146);
        // Keep the entire thumb pad and its hit target clear of the utility row. On short
        // inset-heavy displays, move that row right of the map and its location caption.
        boolean shortField=bottom-top<460||top+10+mapHeight+27+halfY[MIST]+5>bottom-264;
        float utilX=left+(shortField?179:50),utilY=bottom-264;
        home(MIST,utilX,utilY);home(PULSE,utilX+Math.max(82,minTarget+10),utilY);
        float rightPad=Math.max(70,minTarget*.5f+18),col=Math.max(95,minTarget+15);
        float mainX=right-rightPad,mainY=bottom-151;
        home(FIRE,mainX,mainY);home(AIM,mainX,mainY-105);
        home(RELOAD,mainX-col,mainY);home(JUMP,mainX-col,mainY-105);
        home(CROUCH,mainX-2*col,mainY);
        home(BUY,cx,mid+62.5f);home(OBJECTIVE,cx,bottom-Math.max(49,halfY[OBJECTIVE]+9));
        home(PREV,cx-132-halfX[PREV],bottom-19-halfY[PREV]);
        home(NEXT,cx+132+halfX[NEXT],bottom-19-halfY[NEXT]);
        home(LOOK,baseX[LOOK],baseY[LOOK]);
        resolve();
    }
    private void home(int i,float x,float y){homeX[i]=x;homeY[i]=y;}
    private void set(int i,float bx,float by,float rw,float rh){
        baseX[i]=bx;baseY[i]=by;
        // A default action has at least a 48dp target (even when its ink is small).
        // LOOK and MOVE have dedicated view/catchment handling. An explicit size edit still wins.
        halfX[i]=i==LOOK||i==MOVE?rw:Math.max(minTarget*.5f,rw);
        halfY[i]=i==LOOK||i==MOVE?rh:Math.max(minTarget*.5f,rh);
    }
    private void resolve(){
        if(w<=0||h<=0)return;
        for(int i=0;i<COUNT;i++){
            float aw=right-left,ah=bottom-top;
            // Zone caption is visual only, but should never disappear behind a bottom cutout.
            float extra=i==MAP?27:0;
            if(i==LOOK){
                // The original 100% setting fills the height, not the width. Continue growing
                // only the width from 68% to 100% of the safe viewport over the upper slider.
                float f=factor[i];
                if(f>1f){
                    float t=(f-1f)/(MAX_SIZE/100f-1f);
                    halfX[i]=aw*(.34f+.16f*t)/f;halfY[i]=ah*.5f/f;
                }else{halfX[i]=aw*.34f;halfY[i]=ah*.5f;}
            }
            actual[i]=Math.min(factor[i],Math.min(aw/(2*halfX[i]),ah/(2*halfY[i]+extra)));
            float rx=halfX[i]*actual[i],ry=halfY[i]*actual[i];
            // The persisted -1 is an explicit "use the standard anchor" sentinel. A user's
            // positive coordinates, custom size or opacity survive an update unchanged.
            float bx=homeX[i],by=homeY[i];
            x[i]=clamp(nx[i]>=0?left+nx[i]*aw:bx,left+rx,right-rx);
            y[i]=clamp(ny[i]>=0?top+ny[i]*ah:by,top+ry,bottom-ry-extra*actual[i]);
        }
    }
    void move(int i,float px,float py){
        if(w<=0||h<=0)return;
        nx[i]=clamp((px-left)/(right-left),0,1);ny[i]=clamp((py-top)/(bottom-top),0,1);resolve();
        // Keep the new centre, not an inaccessible cursor position beyond the edge.
        nx[i]=clamp((x[i]-left)/(right-left),0,1);ny[i]=clamp((y[i]-top)/(bottom-top),0,1);
    }
    boolean moved(int i){return nx[i]>=0;}
    void size(int i,int pct){factor[i]=clamp(pct,MIN_SIZE,MAX_SIZE)/100f;resolve();}
    void opacity(int i,int pct){alpha[i]=clamp(pct,MIN_ALPHA,100)/100f;}
    void reset(int i){nx[i]=ny[i]=-1;factor[i]=alpha[i]=1;resolve();}
    void resetAll(){for(int i=0;i<COUNT;i++)reset(i);}
    boolean hit(int i,float px,float py){
        if(actual[i]<=0)return false;
        float xx=(px-x[i])/(halfX[i]*actual[i]),yy=(py-y[i])/(halfY[i]*actual[i]);
        return rect(i)?Math.abs(xx)<=1&&Math.abs(yy)<=1:xx*xx+yy*yy<=1;
    }
    boolean movementStart(float px,float py){
        // Keep the broad original floating zone for a default layout. A relocated joystick
        // has its own catchment on either side; it never silently steals the old left zone.
        if(!moved(MOVE)&&factor[MOVE]==1f)return px>=left-5&&px<w*.42f&&py>h*.49f;
        float r=82f*actual[MOVE];return (px-x[MOVE])*(px-x[MOVE])+(py-y[MOVE])*(py-y[MOVE])<=r*r;
    }
    int pick(int mask,float px,float py){
        int best=-1;float distance=Float.MAX_VALUE;
        for(int i=0;i<COUNT;i++)if((mask&(1<<i))!=0&&hit(i,px,py)){
            float xx=(px-x[i])/(halfX[i]*actual[i]),yy=(py-y[i])/(halfY[i]*actual[i]);
            float d=xx*xx+yy*yy;if(d<distance){distance=d;best=i;}
        }
        return best;
    }
}
