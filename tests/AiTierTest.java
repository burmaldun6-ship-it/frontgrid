package com.dotstudio.frontgrid;

import java.util.Locale;

public final class AiTierTest {
    private static final Simulation.Spec ITEM=BotFieldTest.ITEM;
    private static final float SIGHT=BotDirector.SIGHT_HEIGHT;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static void tick(Simulation s,float dt){s.step(dt,0,0,0,0,false,false,false,false);}
    private static void ready(Simulation s){
        while(s.phase==Simulation.COUNTDOWN)tick(s,.05f);
    }
    private static Simulation post(MapData m,int tier){
        Simulation s=new Simulation(m,ITEM,1218,1,tier,MatchMode.FLAG,18,true);ready(s);
        Simulation.Actor npc=s.actors[1];
        int goal=s.director.planner.target(npc,false);
        npc.x=goal%m.width+.5f;npc.z=goal/m.width+.5f;npc.wait=0;npc.canThrow=false;
        return s;
    }
    private static void position(Simulation s,boolean visible){
        MapData m=s.map;Simulation.Actor npc=s.actors[1],human=s.actors[0];
        for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-2;x++){
            float xx=x+.5f,zz=z+.5f;
            float d=(float)Math.hypot(npc.x-xx,npc.z-zz);
            if(m.solid(x,z)||d<3.45f||d>(visible?6.4f:20f)||
                s.canSee(npc.x,SIGHT,npc.z,xx,SIGHT,zz)!=visible)continue;
            human.x=xx;human.z=zz;npc.yaw=Simulation.angle(xx-npc.x,zz-npc.z);return;
        }
        throw new AssertionError(m.name+" cannot place visible/blocked fixture "+visible);
    }
    private static float firstAction(Simulation s){
        for(int n=1;n<=40;n++){
            tick(s,.02f);
            if(s.director.reactionShots>0)return n*.02f;
        }
        return -1;
    }
    private static void view(MapData m){
        float[] times=new float[3];
        for(int tier=2;tier<=4;tier++){
            Simulation s=post(m,tier);
            position(s,true);
            times[tier-2]=firstAction(s);
            must(times[tier-2]>.06f,m.name+" does not snap-fire to a newly visible figure");
            float dx=s.actors[1].x-s.actors[0].x,dz=s.actors[1].z-s.actors[0].z;
            must((float)Math.hypot(dx,dz)>3,"visible turn and actual action");
            Simulation hidden=post(m,tier);
            position(hidden,false);
            must(firstAction(hidden)<0&&hidden.actors[0].hp==100,m.name+" no action through walls");
            Simulation smoke=post(m,tier);
            position(smoke,true);
            Simulation.Actor npc=smoke.actors[1],player=smoke.actors[0];
            float mx=(npc.x+player.x)*.5f,mz=(npc.z+player.z)*.5f;
            smoke.arena.effects.add(new ArenaSystems.Effect(ArenaSystems.CLOUD,0,mx,.115f,mz,2.38f,8.35f));
            must(!smoke.canSee(npc.x,SIGHT,npc.z,player.x,SIGHT,player.z),"real mature mist at tested contact");
            must(firstAction(smoke)<0&&player.hp==100,m.name+" no action through smoke");
        }
        must(times[0]>times[1]&&times[1]>times[2],m.name+" distinct legible first-action windows");
        System.out.printf(Locale.ROOT,"%s open single-contact response Hard/Expert/Master: %.2f/%.2f/%.2f; no smoke/wall shots.%n",
            m.name,times[0],times[1],times[2]);
    }
    private static void relay(MapData m){
        for(int tier=2;tier<=4;tier++){
            Simulation s=new Simulation(m,ITEM,42,11,tier,MatchMode.FLAG,18,true);
            ready(s);s.clock=s.roundLength()-9f;s.arena.holder=0;
            Simulation.Actor link=null;
            for(int i=1;i<s.actors.length;i++){
                Simulation.Actor a=s.actors[i];TeamPlanner.Job j=s.director.planner.job(a.id);
                if(j.kind==TeamPlanner.LINK){link=a;break;}
            }
            must(link!=null,"one support seat on 1×11");
            TeamPlanner.Job j=s.director.planner.job(link.id);
            s.arena.captureA=.24f;s.director.planner.target(link,false);
            must(j.helping==(tier==4),"only Master responds this early to the public flag meter");
            s.arena.captureA=.29f;s.director.planner.target(link,false);
            must(j.helping==(tier>=3),"Expert and Master assist before the old threshold");
            int assist=0;
            for(int i=1;i<s.actors.length;i++){
                s.director.planner.target(s.actors[i],false);
                if(s.director.planner.job(i).helping)assist++;
            }
            must(assist<=1,"only the zone-support slot may leave its previous lane");
        }
    }
    private static float complete(Simulation s){
        ready(s);
        boolean movement=false;
        float age=0;
        while(s.phase==Simulation.ACTIVE&&age<335f){
            tick(s,.05f);age+=.05f;
            if(!movement&&s.actors[1].travel>5f)movement=true;
            must(s.actors.length==12&&s.alive(0)<=1,"no teammate or respawn introduced");
            for(Simulation.Actor a:s.actors)if(a.alive())must(!s.map.solid((int)a.x,(int)a.z),"map collision regression");
        }
        must(s.phase==Simulation.RESULT&&s.winner==1&&movement,
            s.map.name+" Solo 1×11 stalled or failed in mode "+s.mode+" round "+s.round+" seed trace elapsed "+age);
        if(s.mode==MatchMode.DEATHMATCH)must(s.alive(0)==0&&s.director.reactionShots>0,"elimination resolves via actual game action");
        return age;
    }
    private static int live(MapData m){
        int total=0;
        for(int tier=3;tier<=4;tier++){
            float longestDM=0;
            for(int mode=0;mode<3;mode++)for(int seed:new int[]{29,42,4051}){
                Simulation s=new Simulation(m,ITEM,seed,11,tier,mode,18,true);
                float elapsed=complete(s);total++;
                if(mode==MatchMode.DEATHMATCH)longestDM=Math.max(elapsed,longestDM);
                if(mode==MatchMode.DEVICE){s.beginRound();complete(s);total++;}
            }
            System.out.printf(Locale.ROOT,"%s tier %d: 12 real Solo 1×11 rounds finished; longest elimination %.2f game s.%n",
                m.name,tier,longestDM);
        }
        return total;
    }
    public static void main(String[] args){
        int runs=0;
        for(MapData m:MapData.ALL){view(m);relay(m);runs+=live(m);}
        System.out.println("PASS: nonzero distinct action windows, occlusion, public goals, "+runs+" live Solo 1×11 rounds.");
    }
}
