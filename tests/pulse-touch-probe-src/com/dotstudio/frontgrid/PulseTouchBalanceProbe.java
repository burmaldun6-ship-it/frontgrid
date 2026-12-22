package com.dotstudio.frontgrid;

import android.content.Context;
import android.view.MotionEvent;
import java.util.Locale;
import static com.dotstudio.frontgrid.PulseBalanceTest.check;

/** Actual GameHud button/pointer entry on host; small adapters stand in for Android dispatch. */
public final class PulseTouchBalanceProbe {
    private static final float DT=1f/120f;
    private static void run(MapData map,int width,int height,boolean baseline){
        Game g=new Game(map,MatchMode.DEATHMATCH);
        Simulation s=g.sim;
        ArenaSystems arena=s.arena;
        int kind=ArenaSystems.PULSE;
        s.phase=Simulation.COUNTDOWN;
        check(s.purchaseOrb(kind,240)==Simulation.BOUGHT&&arena.stock[kind]==2,"purchase a second pulse before the round");
        s.clock=.001f;s.step(.01f,0,0,0,0,false,false,false,false);
        check(s.phase==Simulation.ACTIVE,"round starts");

        int[] lane=PulseBalanceTest.lane(map,9);
        Simulation.Actor me=s.actors[0],npc=s.actors[s.roster.mint];
        for(Simulation.Actor a:s.actors)if(a!=me&&a!=npc)a.hp=0;
        me.x=lane[0]+.5f;me.z=lane[1]+.5f;me.yaw=me.pitch=0;
        npc.hp=100;npc.canThrow=false;npc.wait=999f;
        GameHud hud=new GameHud(new Context(),g);
        hud.onSizeChanged(width,height,0,0);
        float scale=Math.max(.42f,Math.min(width/954f,height/502f));
        float x=width-179*scale,y=height-251*scale;
        // Allow this historical comparison harness to run against old APK source as well.
        try{
            java.lang.reflect.Field field=GameHud.class.getDeclaredField("layout");field.setAccessible(true);
            Object l=field.get(hud);Class<?> cls=l.getClass();
            int id=cls.getDeclaredField("PULSE").getInt(null);
            x=((float[])cls.getDeclaredField("x").get(l))[id]*scale;
            y=((float[])cls.getDeclaredField("y").get(l))[id]*scale;
        }catch(NoSuchFieldException legacyLayout){}catch(ReflectiveOperationException err){throw new AssertionError(err);}
        int[] hp={100,-1,-1};
        double maxOffset=0;

        for(int i=1;i<=2;i++){
            int oldStock=arena.stock[kind],oldBurst=arena.burstSeq;
            check(hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,0,i,x,y))
                &&hud.utility.owns(i)&&hud.utility.kind==kind,"press visible pulse control");
            UtilityGuide guide=arena.predictPlayer(kind,hud.utility.power(100));
            check(guide!=null&&guide.count>2&&hud.utility.advance(.08f)<0&&arena.stock[kind]==oldStock,
                "holding shows path without spending stock");
            int end=guide.count-1;
            npc.x=guide.x(end);npc.z=guide.z(end);

            check(hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP,0,i,x,y))
                &&hud.utility.phase==UtilityGesture.SEND&&hud.utility.advance(.08f)<0,
                "release commits only after the actual wind-up");
            int launch=hud.utility.advance(.08f);
            check(launch==kind&&arena.throwPlayer(launch,hud.utility.committedPower)
                &&arena.stock[kind]==oldStock-1,"launch from the committed touch through game's throw API");
            ArenaSystems.Effect airborne=arena.playerEffect;
            check(airborne.kind==kind&&npc.hp==hp[i-1],"no damage on launch");
            for(int t=0;t<240&&arena.burstSeq==oldBurst;t++){
                arena.step(DT);
                check(hud.utility.advance(DT)<0,"one release cannot launch twice");
            }
            ArenaSystems.Effect wave=arena.playerEffect;
            check(arena.burstSeq==oldBurst+1&&airborne.floorBounces>0&&wave.kind==ArenaSystems.WAVE
                &&wave.y<.35f&&Math.hypot(npc.x-wave.x,npc.z-wave.z)<.03,
                "real floor bounce and activation at the forecast endpoint");
            maxOffset=Math.max(maxOffset,Math.hypot(npc.x-wave.x,npc.z-wave.z));
            hp[i]=npc.hp;
            check(!hud.utility.busy(),"ready for another touch after recovery");
        }
        check(arena.stock[kind]==0&&arena.tossSeq==2&&arena.burstSeq==2,"exactly two charges used");
        hud.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN,0,3,x,y));
        check(!hud.utility.busy(),"empty pulse control does not wind up");
        s.step(.01f,0,0,0,0,false,false,false,false);
        System.out.printf(Locale.ROOT,"%s %dx%d: via Pulse touch 100 -> %d -> %d, max distance %.5f, phase %s%n",
            map.name,width,height,hp[1],hp[2],maxOffset,s.phase==Simulation.RESULT?"RESULT":"ACTIVE");
        // Even a tiny offset costs another point in the old truncating formula.
        check((baseline?hp[1]>=52&&hp[1]<=53:hp[1]>=28&&hp[1]<=29)
            &&hp[2]==(baseline?2*hp[1]-100:0)
            &&(baseline?(npc.alive()&&s.phase==Simulation.ACTIVE):(!npc.alive()&&s.phase==Simulation.RESULT&&s.winner==me.team)),
            "two near-perfect staged releases through the same HUD: old NPC survives, new NPC is knocked out");
    }
    public static void main(String[] args){
        boolean baseline=args.length>0&&args[0].equals("baseline");
        for(MapData map:MapData.ALL){run(map,640,360,baseline);run(map,1024,462,baseline);}
        System.out.println("PASS PulseTouchBalanceProbe: production GameHud and flight/match state; host adapters, not Android.");
    }
}
