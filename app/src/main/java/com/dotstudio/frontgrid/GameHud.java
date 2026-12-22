package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import static com.dotstudio.frontgrid.TouchLayout.*;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.Locale;

final class GameHud extends View {
    private static final int QUIET_ACCESSIBILITY_ACTION=0x010f1002;
    private static final int WATCH_PREVIOUS=0x010f1003,WATCH_NEXT=0x010f1004;
    private static final int SHOW_MAP=0x010f1005,HIDE_MAP=0x010f1006;
    private static final int MINT=0xff89f1d3, AMBER=0xffffbf72, INK=0xffeef8f3, MUTED=0xffaec2c3;
    private static final Typeface MONO=Typeface.create("monospace",Typeface.BOLD);
    private static final Typeface HEAD=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG),weaponPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TouchLayout layout;
    private final int[] safe=new int[4];
    private boolean lastMini;
    boolean jump,crouch;
    private final FullMapGesture fullMap=new FullMapGesture();
    private final MapOverlayArt mapArt=new MapOverlayArt();
    private final Path path=new Path();
    private final RectF rect=new RectF();
    private final Game game;
    private float scale=1,w=960,h=540,axisX,axisY,jx,jy,lx,ly;
    private int moveId=-1,lookId=-1,fireId=-1,objectiveId=-1;
    private boolean keyUp,keyDown,keyLeft,keyRight,keyFire,keyObjective;
    float dx,dy;
    boolean aim,tap,reload;
    final UtilityGesture utility=new UtilityGesture();
    private final UtilityVisuals utilityArt=new UtilityVisuals();
    private final ScopeArt scopeArt=new ScopeArt();
    private final RifleOpticArt rifleArt=new RifleOpticArt();
    private int describedUtility=-1,describedModule=-1;
    private int descWatch=-2,descWatchHp=-1,descWatchNumber=-1,descWatchCount=-1;
    private int descArmorTier=-1,descTorso=-1,descHelmet=-1;
    private Bitmap smallMap;
    private MapData bitmapFor;
    private float scaleMap,xMap=24,yMap=45;
    private String previousClock="";
    private int lastSec=-5,lastTenth=-1,descObjective=-1;
    private String previousObjectiveClock="";
    private Simulation describedMatch;
    private int descRound=-1,descA=-1,descB=-1,descAliveA=-1,descAliveB=-1,descWeapon=-1,descSkin=-1;
    GameHud(Context context,Game game){
        super(context);this.game=game;layout=new TouchLayout(context);
        setFocusable(true);setFocusableInTouchMode(true);
        setContentDescription("Матч. Слева движение, справа обзор, прицел, выстрел и перезарядка.");
        setKeepScreenOn(true);
        setLayerType(View.LAYER_TYPE_HARDWARE,null);
    }
    private void clearGameplayControls(){
        moveId=-1;lookId=-1;fireId=-1;keyFire=keyLeft=keyRight=keyUp=keyDown=false;
        axisX=axisY=dx=dy=0;tap=reload=aim=jump=crouch=false;utility.reset();releaseObjective();
        game.sim.clearReloadFireRequest();game.sim.rhythm.interrupt();
    }
    void resetControls(){
        clearGameplayControls();
        dismissFullMap();
    }
    boolean dismissFullMap(){
        if(!fullMap.dismiss())return false;
        mapClosed();
        return true;
    }
    private void mapClosed(){describedMatch=null;invalidate();}
    private void mapOpened(){
        // Do not cancel the independently owned joystick, camera pointer, keyboard movement,
        // or ADS stance. Do cancel combat holds/one-shots: they must not spring back on release.
        fireId=-1;keyFire=tap=reload=jump=crouch=false;utility.reset();releaseObjective();
        game.sim.clearReloadFireRequest();game.sim.rhythm.interrupt();
        setContentDescription("Большая карта. "+game.sim.map.name+". Показаны союзники"+
            (MapOverlayArt.hasObjective(game.sim)?" и цель режима":"")+".");
        invalidate();
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(!focused)resetControls();
    }
    @Override protected void onDetachedFromWindow(){
        resetControls();
        fullMap.cancelTouch();
        super.onDetachedFromWindow();
    }
    float str(){return Simulation.clamp(axisX+(keyRight?1:0)-(keyLeft?1:0),-1,1);}
    float walk(){return Simulation.clamp(-axisY+(keyUp?1:0)-(keyDown?1:0),-1,1);}
    boolean fireHeld(){return fireId>=0||keyFire;}
    boolean enforceUtilityExclusivity(){
        if(!utility.busy())return false;
        // The Utility finger owns the held item until recovery. Keep movement/look
        // live, but do not resume an older trigger or a delayed paired pulse.
        fireId=-1;keyFire=tap=reload=false;
        game.sim.clearReloadFireRequest();game.sim.rhythm.interrupt();
        return true;
    }
    boolean objectiveHeld(){return objectiveId>=0||keyObjective;}
    private void releaseObjective(){objectiveId=-1;keyObjective=false;}
    @Override protected void onSizeChanged(int x,int y,int ox,int oy){
        resetControls();
        scale=TouchLayout.hudScale(x,y);w=x/scale;h=y/scale;measureLayout();
    }
    @Override public WindowInsets onApplyWindowInsets(WindowInsets wi){
        TouchSafeInsets.read(this,wi,safe);if(layout!=null)measureLayout();
        return super.onApplyWindowInsets(wi);
    }
    void reloadLayout(){layout.load();measureLayout();resetControls();invalidate();}
    private void measureLayout(){
        lastMini=game.settings.minimap;
        MapData m=game.sim.map;
        float mapH=lastMini?38f+(float)Math.ceil(m.height*mapScale(m)):mapLauncherHeight();
        layout.frame(w,h,safe[0]/scale,safe[1]/scale,safe[2]/scale,safe[3]/scale,mapH,watchWidth(),watchHeight());
    }
    private int beginControl(Canvas c,int i){return beginAt(c,i,layout.x[i],layout.y[i]);}
    private int beginAt(Canvas c,int i,float x,float y){
        int saved=c.save();
        c.translate(x,y);float mult=layout.actual[i];c.scale(mult,mult);
        if(layout.alpha[i]<.999f){
            float rx=layout.halfX[i]+3,ry=layout.halfY[i]+3;
            c.saveLayerAlpha(-rx,-ry,rx,ry+(i==MAP?27:0),Math.round(255*layout.alpha[i]));
        }
        c.translate(-layout.baseX[i],-layout.baseY[i]);return saved;
    }
    private void hand(){
        game.settings.leftWeaponHand=!game.settings.leftWeaponHand;game.settings.save();
        describedMatch=null;invalidate();performClick();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        Simulation s=game.sim;
        float center=w*.5f,mid=h*.5f;
        boolean alive=s.actors[0].alive(),active=s.phase==Simulation.ACTIVE;
        Game.Frame frame=game.frame();
        if(lastMini!=game.settings.minimap)measureLayout();
        boolean sightVisible=alive&&active&&!utility.busy()&&!s.quietModule.busy();
        float optic=sightVisible?ScopeArt.amount(frame.precision,frame.aimBlend):0;
        float rel=s.magTime>0?Simulation.clamp(1f-s.magTime/game.gun.reload,.003f,.997f):0;
        float reflex=sightVisible?RifleOpticArt.amount(RifleOpticArt.supports(game.gun),frame.aimBlend,rel):0;
        boolean left=game.settings.leftWeaponHand;
        c.save();c.scale(scale,scale);
        if(alive&&utility.busy())utilityArt.drawHand(c,utility,w,h,game.settings.fov,frame.zoom);
        else if(alive&&optic<.994f){
            float focus=frame.aimBlend;
            // Exit the circular sight picture gradually, while leaving its world view untouched.
            float locX=PropHudPose.x(w,left,focus),locY=PropHudPose.y(h,focus,optic,reflex)
                    -RifleOpticArt.mountLift(w,h,reflex,focus,game.weapon,s.quietModule.installed());
            float recoil=Math.min(1,s.viewKick*1.12f);
            float walkBob=(s.actors[0].grounded&&Math.abs(str())+Math.abs(walk())>.15f)?(float)Math.sin(s.foot*9f)*3.3f*(1-.64f*focus):0;
            Arsenal.drawHeld(c,weaponPaint,game.weapon,game.skin,locX+walkBob,locY+Math.abs(walkBob)*.75f,
                    PropHudPose.scale(w,h,focus),recoil,rel,game.settings.detail,
                    s.shotLife>.057f&&(game.settings.particles||s.lastPlayerShotQuiet),
                    s.quietModule.installed(),s.quietModule.transition(),s.quietModule.progress(),focus,left);
            if(reflex>.002f)rifleArt.drawMounted(c,w,h,reflex,focus,game.weapon,left,walkBob,recoil,rel,s.quietModule.installed());
        }
        if(optic>.002f)
            scopeArt.draw(c,w,h,game.settings.fov,frame.zoom,frame.aimBlend,frame.reticleX,frame.reticleY,optic);
        if(alive&&s.damageLife>.002f)drawDamage(c,s.damageLife);
        drawScore(c,s,frame);
        int mapDraw=beginControl(c,MAP);
        if(game.settings.minimap)drawMinimap(c,s,frame);else drawMapLauncher(c,s,frame);c.restoreToCount(mapDraw);
        int pauseDraw=beginControl(c,PAUSE);drawPause(c);c.restoreToCount(pauseDraw);
        if(alive){
            int handDraw=beginControl(c,HAND);drawHandButton(c);c.restoreToCount(handDraw);
        }
        if(alive)drawStatus(c,s,true);
        if(alive){
            crosshair(c,center,mid,s,frame,reflex);
            drawControls(c,s,active);
            if(active){
                drawOrbs(c,s);
                drawPosture(c,s,JUMP);drawPosture(c,s,CROUCH);
                if(s.mode==MatchMode.DEVICE&&s.device.canWork(s.actors[0])){int n=beginControl(c,OBJECTIVE);drawObjectiveHold(c,s);c.restoreToCount(n);}
                if(s.quietModule.supported()){int n=beginControl(c,QUIET);drawQuietModule(c,s.quietModule);c.restoreToCount(n);}
                utilityArt.drawReadout(c,utility,s.arena,w,h,android.os.SystemClock.uptimeMillis(),frame.utilityGuide!=null);
            }
        } else if(s.phase==Simulation.ACTIVE) {
            drawSpectator(c,frame);
        }
        if(s.phase==Simulation.COUNTDOWN){
            c.drawColor(0x29121a20);
            box(c,center-142,mid-88,center+142,mid+96,11,0xf0132329,0xc389f1cc);
            text(c,"РАУНД "+s.round,center,mid-57,16,MONO,MINT,Paint.Align.CENTER);
            text(c,String.valueOf(Math.max(1,(int)Math.ceil(s.clock))),center,mid+5,57,HEAD,INK,Paint.Align.CENTER);
            text(c,"Подготовка   ·   "+s.credits+" кр.",center,mid+28,14,Typeface.DEFAULT,MUTED,Paint.Align.CENTER);
            int n=beginControl(c,BUY);
            box(c,center-117,mid+42,center+117,mid+83,7,AMBER,0);
            text(c,"СНАБЖЕНИЕ",center,mid+67,15,MONO,0xff14242b,Paint.Align.CENTER);c.restoreToCount(n);
        }
        c.restore();
        // Physical pixels; map redraw never blankets the world, hand or thumb controls at the sides.
        if(fullMap.open())mapArt.drawPanel(c,w*scale,h*scale,scale,s,frame.spectating,frame.watchedId,frame.watchedYaw,fullMap.touchHeld());
    }
    private void drawDamage(Canvas c,float damage){
        int alpha=(int)(140*Math.min(1,damage/.36f));
        for(int i=14;i>0;i-=3){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(i*1.1f);p.setColor((alpha/4<<24)|0x00ff725e);
            c.drawRect(0,0,w,h,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        if(fullMap.open()){
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(HIDE_MAP,"Закрыть большую карту"));
            return;
        }
        if(game.sim.phase!=Simulation.RESULT)
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(SHOW_MAP,"Показать большую карту"));
        Game.Frame frame=game.frame();
        if(frame.spectating&&game.sim.phase==Simulation.ACTIVE&&frame.watchCount>1){
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(WATCH_PREVIOUS,"Предыдущий союзник"));
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(WATCH_NEXT,"Следующий союзник"));
        }
        QuietModuleState module=game.sim.quietModule;
        if(module.supported()&&game.sim.phase==Simulation.ACTIVE&&game.sim.actors[0].alive()){
            String action=module.installed()?"Снять игровой глушитель":"Установить игровой глушитель";
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(QUIET_ACCESSIBILITY_ACTION,action));
        }
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(action==HIDE_MAP)return dismissFullMap();
        if(action==SHOW_MAP){
            if(game.sim.phase==Simulation.RESULT||!fullMap.openAccessible())return false;
            mapOpened();return true;
        }
        if(fullMap.open())return super.performAccessibilityAction(action,args);
        if(action==QUIET_ACCESSIBILITY_ACTION)return game.requestQuietModule();
        if(action==WATCH_PREVIOUS||action==WATCH_NEXT)return game.watchBy(action==WATCH_PREVIOUS?-1:1);
        return super.performAccessibilityAction(action,args);
    }
    private void drawScore(Canvas c,Simulation s,Game.Frame frame){
        float x=w*.5f;
        box(c,x-151,15,x+151,72,8,0xeb101d24,0xff49626c);
        line(c,x-54,24,x-54,62,1.1f,0xff47616a);
        line(c,x+54,24,x+54,62,1.1f,0xff47616a);
        text(c,"КРАСНЫЕ",x-137,38,12,HEAD,TeamBrand.RED,Paint.Align.LEFT);
        text(c,"СИНИЕ",x+137,38,12,HEAD,TeamBrand.BLUE,Paint.Align.RIGHT);
        text(c,String.valueOf(s.scoreA),x-66,47,24,MONO,TeamBrand.RED,Paint.Align.RIGHT);
        text(c,String.valueOf(s.scoreB),x+66,47,24,MONO,TeamBrand.BLUE,Paint.Align.LEFT);
        int a=s.alive(0),b=s.alive(1);
        if(s.roster.solo){
            text(c,"ТЫ · "+a+"/1",x-137,61,11,MONO,TeamBrand.RED,Paint.Align.LEFT);
            text(c,b+"/"+s.roster.amber+" В ИГРЕ",x+137,61,11,MONO,TeamBrand.BLUE,Paint.Align.RIGHT);
        }else{
            teamPips(c,x-137,54,a,s.roster.mint,TeamBrand.RED);
            teamPips(c,x+137-s.roster.amber*7,54,b,s.roster.amber,TeamBrand.BLUE);
        }
        int utilityStage=UtilityVisuals.stage(utility,s.arena.playerEffect);
        QuietModuleState module=s.quietModule;
        int moduleState=!module.supported()?0:module.transition()==QuietModuleState.ADD?3:
            module.transition()==QuietModuleState.REMOVE?4:module.installed()?2:1;
        int watching=frame.spectating?frame.watchedId:-2;
        int armorTier=game.armorTier(),torso=game.armorTorso(),helmet=game.armorHelmet();
        boolean canOperate=s.mode==MatchMode.DEVICE&&s.device.canWork(s.actors[0]);
        int objectiveState=s.mode==MatchMode.DEVICE?s.device.state*2+(canOperate?1:0):0;
        if(descObjective!=objectiveState||describedModule!=moduleState||describedUtility!=utilityStage||describedMatch!=s||descRound!=s.round||descA!=s.scoreA||descB!=s.scoreB||
                descAliveA!=a||descAliveB!=b||descWeapon!=game.weapon||descSkin!=game.skin||
                descWatch!=watching||descWatchHp!=frame.watchedHp||descWatchNumber!=frame.watchNumber||descWatchCount!=frame.watchCount||
                descArmorTier!=armorTier||descTorso!=torso||descHelmet!=helmet){
            describedUtility=utilityStage;describedModule=moduleState;descObjective=objectiveState;
            describedMatch=s;descRound=s.round;descA=s.scoreA;descB=s.scoreB;descAliveA=a;descAliveB=b;
            descWeapon=game.weapon;descSkin=game.skin;
            descWatch=watching;descWatchHp=frame.watchedHp;descWatchNumber=frame.watchNumber;descWatchCount=frame.watchCount;
            descArmorTier=armorTier;descTorso=torso;descHelmet=helmet;
            String overview="Состав: "+s.roster.formatLabel()+" "+s.roster.sizeLabel()+". Раунд "+s.round+". Счёт "+s.scoreA+":"+s.scoreB+
                ". Красные: "+a+" из "+s.roster.mint+". Синие: "+b+" из "+s.roster.amber+
                ". Режим: "+MatchMode.title(s.mode)+". "+
                (s.mode==MatchMode.DEVICE?(s.device.attacker()==0?"Роль: установка. ":"Роль: защита. ")+
                    (s.device.isRunning()?"Маяк установлен. ":"Маяк не установлен. ")+
                    (canOperate?(s.device.isRunning()?"Удерживайте Отключить. ":"Удерживайте Установить. "):""):"");
            String detail=frame.spectating?(watching<0?(s.roster.solo?"Наблюдение: вы играли без союзников.":"Наблюдение: нет живых союзников."):
                "Наблюдение: союзник "+watching+", "+frame.watchNumber+" из "+frame.watchCount+", здоровье "+frame.watchedHp+
                ", оружие "+Arsenal.ALL[frame.watchedWeapon].name+"."):
                "Оружие: "+game.gun.name+", скин: "+game.gun.skins[game.skin].name+
                ". Заряд удерживается и бросается при отпускании. "+UtilityVisuals.label(utilityStage)+
                (moduleState==0?"":". Игровой глушитель: "+(moduleState==1?"снят":moduleState==2?"установлен":
                    moduleState==3?"устанавливается":"снимается"));
            if(!frame.spectating&&armorTier!=RoundArmor.NONE)detail+=". Броня: "+torso+
                (armorTier==RoundArmor.VEST_HELMET?", шлем: "+helmet:"");
            if(!fullMap.open())setContentDescription(overview+detail+(!frame.spectating?(game.settings.leftWeaponHand?". Оружие слева.":". Оружие справа."):""));
        }
        if(s.mode==MatchMode.DEVICE&&s.device.isRunning()){
            int tenth=Math.max(0,(int)Math.ceil(s.device.remaining()*10-.0001));
            if(tenth!=lastTenth){previousObjectiveClock=String.format(Locale.ROOT,"%02d.%d",tenth/10,tenth%10);lastTenth=tenth;}
            text(c,previousObjectiveClock,x,48,25,MONO,tenth<100?AMBER:INK,Paint.Align.CENTER);
        }else{
            boolean elapsed=s.mode==MatchMode.DEATHMATCH;
            int n=elapsed?(s.phase==Simulation.COUNTDOWN?0:(int)s.clock):
                s.phase==Simulation.COUNTDOWN?(int)s.roundLength():Math.max(0,(int)Math.ceil(s.clock));
            if(n!=lastSec){previousClock=String.format(Locale.ROOT,"%02d:%02d",n/60,n%60);lastSec=n;}
            text(c,previousClock,x,48,25,MONO,!elapsed&&n<15?0xffffa982:INK,Paint.Align.CENTER);
        }
        text(c,(s.roster.solo?"СОЛО · ":"")+"РАУНД "+s.round,x,64,11,MONO,MUTED,Paint.Align.CENTER);
        drawObjective(c,s,x);
    }
    private void drawObjective(Canvas c,Simulation s,float x){
        ArenaSystems o=s.arena;
        if(s.mode==MatchMode.DEATHMATCH){
            box(c,x-122,80,x+122,107,6,0xdf101e27,0xff526970);
            text(c,"БЕЗ ЛИМИТА · ДО ВЫБЫВАНИЯ",x,97,11,MONO,INK,Paint.Align.CENTER);
            return;
        }
        box(c,x-123,80,x+123,114,6,0xdf101e27,0xff526970);
        if(s.mode==MatchMode.DEVICE){
            ArcadeDevice d=s.device;
            boolean localPlaces=d.attacker()==0;
            text(c,localPlaces?"ВАША РОЛЬ: УСТАНОВКА":"ВАША РОЛЬ: ЗАЩИТА",x,92,10,MONO,TeamBrand.RED,Paint.Align.CENTER);
            String state=d.state==ArcadeDevice.DISABLED?"МАЯК ОТКЛЮЧЁН":d.state==ArcadeDevice.COMPLETE?"СИГНАЛ ПЕРЕДАН":
                d.isRunning()?(d.worker>=0?"ОТКЛЮЧЕНИЕ · УДЕРЖИВАЙТЕ":"МАЯК УСТАНОВЛЕН"):
                (d.worker>=0?"ИДЁТ УСТАНОВКА":localPlaces?"УСТАНОВИТЕ МАЯК":"ЗАЩИТИТЕ ПЛОЩАДКУ");
            text(c,state,x,106,11,MONO,d.isRunning()?AMBER:INK,Paint.Align.CENTER);
            if(d.worker>=0)box(c,x-108,110,x-108+216*d.progress(),113,1.4f,TeamBrand.color(d.operatingTeam()),0);
            return;
        }
        int accent=o.contested?INK:TeamBrand.color(o.holder);
        p.setColor(accent);c.drawCircle(x-105,94,3.8f,p);
        String label=s.phase==Simulation.COUNTDOWN?"ФЛАГ · "+s.flagSeconds+" С":!o.armed()?
            "ФЛАГ ОТКРОЕТСЯ ЧЕРЕЗ "+Math.max(1,(int)Math.ceil(ArenaSystems.ARM_DELAY-o.elapsed())):
            o.contested?"ФЛАГ ОСПАРИВАЮТ":o.holder<0?"ФЛАГ СВОБОДЕН":
            TeamBrand.name(o.holder).toUpperCase(Locale.ROOT)+" ПОДНИМАЮТ ФЛАГ";
        text(c,label,x+1,99,11,MONO,accent,Paint.Align.CENTER);
        box(c,x-108,106,x-4,110,2,0xff493437,0);
        box(c,x+4,106,x+108,110,2,0xff303e50,0);
        if(o.captureA>.001f)box(c,x-108,106,x-108+104*o.captureA,110,2,TeamBrand.RED,0);
        if(o.captureB>.001f)box(c,x+4,106,x+4+104*o.captureB,110,2,TeamBrand.BLUE,0);
    }
    private boolean overObjective(float x,float y){return layout.hit(OBJECTIVE,x,y);}
    private void drawObjectiveHold(Canvas c,Simulation s){
        float x=w*.5f,y=h-127f;
        boolean running=s.device.isRunning(),pressed=objectiveHeld();
        int tone=running?TeamBrand.RED:INK;
        box(c,x-105,y,x+105,y+66,11,pressed?0xf267293d:0xf1172e3b,tone);
        text(c,running?"ОТКЛЮЧИТЬ":"УСТАНОВИТЬ",x,y+23,16,HEAD,tone,Paint.Align.CENTER);
        String hint=s.device.worker==0?
            String.format(Locale.ROOT,"%.1f / %.1f C",s.device.held(),s.device.actionSeconds()):
            running?"УДЕРЖИВАЙТЕ 5,7 С":"УДЕРЖИВАЙТЕ 3 С";
        text(c,hint,x,y+44,11,MONO,INK,Paint.Align.CENTER);
        box(c,x-92,y+53,x+92,y+58,2,0xff374853,0);
        if(s.device.worker==0)box(c,x-92,y+53,x-92+184*s.device.progress(),y+58,2,tone,0);
    }
    private void teamPips(Canvas c,float x,float y,int alive,int size,int color){
        for(int i=0;i<size;i++){p.setColor(i<alive?color:0xff53636a);c.drawRoundRect(x+i*7,y,x+4+i*7,y+6,1.5f,1.5f,p);}
    }
    private static float mapScale(MapData m){return Math.min(109f/m.width,99f/m.height);}
    private float mapLauncherHeight(){
        return Math.max(41f,48f*getResources().getDisplayMetrics().density/scale);
    }
    private void drawMapLauncher(Canvas c,Simulation s,Game.Frame frame){
        float bottom=15f+mapLauncherHeight();
        box(c,15,15,143,bottom,8,0xd913242d,0xff526d75);
        text(c,"КАРТА · УДЕРЖ.",79,15+mapLauncherHeight()*.5f+4f,11,MONO,INK,Paint.Align.CENTER);
        drawZone(c,s,frame,15,bottom+4);
    }
    private void createMapBitmap(MapData m){
        if(smallMap!=null)smallMap.recycle();
        scaleMap=mapScale(m);
        int mw=(int)Math.ceil(m.width*scaleMap),mh=(int)Math.ceil(m.height*scaleMap);
        smallMap=Bitmap.createBitmap(mw,mh,Bitmap.Config.ARGB_8888);
        Canvas b=new Canvas(smallMap);b.drawColor(0xff263a46);
        for(int z=0;z<m.height;z++)for(int x=0;x<m.width;x++){
            char tile=m.tile(x,z);
            if(tile!='#'&&tile!='o'&&(x+z)%2==0)continue;
            int color=tile=='#'?0xff12242e:tile=='o'?0xff78888b:0xff2b404c;
            p.setColor(color);b.drawRect(x*scaleMap,z*scaleMap,(x+1)*scaleMap+.1f,(z+1)*scaleMap+.1f,p);
        }
        bitmapFor=m;
    }
    private void drawMinimap(Canvas c,Simulation s,Game.Frame frame){
        if(bitmapFor!=s.map)createMapBitmap(s.map);
        box(c,15,15,143,53+smallMap.getHeight(),9,0xd913242d,0xff526d75);
        text(c,"КАРТА · УДЕРЖ.",24,34,11,MONO,MUTED,Paint.Align.LEFT);
        p.setColor(0xffffffff);c.drawBitmap(smallMap,xMap,yMap,p);
        mapArt.objective(c,s,xMap,yMap,scaleMap,4.8f);
        int team=s.actors[0].team,focusColor=TeamBrand.color(team),allyColor=MapOverlayArt.allyTint(team);
        for(Simulation.Actor a:s.actors)if(MapOverlayArt.visibleAlly(a,team)){
            boolean local=a.id==0,followed=frame.spectating&&a.id==frame.watchedId;
            p.setColor(local||followed?focusColor:allyColor);
            float x=xMap+a.x*scaleMap,y=yMap+a.z*scaleMap;
            c.drawCircle(x,y,local||followed?3.4f:2.1f,p);
            if(local||followed){
                float yaw=local?s.cameraYaw():frame.watchedYaw;
                line(c,x,y,x+Simulation.sin(yaw)*7,y+Simulation.cos(yaw)*7,1.9f,focusColor);
                if(followed)ring(c,x,y,5.7f,INK,1.15f);
            }
        }
        drawZone(c,s,frame,15,57+smallMap.getHeight());
    }
    private void drawZone(Canvas c,Simulation s,Game.Frame frame,float x,float y){
        if(frame.spectating&&frame.watchedId<0)return;
        String name=s.map.zoneAt(frame.watchedX,frame.watchedZ);
        p.setTypeface(HEAD);p.setTextSize(13);float labelWidth=Math.max(80,p.measureText(name)+20);
        box(c,x,y,x+labelWidth,y+23,4,0xde101e27,0);
        text(c,name,x+10,y+16,13,HEAD,INK,Paint.Align.LEFT);
    }
    private float watchWidth(){return Math.min(w*.24f,Math.max(100f,48*getResources().getDisplayMetrics().density/scale));}
    private float watchHeight(){return Math.min(h*.22f,Math.max(66f,48*getResources().getDisplayMetrics().density/scale));}
    private void drawSpectator(Canvas c,Game.Frame f){
        float cx=w*.5f,base=h-24f;
        box(c,cx-120,base-100,cx+120,base,12,0xf213232b,0xff60887f);
        text(c,"НАБЛЮДЕНИЕ",cx,base-78,12,MONO,TeamBrand.RED,Paint.Align.CENTER);
        if(f.watchedId<0){
            text(c,game.sim.roster.solo?"Вы играли без союзников":"Нет живых союзников",
                cx,base-36,game.sim.roster.solo?15:18,HEAD,INK,Paint.Align.CENTER);
            return;
        }
        text(c,"Союзник "+f.watchedId,cx,base-54,20,HEAD,INK,Paint.Align.CENTER);
        text(c,Arsenal.ALL[f.watchedWeapon].name,cx,base-34,14,HEAD,INK,Paint.Align.CENTER);
        int color=f.watchedHp<30?AMBER:MINT;
        text(c,f.watchNumber+" / "+f.watchCount,cx-88,base-18,13,MONO,MUTED,Paint.Align.LEFT);
        text(c,f.watchedHp+" HP",cx+88,base-18,13,MONO,color,Paint.Align.RIGHT);
        box(c,cx-88,base-11,cx+88,base-7,2,0xff31484e,0);
        box(c,cx-88,base-11,cx-88+176*Simulation.clamp(f.watchedHp/100f,0f,1f),base-7,2,color,0);
        int prev=beginControl(c,PREV);watchButton(c,cx-132,base,-1,f.watchCount>1);c.restoreToCount(prev);
        int next=beginControl(c,NEXT);watchButton(c,cx+132,base,1,f.watchCount>1);c.restoreToCount(next);
    }
    private void watchButton(Canvas c,float inner,float base,int side,boolean enabled){
        float ww=watchWidth(),hh=watchHeight(),x=inner+side*ww*.5f,y=base-hh*.5f;
        int color=enabled?MINT:0xff687981;
        box(c,x-ww*.5f,base-hh,x+ww*.5f,base,10,enabled?0xf21e383d:0xc81c2a32,enabled?0xff60978d:0xff43545d);
        line(c,x-side*3,y-17,x+side*5,y-9,3.1f,color);
        line(c,x+side*5,y-9,x-side*3,y-1,3.1f,color);
        text(c,side<0?"ПРЕД.":"СЛЕД.",x,y+18,12,MONO,color,Paint.Align.CENTER);
    }
    private void drawPause(Canvas c){
        float x=w-40,y=40;
        box(c,x-25,y-24,x+25,y+24,10,0xdf101e27,0xff5c7680);
        line(c,x-4,y-8,x-4,y+8,3.2f,INK);line(c,x+4,y-8,x+4,y+8,3.2f,INK);
    }
    private void drawStatus(Canvas c,Simulation s,boolean alive){
        box(c,18,h-79,161,h-18,9,0xe5101b24,0xff536b73);
        float x=28,y=h-54;
        text(c,"ЗДОРОВЬЕ",x,y,13,HEAD,MUTED,Paint.Align.LEFT);
        text(c,String.valueOf(s.actors[0].hp),x+122,y+5,28,MONO,alive?MINT:AMBER,Paint.Align.RIGHT);
        box(c,x,h-38,x+123,h-29,3,0xff30434a,0);
        if(s.actors[0].hp>0)box(c,x,h-38,x+s.actors[0].hp*1.23f,h-29,3,s.actors[0].hp<30?AMBER:MINT,0);
        if(alive&&game.armorTier()!=RoundArmor.NONE){
            int torso=game.armorTorso(),helmet=game.armorHelmet();
            box(c,x,h-24,x+123,h-8,3,0xe9101c25,0xff516976);
            text(c,"БРОНЯ "+torso+(game.armorTier()==RoundArmor.VEST_HELMET?"  Ш "+helmet:""),
                x+7,h-12,11,MONO,torso>0?0xffaac5dc:MUTED,Paint.Align.LEFT);
        }
        float left=w-178;
        box(c,left,h-70,w-18,h-15,9,0xe5101b24,0xff536b73);
        text(c,game.gun.name.toUpperCase(Locale.ROOT),left+11,h-48,14,HEAD,MUTED,Paint.Align.LEFT);
        String ammo=s.ammo+" / "+s.reserve;
        text(c,ammo,w-29,h-29,24,MONO,s.ammo==0?AMBER:INK,Paint.Align.RIGHT);
        if(s.magTime>0)box(c,left+9,h-73,left+9+(w-27-left)*Simulation.clamp(1-s.magTime/game.gun.reload,0,1),h-69,2,AMBER,0);
        if(game.gun.mode==WeaponRhythm.CHIME||game.gun.mode==WeaponRhythm.PRISM||game.gun.mode==WeaponRhythm.LOOM){
            String mode=game.gun.mode==WeaponRhythm.CHIME?(s.rhythm.charged()?"ЗВОН ГОТОВ":"НАСТРОЙКА"):
                game.gun.mode==WeaponRhythm.PRISM?(aim?"ЛУЧ":"ВЕЕР"):"РАЗГОН "+s.rhythm.spool()+"/5";
            box(c,w-129,h-98,w-18,h-80,4,0xe5101b24,0);
            text(c,mode,w-25,h-85,10,MONO,AMBER,Paint.Align.RIGHT);
        }

        if(s.roundEliminations>0)text(c,"ОЧКИ: "+s.roundEliminations,20,h-93,13,MONO,MUTED,Paint.Align.LEFT);
    }
    private void crosshair(Canvas c,float cx,float cy,Simulation s,Game.Frame frame,float reflex){
        ReticleArt.draw(c,p,cx,cy,w,h,game.settings.fov,frame.zoom,frame.aimBlend,frame.precision,
                frame.reticleX,frame.reticleY,s.hitLife>.02f,reflex);
    }
    private void drawControls(Canvas c,Simulation s,boolean active){
        float x=layout.baseX[MOVE],y=layout.baseY[MOVE];
        int n=beginAt(c,MOVE,moveId>=0?jx:layout.x[MOVE],moveId>=0?jy:layout.y[MOVE]);
        circle(c,x,y,53,0x45102129,0x867caaa8);
        p.setColor(0x437db0aa);c.drawCircle(x,y,40,p);
        circle(c,x+axisX*38,y+axisY*38,22,0x9d18363c,0xcc99d3cb);
        c.restoreToCount(n);n=beginControl(c,FIRE);
        float sx=w-69,sy=h-150;
        circle(c,sx,sy,45,active&&fireHeld()?0xb78a4933:0x9c232c31,AMBER);
        ring(c,sx,sy-5,13,AMBER,1.7f);
        line(c,sx-17,sy-5,sx-4,sy-5,1.8f,AMBER);line(c,sx+4,sy-5,sx+17,sy-5,1.8f,AMBER);
        line(c,sx,sy-22,sx,sy-11,1.8f,AMBER);line(c,sx,sy+1,sx,sy+12,1.8f,AMBER);
        text(c,"ОГОНЬ",sx,sy+30,10,MONO,AMBER,Paint.Align.CENTER);
        c.restoreToCount(n);n=beginControl(c,AIM);
        float ax=w-70,ay=h-250;
        circle(c,ax,ay,31,aim?0xc3387065:0x9c232c31,aim?MINT:0xffb0c6c7);
        ring(c,ax,ay-3,9,aim?MINT:INK,1.5f);
        p.setColor(aim?MINT:INK);c.drawCircle(ax,ay-3,2,p);
        text(c,"ПРИЦЕЛ",ax,ay+20,10,MONO,INK,Paint.Align.CENTER);
        c.restoreToCount(n);n=beginControl(c,RELOAD);
        float rx=w-166,ry=h-151;
        circle(c,rx,ry,30,s.magTime>0?0xc3605040:0x9c232c31,s.magTime>0?AMBER:0xffb0c6c7);
        p.setStyle(Paint.Style.STROKE);p.setColor(INK);p.setStrokeWidth(1.7f);
        c.drawArc(rx-9,ry-13,rx+9,ry+5,-45,302,false,p);p.setStyle(Paint.Style.FILL);
        line(c,rx+8,ry-14,rx+8,ry-6,1.7f,INK);line(c,rx+2,ry-6,rx+8,ry-6,1.7f,INK);
        text(c,"МАГ.",rx,ry+20,10,MONO,INK,Paint.Align.CENTER);c.restoreToCount(n);
        if(lookId>=0){
            int color=(Math.round(90*layout.alpha[LOOK])<<24)|0x00b8e3df;float r=9*layout.factor[LOOK];
            line(c,lx-r,ly,lx-r*.55f,ly,1.3f,color);line(c,lx+r*.55f,ly,lx+r,ly,1.3f,color);
        }
    }
    private void drawHandButton(Canvas c){
        float x=layout.baseX[HAND],y=layout.baseY[HAND];
        box(c,x-31,y-24,x+31,y+24,9,0xdf14232a,0xff638078);
        int side=game.settings.leftWeaponHand?-1:1;
        line(c,x-side*9,y-7,x+side*9,y-7,1.9f,MINT);
        line(c,x+side*9,y-7,x+side*4,y-12,1.9f,MINT);
        line(c,x+side*9,y-7,x+side*4,y-2,1.9f,MINT);
        text(c,side<0?"Л. РУКА":"П. РУКА",x,y+13,11,MONO,INK,Paint.Align.CENTER);
    }
    private void drawPosture(Canvas c,Simulation s,int i){
        int n=beginControl(c,i);float x=layout.baseX[i],y=layout.baseY[i];
        boolean jumping=i==JUMP,lit=jumping?!s.actors[0].grounded:s.actors[0].crouched;
        int col=lit?MINT:INK;
        circle(c,x,y,30,lit?0xc3387065:0xa01e2b30,lit?MINT:0xff9cb7b6);
        if(jumping){
            line(c,x,y+2,x,y-14,2.1f,col);
            line(c,x-6,y-8,x,y-14,2.1f,col);line(c,x,y-14,x+6,y-8,2.1f,col);
            line(c,x-9,y+6,x+9,y+6,1.5f,col);
        }else{
            line(c,x-8,y-15,x+8,y-15,1.5f,col);line(c,x,y-10,x,y+2,2f,col);
            line(c,x-6,y-4,x,y+2,2f,col);line(c,x,y+2,x+6,y-4,2f,col);
        }
        text(c,jumping?"ПРЫЖОК":lit?"ВСТАТЬ":"ПРИСЕСТЬ",x,y+20,9,MONO,col,Paint.Align.CENTER);
        c.restoreToCount(n);
    }
    private void drawQuietModule(Canvas c,QuietModuleState q){
        float x=w-68,y=h-346;int tone=q.busy()?AMBER:q.installed()?MINT:INK;
        circle(c,x,y,32,q.installed()?0xd33a6059:0xcf17272e,tone);
        // A short geometric bar signifies the fictional module, not a diagram of a mechanism.
        box(c,x-13,y-12,x+13,y-5,3,tone,0);
        text(c,q.busy()?(q.transition()==QuietModuleState.ADD?"ВКЛ.":"СНЯТЬ"):q.installed()?"ВКЛ.":"СНЯТ",
            x,y+14,11,MONO,tone,Paint.Align.CENTER);
        if(q.busy())box(c,x-18,y+21,x-18+36*q.progress(),y+24,2,AMBER,0);
        text(c,"ГЛУШ.",x,y+45,10,MONO,tone,Paint.Align.CENTER);
    }
    private void drawOrbs(Canvas c,Simulation s){
        for(int type=0;type<2;type++){
            int nDraw=beginControl(c,type==0?PULSE:MIST);
            float x=w-(type==0?179:250),y=h-251;
            int n=s.arena.stock[type], tone=n>0?(type==0?AMBER:MINT):MUTED;
            circle(c,x,y,29,0xcf14242c,n>0?0xff79a7a4:0xff53636a);
            if(utility.phase==UtilityGesture.HELD&&utility.kind==type)
                ring(c,x,y,32,tone,2.4f);
            GadgetArt.draw(c,weaponPaint,type,x,y-5,11,tone);
            text(c,n==0?"0":Integer.toString(n),x+20,y-12,11,MONO,tone,Paint.Align.CENTER);
            text(c,type==0?"ИМПУЛЬС":"ТУМАН",x,y+19,9,MONO,tone,Paint.Align.CENTER);c.restoreToCount(nDraw);
        }
        if(!layout.moved(PULSE)&&!layout.moved(MIST)&&layout.factor[PULSE]==1&&layout.factor[MIST]==1&&!utility.busy()&&s.arena.playerEffect==null&&s.arena.elapsed()<7f)
            text(c,"УДЕРЖАТЬ И ОТПУСТИТЬ",w-214,h-210,9,MONO,INK,Paint.Align.CENTER);

    }
    private void box(Canvas c,float x,float y,float x2,float y2,float radius,int color,int stroke){
        if(x2<x||y2<y)return;
        p.setStyle(Paint.Style.FILL);p.setColor(color);
        rect.set(x,y,x2,y2);c.drawRoundRect(rect,radius,radius,p);
        if(stroke!=0){p.setColor(stroke);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f);c.drawRoundRect(rect,radius,radius,p);p.setStyle(Paint.Style.FILL);}
    }
    private void circle(Canvas c,float x,float y,float radius,int color,int stroke){
        p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,radius,p);
        if(stroke!=0)ring(c,x,y,radius,stroke,1.55f);
    }
    private void ring(Canvas c,float x,float y,float radius,int color,float thick){
        p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(thick);c.drawCircle(x,y,radius,p);p.setStyle(Paint.Style.FILL);
    }
    private void line(Canvas c,float x,float y,float x2,float y2,float width,int color){
        p.setColor(color);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width);c.drawLine(x,y,x2,y2,p);
    }
    private void text(Canvas c,String s,float x,float y,float size,Typeface type,int color,Paint.Align align){
        p.setStyle(Paint.Style.FILL);p.setTextAlign(align);p.setTypeface(type);p.setTextSize(size);p.setColor(color);c.drawText(s,x,y,p);
    }
    private static int bit(int n){return 1<<n;}
    private int actionAt(float x,float y){
        Simulation sim=game.sim;boolean alive=sim.actors[0].alive(),active=sim.phase==Simulation.ACTIVE;
        int mask=bit(PAUSE)|(sim.phase==Simulation.RESULT?0:bit(MAP));
        if(!fullMap.open()){
            if(!alive&&active)mask|=bit(PREV)|bit(NEXT);
            if(alive){
                mask|=bit(FIRE)|bit(AIM)|bit(RELOAD)|bit(HAND);
                if(game.inBuyPhase())mask|=bit(BUY);
                if(active){
                    mask|=bit(PULSE)|bit(MIST)|bit(JUMP)|bit(CROUCH);
                    if(sim.quietModule.supported())mask|=bit(QUIET);
                    if(sim.mode==MatchMode.DEVICE&&sim.device.canWork(sim.actors[0]))mask|=bit(OBJECTIVE);
                }
            }
        }
        return layout.pick(mask,x,y);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int act=e.getActionMasked();
        if(act==MotionEvent.ACTION_CANCEL||act==MotionEvent.ACTION_OUTSIDE){
            if(fullMap.cancelTouch())mapClosed();
            clearGameplayControls();return true;
        }
        if(act==MotionEvent.ACTION_DOWN&&fullMap.newTouchStream())mapClosed();
        if(lastMini!=game.settings.minimap)measureLayout();
        int i=e.getActionIndex(),id=e.getPointerId(i);
        float x=e.getX(i)/scale,y=e.getY(i)/scale;
        boolean press=act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN;
        boolean up=act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP;
        if(up&&fullMap.releaseTouch(id,act==MotionEvent.ACTION_UP)){mapClosed();}
        if(act==MotionEvent.ACTION_MOVE&&fullMap.touchHeld()&&e.findPointerIndex(fullMap.heldPointer())<0)dismissFullMap();
        if(press){
            int hit=actionAt(x,y);
            if(hit==MAP){
                if(fullMap.holdTouch(id))mapOpened();return true;
            }
            if(hit==PAUSE&&!fullMap.open()){resetControls();game.activity.requestPause();return true;}
            if(!game.sim.actors[0].alive()){
                if((hit==PREV||hit==NEXT)&&game.watchBy(hit==PREV?-1:1))performClick();
                return true;
            }
            if(!fullMap.open()){
                QuietModuleState module=game.sim.quietModule;
                switch(hit){
                    case HAND:hand();return true;
                    case BUY:game.activity.requestShop();return true;
                    case OBJECTIVE:
                        if(!module.busy()&&!utility.busy()&&objectiveId<0){objectiveId=id;aim=tap=reload=false;}return true;
                    case QUIET:game.requestQuietModule();return true;
                    case PULSE:case MIST:
                        int type=hit==PULSE?0:1;
                        if(!module.busy()&&!objectiveHeld()&&game.sim.arena.stock[type]>0)utility.press(type,id,x,y,e.getEventTime());
                        return true;
                    case FIRE:if(!module.busy()&&!utility.busy()&&fireId<0){fireId=id;tap=true;}return true;
                    case AIM:if(!module.busy())aim=!aim;return true;
                    case RELOAD:if(!module.busy()&&!utility.busy())reload=true;return true;
                    case JUMP:jump=true;return true;
                    case CROUCH:crouch=true;return true;
                }
            }
            if(moveId<0&&layout.movementStart(x,y)){
                moveId=id;jx=x;jy=y;axisX=axisY=0;return true;
            }
            if(lookId<0&&layout.hit(LOOK,x,y)){lookId=id;lx=x;ly=y;}
            return true;
        }
        if(act==MotionEvent.ACTION_MOVE){
            for(int j=0;j<e.getPointerCount();j++){
                int k=e.getPointerId(j);float xx=e.getX(j)/scale,yy=e.getY(j)/scale;
                if(k==moveId){
                    float mx=xx-jx,my=yy-jy,d=Math.max(42f*layout.actual[MOVE],(float)Math.hypot(mx,my));
                    axisX=mx/d;axisY=my/d;
                }else if(k==objectiveId){
                    if(!overObjective(xx,yy))objectiveId=-1;
                }else if(utility.owns(k)){
                    dx+=xx-utility.x;dy+=utility.y-yy;utility.x=xx;utility.y=yy;
                }else if(k==lookId){
                    dx+=xx-lx;dy+=ly-yy;lx=xx;ly=yy;
                }
            }
            return true;
        }
        if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP){
            if(id==objectiveId)objectiveId=-1;
            if(utility.owns(id)){
                dx+=x-utility.x;dy+=utility.y-y;utility.release(id,e.getEventTime());
            }
            if(id==moveId){moveId=-1;axisX=axisY=0;}
            if(id==lookId)lookId=-1;
            if(id==fireId)fireId=-1;
            if(act==MotionEvent.ACTION_UP)performClick();
            return true;
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_BACK)return super.onKeyDown(key,e);
        if(key==KeyEvent.KEYCODE_TAB){
            if(e.getRepeatCount()==0&&game.sim.phase!=Simulation.RESULT&&fullMap.holdKey())mapOpened();
            return true;
        }
        if(fullMap.open()){
            if(key==KeyEvent.KEYCODE_ESCAPE){if(e.getRepeatCount()==0)dismissFullMap();return true;}
            boolean moveLook=key==KeyEvent.KEYCODE_W||key==KeyEvent.KEYCODE_S||key==KeyEvent.KEYCODE_A||key==KeyEvent.KEYCODE_D||
                key==KeyEvent.KEYCODE_Q||key==KeyEvent.KEYCODE_E||key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT||
                key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_DPAD_DOWN;
            if(!moveLook||!game.sim.actors[0].alive())return true;
        }
        if(!game.sim.actors[0].alive()){
            switch(key){
                case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_Q:
                    if(e.getRepeatCount()==0)game.watchBy(-1);return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_E:
                    if(e.getRepeatCount()==0)game.watchBy(1);return true;
                case KeyEvent.KEYCODE_ESCAPE:
                    if(e.getRepeatCount()==0){resetControls();game.activity.requestPause();}return true;
                case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_A: case KeyEvent.KEYCODE_D:
                case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_SPACE:
                case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_R: case KeyEvent.KEYCODE_G: case KeyEvent.KEYCODE_H:
                case KeyEvent.KEYCODE_B: case KeyEvent.KEYCODE_M: case KeyEvent.KEYCODE_F:return true;
                default:return super.onKeyDown(key,e);
            }
        }
        switch(key){
            case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_DPAD_UP: keyUp=true;return true;
            case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_DPAD_DOWN: keyDown=true;return true;
            case KeyEvent.KEYCODE_A: keyLeft=true;return true;
            case KeyEvent.KEYCODE_D: keyRight=true;return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_Q: dx-=66;return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_E: dx+=66;return true;
            case KeyEvent.KEYCODE_SPACE: case KeyEvent.KEYCODE_ENTER:
                if(!game.sim.quietModule.busy()&&!utility.busy()&&(keyFire||e.getRepeatCount()==0)){if(!keyFire)tap=true;keyFire=true;}return true;
            case KeyEvent.KEYCODE_J:if(game.sim.phase==Simulation.ACTIVE&&e.getRepeatCount()==0)jump=true;return true;
            case KeyEvent.KEYCODE_C:if(game.sim.phase==Simulation.ACTIVE&&e.getRepeatCount()==0)crouch=true;return true;
            case KeyEvent.KEYCODE_R: if(!game.sim.quietModule.busy()&&!utility.busy())reload=true;return true;
            case KeyEvent.KEYCODE_U:
                if(!utility.busy()&&!game.sim.quietModule.busy()&&game.sim.device.canWork(game.sim.actors[0])){
                    keyObjective=true;aim=tap=reload=false;
                }return true;
            case KeyEvent.KEYCODE_G: if(e.getRepeatCount()==0&&!game.sim.quietModule.busy())utility.tap(ArenaSystems.PULSE,e.getEventTime());return true;
            case KeyEvent.KEYCODE_H: if(e.getRepeatCount()==0&&!game.sim.quietModule.busy())utility.tap(ArenaSystems.MIST,e.getEventTime());return true;
            case KeyEvent.KEYCODE_B: if(e.getRepeatCount()==0&&game.inBuyPhase())game.activity.requestShop();return true;
            case KeyEvent.KEYCODE_M:
                if(e.getRepeatCount()==0)game.requestQuietModule();return true;
            case KeyEvent.KEYCODE_F:
                if(e.getRepeatCount()==0&&!game.sim.quietModule.busy())aim=!aim;return true;
            case KeyEvent.KEYCODE_ESCAPE:
                if(e.getRepeatCount()==0){resetControls();game.activity.requestPause();}return true;
            default:return super.onKeyDown(key,e);
        }
    }
    @Override public boolean onKeyUp(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_BACK)return super.onKeyUp(key,e);
        if(key==KeyEvent.KEYCODE_TAB){if(fullMap.releaseKey())mapClosed();return true;}
        switch(key){
            case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_DPAD_UP:keyUp=false;return true;
            case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_DPAD_DOWN:keyDown=false;return true;
            case KeyEvent.KEYCODE_A:keyLeft=false;return true;
            case KeyEvent.KEYCODE_D:keyRight=false;return true;
            case KeyEvent.KEYCODE_SPACE:case KeyEvent.KEYCODE_ENTER:keyFire=false;return true;
            case KeyEvent.KEYCODE_U:keyObjective=false;return true;
            default:return super.onKeyUp(key,e);
        }
    }
}

