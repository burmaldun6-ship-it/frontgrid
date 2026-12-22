package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeInfo;
import static com.dotstudio.frontgrid.TouchLayout.*;

/** Network play has its own pointer owners, but uses the same saved touch layout, icon art,
 * left hand preference, scoped sights and all 48 original held models. */
final class LanMatchHud extends View {
    private static final int PAPER=0xfff0f3ed,MINT=0xffa4deca,AMBER=0xffffbf72,
        PANEL=0xdc111c23,EDGE=0xff53636a,MUTED=0xffb5c3c4;
    private static final int A_CHAT=0x010f1201,A_LOADOUT=0x010f1202,A_EXIT=0x010f1203;
    private static final Typeface FACE=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private final LanMatch game;private final TouchLayout layout;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG),weaponPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final HudGlyph glyph=new HudGlyph();private final ScopeArt scope=new ScopeArt();
    private final RifleOpticArt rifle=new RifleOpticArt();private final int[] safe=new int[4];
    private float scale=1,w=960,h=540,moveX,moveY,axisX,axisY,lastX,lastY;
    private int moveId=-1,lookId=-1,fireId=-1,useId=-1,mapId=-1;
    private boolean up,down,left,right,keyFire,keyUse,keyMap;
    boolean aim;private MapData bitmapFor;private Bitmap mapBitmap;private final RectF mapRect=new RectF();
    private int descTick=-40;
    LanMatchHud(Context c,LanMatch game){
        super(c);this.game=game;layout=new TouchLayout(c);setFocusable(true);setFocusableInTouchMode(true);
        setKeepScreenOn(true);setContentDescription("Матч по Wi-Fi. Слева движение, справа обзор.");
    }
    void clear(){
        moveId=lookId=fireId=useId=mapId=-1;axisX=axisY=0;up=down=left=right=aim=keyFire=keyUse=keyMap=false;
    }
    float strafe(){return Simulation.clamp(axisX+(right?1:0)-(left?1:0),-1,1);}
    float forward(){return Simulation.clamp(-axisY+(up?1:0)-(down?1:0),-1,1);}
    boolean fire(){return fireId>=0||keyFire;}
    boolean use(){return useId>=0||keyUse;}
    private void measureControls(){
        if(layout==null||getWidth()<=0||getHeight()<=0)return;
        scale=TouchLayout.hudScale(getWidth(),getHeight());w=getWidth()/scale;h=getHeight()/scale;
        layout.frame(w,h,safe[0]/scale,safe[1]/scale,safe[2]/scale,safe[3]/scale,
                game.settings.minimap?88:52,62,46,48*getResources().getDisplayMetrics().density/scale);
    }
    @Override protected void onSizeChanged(int x,int y,int ox,int oy){clear();measureControls();}
    @Override public WindowInsets onApplyWindowInsets(WindowInsets wi){TouchSafeInsets.read(this,wi,safe);measureControls();return super.onApplyWindowInsets(wi);}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(!focused&&game!=null)game.stopInput();}
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i){
        super.onInitializeAccessibilityNodeInfo(i);
        i.addAction(new AccessibilityNodeInfo.AccessibilityAction(A_CHAT,"Открыть чат"));
        if(game.snap!=null&&game.snap.phase==0)i.addAction(new AccessibilityNodeInfo.AccessibilityAction(A_LOADOUT,"Выбрать оружие"));
        i.addAction(new AccessibilityNodeInfo.AccessibilityAction(A_EXIT,"Выйти из комнаты"));
    }
    @Override public boolean performAccessibilityAction(int a,Bundle b){
        if(a==A_CHAT){game.openChat();return true;}if(a==A_EXIT){game.activity.confirmLeaveLan();return true;}
        if(a==A_LOADOUT){game.selectLoadout();return true;}return super.performAccessibilityAction(a,b);
    }
    private void text(Canvas c,String s,float x,float y,float size,int ink,Paint.Align align){
        p.setColor(ink);p.setTextAlign(align);p.setTextSize(size);p.setTypeface(FACE);p.setStyle(Paint.Style.FILL);c.drawText(s,x,y,p);
    }
    private void panel(Canvas c,float x,float y,float xx,float yy,int ink){
        p.setStyle(Paint.Style.FILL);p.setColor(ink);c.drawRoundRect(x,y,xx,yy,7,7,p);
    }
    private void disc(Canvas c,float x,float y,float r,int ink){p.setColor(ink);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r,p);}
    private static int team(int n){return n==0?TeamBrand.RED:TeamBrand.BLUE;}
    private static String clock(float seconds){
        int n=(int)Math.ceil(Math.max(0,seconds));return n/60+":"+(n%60<10?"0":"")+n%60;
    }
    // Fade a completed control once. Attenuating the individual discs/markers would make
    // overlapping parts more opaque than the rest. The intentionally expanded map is separate.
    private int controlLayer(Canvas c,int id,float x,float y,float halfW,float halfH){
        float opacity=layout.alpha[id];
        return opacity<.999f?c.saveLayerAlpha(x-halfW-2,y-halfH-2,x+halfW+2,y+halfH+2,
            Math.round(opacity*255)):c.save();
    }
    private void icon(Canvas c,int i,boolean selected){
        float x=layout.x[i],y=layout.y[i],v=layout.actual[i],ax=layout.halfX[i]*v,ay=layout.halfY[i]*v;
        int n=controlLayer(c,i,x,y,ax,ay);
        int edge=i==FIRE?AMBER:selected?MINT:EDGE;
        if(TouchLayout.rect(i)){panel(c,x-ax,y-ay,x+ax,y+ay,edge);panel(c,x-ax+1,y-ay+1,x+ax-1,y+ay-1,PANEL);}
        else{disc(c,x,y,ax,edge);disc(c,x,y,Math.max(1,ax-1.6f),selected?0xd8365148:PANEL);}
        glyph.draw(c,i,x,y,TouchLayout.glyphSize(i)*v,i==FIRE?AMBER:selected?MINT:PAPER);
        c.restoreToCount(n);
    }
    private void map(Canvas c,LanArena.Snap snap,LanArena.Actor me,float x,float y,float mw,float mh,boolean large){
        MapData m=ArenaSelection.at(snap.mapIndex);
        if(bitmapFor!=m){
            int[] colors=new int[m.width*m.height];
            for(int j=0;j<m.height;j++)for(int i=0;i<m.width;i++){
                char q=m.tile(i,j);colors[j*m.width+i]=q=='#'?0xff15242c:q=='o'?0xff70818a:
                    ((i+j)%2==0?0xff3d555d:0xff405862);
            }
            mapBitmap=Bitmap.createBitmap(colors,m.width,m.height,Bitmap.Config.ARGB_8888);bitmapFor=m;
        }
        panel(c,x,y,x+mw,y+mh,0xf00f1a20);
        float tile=Math.min((mw-9)/m.width,(mh-(large?40:10))/m.height);
        float l=x+(mw-m.width*tile)/2,t=y+(mh-m.height*tile)/2;
        mapRect.set(l,t,l+m.width*tile,t+m.height*tile);p.setColor(0xffffffff);p.setFilterBitmap(false);c.drawBitmap(mapBitmap,null,mapRect,p);
        for(LanArena.Actor a:snap.actors)if(a.connected&&a.alive&&a.team==me.team){
            float xx=l+a.x*tile,yy=t+a.z*tile;disc(c,xx,yy,large?4.7f:2.1f,a.id==me.id?PAPER:team(a.team));
            if(a.id==me.id){
                p.setColor(MINT);p.setStrokeWidth(large?2.3f:1.2f);
                c.drawLine(xx,yy,xx+Simulation.sin(game.lookYaw)*(large?9:4),yy+Simulation.cos(game.lookYaw)*(large?9:4),p);
            }
        }
        if(snap.mode!=MatchMode.DEATHMATCH){
            float xx=l+(m.relayX+.5f)*tile,yy=t+(m.relayZ+.5f)*tile;
            p.setStyle(Paint.Style.STROKE);p.setColor(AMBER);p.setStrokeWidth(large?2.4f:1.2f);c.drawCircle(xx,yy,large?5:2.4f,p);p.setStyle(Paint.Style.FILL);
        }
        if(large){text(c,m.name,x+mw/2,y+18,16,PAPER,Paint.Align.CENTER);
            text(c,"ВЫ  •  СОЮЗНИКИ  •  ЦЕЛЬ",x+mw/2,y+mh-5,11,MUTED,Paint.Align.CENTER);}
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);int save=c.save();c.scale(scale,scale);
        LanArena.Snap s=game.snap;LanArena.Actor me=game.me;Game.Frame f=game.frame();float mid=w*.5f;
        if(s==null||me==null||f==null){text(c,"Получаем состояние комнаты…",mid,h*.5f,24,PAPER,Paint.Align.CENTER);c.restoreToCount(save);return;}
        Arsenal.Weapon gun=Arsenal.ALL[me.slot];
        if(me.alive){
            float focus=f.aimBlend,optic=ScopeArt.amount(f.precision,focus),reload=me.reloadTime>0?Simulation.clamp(1f-me.reloadTime/gun.reload,0,1):0;
            float reflex=RifleOpticArt.amount(RifleOpticArt.supports(gun),focus,reload),kick=Math.min(1,me.flash*8f);
            boolean lh=game.settings.leftWeaponHand;float bob=(float)Math.sin(me.travel*9f)*me.walkBlend*2.7f*(1-focus);
            if(optic<.995f){
                Arsenal.drawHeld(c,weaponPaint,me.slot,me.skin,PropHudPose.x(w,lh,focus)+bob,
                    PropHudPose.y(h,focus,optic,reflex)-RifleOpticArt.mountLift(w,h,reflex,focus,me.slot,false),
                    PropHudPose.scale(w,h,focus),kick,reload,game.settings.detail,me.flash>.050f,false,0,0,focus,lh);
                if(reflex>.002f)rifle.drawMounted(c,w,h,reflex,focus,me.slot,lh,bob,kick,reload,false);
            }
            if(optic>.002f)scope.draw(c,w,h,game.settings.fov,f.zoom,focus,f.reticleX,f.reticleY,optic);
            if(s.phase==1&&optic<.96f){
                float fx=AimTuning.focal(w,game.settings.fov,f.zoom);
                float rx=Simulation.clamp(f.reticleX*fx,3,68),ry=Simulation.clamp(f.reticleY*fx,3,60),yy=h*.5f;
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.4f);p.setColor(me.shotHit&&me.flash>0?AMBER:PAPER);
                c.drawLine(mid-rx-5,yy,mid-rx,yy,p);c.drawLine(mid+rx,yy,mid+rx+5,yy,p);
                c.drawLine(mid,yy-ry-5,mid,yy-ry,p);c.drawLine(mid,yy+ry,mid,yy+ry+5,p);disc(c,mid,yy,1.3f,MINT);
            }
        }
        panel(c,mid-130,10,mid+130,62,PANEL);
        text(c,"КРАСНЫЕ  "+s.redScore,mid-51,34,16,TeamBrand.RED,Paint.Align.RIGHT);
        text(c,s.blueScore+"  СИНИЕ",mid+51,34,16,TeamBrand.BLUE,Paint.Align.LEFT);
        text(c,clock(s.roundTime),mid,34,19,PAPER,Paint.Align.CENTER);
        text(c,"РАУНД "+s.round+"   ·   "+MatchPresentation.name(s.mode),mid,54,13,MUTED,Paint.Align.CENTER);
        if(s.phase==1&&s.mode!=MatchMode.DEATHMATCH){
            String obj=s.mode==MatchMode.FLAG?(s.contested?"ФЛАГ ОСПАРИВАЕТСЯ":"ФЛАГ  "+(int)(100*Math.max(s.flagRed,s.flagBlue))+"%"):
                s.planted?"МАЯК: "+clock(s.deviceTime):me.team==s.attacker?"УСТАНОВИТЕ МАЯК":"ЗАЩИТИТЕ МАЯК";
            if(s.mode==MatchMode.DEVICE&&s.useProgress>0)obj+="   "+Math.round(s.useProgress*100)+"%";
            panel(c,mid-111,66,mid+111,90,PANEL);text(c,obj,mid,82,12,AMBER,Paint.Align.CENTER);
        }
        if(game.settings.minimap){
            float mx=layout.x[MAP],my=layout.y[MAP],mw=layout.actual[MAP]*116,mh=layout.actual[MAP]*85;
            int layer=controlLayer(c,MAP,mx,my,mw/2,mh/2);
            map(c,s,me,mx-mw/2,my-mh/2,mw,mh,false);
            c.restoreToCount(layer);
        }else icon(c,MAP,mapId>=0);
        icon(c,PAUSE,false);if(me.alive)icon(c,HAND,false);
        if(me.alive&&s.phase==1){
            float jx=layout.x[MOVE],jy=layout.y[MOVE],rad=48*layout.actual[MOVE];
            int layer=controlLayer(c,MOVE,jx,jy,rad,rad);
            disc(c,jx,jy,rad,0x80939b98);disc(c,jx,jy,rad-2,0x88142228);disc(c,jx+axisX*rad*.55f,jy+axisY*rad*.55f,rad*.37f,0xce79998f);
            c.restoreToCount(layer);
            icon(c,FIRE,fire());icon(c,AIM,aim);icon(c,RELOAD,me.reloadTime>0);icon(c,JUMP,false);icon(c,CROUCH,me.crouch);
            icon(c,MIST,false);icon(c,PULSE,false);
            text(c,""+me.smokeStock,layout.x[MIST]+19,layout.y[MIST]-15,12,MINT,Paint.Align.CENTER);
            text(c,""+me.pulseStock,layout.x[PULSE]+19,layout.y[PULSE]-15,12,AMBER,Paint.Align.CENTER);
            if(s.mode==MatchMode.DEVICE)icon(c,OBJECTIVE,use());
        }else if(!me.alive&&s.phase==1){
            panel(c,mid-100,h-66,mid+100,h-15,PANEL);
            LanArena.Actor watched=s.actor(f.watchedId);
            text(c,"НАБЛЮДЕНИЕ",mid,h-47,13,MINT,Paint.Align.CENTER);
            text(c,watched!=null?LanRoomState.playerLabel(watched.id,watched.name):"Ждём конца раунда",mid,h-28,15,PAPER,Paint.Align.CENTER);
            if(f.watchCount>1){icon(c,PREV,false);icon(c,NEXT,false);}
        }
        panel(c,11,h-54,153,h-10,PANEL);panel(c,w-161,h-54,w-11,h-10,PANEL);
        text(c,LanRoomState.playerLabel(me.id,me.name)+"  ·  "+me.hp+" HP",20,h-32,15,me.hp<30?AMBER:PAPER,Paint.Align.LEFT);
        text(c,"K "+me.kills+"    D "+me.deaths+"    УРОН "+me.damage,20,h-17,11,MUTED,Paint.Align.LEFT);
        text(c,gun.name,w-21,h-33,14,MUTED,Paint.Align.RIGHT);
        text(c,me.ammo+" / "+me.reserve,w-21,h-16,16,PAPER,Paint.Align.RIGHT);
        if(s.phase==0||s.phase==2){
            panel(c,mid-137,h*.5f-54,mid+137,h*.5f+28,0xee101c23);
            text(c,s.phase==0?"ПОДГОТОВКА":"КОНЕЦ РАУНДА",mid,h*.5f-24,18,MINT,Paint.Align.CENTER);
            text(c,s.phase==0?"Старт через "+(int)Math.ceil(s.roundTime):s.reason,mid,h*.5f+4,15,PAPER,Paint.Align.CENTER);
            if(s.phase==0)icon(c,BUY,false);
        }
        if(mapId>=0||keyMap){float mw=Math.min(w*.47f,h*1.03f);map(c,s,me,mid-mw/2,1,mw,h-2,true);}
        if(Math.abs(s.tick-descTick)>=15){
            descTick=s.tick;setContentDescription("Матч по Wi-Fi. "+LanRoomState.playerLabel(me.id,me.name)+". "+(me.team==0?"Красные":"Синие")+
                ". Раунд "+s.round+". "+MatchPresentation.name(s.mode)+". Здоровье "+me.hp+
                ". Убийства "+me.kills+". Смерти "+me.deaths+". Урон "+me.damage+".");
        }
        c.restoreToCount(save);
    }
    private int mask(){
        int m=(1<<MAP)|(1<<PAUSE);LanArena.Actor me=game.me;LanArena.Snap snap=game.snap;
        if(snap==null||me==null)return m;
        if(me.alive)m|=1<<HAND;
        if(me.alive&&snap.phase==0)m|=1<<BUY;
        if(me.alive&&snap.phase==1){m|=(1<<FIRE)|(1<<AIM)|(1<<RELOAD)|(1<<JUMP)|(1<<CROUCH)|(1<<MIST)|(1<<PULSE);
            if(snap.mode==MatchMode.DEVICE)m|=1<<OBJECTIVE;
        }
        if(!me.alive&&snap.phase==1&&game.frame()!=null&&game.frame().watchCount>1)m|=(1<<PREV)|(1<<NEXT);
        return m;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int act=e.getActionMasked(),idx=e.getActionIndex(),id=e.getPointerId(idx);
        if(act==MotionEvent.ACTION_CANCEL){game.stopInput();invalidate();return true;}
        if(act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN){
            float x=e.getX(idx)/scale,y=e.getY(idx)/scale;int hit=layout.pick(mask(),x,y);
            switch(hit){
                case MAP:if(mapId<0)mapId=id;break;
                case PAUSE:game.stopInput();game.activity.confirmLeaveLan();break;
                case HAND:game.hand();break;
                case BUY:game.selectLoadout();break;
                case FIRE:if(fireId<0){fireId=id;game.action(LanArena.FIRE);}break;
                case AIM:aim=!aim;break;
                case RELOAD:game.action(LanArena.RELOAD);break;
                case JUMP:game.action(LanArena.JUMP);break;
                case CROUCH:game.action(LanArena.CROUCH);break;
                case PULSE:game.action(LanArena.PULSE);break;
                case MIST:game.action(LanArena.SMOKE);break;
                case OBJECTIVE:if(useId<0)useId=id;break;
                case PREV:game.switchWatch(-1);break;
                case NEXT:game.switchWatch(1);break;
                default:
                    if(moveId<0&&layout.movementStart(x,y)){moveId=id;moveX=x;moveY=y;axisX=axisY=0;}
                    else if(lookId<0&&layout.hit(LOOK,x,y)){lookId=id;lastX=x;lastY=y;}
            }
        }else if(act==MotionEvent.ACTION_MOVE){
            int pos=e.findPointerIndex(moveId);
            if(moveId>=0&&pos>=0){float dx=(e.getX(pos)/scale-moveX)/(44*layout.actual[MOVE]),dy=(e.getY(pos)/scale-moveY)/(44*layout.actual[MOVE]);
                float len=Math.max(1,(float)Math.hypot(dx,dy));axisX=dx/len;axisY=dy/len;}
            pos=e.findPointerIndex(lookId);
            if(lookId>=0&&pos>=0){float x=e.getX(pos)/scale,y=e.getY(pos)/scale;game.look(x-lastX,lastY-y);lastX=x;lastY=y;}
        }else if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP){
            if(id==moveId){moveId=-1;axisX=axisY=0;}if(id==lookId)lookId=-1;if(id==mapId)mapId=-1;
            if(id==fireId)fireId=-1;if(id==useId)useId=-1;if(act==MotionEvent.ACTION_UP)performClick();
        }
        invalidate();return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int k,KeyEvent e){
        boolean first=e.getRepeatCount()==0;
        switch(k){
            case KeyEvent.KEYCODE_W:case KeyEvent.KEYCODE_DPAD_UP:up=true;break;
            case KeyEvent.KEYCODE_S:case KeyEvent.KEYCODE_DPAD_DOWN:down=true;break;
            case KeyEvent.KEYCODE_A:left=true;break;case KeyEvent.KEYCODE_D:right=true;break;
            case KeyEvent.KEYCODE_DPAD_LEFT:game.look(-36,0);break;case KeyEvent.KEYCODE_DPAD_RIGHT:game.look(36,0);break;
            case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_F:keyFire=true;if(first)game.action(LanArena.FIRE);break;
            case KeyEvent.KEYCODE_R:if(first)game.action(LanArena.RELOAD);break;
            case KeyEvent.KEYCODE_SPACE:if(first)game.action(LanArena.JUMP);break;
            case KeyEvent.KEYCODE_CTRL_LEFT:case KeyEvent.KEYCODE_CTRL_RIGHT:if(first)game.action(LanArena.CROUCH);break;
            case KeyEvent.KEYCODE_E:keyUse=true;break;case KeyEvent.KEYCODE_TAB:keyMap=true;break;
            case KeyEvent.KEYCODE_T:if(first)game.openChat();break;case KeyEvent.KEYCODE_B:if(first)game.selectLoadout();break;
            case KeyEvent.KEYCODE_Q:if(first)aim=!aim;break;
            default:return super.onKeyDown(k,e);
        }return true;
    }
    @Override public boolean onKeyUp(int k,KeyEvent e){
        switch(k){
            case KeyEvent.KEYCODE_W:case KeyEvent.KEYCODE_DPAD_UP:up=false;break;
            case KeyEvent.KEYCODE_S:case KeyEvent.KEYCODE_DPAD_DOWN:down=false;break;
            case KeyEvent.KEYCODE_A:left=false;break;case KeyEvent.KEYCODE_D:right=false;break;
            case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_F:keyFire=false;break;
            case KeyEvent.KEYCODE_E:keyUse=false;break;case KeyEvent.KEYCODE_TAB:keyMap=false;break;
            default:return super.onKeyUp(k,e);
        }return true;
    }
}
