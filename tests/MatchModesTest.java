package com.dotstudio.frontgrid;

import java.util.Arrays;

/** Tests actual match ticks except explicitly named single-state boundary fixtures. */
public final class MatchModesTest {
    private static final float DT=.05f;
    private static final Simulation.Spec KIT=BotFieldTest.ITEM;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static void tick(Simulation s){tick(s,false);}
    private static void tick(Simulation s,boolean use){s.step(DT,0,0,0,0,false,false,false,false,use);}
    private static void ticks(Simulation s,int n,boolean use){for(int i=0;i<n;i++)tick(s,use);}
    private static void ready(Simulation s){while(s.phase==Simulation.COUNTDOWN)tick(s);}
    private static Simulation active(MapData m,int bots,int mode,int hold){
        Simulation s=new Simulation(m,KIT,4051,bots,2,mode,hold);ready(s);return s;
    }
    private static void node(Simulation s,Simulation.Actor a){a.x=s.arena.relayX;a.z=s.arena.relayZ;}
    private static void spawn(Simulation s,Simulation.Actor a){
        int[][] sites=a.team==0?s.map.spawnA:s.map.spawnB;
        int[] p=sites[a.id%sites.length];a.x=p[0]+.5f;a.z=p[1]+.5f;
    }
    private static void eliminate(Simulation s,int team){for(Simulation.Actor a:s.actors)if(a.team==team)s.hurt(a,100);}
    private static Simulation.Actor runner(Simulation s,int team){
        for(int i=1;i<s.actors.length;i++){
            Simulation.Actor a=s.actors[i];
            if(a.team==team&&s.director.planner.job(a.id).kind==TeamPlanner.RUNNER)return a;
        }
        throw new AssertionError("no operator");
    }

    private static void flag(MapData m,int hold,int team){
        Simulation s=active(m,1,MatchMode.FLAG,hold);
        Simulation.Actor on=s.actors[team],other=s.actors[1-team];
        ArenaSystems a=s.arena;
        node(s,on);spawn(s,other);
        s.clock=s.roundLength()-7.9f;
        a.step(.25f);must(a.flagSide<0&&a.flagHeight==0&&a.captureA==0&&a.captureB==0,"flag lock before warm-up");
        s.clock=s.roundLength()-8.2f;
        for(int i=1;i<hold*20;i++){
            a.step(DT);
            must(a.claimed<0&&a.flagSide==team&&a.flagHeight>0&&a.flagHeight<1,"short hold must not complete");
            if(i==1)must(a.flagHeight<.06f,"flag begins visibly low rather than teleporting");
        }
        // A tie controls neither flag and does not add progress.
        float before=team==0?a.captureA:a.captureB,high=a.flagHeight;
        node(s,other);other.x+=.38f;
        a.step(DT);
        must(a.contested&&a.flagHeight<high&&(team==0?a.captureA:a.captureB)==before,
            "contested flag pauses and lowers, no progress");
        spawn(s,other);
        a.step(DT);
        must(a.claimed==team&&a.flagHeight==1f,"configured flag duration exact at simulation-tick resolution");
        tick(s);must(s.phase==Simulation.RESULT&&s.winner==team&&s.resultReason.equals("Флаг поднят"),
            "flag victory read by ordinary match loop");
        s.beginRound();must(a.flagSide==-1&&a.flagHeight==0&&a.claimed==-1&&a.captureA==0&&a.captureB==0,
            "flag reset in next round");
    }

    private static void deathmatch(MapData m){
        for(int winner=0;winner<2;winner++){
            Simulation s=active(m,7,MatchMode.DEATHMATCH,8);
            must(s.clock==0,"independent elapsed elimination clock");
            node(s,s.actors[0]);s.clock=31f;
            for(int i=0;i<20;i++)s.arena.step(.9f);
            must(!s.arena.armed()&&s.arena.claimed<0&&s.arena.flagSide<0&&s.arena.captureA==0,
                "no flag even while occupying what was its zone");
            eliminate(s,1-winner);
            Simulation.Actor[] same=s.actors.clone();
            int credit=s.credits;
            tick(s);must(s.phase==Simulation.RESULT&&s.winner==winner,"eliminate all opponents, whichever side");
            for(int i=0;i<40;i++)tick(s);
            must(s.credits==credit+(winner==0?Simulation.WIN_AWARD:Simulation.OTHER_AWARD)&&
                Arrays.equals(same,s.actors)&&s.alive(1-winner)==0,"no mid-round respawn or duplicate payout");
            s.beginRound();
            must(s.phase==Simulation.COUNTDOWN&&s.actors[0]!=same[0]&&s.actors[0].hp==100,"new round alone respawns");
        }
        Simulation time=active(m,7,MatchMode.DEATHMATCH,18);
        time.actors[0].hp=4;time.actors[1].hp=0;time.clock=203f;
        tick(time);must(time.phase==Simulation.ACTIVE&&time.clock>203f,"no elimination countdown or HP decision even after 203 seconds");
        Simulation both=active(m,1,MatchMode.DEATHMATCH,18);
        eliminate(both,0);eliminate(both,1);tick(both);
        must(both.phase==Simulation.RESULT&&both.winner==Simulation.DRAW,"simultaneous wipe is a draw");
    }

