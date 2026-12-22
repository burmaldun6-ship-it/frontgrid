package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import static com.dotstudio.frontgrid.TouchLayout.*;

/** A narrow drop-in for Android navigation/services, not another renderer. */
final class LanMatch {
    final Game offline;
    final Settings settings;
    final Activity activity=new Activity();
    final LanArena.Snap snap;
    final LanArena.Actor me;
    float lookYaw=90,lookPitch;
    LanMatch(Game offline){
        this.offline=offline;settings=offline.settings;
        LanArena arena=new LanArena(0,MatchMode.FLAG,18,Arrays.asList(
            new LanArena.Seat(1,"Игрок",0),new LanArena.Seat(2,"Друг",1)),7L);
        for(int i=0;i<200;i++)arena.step(1f/30);
        snap=arena.snapshot();me=snap.actor(1);
        if(snap.phase!=Simulation.ACTIVE)throw new AssertionError("Not a live match");
    }
    static final class Activity {void confirmLeaveLan(){}}
    Game.Frame frame(){return offline.frame();}
    void openChat(){} void selectLoadout(){} void stopInput(){} void hand(){}
    void action(int ignored){} void switchWatch(int ignored){} void look(float dx,float dy){}
}
final class LanRoomState {static String playerLabel(int id,String name){return name+" №"+id;}}

public final class HudOpacityProbe {
    private static final int W=960,H=540;
    private static final float S=TouchLayout.hudScale(W,H);
    // Deliberately isolated player-selected control positions, not just production defaults.
    private static final float MX=110,MY=90,JX=120,JY=388;

    private static int failures;
    private static void deflect(View hud){
        hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,0,9,JX*S,JY*S));
        hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_MOVE,0,9,(JX+58)*S,JY*S));
    }
    private static BufferedImage draw(boolean lan,int mapPct,int joystickPct,boolean expanded,boolean showMini){
        Game offline=new Game(MapData.ALL[0],MatchMode.FLAG);
        Context context=offline.context;offline.settings.minimap=showMini;
        TouchLayout persisted=new TouchLayout(context);
        persisted.frame(W/S,H/S,0,0,0,0,88,62,46);
        persisted.move(MAP,MX,MY);persisted.move(MOVE,JX,JY);
        persisted.opacity(MAP,mapPct);persisted.opacity(MOVE,joystickPct);persisted.store();
        BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Canvas c=new Canvas(im);
        if(lan){
            LanMatchHud hud=new LanMatchHud(context,new LanMatch(offline));hud.onSizeChanged(W,H,0,0);
            deflect(hud);if(hud.strafe()<.99f)throw new AssertionError("Faded LAN stick no longer accepts touch");
            if(expanded)hud.onKeyDown(KeyEvent.KEYCODE_TAB,new KeyEvent(0));
            hud.onDraw(c);
        }else{
            GameHud hud=new GameHud(context,offline);hud.onSizeChanged(W,H,0,0);deflect(hud);
            if(hud.str()<.99f)throw new AssertionError("Faded offline stick no longer accepts touch");hud.onDraw(c);
        }
        c.dispose();return im;
    }
    private static int checkFaded(BufferedImage high,BufferedImage low,float x,float y, int hw,int hh,int pct,String label){
        int n=0,peak=0,mismatches=0;long sum=0;String first="";
        for(int yy=(int)(y*S)-hh;yy<(int)(y*S)+hh;yy++)for(int xx=(int)(x*S)-hw;xx<(int)(x*S)+hw;xx++){
            int full=high.getRGB(xx,yy)>>>24,reduced=low.getRGB(xx,yy)>>>24;
            if(full<40)continue;
            int expect=Math.round(full*Math.round(pct*2.55f)/255f);
            if(Math.abs(expect-reduced)>2&&mismatches++==0)
                first="sample "+xx+","+yy+": full="+full+", got="+reduced+", expected="+expect;
            n++;peak=Math.max(peak,reduced);sum+=reduced;
        }
        if(n<1000)throw new AssertionError(label+": no rendered control");
        if(mismatches>0){failures++;System.out.println("FAIL "+label+" "+pct+"%: "+mismatches+"/"+n+" pixels differ; "+first);}
        else System.out.println(label+" "+pct+"%: "+n+" pixels, peak alpha="+peak+", mean="+Math.round(sum/(float)n));
        return n;
    }
    private static void sameRect(BufferedImage a,BufferedImage b,int x,int y,int w,int h,String label){
        for(int j=y;j<y+h;j++)for(int i=x;i<x+w;i++)
            if(a.getRGB(i,j)!=b.getRGB(i,j))throw new AssertionError(label+" differed at "+i+","+j);
    }
    public static void main(String[] args){
        for(boolean lan:new boolean[]{false,true}){
            String label=lan?"LAN":"offline";
            BufferedImage high=draw(lan,100,100,false,true);
            BufferedImage mapLow=draw(lan,15,100,false,true);
            BufferedImage joyMid=draw(lan,100,45,false,true);
            checkFaded(high,mapLow,MX,MY,61,41,15,label+" minimap");
            checkFaded(high,joyMid,JX,JY,49,49,45,label+" deflected joystick");
            checkFaded(high,draw(lan,100,15,false,true),JX,JY,49,49,15,label+" deflected joystick");
            sameRect(high,mapLow,(int)(JX*S)-35,(int)(JY*S)-32,70,64,label+" independent joystick");
            sameRect(high,joyMid,(int)(MX*S)-46,(int)(MY*S)-30,92,60,label+" independent map");
            sameRect(high,mapLow,355,15,230,41,label+" unaffected score");
        }
        BufferedImage hi=draw(true,100,100,true,true),lo=draw(true,15,15,true,true);
        sameRect(hi,lo,260,5,440,530,"expanded map must stay legible"); // center only; side thumbs remain usable
        BufferedImage launcherHi=draw(true,100,100,false,false),launcherLo=draw(true,15,100,false,false);
        checkFaded(launcherHi,launcherLo,MX,MY,36,19,15,"LAN map launcher");
        if(failures!=0)throw new AssertionError(failures+" opacity comparisons failed");
        System.out.println("PASS: saved map and stick opacity, independent layers, full map and launcher");
    }
}
