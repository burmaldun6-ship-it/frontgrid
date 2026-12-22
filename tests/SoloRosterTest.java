package com.dotstudio.frontgrid;

import java.util.HashSet;
import java.util.Set;

public final class SoloRosterTest {
    private static final float DT=.05f;
    private static final Simulation.Spec KIT=BotFieldTest.ITEM;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static void tick(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    private static void ready(Simulation s){
        while(s.phase==Simulation.COUNTDOWN)tick(s);
    }
    private static boolean contains(int[][] cells,int x,int z){
        for(int[] cell:cells)if(cell[0]==x&&cell[1]==z)return true;
        return false;
    }
    private static void deployment(MapData map){
        Set<Integer> reserves=new HashSet<>();
        for(int[] p:map.blueStarts(11))
            if(!contains(map.spawnB,p[0],p[1]))must(reserves.add(p[1]*map.width+p[0]),"distinct reserves");
        must(reserves.size()==5,"five reserves plus original six");
        int checked=0;
        for(int n=1;n<=11;n++)for(boolean solo:new boolean[]{false,true}){
            Simulation s=new Simulation(map,KIT,1218,n,1,MatchMode.FLAG,18,solo);
            MatchRoster r=s.roster;
            must(r.solo==solo,"explicit format reaches sim, not just menu");
            int friends=solo?0:n/2,foes=n-friends;
            must(r.allies()==friends&&r.amber==foes&&s.actors.length==n+1&&
                s.alive(0)==friends+1&&s.alive(1)==foes,"literal 50/50 bot split or literally no ally");
            int rounds=solo&&n>6?11:6;
            for(int round=0;round<rounds;round++){
                if(round>0)s.beginRound();
                Set<Integer> cells=new HashSet<>(),equipment=new HashSet<>();
                int runners=0;
                Set<Integer> blueSeats=new HashSet<>();
                for(Simulation.Actor a:s.actors){
                    int x=(int)a.x,z=(int)a.z,cell=s.cell(a.x,a.z);
                    must(cells.add(cell)&&s.pass(a,a.x,a.z)&&!map.solid(x,z)&&s.atOpeningTile(a),
                        map.name+" occupied or obstructed deployment "+x+","+z);
                    must(contains(a.team==0?map.spawnA:map.blueStarts(foes),x,z),
                        "setup belongs to the correct team");
                    must(s.route(cell,map.relayZ*map.width+map.relayX).length>0,"spawn reaches public map network");
                    if(a.id==0)continue;
                    must(equipment.add(a.kit.slot),"expanded roster still draws distinct catalog gear");
                    if(a.team==1){
                        TeamPlanner.Job j=s.director.planner.job(a.id);
                        must(j.seat>=0&&j.seat<foes&&blueSeats.add(j.seat),"unique job for each of eleven NPCs");
                        if(j.kind==TeamPlanner.RUNNER)runners++;
                    }
                    if(!solo||n<=6)must(!reserves.contains(cell),"legacy six-slot spawn group never uses new reserves");
                }
                must(runners==1,"one objective worker only");
                checked++;
            }
        }
        System.out.printf("%s :: %d deployments checked, including all 11 rotations for every Solo squad over six.%n",map.name,checked);
    }
    private static void stagedDevice(MapData m){
        // Isolated fixture for the two local roles at full Solo capacity. The live
        // suite below does not change any positions, timers, movement or HP.
        Simulation s=new Simulation(m,KIT,931,11,1,MatchMode.DEVICE,18,true);
        ready(s);
        Simulation.Actor me=s.actors[0];
        me.x=s.arena.relayX;me.z=s.arena.relayZ;
        must(s.device.attacker()==0&&s.device.canWork(me),"solo player installs in odd round");
        for(int i=1;i<s.actors.length;i++)s.actors[i].wait=100f;
        for(int j=0;j<60;j++)s.step(DT,0,0,0,0,false,false,false,false,true);
        must(s.device.isRunning()&&s.device.remaining()==40.0,"Solo uses the standard exact activation window");
        s.hurt(me,100);tick(s);
        SpectatorCamera camera=new SpectatorCamera(s);camera.update(DT);
        Game.Frame frame=new Game.Frame(s,false,camera);
        must(s.phase==Simulation.ACTIVE&&s.device.isRunning()&&s.alive(0)==0&&
            frame.spectating&&frame.watchCount==0&&frame.watchedId==-1,
            "armed objective persists, solo observer cannot watch opponents");
        s.beginRound();ready(s);
        me=s.actors[0];
        must(s.device.attacker()==1&&s.device.defender()==0&&s.device.state==ArcadeDevice.READY,"solo player defends every second round");
        Simulation.Actor blue=null;
        for(int i=1;i<s.actors.length;i++)if(s.director.planner.isRunner(i)){blue=s.actors[i];break;}
        must(blue!=null,"one blue installer at full Solo capacity");
        blue.x=s.arena.relayX;blue.z=s.arena.relayZ;
        for(int j=0;j<60;j++)tick(s);
        must(s.device.isRunning()&&s.device.remaining()==40.0,"blue NPC uses the same real install");
        // Stage attacker elimination without a timer shortcut, then take the real
        // human disable path against the already-active marker.
        for(int i=1;i<s.actors.length;i++)s.hurt(s.actors[i],100);
        me.x=s.arena.relayX;me.z=s.arena.relayZ;
        must(s.device.canWork(me),"player also has legal disable action while alone");
        for(int i=0;i<113;i++)s.step(DT,0,0,0,0,false,false,false,false,true);
        must(s.phase==Simulation.ACTIVE&&s.device.held()<5.7,"no premature Solo disable at 5.65 s");
        s.step(DT,0,0,0,0,false,false,false,false,true);
        must(s.phase==Simulation.RESULT&&s.winner==0&&s.device.state==ArcadeDevice.DISABLED,
            "lone defender's real continuous 5.7 s action wins");
    }
    private static float liveRound(Simulation s){
        MapData m=s.map;
        ready(s);
        float elapsed=0;
        int all0=s.actors.length;
        boolean placed=s.device.isRunning();
        boolean moved=false;
        while(s.phase==Simulation.ACTIVE&&elapsed<310){
            tick(s);elapsed+=DT;
            if(s.device.isRunning())placed=true;
            if(s.actors[1].travel>5f)moved=true;
            must(s.actors.length==all0&&s.alive(0)<=1,"no ally or respawn introduced during live round");
        }
        must(s.phase==Simulation.RESULT&&s.winner==1,m.name+" unresolved Solo "+s.mode+" at "+elapsed+"s, shots="+s.director.reactionShots);
        must(moved,m.name+" genuine live opposing movement");
        if(s.mode==MatchMode.DEATHMATCH)must(s.alive(0)==0&&s.director.reactionShots>0,"non-timed elimination uses genuine contact");
        if(s.mode==MatchMode.DEVICE&&s.round%2==0)
            must(placed||s.alive(0)==0,"even Solo round, blue installs or wins via actual elimination");
        return elapsed;
    }
    private static void liveMatrix(MapData m){
        for(int mode=0;mode<3;mode++){
            float max=0f;
            for(int difficulty=0;difficulty<Settings.DIFFICULTIES.length;difficulty++)for(int seed:new int[]{29,42,4051}){
                Simulation s=new Simulation(m,KIT,seed,11,difficulty,mode,18,true);
                max=Math.max(max,liveRound(s));
                if(mode==MatchMode.DEVICE){
                    s.beginRound();max=Math.max(max,liveRound(s));
                }
            }
            System.out.printf("%s :: Solo 1×11 %s: %d unmodified full rounds across all difficulties; slowest %.2f game s.%n",
                m.name,MatchMode.title(mode),Settings.DIFFICULTIES.length*(mode==MatchMode.DEVICE?6:3),max);
        }
    }
    public static void main(String[] args){
        must(new MatchRoster(6,false).sizeLabel().equals("4×3"),"6 bots are 3+3, plus player");
        must(new MatchRoster(7,false).sizeLabel().equals("4×4"),"7 bots are 3+4, plus player");
        must(new MatchRoster(1,false).sizeLabel().equals("1×1"),"no single-bot allied-only round");
        must(new MatchRoster(11,true).sizeLabel().equals("1×11"),"Solo maximum");
        for(MapData m:MapData.ALL){deployment(m);stagedDevice(m);liveMatrix(m);}
        System.out.printf("PASS: real Solo 1×11 and evenly split rosters on all arenas/modes, %,d autonomous full rounds.%n",12*Settings.DIFFICULTIES.length*MapData.ALL.length);
    }
}
