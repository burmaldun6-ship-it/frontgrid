package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static android.view.MotionEvent.*;
import static com.dotstudio.frontgrid.TouchLayout.*;

public final class FullMapInputAndVisualTest {
    private static final int WIDTH=1024,HEIGHT=462;
    private static final float S=scale(WIDTH,HEIGHT),W=WIDTH/S,H=HEIGHT/S;
    private static final int FIELD=0xff0c171e,SHOW_MAP=0x010f1005,HIDE_MAP=0x010f1006;
    private static final int WATCH_NEXT=0x010f1004;
    private static final KeyEvent KEY=new KeyEvent(0);
    private static int assertions;
    private static float scale(int w,int h){return Math.max(.42f,Math.min(w/954f,h/502f));}
    private static void check(boolean b,String why){assertions++;if(!b)throw new AssertionError(why);}
    private static GameHud hud(Game g){
        GameHud v=new GameHud(g.context,g);v.onSizeChanged(WIDTH,HEIGHT,0,0);return v;
    }
    private static void touch(GameHud v,int action,int index,float... points){
        for(int i=1;i<points.length;i+=3){points[i]*=S;points[i+1]*=S;}
        check(v.onTouchEvent(new MotionEvent(action,index,points)),"touch was not consumed: "+action);
    }
    private static BufferedImage draw(GameHud v,int w,int h){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(0x926749));g.fillRect(0,0,w,h);g.dispose();
        Canvas c=new Canvas(im);v.onDraw(c);c.dispose();return im;
    }
    private static boolean open(GameHud v){return draw(v,WIDTH,HEIGHT).getRGB(MapOverlayArt.panelLeft(WIDTH)+2,2)==FIELD;}
    private static void quiet(GameHud v){
        check(v.dx==0&&v.dy==0&&v.str()==0&&v.walk()==0&&!v.fireHeld()&&!v.tap&&!v.reload&&!v.aim&&!v.utility.busy(),
            "old input escaped modal ownership");
    }
    private static AccessibilityNodeInfo actions(GameHud h){
        AccessibilityNodeInfo a=new AccessibilityNodeInfo();h.onInitializeAccessibilityNodeInfo(a);return a;
    }
    private static boolean has(AccessibilityNodeInfo a,int id){for(AccessibilityNodeInfo.AccessibilityAction x:a.actions)if(x.id==id)return true;return false;}
    private static boolean equal(BufferedImage a,BufferedImage b){
        return equalAt(a,b,0,0,a.getWidth(),a.getHeight());
    }
    private static boolean equalAt(BufferedImage a,BufferedImage b,int x,int y,int w,int h){
        return java.util.Arrays.equals(a.getRGB(x,y,w,h,null,0,w),b.getRGB(x,y,w,h,null,0,w));
    }

    private static void testTouch()throws Exception{
        Game g=new Game(MapData.ALL[0],MatchMode.FLAG);
        GameHud v=hud(g);TouchLayout buttons=ui(v);
        check(!open(v),"map initial state");
        touch(v,ACTION_DOWN,0,3,102,H-151);
        touch(v,ACTION_POINTER_DOWN,1,3,102,H-151,5,W*.58f,H*.55f);
        touch(v,ACTION_MOVE,0,3,119,H-205,5,W*.60f,H*.49f);
        check(v.walk()>.4&&Math.abs(v.dx)>1&&Math.abs(v.dy)>1,"test did not seed actual move and look");
        touch(v,ACTION_POINTER_DOWN,2,3,119,H-205,5,W*.60f,H*.49f,6,buttons.x[PULSE],buttons.y[PULSE]);
        check(v.utility.busy(),"test did not hold utility");
        g.sim.rhythm.after(WeaponRhythm.PAIR,.3f,3);
        check(g.sim.rhythm.wants(WeaponRhythm.PAIR,false,false,false),"need an already queued pair echo");
        touch(v,ACTION_POINTER_DOWN,3,3,119,H-205,5,W*.60f,H*.49f,6,buttons.x[PULSE],buttons.y[PULSE],11,45,56);
        check(open(v),"press inside mini map must immediately unfold it");
        check(v.walk()>.4&&!v.utility.busy()&&!v.fireHeld(),"opening lost the stick or retained the utility");
        check(!g.sim.rhythm.wants(WeaponRhythm.PAIR,false,false,false),"queued pair echo was not cleared");
        v.dx=v.dy=0;
        float px=g.sim.actors[0].x,pz=g.sim.actors[0].z,yaw=g.sim.cameraYaw();
        int ammo=g.sim.ammo,stock=g.sim.arena.stock[0];
        touch(v,ACTION_MOVE,0,3,150,H-235,5,W*.69f,H*.61f,6,W-92,H-320,11,W*.75f,H*.62f);
        check(v.walk()>.5f&&v.dx>30&&v.dy<0,"joystick and look must stay live with map held");
        for(int i=0;i<5;i++){
            g.sim.step(.02f,v.str(),v.walk(),i==0?v.dx*.19f:0,i==0?v.dy*.19f:0,v.fireHeld(),v.tap,v.reload,v.aim);
            check(v.utility.advance(.02f)<0,"a canceled utility still launched");
        }
        check(Math.hypot(g.sim.actors[0].x-px,g.sim.actors[0].z-pz)>.02&&Math.abs(g.sim.cameraYaw()-yaw)>1,
            "actual actor did not change position and heading under map");
        check(g.sim.ammo==ammo&&g.sim.arena.stock[0]==stock,"combat action leaked under map");
        touch(v,ACTION_POINTER_UP,2,3,150,H-235,5,W*.69f,H*.61f,6,W-92,H-320,11,W*.75f,H*.62f);
        check(open(v),"release of unrelated pointer closed map");
        touch(v,ACTION_POINTER_UP,2,3,150,H-235,5,W*.69f,H*.61f,11,W*.75f,H*.62f);
        check(!open(v)&&v.walk()>.4,"owner release affected movement or failed to close");
        v.dx=v.dy=0;
        touch(v,ACTION_MOVE,0,3,151,H-239,5,W*.71f,H*.59f);
        check(v.dx>0&&v.dy>0&&v.walk()>.4,"release damaged an existing camera pointer");
        touch(v,ACTION_POINTER_UP,1,3,151,H-239,5,W*.71f,H*.59f);
        touch(v,ACTION_UP,0,3,151,H-239);
        check(v.walk()==0&&!v.fireHeld(),"stick remained down after its own release");

        // Now start movement and look AFTER the first map finger. Release keys in a different order.
        touch(v,ACTION_DOWN,0,11,45,56);
        touch(v,ACTION_POINTER_DOWN,1,11,45,56,4,105,H-151);
        touch(v,ACTION_POINTER_DOWN,2,11,45,56,4,105,H-151,2,W*.8f,90);
        v.dx=v.dy=0;
        touch(v,ACTION_MOVE,0,11,W-69,H-150,4,115,H-230,2,W*.89f,120);
        check(open(v)&&v.walk()>.4&&v.dx>30&&!v.tap,"map-first tri-touch did not move/turn in parallel");
        touch(v,ACTION_POINTER_UP,1,11,W-69,H-150,4,115,H-230,2,W*.89f,120);
        check(open(v)&&v.walk()==0,"movement release did not leave map held");
        v.dx=v.dy=0;
        touch(v,ACTION_MOVE,0,11,W-69,H-150,2,W*.91f,104);
        check(v.dx>0&&v.dy>0,"camera release ownership");
        touch(v,ACTION_POINTER_UP,0,11,W-69,H-150,2,W*.91f,104);
        check(!open(v)&&!v.tap&&!v.fireHeld(),"map finger fired when released over fire");
        touch(v,ACTION_UP,0,2,W*.91f,104);
        touch(v,ACTION_DOWN,0,2,W-69,H-150);check(v.tap&&v.fireHeld(),"fresh fire broken");
        touch(v,ACTION_UP,0,2,W-69,H-150);v.resetControls();
        touch(v,ACTION_DOWN,0,5,45,56);touch(v,ACTION_CANCEL,0);check(!open(v),"CANCEL did not close");
        touch(v,ACTION_DOWN,0,5,45,56);touch(v,ACTION_MOVE,0,7,400,H*.9f);check(!open(v),"missing pointer didn't close");
        touch(v,ACTION_DOWN,0,5,45,56);
        check(v.dismissFullMap(),"Back hook did not handle open map");
        touch(v,ACTION_MOVE,0,5,W-69,H-150);
        check(!open(v)&&!v.tap&&!v.fireHeld(),"dismissed map finger converted into gameplay");
        touch(v,ACTION_UP,0,5,W-69,H-150);
        touch(v,ACTION_DOWN,0,9,W-40,40);check(g.activity.pauses==1,"pause no longer works after consumed Back");
        touch(v,ACTION_DOWN,0,5,45,56);v.onSizeChanged(WIDTH-1,HEIGHT,WIDTH,HEIGHT);
        check(!open(v),"resize kept a stale hold");v.onSizeChanged(WIDTH,HEIGHT,WIDTH-1,HEIGHT);
        touch(v,ACTION_DOWN,0,5,45,56);v.onWindowFocusChanged(false);check(!open(v),"loss of window focus left a stale hold");
        touch(v,ACTION_DOWN,0,5,45,56);v.onDetachedFromWindow();check(!open(v),"detach left a stale hold");
        touch(v,ACTION_DOWN,0,5,45,56);v.resetControls();check(!open(v),"pause/death reset left a stale hold");
        touch(v,ACTION_DOWN,0,5,45,56);touch(v,ACTION_OUTSIDE,0);check(!open(v),"outside input left a stale hold");
        touch(v,ACTION_DOWN,0,5,143.5f,45);check(!open(v),"invisible oversize hitbox");touch(v,ACTION_UP,0,5,143.5f,45);
        g.settings.minimap=false;
        touch(v,ACTION_DOWN,0,5,42,37);check(open(v),"compact launcher cannot be used with minimap off");
        touch(v,ACTION_UP,0,5,42,37);check(!open(v),"fallback release did not close");
        touch(v,ACTION_DOWN,0,5,42,100);check(!open(v),"minimap off still has the old map hit area");touch(v,ACTION_UP,0,5,42,100);
        v.onKeyDown(KeyEvent.KEYCODE_W,KEY);v.onKeyDown(KeyEvent.KEYCODE_TAB,KEY);
        check(open(v)&&v.walk()>.9,"keyboard map canceled movement");
        v.onKeyDown(KeyEvent.KEYCODE_E,KEY);check(v.dx>0,"keyboard look blocked");
        v.onKeyDown(KeyEvent.KEYCODE_SPACE,KEY);check(!v.fireHeld()&&!v.tap,"keyboard combat leaked");
        v.onKeyUp(KeyEvent.KEYCODE_W,KEY);check(v.walk()==0,"keyboard movement stuck under map");
        v.onKeyUp(KeyEvent.KEYCODE_TAB,KEY);check(!open(v),"keyboard release failed");
        v.onKeyDown(KeyEvent.KEYCODE_TAB,KEY);v.onKeyDown(KeyEvent.KEYCODE_ESCAPE,KEY);
        v.onKeyDown(KeyEvent.KEYCODE_TAB,new KeyEvent(1));check(!open(v),"Escape / key repeat reopened map");
        check(has(actions(v),SHOW_MAP),"assistive entry action missing");
        check(v.performAccessibilityAction(SHOW_MAP,null)&&open(v),"assistive entry failed");
        check(has(actions(v),HIDE_MAP)&&!has(actions(v),SHOW_MAP),"assistive action state is misleading");
        check(v.performAccessibilityAction(HIDE_MAP,null)&&!open(v),"assistive close failed");
        check(!v.getContentDescription().toString().startsWith("Большая карта"),"regular accessibility description didn't restore");
        g.sim.actors[0].hp=0;
        check(g.frame().watchCount>1,"need two living teammates for spectator check");
        touch(v,ACTION_DOWN,0,5,42,37);check(open(v),"spectator could not hold map");
        check(!has(actions(v),WATCH_NEXT)&&!v.performAccessibilityAction(WATCH_NEXT,null),"spectator action leaked through map");
        touch(v,ACTION_POINTER_DOWN,1,5,42,37,8,W*.5f+175,H-49);touch(v,ACTION_POINTER_UP,1,5,42,37,8,W*.5f+175,H-49);
        check(g.watchSwitches==0,"observer switched behind map");
        touch(v,ACTION_UP,0,5,42,37);touch(v,ACTION_DOWN,0,8,W*.5f+175,H-49);
        check(g.watchSwitches==1&&!open(v),"observer switch broken after release");
    }

    private static void testIntegratedObjective()throws Exception{
        java.lang.reflect.Method held;
        try{held=GameHud.class.getDeclaredMethod("objectiveHeld");}
        catch(NoSuchMethodException absent){
            System.out.println("Combined Device HUD not installed here; re-run on the integrated tree for the device/input test.");
            return;
        }
        Game g=new Game(MapData.ALL[0],MatchMode.DEVICE);
        GameHud v=hud(g);
        g.sim.actors[0].x=g.sim.arena.relayX;g.sim.actors[0].z=g.sim.arena.relayZ;
        check(g.sim.device.canWork(g.sim.actors[0]),"test must be inside device interaction");
        touch(v,ACTION_DOWN,0,3,ui(v).x[OBJECTIVE],ui(v).y[OBJECTIVE]);
        check((Boolean)held.invoke(v),"test failed to own the device touch");
        for(int i=0;i<15;i++)g.sim.step(.02f,0,0,0,0,false,false,false,false,(Boolean)held.invoke(v));
        check(g.sim.device.progress()>.03f,"test didn't start actual objective progress");
        touch(v,ACTION_POINTER_DOWN,1,3,ui(v).x[OBJECTIVE],ui(v).y[OBJECTIVE],5,45,38);
        check(open(v)&&!(Boolean)held.invoke(v),"objective input was retained upon map takeover");
        g.sim.step(.02f,0,0,0,0,false,false,false,false,(Boolean)held.invoke(v));
        check(g.sim.device.state==ArcadeDevice.READY&&g.sim.device.progress()==0,"device advanced under the full map");
        touch(v,ACTION_POINTER_UP,1,3,ui(v).x[OBJECTIVE],ui(v).y[OBJECTIVE],5,45,38);
        check(!open(v)&&!(Boolean)held.invoke(v),"retained objective resumed after map release");
        touch(v,ACTION_UP,0,3,ui(v).x[OBJECTIVE],ui(v).y[OBJECTIVE]);
        touch(v,ACTION_DOWN,0,3,ui(v).x[OBJECTIVE],ui(v).y[OBJECTIVE]);
        check((Boolean)held.invoke(v),"fresh device touch cannot function after release");
        touch(v,ACTION_CANCEL,0);
        check(!(Boolean)held.invoke(v),"device owner stuck on CANCEL");
        v.onKeyDown(KeyEvent.KEYCODE_U,KEY);
        check((Boolean)held.invoke(v),"device keyboard interaction did not start");
        v.onKeyDown(KeyEvent.KEYCODE_TAB,KEY);
        check(open(v)&&!(Boolean)held.invoke(v),"keyboard-held device interaction leaked into map");
        v.onKeyUp(KeyEvent.KEYCODE_TAB,KEY);
        check(!open(v)&&!(Boolean)held.invoke(v),"device resumed after keyboard map close");
    }

    private static BufferedImage full(Game g,Path out,String name,int width,int height)throws Exception{
        GameHud v=hud(g);v.onSizeChanged(width,height,WIDTH,HEIGHT);
        float s=scale(width,height);
        BufferedImage normal=draw(v,width,height);
        check(v.onTouchEvent(new MotionEvent(ACTION_DOWN,0,1,45*s,38*s)),"map capture touch");
        BufferedImage im=draw(v,width,height);
        int left=MapOverlayArt.panelLeft(width),right=MapOverlayArt.panelRight(width);
        check(im.getRGB(left+2,2)==FIELD&&im.getRGB(right-3,height-3)==FIELD,"opaque central field missing");
        check(equalAt(normal,im,0,0,left,height)&&equalAt(normal,im,right,0,width-right,height),"map overwrote live side pixels");
        if(out!=null)ImageIO.write(im,"png",out.resolve(name+".png").toFile());
        return im;
    }
    private static void testVisual(Path out)throws Exception{
        Files.createDirectories(out);
        int layouts=0;
        for(int n=0;n<MapData.ALL.length;n++){
            MapData map=MapData.ALL[n];
            for(int[] size:new int[][]{{1024,462},{640,360},{1380,440},{390,600}}){
                float scale=scale(size[0],size[1]),w=size[0]/scale,h=size[1]/scale;
                MapOverlayArt.Fit f=new MapOverlayArt.Fit();f.set(MapOverlayArt.panelRight(w)-MapOverlayArt.panelLeft(w),h,map.width,map.height);
                check(Math.abs((f.right-f.left)/(f.bottom-f.top)-(float)map.width/map.height)<1e-5,
                            "viewport distorted map");
                check(f.top>0&&f.left>0&&f.right<w&&f.bottom<h,"fit clipped map");
                layouts++;
            }
            Game g=new Game(map,MatchMode.FLAG);
            BufferedImage first=full(g,out,"map-"+n+"-flag",WIDTH,HEIGHT);
            for(Simulation.Actor a:g.sim.actors)if(a.team!=g.sim.actors[0].team){a.x=map.relayX+.5f;a.z=map.relayZ+.5f;a.hp=50;}
            check(equal(first,full(g,null,"",WIDTH,HEIGHT)),"editing enemy positions changed map pixels");
            g.sim.arena.holder=1;
            check(MapOverlayArt.objectiveTint(g.sim)==TeamBrand.BLUE,"controlling team color wrong");
            g.sim.actors[0].hp=0;
            g.camera.update(0);
            Game.Frame f=g.frame();
            check(f.spectating&&f.watchedId>0&&f.watchCount>1,"fixture observer setup");
            BufferedImage watcher=full(g,out,"map-"+n+"-observer",WIDTH,HEIGHT);
            check(g.watchBy(1)&&!equal(watcher,full(g,null,"",WIDTH,HEIGHT)),"changing watch target made no visual change");
            Game dm=new Game(map,MatchMode.DEATHMATCH),device=new Game(map,MatchMode.DEVICE);
            BufferedImage dmImg=full(dm,out,"map-"+n+"-deathmatch",WIDTH,HEIGHT);
            BufferedImage devImg=full(device,out,"map-"+n+"-device-ready",WIDTH,HEIGHT);
            MapOverlayArt.Fit fit=new MapOverlayArt.Fit();fit.set(MapOverlayArt.panelRight(WIDTH)-MapOverlayArt.panelLeft(WIDTH),HEIGHT,map.width,map.height,S);
            int x=MapOverlayArt.panelLeft(WIDTH)+Math.round(fit.x(g.sim.arena.relayX)),y=Math.round(fit.y(g.sim.arena.relayZ));
            check(!MapOverlayArt.hasObjective(dm.sim)&&!equalAt(first,dmImg,x-9,y-9,19,19)
                &&!equalAt(devImg,dmImg,x-9,y-9,19,19),"mode-specific markers absent");
            device.sim.device.state=ArcadeDevice.ACTIVE;
            BufferedImage active=full(device,out,"map-"+n+"-device-active",WIDTH,HEIGHT);
            check(!equalAt(devImg,active,x-9,y-9,19,19),"device state color didn't change");
            full(device,out,"map-"+n+"-compact",640,360);
        }
        System.out.printf("Full-map rendered from all %d production terrains, four viewport shapes each, three modes, local + switched spectator; moving all opponent actors rendered byte-identical map pixels.%n",MapData.ALL.length);
    }

    private static TouchLayout ui(GameHud v)throws Exception{
        java.lang.reflect.Field f=GameHud.class.getDeclaredField("layout");f.setAccessible(true);return (TouchLayout)f.get(v);
    }
    private static void press(GameHud h,TouchLayout l,int i,int finger){
        touch(h,ACTION_DOWN,0,finger,l.x[i],l.y[i]);touch(h,ACTION_UP,0,finger,l.x[i],l.y[i]);
    }
    private static void close(float a,float b,float tolerance,String why){check(Math.abs(a-b)<=tolerance,why+" "+a+" != "+b);}
    private static void testLayout(Path out)throws Exception{
        Game g=new Game(MapData.ALL[0],MatchMode.DEVICE);GameHud v=hud(g);TouchLayout live=ui(v);
        float[] defaultX=live.x.clone(),defaultY=live.y.clone();
        check(NAMES.length==COUNT&&COUNT==17,"incomplete catalog");
        BufferedImage normal=draw(v,WIDTH,HEIGHT);
        press(v,live,HAND,9);
        check(g.settings.leftWeaponHand&&new Settings(g.context).leftWeaponHand,"hand did not persist via native preference API");
        BufferedImage left=draw(v,WIDTH,HEIGHT);
        check(!equalAt(normal,left,WIDTH/4,HEIGHT/2,WIDTH/2,HEIGHT/2),"hand tap did not change actual held model");
        press(v,live,HAND,9);check(!g.settings.leftWeaponHand&&!new Settings(g.context).leftWeaponHand,"hand cannot switch back");
        check(equal(normal,draw(v,WIDTH,HEIGHT)),"hand toggle round trip changed layout");
        press(v,live,JUMP,1);check(v.jump&&!v.crouch,"jump action misrouted");v.resetControls();
        press(v,live,CROUCH,1);check(v.crouch&&!v.jump,"crouch action misrouted");v.resetControls();
        g.sim.phase=Simulation.COUNTDOWN;
        press(v,live,JUMP,1);press(v,live,CROUCH,1);check(!v.jump&&!v.crouch,"posture action during prep");
        g.sim.phase=Simulation.ACTIVE;
        // The editor writes an isolated draft. Nothing changes until Save; reloading the same
        // prefs is the real in-match Editor -> GameHud path, not mutation of private hitboxes.
        TouchLayout draft=new TouchLayout(g.context);draft.frame(W,H,0,0,0,0,live.halfY[MAP]*2,100,66,48/S);
        draft.move(FIRE,W*.22f,H*.32f);draft.size(FIRE,160);draft.opacity(FIRE,33);
        draft.move(MOVE,W*.80f,H*.75f);draft.move(MAP,W*.19f,H*.20f);
        draft.move(LOOK,W*.34f,H*.5f);draft.size(LOOK,70);draft.opacity(LOOK,25);
        draft.move(HAND,W*.18f,H*.73f);draft.size(HAND,67);draft.opacity(HAND,20);
        for(int i=0;i<COUNT;i++){close(live.x[i],defaultX[i],.001f,"draft leaked live position");close(live.y[i],defaultY[i],.001f,"draft leaked live position");}
        draft.store();v.reloadLayout();
        for(int i=0;i<COUNT;i++){
            close(live.x[i],draft.x[i],.012f,"position readback "+NAMES[i]);close(live.y[i],draft.y[i],.012f,"position readback");
            close(live.factor[i],draft.factor[i],.001f,"scale readback");close(live.alpha[i],draft.alpha[i],.001f,"opacity readback");
        }
        check(!live.hit(FIRE,defaultX[FIRE],defaultY[FIRE]),"old fire hitbox left behind");
        float fx=live.x[FIRE],fy=live.y[FIRE];
        check(live.hit(FIRE,fx+72,fy)&&!live.hit(FIRE,fx+88,fy),"custom size did not scale hitbox");
        touch(v,ACTION_DOWN,0,2,fx+69,fy);check(v.tap&&v.fireHeld(),"enlarged custom fire ring untouchable");touch(v,ACTION_UP,0,2,fx+69,fy);v.resetControls();
        touch(v,ACTION_DOWN,0,2,defaultX[FIRE],defaultY[FIRE]);check(!v.tap&&!v.fireHeld(),"old fire location still responds");
        touch(v,ACTION_UP,0,2,defaultX[FIRE],defaultY[FIRE]);v.resetControls();
        press(v,live,HAND,5);check(g.settings.leftWeaponHand,"moved hand not reachable");press(v,live,HAND,5);
        // Verify opacity only changes drawing (not ownership) and same numerical scale controls visible art.
        BufferedImage faded=draw(v,WIDTH,HEIGHT);ImageIO.write(faded,"png",out.resolve("layout-custom.png").toFile());
        draft.opacity(FIRE,100);draft.store();v.reloadLayout();BufferedImage solid=draw(v,WIDTH,HEIGHT);
        int sx=Math.round(fx*S),sy=Math.round(fy*S);
        check(!equalAt(faded,solid,sx-30,sy-30,61,61),"custom opacity has no rendered effect");
        check(equalAt(faded,solid,WIDTH-130,0,130,HEIGHT),"opacity affected other elements");
        int held=17,stick=8,look=4;
        float mapX=live.x[MAP],mapY=live.y[MAP],ax=live.x[MOVE],ay=live.y[MOVE];
        float cameraX=W*.44f,cameraY=H*.65f;
        check(live.hit(LOOK,cameraX,cameraY),"test look anchor");
        touch(v,ACTION_DOWN,0,held,mapX,mapY);check(open(v),"moved map did not open");
        touch(v,ACTION_POINTER_DOWN,1,held,mapX,mapY,stick,ax,ay);
        touch(v,ACTION_POINTER_DOWN,2,held,mapX,mapY,stick,ax,ay,look,cameraX,cameraY);
        v.dx=v.dy=0;
        touch(v,ACTION_MOVE,0,held,mapX+30,mapY+10,stick,ax,ay-50,look,cameraX-62,cameraY+19);
        check(open(v)&&v.walk()>.7&&v.dx< -40&&v.dy<0,"custom layout map/joystick/left-side camera tri-touch");
        touch(v,ACTION_POINTER_UP,0,held,mapX+30,mapY+10,stick,ax,ay-50,look,cameraX-62,cameraY+19);
        check(!open(v)&&v.walk()>.7,"releasing custom map canceled custom joystick");
        touch(v,ACTION_POINTER_UP,0,stick,ax,ay-50,look,cameraX-62,cameraY+19);touch(v,ACTION_UP,0,look,cameraX-62,cameraY+19);
        v.resetControls();
        // Keep the entire footprint inside an inset viewport even with bad placement or a
        // different ratio. Test regular controls, contextual rectangles, the map and look region.
        for(int[] dim:new int[][]{{1110,502},{954,540},{1600,506},{760,620}}){
            draft.frame(dim[0],dim[1],42,5,51,13,134,116,69);
            for(int i=0;i<COUNT;i++){
                draft.size(i,170);draft.move(i,i%2==0?-8000:8000,i%3==0?-8000:8000);
                float rx=draft.halfX[i]*draft.actual[i],ry=draft.halfY[i]*draft.actual[i];
                check(draft.x[i]-rx>=draft.left-.01&&draft.x[i]+rx<=draft.right+.01&&draft.y[i]-ry>=draft.top-.01&&draft.y[i]+ry<=draft.bottom+.01,
                    "inset clipping "+NAMES[i]+" "+dim[0]);
                check(draft.hit(i,draft.x[i],draft.y[i]),"clamped centre unreachable "+NAMES[i]);
            }
        }
        // Per-control reset and global reset preserve independently chosen weapon hand.
        g.settings.leftWeaponHand=true;g.settings.save();
        draft.reset(FIRE);check(draft.factor[FIRE]==1&&draft.alpha[FIRE]==1&&!draft.moved(FIRE)&&draft.moved(HAND),"single reset affected neighbors");
        draft.resetAll();draft.store();v.reloadLayout();GameHud reopened=hud(g);TouchLayout fresh=ui(reopened);
        for(int i=0;i<COUNT;i++){close(fresh.x[i],defaultX[i],.01f,"reset/relaunch x");close(fresh.y[i],defaultY[i],.01f,"reset/relaunch y");
            check(fresh.factor[i]==1&&fresh.alpha[i]==1&&!fresh.moved(i),"reset incomplete");}
        check(g.settings.leftWeaponHand&&new Settings(g.context).leftWeaponHand,"layout reset overwrote hand");
        // Apply actual WindowInsets through the HUD callback (here backed by host Android adapters).
        reopened.onApplyWindowInsets(new android.view.WindowInsets(71,12,39,23));
        for(int i=0;i<COUNT;i++)check(fresh.x[i]-fresh.halfX[i]*fresh.actual[i]>=71/S-1&&fresh.y[i]-fresh.halfY[i]*fresh.actual[i]>=12/S-1,
            "HUD ignored insets "+NAMES[i]);
        System.out.println("17 editable controls. Saved geometry, size, opacity, hit testing, right-side stick + left-side look, hand persistence, reset, four inset/aspect layouts verified.");
    }
    private static void testLookWidth()throws Exception{
        Context c=new Context();TouchLayout l=new TouchLayout(c);
        for(int[] d:new int[][]{{1110,502,0,0,0,0},{954,540,53,4,36,19},{760,620,27,12,25,11}}){
            l.resetAll();l.frame(d[0],d[1],d[2],d[3],d[4],d[5],134,100,66);
            float[] baseX=l.x.clone(),baseY=l.y.clone(),baseScale=l.actual.clone();
            float rw=l.right-l.left,rh=l.bottom-l.top;
            for(int pct:new int[]{60,80,100,120,140,160,169,170,100,60}){
                l.size(LOOK,pct);
                float rx=l.halfX[LOOK]*l.actual[LOOK],ry=l.halfY[LOOK]*l.actual[LOOK];
                close(rx,pct<=100?rw*.34f*pct/100:rw*(.34f+.16f*(pct-100)/70f),.002f,"look width should continue growing above 100%");
                close(ry,Math.min(rh*.5f,rh*.5f*pct/100),.002f,"look height must not exceed the safe viewport");
                check(l.x[LOOK]-rx>=l.left-.001f&&l.x[LOOK]+rx<=l.right+.001f&&l.y[LOOK]-ry>=l.top-.001f&&l.y[LOOK]+ry<=l.bottom+.001f,
                      "scaled look zone crosses safe bounds");
                for(int i=0;i<COUNT;i++)if(i!=LOOK){
                    check(l.x[i]==baseX[i]&&l.y[i]==baseY[i]&&l.actual[i]==baseScale[i],"look scaling modified another control");
                }
            }
        }
        Game g=new Game(MapData.ALL[0],MatchMode.FLAG);
        GameHud v=hud(g);TouchLayout live=ui(v);TouchLayout draft=new TouchLayout(g.context);
        draft.frame(W,H,0,0,0,0,live.halfY[MAP]*2,100,66,48/S);draft.size(LOOK,170);draft.store();v.reloadLayout();
        // Left edge is now a valid camera start outside the other controls.
        touch(v,ACTION_DOWN,0,7,28,H*.37f);touch(v,ACTION_MOVE,0,7,64,H*.40f);
        check(v.dx>30&&v.dy<0,"max size label but no input at expanded left edge");
        touch(v,ACTION_UP,0,7,64,H*.40f);v.resetControls();
        touch(v,ACTION_DOWN,0,4,live.x[MOVE],live.y[MOVE]);
        touch(v,ACTION_MOVE,0,4,live.x[MOVE],live.y[MOVE]-59);
        check(v.walk()>.9f&&v.dx==0,"full-width look stole the joystick");
        touch(v,ACTION_POINTER_DOWN,1,4,live.x[MOVE],live.y[MOVE]-59,6,live.x[FIRE],live.y[FIRE]);
        check(v.tap&&v.fireHeld(),"full-width look stole the fire button");touch(v,ACTION_CANCEL,0);
        System.out.println("LOOK 60..170%: width continues growing beyond 100%, height clamped independently; all non-look defaults unchanged.");
    }
    private static void testNativeInsetRegression()throws Exception{
        Game g=new Game(MapData.ALL[0],MatchMode.FLAG);GameHud v=hud(g);TouchLayout l=ui(v);
        float[] xs=l.x.clone(),ys=l.y.clone();BufferedImage clean=draw(v,WIDTH,HEIGHT);
        android.view.WindowInsets raw=new android.view.WindowInsets(0,0,68,0);
        android.os.Build.VERSION.SDK_INT=24;
        v.setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|android.view.View.SYSTEM_UI_FLAG_FULLSCREEN);
        v.onApplyWindowInsets(raw);
        for(int i=0;i<COUNT;i++){close(l.x[i],xs[i],.001f,"hidden API24 stable inset moved "+NAMES[i]);close(l.y[i],ys[i],.001f,"phantom vertical inset");}
        check(equal(clean,draw(v,WIDTH,HEIGHT)),"hidden stable bar changed visible pixels");
        check(l.x[HAND]<l.x[PAUSE]&&l.x[RELOAD]<l.x[FIRE]&&l.x[MIST]<W*.30f&&l.x[PULSE]<W*.30f,
            "helpers above, movement utilities on left and fire cluster on right");
        press(v,l,PAUSE,3);check(g.activity.pauses==1,"pause no longer reachable on immersive API24");
        press(v,l,HAND,3);check(g.settings.leftWeaponHand,"hand and pause still overlap");
        // A visible navbar or an actual display cutout must shift every default right anchor
        // together by the true obstruction, while leaving its neighbour spacing intact.
        for(int pad:new int[]{40,68,90})for(int mode=0;mode<3;mode++){
            if(mode==0){android.os.Build.VERSION.SDK_INT=24;v.setSystemUiVisibility(0);v.onApplyWindowInsets(new android.view.WindowInsets(0,0,pad,0));}
            if(mode==1){android.os.Build.VERSION.SDK_INT=28;v.setSystemUiVisibility(6);
                v.onApplyWindowInsets(new android.view.WindowInsets(0,0,110,0).withCutout(0,0,pad,0));}
            if(mode==2){android.os.Build.VERSION.SDK_INT=30;v.setSystemUiVisibility(6);
                v.onApplyWindowInsets(new android.view.WindowInsets(0,0,0,0).withCutout(0,0,pad,0));}
            for(int i:new int[]{PAUSE,HAND,FIRE,AIM,RELOAD,JUMP,CROUCH,QUIET})
                close(l.x[i]*S,xs[i]*S-pad,.02f,"real inset did not shift entire "+NAMES[i]+" cluster");
            for(int i:new int[]{MAP,MIST,PULSE,MOVE})close(l.x[i],xs[i],.002f,"right obstruction shifted a left control");
            for(int[] pair:new int[][]{{PAUSE,HAND},{FIRE,RELOAD}}){
                int r=pair[0],left=pair[1];float gap=((l.x[r]-l.halfX[r]*l.actual[r])-(l.x[left]+l.halfX[left]*l.actual[left]))*S;
                check(gap>=5,"default controls overlap after cutout "+NAMES[r]+" / "+NAMES[left]);
            }
        }
        android.os.Build.VERSION.SDK_INT=24;
        System.out.println("API24 phantom right 68px: unchanged image, actual 40/68/90px navbar/API28/30 cutouts moved right anchors together with >=5px gaps.");
    }
    public static void main(String[] args)throws Exception{
        testTouch();testIntegratedObjective();testVisual(Path.of(args[0]));testLayout(Path.of(args[0]));testLookWidth();testNativeInsetRegression();
        System.out.println("PASS "+assertions+" checks including real GameHud press/release, reset, three-pointer map/move/look with live world, keyboard and accessibility. Host fixture, not Android.");
    }
}
