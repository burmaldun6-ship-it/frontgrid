package com.dotstudio.frontgrid;

import android.view.MotionEvent;
import android.view.KeyEvent;

public final class UtilityExclusiveTest {
    private static final float S=TouchLayout.hudScale(1024,462);
    private static float FIRE_X,FIRE_Y,RELOAD_X,RELOAD_Y,UTILITY_X,UTILITY_Y;
    private static final class Scene {
        final Game g=new Game(MapData.ALL[0],MatchMode.DEATHMATCH);
        final Simulation sim=g.sim;
        final GameHud hud=new GameHud(g.context,g);
        Scene(int index){
            Arsenal.Weapon w=Arsenal.ALL[index];
            sim.changeGun(new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
                 w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,index));
            for(int i=1;i<sim.actors.length;i++){sim.actors[i].wait=999;sim.actors[i].canThrow=false;}
            hud.onSizeChanged(1024,462,0,0);
            TouchLayout b=new TouchLayout(g.context);b.frame(1024/S,462/S,0,0,0,0,125,100,66,48/S);
            FIRE_X=b.x[TouchLayout.FIRE]*S;FIRE_Y=b.y[TouchLayout.FIRE]*S;
            RELOAD_X=b.x[TouchLayout.RELOAD]*S;RELOAD_Y=b.y[TouchLayout.RELOAD]*S;
            UTILITY_X=b.x[TouchLayout.PULSE]*S;UTILITY_Y=b.y[TouchLayout.PULSE]*S;
        }
        void tick(){
            float dt=.02f,sen=.145f*(hud.aim?.64f:1),steps=1;
            boolean busy=hud.enforceUtilityExclusivity();
            for(int i=0;i<steps;i++){
                sim.step(dt/steps,hud.str(),hud.walk(),i==0?hud.dx*sen:0,i==0?hud.dy*sen:0,
                    hud.fireHeld()&&!busy,i==0&&hud.tap&&!busy,i==0&&hud.reload&&!busy,hud.aim,
                    hud.objectiveHeld()&&!busy,i==0&&hud.jump,i==0&&hud.crouch);
            }
            if(sim.phase!=Simulation.ACTIVE||!sim.actors[0].alive()||sim.quietModule.busy())hud.utility.reset();
            else{
                int launch=hud.utility.advance(dt);
                if(launch>=0&&!sim.arena.throwPlayer(launch,hud.utility.committedPower))hud.utility.reset();
            }
            hud.dx=0;hud.dy=0;hud.tap=false;hud.reload=false;hud.jump=false;hud.crouch=false;
        }
        void event(int action,int index,float...p){must(hud.onTouchEvent(new MotionEvent(action,index,p)),"HUD accepted event");}
        void fireTap(){event(MotionEvent.ACTION_DOWN,0,1,FIRE_X,FIRE_Y);event(MotionEvent.ACTION_UP,0,1,FIRE_X,FIRE_Y);tick();}
        void utilityDown(){event(MotionEvent.ACTION_DOWN,0,2,UTILITY_X,UTILITY_Y);}
    }
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args) {
        Scene pair=new Scene(4);
        must(pair.sim.gun.mode==WeaponRhythm.PAIR,"catalog has actual pair");
        pair.fireTap();must(pair.sim.shotSeq==1,"first actual paired shot emitted");
        pair.utilityDown();must(pair.hud.utility.phase==UtilityGesture.HELD,"first actual gesture owns utility");
        int ammo=pair.sim.ammo,missed=pair.sim.shotSeq;
        for(int i=0;i<15;i++)pair.tick();
        must(pair.hud.utility.phase==UtilityGesture.HELD&&pair.sim.arena.tossSeq==0,"charge not released");
        System.out.printf("PAIR held charge: shots %d -> %d, ammo %d -> %d, utility phase=%d, toss=%d%n",
                missed,pair.sim.shotSeq,ammo,pair.sim.ammo,pair.hud.utility.phase,pair.sim.arena.tossSeq);
        must(pair.sim.shotSeq==1&&pair.sim.ammo==ammo,"scheduled echo canceled while charge is held");
        pair.event(MotionEvent.ACTION_UP,0,2,UTILITY_X,UTILITY_Y);
        for(int i=0;i<60;i++)pair.tick();
        must(pair.sim.arena.tossSeq==1&&!pair.hud.utility.busy()&&pair.sim.shotSeq==1,"one actual throw and no delayed weapon action");
        pair.fireTap();must(pair.sim.shotSeq==2,"fresh trigger after recovery still works");

        Scene reload=new Scene(0);
        reload.fireTap();reload.utilityDown();must(reload.hud.utility.phase==UtilityGesture.HELD,"hold charge normally");
        reload.event(MotionEvent.ACTION_POINTER_DOWN,1,2,UTILITY_X,UTILITY_Y,3,RELOAD_X,RELOAD_Y);
        must(!reload.hud.reload,"HUD rejects reload with second pointer");
        reload.event(MotionEvent.ACTION_POINTER_UP,1,2,UTILITY_X,UTILITY_Y,3,RELOAD_X,RELOAD_Y);
        int stock=reload.sim.reserve,shots=reload.sim.shotSeq;
        reload.tick();float magTime=reload.sim.magTime;
        for(int i=0;i<80;i++)reload.tick();
        must(magTime==0&&reload.sim.reserve==stock&&reload.sim.shotSeq==shots&&reload.hud.utility.phase==UtilityGesture.HELD,
            "no reload or ghost shot behind held charge");
        System.out.printf("Reload while charge held: mag timer %.3fs, reserve %d -> %d, shots %d, toss %d%n",
                magTime,stock,reload.sim.reserve,reload.sim.shotSeq,reload.sim.arena.tossSeq);
        reload.event(MotionEvent.ACTION_UP,0,2,UTILITY_X,UTILITY_Y);
        for(int i=0;i<60;i++)reload.tick();
        reload.event(MotionEvent.ACTION_DOWN,0,3,RELOAD_X,RELOAD_Y);
        reload.event(MotionEvent.ACTION_UP,0,3,RELOAD_X,RELOAD_Y);reload.tick();
        must(reload.sim.magTime>0,"new reload after recovery works");
        for(int variant=0;variant<3;variant++){
            Scene c=new Scene(4);
            c.event(MotionEvent.ACTION_DOWN,0,1,FIRE_X,FIRE_Y);
            c.tick();
            must(c.sim.shotSeq==1,"first actual paired shot");
            if(variant==0)c.event(MotionEvent.ACTION_CANCEL,0,1,FIRE_X,FIRE_Y);
            else if(variant==1)c.hud.onWindowFocusChanged(false);
            else c.event(MotionEvent.ACTION_UP,0,1,FIRE_X,FIRE_Y);
            for(int i=0;i<15;i++)c.tick();
            must(c.sim.shotSeq==(variant==2?2:1),"cancel/focus loss drops pending pulse, ordinary release preserves it");
        }
        System.out.println("PASS: live HUD touch, weapon/utility exclusivity, recovery and system cancellation.");
    }
}
