package com.dotstudio.frontgrid;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Black-box motion probe. Compiles unchanged against 0.3.1; does not read BotDirector's plans. */
public final class BotFieldTest {
    static final Simulation.Spec ITEM=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    static final float DT=.05f, CROSS=5.5f;
    static final int[] TIMES={0,10,20,30};
    static final int[] SEEDS={17,42,99,151,2027,4051,8079,9347};

    static final class Frame {
        final float sx,sz,fx,fz,rx,rz,length;
        Frame(MapData map,int team) {
            int[][] sites=team==0?map.spawnA:map.spawnB;
            float x=0,z=0;
            for(int[] site:sites){x+=site[0]+.5f;z+=site[1]+.5f;}
            sx=x/sites.length;sz=z/sites.length;rx=map.relayX+.5f;rz=map.relayZ+.5f;
            length=(float)Math.hypot(rx-sx,rz-sz);fx=(rx-sx)/length;fz=(rz-sz)/length;
        }
        // Labels are team-relative; only non-spawn, advanced cells count as a wing.
        int band(float x,float z) {
            if((x-sx)*fx+(z-sz)*fz<Math.max(3f,length*.18f))return 0;
            float side=-(x-rx)*fz+(z-rz)*fx;
            return side<=-CROSS?1:side>=CROSS?3:2;
        }
    }
    static void step(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    static final class Trace {
        final int[][][] now=new int[TIMES.length][2][4], visited=new int[TIMES.length][2][4];
        final boolean[] sampled=new boolean[TIMES.length];
        final int[][] holders=new int[TIMES.length][2];
        final boolean[][] dual=new boolean[TIMES.length][2];
        final int[][] uniqueCells=new int[2][4];
        final int[] contactTeam={0,0};
        float contact=-1,end,firstHold=-1;
        int winner,outcome,peakA,peakB;
        String reason;
    }
    static Trace simulate(MapData map,int level,int seed,int bots,boolean early){
        Simulation s=new Simulation(map,ITEM,seed,bots,level);
        Frame[] frames={new Frame(map,0),new Frame(map,1)};
        @SuppressWarnings({"unchecked","rawtypes"})
        Set<Integer>[][] walked=(Set<Integer>[][])new Set[2][4];
        for(Set<Integer>[] team:walked)for(int k=0;k<4;k++)team[k]=new HashSet<>();
        Trace out=new Trace();
        while(s.phase==Simulation.COUNTDOWN)step(s);
        int[] last=new int[s.actors.length]; Arrays.fill(last,-1);
        int before=s.botSeq;
        for(int tick=0;tick<=Math.ceil(Simulation.ROUND_SECONDS/DT)+2;tick++){
            float time=tick*DT;
            if(tick>0){
                step(s);
                if(before!=s.botSeq){ // Game's audible bot action; throttled, so a lower bound per team.
                    int side=s.actors[s.botDirection].team;out.contactTeam[side]++;
                    if(out.contact<0)out.contact=time;
                    before=s.botSeq;
                }
                if(s.arena.holder>=0&&out.firstHold<0)out.firstHold=time;
            }
            int[] inside={0,0};
            int[][] bands=new int[2][4];
            for(Simulation.Actor a:s.actors){
                if(a.id==0||!a.alive())continue;
                int tile=s.cell(a.x,a.z),team=a.team;
                if(map.solid((int)a.x,(int)a.z))throw new AssertionError("NPC in non-walkable cell");
                int band=frames[team].band(a.x,a.z);
                if(last[a.id]!=tile){
                    // Classify the cell center, not a planner target or a path not yet walked.
                    walked[team][frames[team].band(tile%map.width+.5f,tile/map.width+.5f)].add(tile);
                    last[a.id]=tile;
                }
                if(s.arena.inRelay(a.x,a.z))inside[team]++;
                bands[team][band]++;
            }
            out.peakA=Math.max(inside[0],out.peakA);out.peakB=Math.max(inside[1],out.peakB);
            for(int j=0;j<TIMES.length;j++)if(tick==Math.round(TIMES[j]/DT)&&s.phase==Simulation.ACTIVE) {
                out.sampled[j]=true;
                for(int team=0;team<2;team++){
                    System.arraycopy(bands[team],0,out.now[j][team],0,4);
                    out.holders[j][team]=inside[team];
                    for(int k=0;k<4;k++)out.visited[j][team][k]=walked[team][k].size();
                    out.dual[j][team]=walked[team][1].size()>=2&&walked[team][3].size()>=2;
                }
            }
            if(s.phase==Simulation.RESULT||(early&&tick==Math.round(10f/DT))){
                out.end=time;out.winner=s.winner;out.reason=s.resultReason;
                out.outcome=s.arena.claimed>=0?0:(s.alive(0)==0||s.alive(1)==0)?1:2;
                for(int team=0;team<2;team++)for(int k=0;k<4;k++)out.uniqueCells[team][k]=walked[team][k].size();
                return out;
            }
        }
        throw new AssertionError("round failed to finish: "+map.name+" / "+seed);
    }
    static void checkRegression(){
        for(int bots:new int[]{11,7}){
            Trace t=simulate(MapData.ALL[0],2,42,bots,true);
            for(int team=0;team<2;team++){
                if(!t.sampled[1]||!t.dual[1][team]||t.now[1][team][1]==0||t.now[1][team][3]==0)
                    throw new AssertionError("Hard "+(bots==11?"6x6":"4x4")+", seed 42, t=10, team="+team+
                        ": both outer lanes must contain moving NPCs. Actual spawn/left/mid/right="+
                        Arrays.toString(t.now[1][team])+", unique actual cells="+Arrays.toString(t.visited[1][team]));
            }
        }
        System.out.println("PASS: actual motion on two distinct outer lanes for both teams at 10 s (hard, seed 42, default 4x4 and full 6x6).");
    }
    static void rosterSweep(){
        int n=0,ended=0;
        for(int mi=0;mi<MapData.ALL.length;mi++)for(int d=0;d<3;d++)for(int bots=1;bots<=11;bots++){
            Trace t=simulate(MapData.ALL[mi],d,2027+17*bots,bots,false);n++;
            if(t.end<=0||t.end>Simulation.ROUND_SECONDS+.2f||t.winner < -1||t.winner>1)
                throw new AssertionError("bad round termination, map="+mi+" bots="+bots+" level="+d);
            if(t.end>0)ended++;
        }
        System.out.println("PASS: "+ended+"/"+n+" matches with 1–11 bots on all maps/difficulties ended on real walkable cells.");
    }
    static void telemetry(String revision,int bots){
        System.out.println("revision,map,difficulty,seed,sec,team,spawn_n,left_n,mid_n,right_n,on_node,spawn_cells,left_cells,mid_cells,right_cells,dual,end_s,first_contact_s,team_audible_contacts,first_hold_s,peak_node,win,end_kind,bots");
        for(int mi=0;mi<MapData.ALL.length;mi++)for(int d=0;d<3;d++)for(int seed:SEEDS){
            Trace t=simulate(MapData.ALL[mi],d,seed,bots,false);
            for(int team=0;team<2;team++){
                for(int j=0;j<TIMES.length;j++){
                    // Censor snapshots after RESULT, never recycle/freeze the last ACTIVE positions.
                    if(!t.sampled[j])continue;
                    int[] n=t.now[j][team],v=t.visited[j][team];
                    System.out.printf(Locale.US,"%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.2f,%.2f,%d,%.2f,%d,%d,%s,%d%n",
                        revision,mi,d,seed,TIMES[j],team,n[0],n[1],n[2],n[3],t.holders[j][team],v[0],v[1],v[2],v[3],
                        t.dual[j][team]?1:0,t.end,t.contact,t.contactTeam[team],t.firstHold,team==0?t.peakA:t.peakB,t.winner,
                        new String[]{"capture","elimination","clock"}[t.outcome],bots);
                }
            }
        }
    }
    public static void main(String[] args) {
        if(args.length>=2&&args.length<=3&&args[0].equals("telemetry"))
            telemetry(args[1],args.length==3?Integer.parseInt(args[2]):11);
        else if(args.length==1&&args[0].equals("rosters"))rosterSweep();
        else checkRegression();
    }
}
