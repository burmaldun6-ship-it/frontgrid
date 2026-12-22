package com.dotstudio.frontgrid;

import android.content.Context;
import android.view.MotionEvent;
import android.view.KeyEvent;

/** Drives production GameHud, not a stand-in "fire" method. Android MotionEvents are host adapters. */
public final class ReloadFireTouchProbe {
    private static final float DT=.01f;
    private static void must(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static class Scene {
        final Game game;
        final GameHud hud;
        final Simulation s;
        final float fireX,fireY,reloadX,reloadY;
        Scene(MapData map,int width,int height,int slot){
            game=new Game(map,MatchMode.DEATHMATCH);
            s=game.sim;
            Arsenal.Weapon w=Arsenal.ALL[slot];
            s.changeGun(new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
                w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot));
            for(int i=1;i<s.actors.length;i++){s.actors[i].hp=10000;s.actors[i].wait=999f;s.actors[i].canThrow=false;}
            hud=new GameHud(new Context(),game);hud.onSizeChanged(width,height,0,0);
            float scale=Math.max(.42f,Math.min(width/954f,height/502f));
            float fx=width-69*scale,fy=height-150*scale,rx=width-166*scale,ry=height-151*scale;
            try{
                java.lang.reflect.Field field=GameHud.class.getDeclaredField("layout");field.setAccessible(true);
                Object u=field.get(hud);Class<?> cls=u.getClass();
                int fire=cls.getDeclaredField("FIRE").getInt(null),reload=cls.getDeclaredField("RELOAD").getInt(null);
                float[] xs=(float[])cls.getDeclaredField("x").get(u),ys=(float[])cls.getDeclaredField("y").get(u);
                fx=xs[fire]*scale;fy=ys[fire]*scale;rx=xs[reload]*scale;ry=ys[reload]*scale;
            }catch(NoSuchFieldException legacyLayout){}catch(ReflectiveOperationException err){throw new AssertionError(err);}
            fireX=fx;fireY=fy;reloadX=rx;reloadY=ry;
        }
        void frame(){
            s.step(DT,hud.str(),hud.walk(),hud.dx,hud.dy,hud.fireHeld()&&!hud.utility.busy(),
                hud.tap&&!hud.utility.busy(),hud.reload,hud.aim,hud.objectiveHeld()&&!hud.utility.busy());
            hud.dx=hud.dy=0;hud.tap=hud.reload=false;
        }
        void press(boolean fire){
            float x=fire?fireX:reloadX,y=fire?fireY:reloadY;
            must(hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,0,7,x,y)),"press gameplay control");
            must(fire?(hud.tap&&hud.fireHeld()):hud.reload,"actual HUD routes the right press");
        }
        void release(boolean fire){
            float x=fire?fireX:reloadX,y=fire?fireY:reloadY;
            must(hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP,0,7,x,y)),"release gameplay control");
            if(fire)must(!hud.fireHeld(),"releases trigger");
        }
        void tap(boolean fire){press(fire);release(fire);frame();}
    }
    private static void check(MapData map,int width,int height,boolean baseline){
        Scene sc=new Scene(map,width,height,0); // Quartz: one shot per touch
        Simulation s=sc.s;
        int cap=s.ammo,stock=s.reserve;
        sc.tap(true);must(s.shotSeq==1&&s.ammo==cap-1,"real first tap removes a round");
        for(int i=0;i<75;i++)sc.frame();
        sc.tap(false);must(s.magTime>0&&s.ammo==cap-1,"real reload button starts a partial refill");
        sc.tap(true);
        must(baseline?(s.shotSeq==1&&s.magTime>0&&s.ammo==cap-1):(s.shotSeq==2&&s.magTime==0&&s.ammo==cap-2),
            "fire tap during partial reload: old remained reloading, new fires immediately");
        must(s.reserve==stock,"no refill at interrupted moment");
        System.out.printf("%s %dx%d: via real HUD partial ammo=%d, shots=%d, reloading=%s (%s)%n",
            map.name,width,height,s.ammo,s.shotSeq,s.magTime>0,baseline?"0.7.1":"0.7.2");

        sc=new Scene(map,width,height,0);s=sc.s;s.ammo=0;stock=s.reserve;
        sc.tap(false);float time=s.magTime;
        sc.tap(true);
        must(s.shotSeq==0&&s.ammo==0&&s.magTime>0&&s.magTime<time&&s.reserve==stock,"empty refill ignores earlier fire touch");
        for(int i=0;s.magTime>0&&i<300;i++)sc.frame();
        must(s.magTime==0&&s.ammo==s.gun.mag&&s.shotSeq==0,"empty reload completes without buffered tap");
        sc.tap(true);must(s.shotSeq==1&&s.ammo==s.gun.mag-1,"fresh touch after refill fires");

        sc=new Scene(map,width,height,2);s=sc.s;s.ammo=7;
        sc.tap(false);
        sc.press(true);
        for(int i=0;i<35;i++)sc.frame();
        sc.release(true);
        must(baseline?s.shotSeq==0:s.shotSeq>=2&&s.magTime==0,"automatic hold resumes normal cadence after cancel");
        int after=s.shotSeq;
        for(int i=0;i<20;i++)sc.frame();
        must(s.shotSeq==after,"released automatic does not continue firing");

        if(!baseline){
            // Opening the updated map cancels in-progress weapon intent while allowing look/move.
            sc=new Scene(map,width,height,0);s=sc.s;
            sc.tap(true);sc.tap(false);sc.tap(true);
            must(s.shotSeq==1&&s.magTime==0&&s.cooldown>0,"queued one accepted tap while waiting out cadence");
            sc.hud.onKeyDown(KeyEvent.KEYCODE_TAB,new KeyEvent(0));
            for(int i=0;i<75;i++)sc.frame();
            sc.hud.onKeyUp(KeyEvent.KEYCODE_TAB,new KeyEvent(0));
            must(s.shotSeq==1,"map fences the deferred shot instead of releasing it through the overlay");
            sc.tap(true);must(s.shotSeq==2,"fresh trigger after closing map available");

            sc=new Scene(map,width,height,4);s=sc.s; // Binom's two-pulse rhythm
            sc.tap(true);
            must(s.shotSeq==1,"first actual pulse before map hold");
            sc.hud.onKeyDown(KeyEvent.KEYCODE_TAB,new KeyEvent(0));
            for(int i=0;i<40;i++)sc.frame();
            sc.hud.onKeyUp(KeyEvent.KEYCODE_TAB,new KeyEvent(0));
            must(s.shotSeq==1,"no scheduled echo while the map is up");
        }
    }
    public static void main(String[] args){
        boolean baseline=args.length>0&&args[0].equals("baseline");
        for(MapData map:MapData.ALL){check(map,640,360,baseline);check(map,1024,462,baseline);}
        System.out.println("PASS ReloadFireTouchProbe: production HUD and gameplay simulation (host adapters, not Android).");
    }
}