    private static void humanPlaces(Simulation s){
        Simulation.Actor me=s.actors[0];
        node(s,me);
        must(s.device.attacker()==0&&s.device.canWork(me),"red player can use the install action");
        ticks(s,59,true);
        must(s.device.state==ArcadeDevice.READY&&s.device.worker==0,"no activation at 2.95 s");
        int ammo=s.ammo,shots=s.shotSeq, reload=s.reloadSeq;
        // Combat buttons cannot sneak a pulse into the same completed hold.
        s.step(DT,0,0,0,0,true,true,true,false,true);
        must(s.device.isRunning()&&s.device.remaining()==40.0&&s.device.worker<0&&s.shotSeq==shots&&s.ammo==ammo&&s.reloadSeq==reload,
            "40.0 s EXACT after install, no simultaneous user action");
    }
    /** Advance only the round-clock boundary in isolation; real game resolves final tick. */
    private static void passiveClock(Simulation s,int n){
        for(int i=0;i<n;i++){s.device.beginTick();s.device.tick(DT,0);}
    }
    private static void deviceExpiry(MapData m){
        Simulation s=active(m,1,MatchMode.DEVICE,18);
        humanPlaces(s);
        eliminate(s,0);s.clock=.001f;tick(s);
        must(s.phase==Simulation.ACTIVE&&s.device.isRunning()&&s.clock==0,
            "installed marker survives attacker wipe AND original round clock");
        passiveClock(s,798);
        must(s.device.isRunning()&&Math.abs(s.device.remaining()-.05)<.0002,"still live at 39.95 sec");
        tick(s);must(s.phase==Simulation.RESULT&&s.winner==0&&s.device.state==ArcadeDevice.COMPLETE&&s.device.remaining()==0,
            "exact 40.0 s signal event awards attackers");
        Simulation defendersGone=active(m,1,MatchMode.DEVICE,18);
        humanPlaces(defendersGone);eliminate(defendersGone,1);tick(defendersGone);
        must(defendersGone.phase==Simulation.RESULT&&defendersGone.winner==0&&defendersGone.device.remaining()==40,
            "no defenders ends installed game without unnecessary countdown");
        Simulation unplaced=active(m,1,MatchMode.DEVICE,18);
        eliminate(unplaced,0);tick(unplaced);
        must(unplaced.phase==Simulation.RESULT&&unplaced.winner==1,"before installation wipe stops round");
        Simulation noTime=active(m,1,MatchMode.DEVICE,18);
        noTime.clock=.025f;tick(noTime);
        must(noTime.phase==Simulation.RESULT&&noTime.winner==1,"installation grace never opens after time expired");
    }
    private static Simulation bluePlaces(MapData m,int count){
        Simulation s=new Simulation(m,KIT,4051,count,2,MatchMode.DEVICE,18);
        s.beginRound();ready(s);
        Simulation.Actor installer=runner(s,1);
        node(s,installer);
        ticks(s,59,false);
        must(!s.device.isRunning()&&s.device.worker==installer.id,"blue NPC starts genuine install");
        tick(s);must(s.device.isRunning()&&s.device.remaining()==40.0,"blue NPC finishes, full second clock");
        spawn(s,installer);
        return s;
    }
    private static void protectedDefuse(Simulation s,int ticks){
        // For exact-time fixtures only: keep the previously settled installer at a
        // public spawn so its combat does not interrupt the player's hold.
        Simulation.Actor installer=runner(s,1);
        for(int i=0;i<ticks;i++){spawn(s,installer);installer.wait=80f;tick(s,true);}
    }
    private static void continuousDefuse(MapData m){
        Simulation s=bluePlaces(m,1);
        Simulation.Actor player=s.actors[0];
        node(s,player);must(s.device.defender()==0&&s.device.canWork(player),"local player defuses in even round");
        protectedDefuse(s,80);must(Math.abs(s.device.held()-4)<.0002,"active continuous attempt");
        tick(s,false);must(s.device.held()==0&&s.device.worker<0,"release resets rather than pausing");
        protectedDefuse(s,13);spawn(s,player);tick(s,true);
        must(s.device.held()==0&&s.device.worker<0,"leaving zone resets while input stays pressed");
        node(s,player);protectedDefuse(s,113);
        must(s.phase==Simulation.ACTIVE&&s.device.isRunning()&&s.device.held()<5.7,"no defuse at 5.65 s");
        tick(s,true);must(s.phase==Simulation.RESULT&&s.winner==0&&s.device.state==ArcadeDevice.DISABLED,"defuse completes at 5.7 s");
        s.beginRound();must(s.device.attacker()==0&&s.device.state==ArcadeDevice.READY&&s.device.held()==0&&s.device.remaining()==0,
            "next round role switches and device resets");

        Simulation tie=bluePlaces(m,1);passiveClock(tie,686);
        must(Math.abs(tie.device.remaining()-5.7)<.0002,"time left at tie boundary");
        node(tie,tie.actors[0]);protectedDefuse(tie,114);
        must(tie.winner==0&&tie.device.state==ArcadeDevice.DISABLED,"exact tie belongs to already-completed hold");
        Simulation tooLate=bluePlaces(m,1);passiveClock(tooLate,687);
        node(tooLate,tooLate.actors[0]);protectedDefuse(tooLate,114);
        must(tooLate.winner==1&&tooLate.device.state==ArcadeDevice.COMPLETE,"5.65 s remaining cannot satisfy 5.70 s hold");
    }
    private static void handoff(MapData m){
        Simulation s=bluePlaces(m,3);
        Simulation.Actor local=s.actors[0],npc=runner(s,0);
        node(s,npc);ticks(s,25,false);
        must(s.device.worker==npc.id&&s.device.held()>1.20,"NPC had its own partial hold");
        spawn(s,npc);node(s,local);tick(s,true);
        must(s.device.worker==0&&Math.abs(s.device.held()-DT)<.0002,"one operator cannot inherit another's elapsed time");
    }
    private static void bothBotRoles(MapData m){
        for(int count:new int[]{3,7,11})for(int team=0;team<2;team++){
            Simulation s=new Simulation(m,KIT,4051,count,1,MatchMode.DEVICE,18);
            if(team==1)s.beginRound();
            ready(s);
            Simulation.Actor placer=runner(s,team),disabler=runner(s,1-team);
            node(s,placer);ticks(s,60,false);
            must(s.device.isRunning()&&s.device.remaining()==40,"NPC installation all mixed rosters and both colors");
            spawn(s,placer);node(s,disabler);
            ticks(s,113,false);must(s.phase==Simulation.ACTIVE&&s.device.worker==disabler.id,"NPC held continuous 5.65");
            tick(s);must(s.winner==1-team&&s.device.state==ArcadeDevice.DISABLED,"NPC disabled on 5.7 s");
        }
    }
    private static int[] liveMatrix(MapData m){
        int[] finished=new int[3],signal=new int[4];
        for(int mode=0;mode<3;mode++)for(int n=1;n<=11;n++)for(int level=0;level<Settings.DIFFICULTIES.length;level++){
            Simulation s=new Simulation(m,KIT,2027+43*n+level,n,level,mode,18);
            must(s.purchaseOrb(ArenaSystems.MIST,180)==Simulation.BOUGHT&&s.credits==Simulation.START_CREDITS-180,
                "same authorized prep economy in all modes");
            ready(s);must(s.purchaseOrb(ArenaSystems.PULSE,240)==Simulation.NO_PREP,"no shopping while active");
            Simulation.Actor[] original=s.actors.clone();
            int ticks=mode==MatchMode.DEATHMATCH?7800:3960;
            for(int i=0;i<ticks&&s.phase==Simulation.ACTIVE;i++)tick(s);
            must(s.phase==Simulation.RESULT,m.name+" round never reached a conclusion at bot count "+n+", mode "+mode+", difficulty "+level);
            must(Arrays.equals(original,s.actors),"no mode replaces a defeated actor mid-round");
            must(mode==MatchMode.FLAG||s.arena.claimed<0,"no supernatural flag victory outside flag");
            must(s.credits==Simulation.START_CREDITS-180+(s.winner==0?Simulation.WIN_AWARD:Simulation.OTHER_AWARD),
                "one resolved win/payout, no credit loop");
            if(mode==MatchMode.DEVICE)signal[s.device.state]++;
            finished[mode]++;
        }
        System.out.printf("%s :: live matrix flag/DM/device=%d/%d/%d; device results READY/ACTIVE/DISABLED/COMPLETE=%d/%d/%d/%d%n",
            m.name,finished[0],finished[1],finished[2],signal[0],signal[1],signal[2],signal[3]);
        return signal;
    }
    public static void main(String[] args){
        must(MatchMode.clamp(-2)==MatchMode.FLAG&&MatchMode.clampFlagSeconds(4)==8&&MatchMode.clampFlagSeconds(200)==45&&
            MatchMode.DEFAULT_FLAG_SECONDS==18,"menu bounds map to canonical rules");
        for(MapData m:MapData.ALL){
            flag(m,8,0);flag(m,18,1);flag(m,45,0);
            deathmatch(m);deviceExpiry(m);continuousDefuse(m);handoff(m);bothBotRoles(m);liveMatrix(m);
        }
        System.out.printf("PASS: fixed captures, both roles, elimination only, exact device timers, budgets, %,d full autonomous matches.%n",MapData.ALL.length*3*11*Settings.DIFFICULTIES.length);
    }
}
