package com.dotstudio.frontgrid;

import android.graphics.Color;
import android.opengl.GLSurfaceView;
import android.view.Choreographer;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;

import java.util.ArrayList;

/** Owns the match, native surface, and touch overlay. Simulation changes on the UI thread;
 * the independent GL thread reads only published immutable frames. */
public final class Game {
    public static final class ActorView {
        public final float x,z,yaw,hurt,stride,feet,heightScale;
        public final int team,weapon,weaponSkin;
        public final boolean alive,watched;
        ActorView(Simulation.Actor a,boolean watched){
            x=a.x;z=a.z;yaw=a.yaw;hurt=a.hurt;team=a.team;alive=a.alive();this.watched=watched;
            weapon=a.kit.slot;weaponSkin=a.kit.skin;feet=0;heightScale=1;
            stride=(float)Math.sin(a.travel*9f)*a.walkBlend;
        }
        ActorView(LanArena.Actor a,float x,float y,float z,float yaw,boolean watched){
            this.x=x;this.z=z;this.yaw=yaw;feet=y;heightScale=PlayerMotion.heightScale(a.stance);
            hurt=a.hurt;team=a.team;alive=a.alive&&a.connected;this.watched=watched;
            weapon=a.slot;weaponSkin=a.skin;stride=(float)Math.sin(a.travel*9f)*a.walkBlend;
        }
    }
    public static final class EffectView {
        public final int kind,team;
        public final float x,y,z,radius,life,maxLife,contactTime,contactX,contactY,contactZ;
        public final float[] trail;
        EffectView(LanArena.Effect e){
            kind=e.kind;team=e.team;x=e.x;y=e.y;z=e.z;radius=e.radius;life=e.life;maxLife=e.maxLife;
            contactTime=contactX=contactY=contactZ=0;trail=EMPTY_TRAIL;
        }
        private static final float[] EMPTY_TRAIL=new float[0];
        EffectView(ArenaSystems.Effect e){this(e,null);}
        EffectView(ArenaSystems.Effect e,SpectatorCamera spectator){
            kind=e.kind;team=e.team;x=e.x;y=e.y;z=e.z;radius=e.radius;life=e.life;maxLife=e.maxLife;
            float[] trace=e.snapshotTrail();
            if(spectator!=null){
                // Only the contiguous visible tail; the camera can't recover earlier hidden cells.
                int start=trace.length;
                for(int i=trace.length-3;i>=0&&spectator.showsPoint(trace[i],trace[i+1],trace[i+2],true);i-=3)start=i;
                if(start>0)trace=java.util.Arrays.copyOfRange(trace,start,trace.length);
            }
            trail=trace;
            boolean contact=spectator==null||spectator.showsPoint(e.contactX,e.contactY,e.contactZ,true);
            contactTime=contact?e.contactTime:0;
            contactX=contact?e.contactX:0;contactY=contact?e.contactY:0;contactZ=contact?e.contactZ:0;
        }
    }
    public static final class BotFlashView {
        public final float x,z,endX,endY,endZ,life,ownerX,ownerZ;
        public final int team;
        BotFlashView(LanArena.Actor a){
            x=ownerX=a.x;z=ownerZ=a.z;endX=a.shotEndX;endY=a.shotEndY;endZ=a.shotEndZ;
            life=a.flash;team=a.team;
        }
        BotFlashView(BotDirector.Flash f,SpectatorCamera observer){this(f,observer,null);}
        BotFlashView(BotDirector.Flash f,SpectatorCamera observer,Simulation.Actor owner){
            x=f.x;z=f.z;life=f.life;team=f.team;
            ownerX=owner==null?x:owner.x;ownerZ=owner==null?z:owner.z;
            if(observer==null||observer.showsPoint(f.endX,f.endY,f.endZ,true)){
                endX=f.endX;endY=f.endY;endZ=f.endZ;
            }else{
                float dx=f.endX-x,dz=f.endZ-z,length=(float)Math.hypot(dx,dz);
                float cue=length<.31f?1f:.31f/length;
                endX=x+dx*cue;endY=BotDirector.SIGHT_HEIGHT;endZ=z+dz*cue;
            }
        }
    }
    private static final BotFlashView[] NO_BOT_FLASHES=new BotFlashView[0];
    private static final EffectView[] NO_EFFECTS=new EffectView[0];
    public static final class Frame {
        public final MapData map;
        public final float x,y,z,yaw,pitch,shotX,shotY,shotZ,shotEndX,shotEndY,shotEndZ,shotLife;
        public final ActorView[] actors;
        public final BotFlashView[] botFlashes;
        public final EffectView[] effects;
        final UtilityGuide utilityGuide;
        public final float relayProgressA,relayProgressB,flagHeight,arenaTime,deviceRemaining,deviceProgress;
        public final int mode,flagSide,deviceAttackers;
        public final boolean deviceLit;
        public final boolean hit,aim,precision,spectating,lan;
        public final int watchedId,watchedHp,watchNumber,watchCount,watchedWeapon;
        public final float watchedX,watchedZ,watchedYaw;
        public final float aimBlend,zoom,reticleX,reticleY;
        /** LAN consumes an already simulated snapshot. Constructing this frame creates no bots and
         * never runs the single-player input path. Local look/interpolation are presentation only. */
        Frame(LanArena.Snap s,LanArena.Actor me,LanPose pose){
            lan=true;map=ArenaSelection.at(s.mapIndex);mode=s.mode;
            spectating=!me.alive;LanArena.Actor watch=pose.watch;
            watchedId=watch==null?-1:watch.id;watchedHp=watch==null?0:watch.hp;watchedWeapon=watch==null?-1:watch.slot;
            watchedX=watch==null?me.x:watch.x;watchedZ=watch==null?me.z:watch.z;watchedYaw=watch==null?me.yaw:watch.yaw;
            watchCount=pose.watchCount;watchNumber=pose.watchNumber;
            x=pose.x;y=pose.y;z=pose.z;yaw=pose.yaw;pitch=pose.pitch;
            aim=me.aim&&!spectating;aimBlend=spectating?0:me.aimBlend;precision=Arsenal.ALL[me.slot].group==Arsenal.PRECISION;
            zoom=AimTuning.zoom(aimBlend);reticleX=me.reticleX;reticleY=me.reticleY;
            shotX=me.x;shotY=me.y+Simulation.EYE*PlayerMotion.heightScale(me.stance)-.08f;shotZ=me.z;
            shotEndX=me.shotEndX;shotEndY=me.shotEndY;shotEndZ=me.shotEndZ;shotLife=spectating?0:me.flash;hit=me.shotHit;
            actors=pose.actors;botFlashes=pose.flashes;effects=pose.effects;utilityGuide=null;
            relayProgressA=s.flagRed;relayProgressB=s.flagBlue;flagSide=s.flagSide;flagHeight=s.flagHeight;
            arenaTime=s.tick/30f;deviceLit=s.planted;deviceAttackers=s.attacker;deviceRemaining=s.deviceTime;deviceProgress=s.useProgress;
        }
        Frame(Simulation s,boolean aim){this(s,aim,newView(s));}
        private static SpectatorCamera newView(Simulation s){
            SpectatorCamera camera=new SpectatorCamera(s);camera.update(0);return camera;
        }
        Frame(Simulation s,boolean aim,SpectatorCamera camera){this(s,aim,camera,null);}
        Frame(Simulation s,boolean aim,SpectatorCamera camera,UtilityGuide guide){
            lan=false;map=s.map;
            spectating=camera.on();
            utilityGuide=spectating?null:guide;
            Simulation.Actor ally=camera.target();
            watchedId=ally==null?-1:ally.id;watchedHp=ally==null?0:ally.hp;
            watchedWeapon=ally==null?-1:ally.kit.slot;
            watchNumber=camera.ordinal();watchCount=camera.count();
            watchedX=ally==null?camera.x():ally.x;watchedZ=ally==null?camera.z():ally.z;
            watchedYaw=ally==null?camera.yaw():ally.yaw;
            x=camera.x();y=camera.y();z=camera.z();yaw=camera.yaw();pitch=camera.pitch();
            shotX=spectating?0:s.shotX;shotY=spectating?0:s.shotY;shotZ=spectating?0:s.shotZ;
            shotEndX=spectating?0:s.shotEndX;shotEndY=spectating?0:s.shotEndY;shotEndZ=spectating?0:s.shotEndZ;
            shotLife=spectating?0:s.shotLife;hit=!spectating&&s.shotHit;
            this.aim=aim&&!spectating;precision=!spectating&&s.gun.precision;aimBlend=spectating?0:s.aimBlend();
            zoom=AimTuning.zoom(aimBlend);
            reticleY=spectating?0:s.aimCone(this.aim);
            reticleX=spectating?0:reticleY+AimTuning.maxFan(s.gun,this.aim);
            ArrayList<ActorView> all=new ArrayList<>(s.actors.length-1);
            for(Simulation.Actor a:s.actors)if(a.id!=0&&camera.shows(a))all.add(new ActorView(a,a==ally));
            actors=all.toArray(new ActorView[0]);
            ArrayList<BotFlashView> flashes=null;
            if(s.phase==Simulation.ACTIVE)for(int i=1;i<s.actors.length;i++){
                BotDirector.Flash f=s.director.flash(i);
                if(f==null||spectating&&(!camera.shows(s.actors[i])||
                    !camera.showsPoint(f.x,1.30f,f.z,true)))continue;
                if(flashes==null)flashes=new ArrayList<>(4);
                flashes.add(new BotFlashView(f,spectating?camera:null,s.actors[i]));
            }
            botFlashes=flashes==null?NO_BOT_FLASHES:flashes.toArray(new BotFlashView[0]);
            if(!spectating){
                effects=new EffectView[s.arena.effects.size()];
                for(int i=0;i<effects.length;i++)effects[i]=new EffectView(s.arena.effects.get(i),null);
            }else if(ally==null||s.arena.effects.isEmpty()){
                effects=NO_EFFECTS;
            }else{
                ArrayList<EffectView> visible=new ArrayList<>(s.arena.effects.size());
                for(ArenaSystems.Effect e:s.arena.effects){
                    boolean friendly=e.team==ally.team;
                    boolean aroundAlly=e.kind==ArenaSystems.CLOUD&&
                        Math.hypot(e.x-ally.x,e.z-ally.z)<=e.radius+.36f&&
                        s.line(ally.x,1.30f,ally.z,e.x,Math.max(.20f,e.y+.50f),e.z);
                    if(friendly||aroundAlly||camera.showsPoint(e.x,e.y,e.z,e.kind!=ArenaSystems.CLOUD))
                        visible.add(new EffectView(e,friendly?null:camera));
                }
                effects=visible.toArray(new EffectView[0]);
            }
            relayProgressA=s.arena.captureA;relayProgressB=s.arena.captureB;
            mode=s.mode;flagSide=s.arena.flagSide;flagHeight=s.arena.flagHeight;
            arenaTime=s.phase==Simulation.COUNTDOWN?0:s.arena.elapsed();
            deviceLit=s.device.isRunning()||s.device.state==ArcadeDevice.COMPLETE;
            deviceAttackers=s.device.attacker();deviceRemaining=(float)s.device.remaining();deviceProgress=s.device.progress();
        }
    }
    public final Settings settings;
    final MainActivity activity;
    final Simulation sim;
    private final SpectatorCamera spectator;
    int weapon,skin;
    Arsenal.Weapon gun;
    private static final int[] ORB_PRICES={240,180};
    final GameHud hud;
    private final FrameLayout root;
    private final GLSurfaceView gl;
    private final WorldRenderer renderer;
    private final Choreographer scheduler=Choreographer.getInstance();
    private final Sfx sfx;
    private final GameAudio gameAudio=new GameAudio();
    private volatile Frame latest;
    private boolean running,disposed,surfacePaused=false,soundOn;
    private int bufferW=-1,bufferH=-1;
    private float scaleBefore=-1;
    private long previousTick,drawAt;
    private int lastShot,lastHit,lastReload,lastStep,lastStart,lastToss,lastBurst,lastClaim,lastModuleCommit,lastDeviceSignal;
    public Game(MainActivity activity,Settings settings,int mapIndex,int weaponIndex,int skinIndex){
        this.activity=activity;this.settings=settings;weapon=Math.max(0,Math.min(Arsenal.ALL.length-1,weaponIndex));
        gun=Arsenal.ALL[weapon];skin=Math.max(0,Math.min(gun.skins.length-1,skinIndex));
        MapData map=ArenaSelection.at(mapIndex);
        sim=new Simulation(map,spec(gun,weapon),System.nanoTime(),settings.botCount,settings.difficulty,
            settings.mode,settings.flagSeconds,settings.soloRoster);
        spectator=new SpectatorCamera(sim);spectator.update(0);
        configureQuietModule();
        latest=new Frame(sim,false,spectator);
        root=new FrameLayout(activity);
        root.setBackgroundColor(Color.rgb(14,24,30));
        gl=new GLSurfaceView(activity);
        gl.setEGLContextClientVersion(2);
        gl.setEGLConfigChooser(8,8,8,0,16,0);
        gl.setPreserveEGLContextOnPause(true);
        renderer=new WorldRenderer(this);
        gl.setRenderer(renderer);
        gl.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        root.addView(gl,new FrameLayout.LayoutParams(-1,-1));
        hud=new GameHud(activity,this);
        root.addView(hud,new FrameLayout.LayoutParams(-1,-1));
        gl.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->updateSurface());
        sfx=new Sfx(activity);
        soundOn=settings.sound;sfx.enabled(soundOn);
        root.post(()->{if(!disposed)hud.requestFocus();});
    }
    public View view(){return root;}
    public Frame frame(){return latest;}
    boolean watchBy(int direction){
        if(!spectator.switchBy(direction))return false;
        latest=new Frame(sim,false,spectator);
        gl.requestRender();hud.invalidate();return true;
    }
    public WorldRenderer.Stats renderStats(){return renderer.stats();}
    private static Simulation.Spec spec(Arsenal.Weapon w){return spec(w,Arsenal.indexOf(w.id));}
    private static Simulation.Spec spec(Arsenal.Weapon w,int slot){
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
                w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot);
    }
    private void equip(int index){
        weapon=index;gun=Arsenal.ALL[index];skin=settings.getSkin(index);sim.changeGun(spec(gun,index));
        configureQuietModule();
    }
    private void configureQuietModule(){
        sim.configureQuietModule(gun.supportsQuietModule,settings.quietModule(gun.id));
    }
    boolean requestQuietModule(){
        if(spectator.on()||hud.objectiveHeld())return false;
        boolean changed=sim.requestQuietModule(hud.utility.busy(),hud.fireHeld()||hud.tap||hud.reload);
        if(changed)hud.aim=false;
        return changed;
    }
    public int credits(){return sim.credits;}
    public boolean inBuyPhase(){return sim.phase==Simulation.COUNTDOWN;}
    public int currentWeapon(){return weapon;}
    public int priceWeapon(int index){return index>=0&&index<Arsenal.ALL.length?Arsenal.ALL[index].price:-1;}
    public int priceOrb(int type){return type>=0&&type<ORB_PRICES.length?ORB_PRICES[type]:0;}
    public int orbCount(int type){return type>=0&&type<sim.arena.stock.length?sim.arena.stock[type]:0;}
    public String buyWeapon(int index){
        if(!inBuyPhase())return "Время снабжения закончилось";
        if(index<0||index>=Arsenal.ALL.length)return "Этого оружия нет в арсенале";
        if(index==weapon)return "Уже экипировано";
        int price=priceWeapon(index);
        int result=sim.purchaseGun(spec(Arsenal.ALL[index],index),price);
        if(result==Simulation.NOT_ENOUGH)return "Не хватает кредитов: "+(price-credits())+" кр.";
        if(result!=Simulation.BOUGHT)return rejectedPurchase(result);
        weapon=index;gun=Arsenal.ALL[index];skin=settings.getSkin(index);
        configureQuietModule();
        return "Экипировано: "+gun.name;
    }
    public String buyOrb(int type){
        if(!inBuyPhase())return "Время снабжения закончилось";
        if(type<0||type>=ORB_PRICES.length)return "Неизвестный заряд";
        int result=sim.purchaseOrb(type,priceOrb(type));
        if(result!=Simulation.BOUGHT)return rejectedPurchase(result);
        return type==ArenaSystems.PULSE?"Импульс пополнен":"Туман пополнен";
    }
    public int armorTier(){return sim.armorTier();}
    public int armorTorso(){return sim.armorTorso();}
    public int armorHelmet(){return sim.armorHelmet();}
    public int armorPrice(int tier){return sim.armorPrice(tier);}
    public String buyArmor(int tier){
        if(!inBuyPhase())return "Время снабжения закончилось";
        if(!RoundArmor.sold(tier))return "Неизвестная защита";
        int price=sim.armorPrice(tier);
        int result=sim.purchaseArmor(tier);
        if(result==Simulation.NOT_ENOUGH)return "Не хватает кредитов: "+(price-credits())+" кр.";
        if(result==Simulation.STOCK_FULL)return "Эта защита уже куплена";
        if(result!=Simulation.BOUGHT)return rejectedPurchase(result);
        return "Куплено: "+RoundArmor.name(tier);
    }
    private String rejectedPurchase(int result){
        if(result==Simulation.NOT_ENOUGH)return "Не хватает кредитов";
        if(result==Simulation.STOCK_FULL)return "Запас уже полный";
        if(result==Simulation.NO_PREP)return "Время снабжения закончилось";
        return "Снаряжение сейчас недоступно";
    }
    private final Choreographer.FrameCallback loop=new Choreographer.FrameCallback(){
        @Override public void doFrame(long now){
            if(!running||disposed)return;
            float dt=previousTick==0?1f/60:Simulation.clamp((now-previousTick)/1e9f,.001f,.20f);
            previousTick=now;updateSurface();
            float sen=settings.sensitivity*.145f*(hud.aim?.64f:1);
            int steps=Math.max(1,(int)Math.ceil(dt/.05f));
            boolean wasWatching=latest.spectating;
            int watched=spectator.id();
            final boolean utilityBusy=hud.enforceUtilityExclusivity();
            for(int i=0;i<steps;i++){
                if(spectator.on())sim.step(dt/steps,0,0,0,0,false,false,false,false);
                else sim.step(dt/steps,hud.str(),hud.walk(),i==0?hud.dx*sen:0,i==0?hud.dy*sen:0,
                    hud.fireHeld()&&!utilityBusy,i==0&&hud.tap&&!utilityBusy,i==0&&hud.reload&&!utilityBusy,hud.aim,
                    hud.objectiveHeld()&&!utilityBusy,i==0&&hud.jump,i==0&&hud.crouch);
            }
            spectator.update(dt);
            if(wasWatching!=spectator.on()){hud.resetControls();drawAt=0;}
            if(watched!=spectator.id())drawAt=0;
            // Apply this frame's look/move first, so a held thumb's final drag sets launch direction.
            if(sim.phase!=Simulation.ACTIVE||!sim.actors[0].alive()||sim.quietModule.busy())hud.utility.reset();
            else{
                int launch=hud.utility.advance(dt);
                if(launch>=0&&!sim.arena.throwPlayer(launch,hud.utility.committedPower))hud.utility.reset();
            }
            hud.dx=0;hud.dy=0;hud.tap=false;hud.reload=false;hud.jump=false;hud.crouch=false;
            if(settings.sound!=soundOn){soundOn=settings.sound;sfx.enabled(soundOn);}
            if(lastShot!=sim.shotSeq){lastShot=sim.shotSeq;sfx.shot(weapon,sim.lastPlayerShotQuiet);}
            gameAudio.playPending(sim,spectator,soundOn,sfx);
            if(lastModuleCommit!=sim.quietModule.commitSeq()){
                lastModuleCommit=sim.quietModule.commitSeq();
                settings.setQuietModule(gun.id,sim.quietModule.installed());
                sfx.moduleCue(sim.quietModule.installed());
            }
            if(lastHit!=sim.hitSeq){lastHit=sim.hitSeq;sfx.hit();}
            if(lastReload!=sim.reloadSeq){lastReload=sim.reloadSeq;sfx.reload();}
            if(lastStep!=sim.stepSeq){lastStep=sim.stepSeq;sfx.step(sim.actors[0].crouched);}
            if(lastStart!=sim.startSeq){lastStart=sim.startSeq;sfx.start();}
            if(lastToss!=sim.arena.tossSeq){lastToss=sim.arena.tossSeq;sfx.toss(sim.arena.lastToss);}
            if(lastBurst!=sim.arena.burstSeq){lastBurst=sim.arena.burstSeq;sfx.burst(sim.arena.lastBurst);}
            if(lastClaim!=sim.arena.claimSeq){lastClaim=sim.arena.claimSeq;sfx.claim();}
            if(lastDeviceSignal!=sim.device.signalSeq){lastDeviceSignal=sim.device.signalSeq;sfx.claim();}
            int fps=Math.max(24,Math.min(60,settings.cap));
            long every=1_000_000_000L/fps;
            if(drawAt==0||now+650_000L>=drawAt||sim.phase==Simulation.RESULT){
                drawAt=drawAt==0?now+every:Math.max(now-every/2,drawAt+every);
                UtilityGuide guide=null;
                if(sim.phase==Simulation.ACTIVE&&!spectator.on()&&!sim.quietModule.busy()){
                    if(hud.utility.phase==UtilityGesture.HELD||hud.utility.phase==UtilityGesture.SEND)
                        guide=sim.arena.predictPlayer(hud.utility.kind,
                            hud.utility.power(android.os.SystemClock.uptimeMillis()));
                    else guide=sim.arena.predictAfterRelease();
                }
                latest=new Frame(sim,hud.aim,spectator,guide);gl.requestRender();hud.invalidate();
            }
            if(sim.phase==Simulation.RESULT){
                running=false;hud.resetControls();
                if(sim.winner==0)sfx.win();else if(sim.winner==1)sfx.lose();
                activity.showRoundResult(sim.winner,sim.matchOver(),sim.scoreA,sim.scoreB,sim.resultReason);
                return;
            }
            scheduler.postFrameCallback(this);
        }
    };
    void updateSurface(){
        int w=gl.getWidth(),h=gl.getHeight();
        if(w<=1||h<=1)return;
        float scale=Simulation.clamp(settings.renderScale,.50f,1f);
        if(bufferW==w&&bufferH==h&&scaleBefore==scale)return;
        bufferW=w;bufferH=h;scaleBefore=scale;
        if(scale>.995f)gl.getHolder().setSizeFromLayout();
        else gl.getHolder().setFixedSize(Math.max(320,(int)(w*scale)),Math.max(180,(int)(h*scale)));
    }
    public void onResume(){
        if(disposed||running||sim.phase==Simulation.RESULT)return;
        if(surfacePaused){gl.onResume();surfacePaused=false;}
        previousTick=0;drawAt=0;running=true;
        hud.requestFocus();updateSurface();
        scheduler.postFrameCallback(loop);
    }
    public void onPause(){
        if(disposed)return;
        running=false;scheduler.removeFrameCallback(loop);hud.resetControls();sim.rhythm.interrupt();sim.quietModule.cancel();
        sim.audioEvents.clear();sfx.silence();
        if(!surfacePaused){gl.onPause();surfacePaused=true;}
    }
    public void nextRound(){
        if(disposed||sim.phase!=Simulation.RESULT)return;
        if(!sim.actors[0].alive()&&weapon!=0)equip(0);
        sim.beginRound();spectator.update(0);latest=new Frame(sim,false,spectator);hud.resetControls();onResume();
    }
    public void dispose(){
        if(disposed)return;onPause();disposed=true;sfx.release();
    }
}

