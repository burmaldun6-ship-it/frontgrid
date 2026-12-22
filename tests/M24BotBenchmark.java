package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/**
 * Reproducible, touch-like inputs to the actual game. Doesn't write HP, actor positions,
 * rounds, stock, cooldown, hit tests or random state. No renderer/phone is needed.
 */
public final class M24BotBenchmark {
    static final float DT=.04f,EYE=1.30f;
    static final int[] SEEDS={17,42,99,151,2027,4051,8079,9347};
    private static Round record;

    static Simulation.Spec m24(){
        Arsenal.Weapon w=Arsenal.ALL[Arsenal.indexOf("m24")];
        if(!"m24".equals(w.id)||w.group!=Arsenal.PRECISION)throw new AssertionError("M24 catalog/title/accuracy changed");
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
            w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION);
    }
    static void idle(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    static float delta(float from,float to){return (to-from+540f)%360f-180f;}
    static float d(float ax,float az,float bx,float bz){return (float)Math.hypot(ax-bx,az-bz);}

    private static final class Driver {
        final Simulation s;
        final boolean outside;
        final int side;
        int target=-1,stage,goal=-1,avoid=-1,lastTile=-1,cursor;
        int[] path={};
        float stable,stall,lastShot=-200;
        Driver(Simulation s,int seed,boolean outside){this.s=s;side=(seed&1)==0?-1:1;this.outside=outside;}
        void route(boolean next){
            if(next)stage=Math.min(stage+1,2);
            MapData m=s.map;
            Simulation.Actor me=s.actors[0];
            goal=stage==2?m.relayZ*m.width+m.relayX:
                stage==0?m.routePin(0,outside?side:0):
                outside?m.routePin(1,-side):m.relayZ*m.width+m.relayX;
            if(avoid==goal)goal=m.routePin(0,side);
            path=s.route(s.cell(me.x,me.z),goal);
            cursor=path.length>1&&d(me.x,me.z,path[0]%m.width+.5f,path[0]/m.width+.5f)<.19f?1:0;
        }
        // Model the player seeing a figure, not reading locations through opaque terrain.
        Simulation.Actor see(Simulation.Actor a){
            if(target>0){
                Simulation.Actor old=s.actors[target];
                if(visible(a,old,false))return old;
            }
            Simulation.Actor best=null;float bestDistance=30f;
            for(Simulation.Actor o:s.actors){
                if(!visible(a,o,true))continue;
                float cand=d(a.x,a.z,o.x,o.z);
                if(cand<bestDistance){bestDistance=cand;best=o;}
            }
            return best;
        }
        private boolean visible(Simulation.Actor a,Simulation.Actor o,boolean first){
            if(!o.alive()||o.team==a.team)return false;
            float dist=d(a.x,a.z,o.x,o.z);
            if(dist>29f)return false;
            float angle=Math.abs(delta(s.cameraYaw(),Simulation.angle(o.x-a.x,o.z-a.z)));
            return (dist<2f||angle<(first?47f:58f))&&s.canSee(a.x,Simulation.EYE,a.z,o.x,1.35f,o.z);
        }
        void step(float time){
            Simulation.Actor a=s.actors[0];
            if(!a.alive()){idle(s);return;}
            Simulation.Actor visible=see(a);
            boolean aim=visible!=null,tap=false;
            float desiredYaw=s.cameraYaw(),desiredPitch=0f,dx=0,dz=0;
            if(aim){
                if(visible.id!=target){stable=0;target=visible.id;}
                stable+=DT;
                desiredYaw=Simulation.angle(visible.x-a.x,visible.z-a.z);
                float dist=d(a.x,a.z,visible.x,visible.z);
                desiredPitch=(float)Math.toDegrees(Math.atan2(1.34f-Simulation.EYE,dist));
                boolean aligned=Math.abs(delta(s.cameraYaw(),desiredYaw))<1.6f&&Math.abs(desiredPitch-s.cameraPitch())<1.45f;
                tap=stable>=(outside?.24f:.17f)&&aligned&&s.aimBlend()>.82f&&time-lastShot>.14f;
                if(outside&&dist>12f&&!s.rhythm.charged()&&time-lastShot<1.06f)tap=false;
                stall=0f;
            }else{
                target=-1;stable=0;
                if(goal<0)route(false);
                MapData m=s.map;
                if(path.length>0){
                    while(cursor+1<path.length&&d(a.x,a.z,path[cursor]%m.width+.5f,path[cursor]/m.width+.5f)<.15f)cursor++;
                    dx=path[cursor]%m.width+.5f-a.x;dz=path[cursor]/m.width+.5f-a.z;
                    int tile=s.cell(a.x,a.z);
                    if(cursor+1==path.length&&d(dx,dz,0,0)<.24f){if(stage<2)route(true);dx=dz=0;}
                    else if(tile==lastTile)stall+=DT;else stall=0;
                    if(stall>1.08f){avoid=goal;route(true);stall=0;}
                    lastTile=tile;
                    if(d(dx,dz,0,0)>.20f)desiredYaw=Simulation.angle(dx,dz);
                    else desiredYaw=Simulation.wrap(s.cameraYaw()+side*3.4f);
                }
            }
            float look=Simulation.clamp(delta(s.cameraYaw(),desiredYaw),-7.5f,7.5f);
            float pitch=Simulation.clamp(desiredPitch-s.cameraPitch(),-4.8f,4.8f);
            float length=d(dx,dz,0,0),yaw=a.yaw+look;
            float power=length<.05f?0:Math.min(outside?.82f:.90f,length/(3.35f*DT));
            if(length<.05f)length=1f;
            float forward=(dx*Simulation.sin(yaw)+dz*Simulation.cos(yaw))*power/length;
            float strafe=(dx*Simulation.cos(yaw)-dz*Simulation.sin(yaw))*power/length;
            int seq=s.shotSeq;
            s.step(DT,strafe,forward,look,pitch,false,tap,s.ammo==0,aim);
            if(s.shotSeq!=seq)lastShot=time;
        }
    }

    static final class Round {
        final Simulation s;
        final BotFieldTest.Frame[] frame;
        final float[] seen,oldX,oldZ,oldYaw,lastAgainst;
        final boolean[] replied,firstInBand;
        final int[] shots=new int[2],hits=new int[2],damage=new int[2],peaks=new int[2],movementLanes=new int[2];
        final int[][] lanes10=new int[2][4];
        final ArrayList<Float> reply=new ArrayList<>();
        int shotsAtPlayer,hitsOnPlayer,hpFromNPC,distinctResponders,earlySpawn,duplicateTick,commonHitsToPlayer;
        float time,firstDamage=-1,hpAt20=-1,deadAt=-1,minTargetGap=Float.POSITIVE_INFINITY,playerTravel,exposedTime,trackedTime,maxTurn,firstShot=-1,firstContact=-1;
        Round(Simulation s){
            this.s=s;int n=s.actors.length;
            frame=new BotFieldTest.Frame[]{new BotFieldTest.Frame(s.map,0),new BotFieldTest.Frame(s.map,1)};
            seen=new float[n];oldX=new float[n];oldZ=new float[n];oldYaw=new float[n];lastAgainst=new float[n];
            Arrays.fill(lastAgainst,-1f);
            replied=new boolean[n];firstInBand=new boolean[n];
            for(Simulation.Actor a:s.actors){oldX[a.id]=a.x;oldZ[a.id]=a.z;oldYaw[a.id]=a.yaw;}
        }
        void openWindows(){
            Simulation.Actor me=s.actors[0];
            for(Simulation.Actor a:s.actors){
                if(a.id==0||a.team==me.team)continue;
                float span=d(me.x,me.z,a.x,a.z);
                float err=Math.abs(delta(a.yaw,Simulation.angle(me.x-a.x,me.z-a.z)));
                if(me.alive()&&a.alive()&&span<21.5f&&(span<2.6f||err<=75f)&&
                   s.canSee(a.x,EYE,a.z,me.x,EYE,me.z)){
                    if(firstContact<0)firstContact=time;
                    seen[a.id]+=DT;exposedTime+=DT;
                    if(err<23f)trackedTime+=DT;
                }else{seen[a.id]=0;replied[a.id]=false;}
            }
        }
        void sample(int tick){
            int[] inside=new int[2];
            for(Simulation.Actor a:s.actors){
                int id=a.id;
                if(a.alive()&&s.map.solid((int)a.x,(int)a.z))throw new AssertionError("actor inside wall");
                if(id==0){
                    playerTravel+=d(a.x,a.z,oldX[id],oldZ[id]);
                    if(a.hp<100&&firstDamage<0)firstDamage=time;
                    if(!a.alive()&&deadAt<0)deadAt=time;
                    if(tick==500)hpAt20=a.hp;
                }else if(a.alive()){
                    int band=frame[a.team].band(a.x,a.z);
                    float moved=d(a.x,a.z,oldX[id],oldZ[id]);
                    if(moved>0)movementLanes[a.team]|=1<<band;
                    maxTurn=Math.max(maxTurn,Math.abs(delta(oldYaw[id],a.yaw))/DT);
                    if(tick==250)lanes10[a.team][band]++;
                    if(s.arena.inRelay(a.x,a.z))inside[a.team]++;
                }
                oldX[id]=a.x;oldZ[id]=a.z;oldYaw[id]=a.yaw;
            }
            for(int t=0;t<2;t++)peaks[t]=Math.max(peaks[t],inside[t]);
        }
        float medianReply(){
            if(reply.isEmpty())return -1;reply.sort(null);
            return reply.get(reply.size()/2);
        }
    }

    // Only the test working copy inserts this hook at the genuine engine event.
    static void npcShot(Simulation s,Simulation.Actor a,Simulation.Actor o,int before){
        if(!s.canSee(a.x,EYE,a.z,o.x,EYE,o.z))
            throw new AssertionError("NPC attempt through game wall or cloud");
        Round r=record;
        if(r==null||r.s!=s)return;
        int dealt=before-o.hp;
        float old=r.lastAgainst[o.id];
        if(old>=0){
            float gap=r.time-old;r.minTargetGap=Math.min(gap,r.minTargetGap);
            if(gap<.001f)r.duplicateTick++;
        }
        r.lastAgainst[o.id]=r.time;
        if(r.time<1.15f&&(spawn(s,a)||spawn(s,o)))r.earlySpawn++;
        r.shots[a.team]++;r.damage[a.team]+=dealt;
        if(dealt>0)r.hits[a.team]++;
        if(o.id==0){
            if(r.firstShot<0)r.firstShot=r.time;
            r.shotsAtPlayer++;r.hpFromNPC+=dealt;
            if(dealt>0){r.hitsOnPlayer++;if(d(a.x,a.z,o.x,o.z)<21.5f)r.commonHitsToPlayer++;}
            if(!r.firstInBand[a.id]){r.firstInBand[a.id]=true;r.distinctResponders++;}
            if(r.seen[a.id]>0&&!r.replied[a.id]){r.replied[a.id]=true;r.reply.add(r.seen[a.id]);}
        }
    }

    private static boolean spawn(Simulation s,Simulation.Actor a){
        char tile=s.map.tile((int)a.x,(int)a.z);return tile=='A'||tile=='B';
    }

    static Round drive(MapData m,int level,int seed,int bots,boolean outside){
        return drive(new Simulation(m,m24(),seed,bots,level),seed,outside);
    }
    static Round drive(Simulation s,int seed,boolean outside){
        record=new Round(s);
        Driver d=new Driver(s,seed,outside);
        while(s.phase==Simulation.COUNTDOWN)idle(s);
        for(int i=1;s.phase==Simulation.ACTIVE&&i<=2700;i++){
            record.time=i*DT;record.openWindows();d.step(record.time);record.sample(i);
        }
        if(s.phase!=Simulation.RESULT)throw new AssertionError("no round end");
        Round out=record;record=null;return out;
    }
    public static void main(String[] args){
        String revision=args.length>0?args[0]:"unknown";
        int[] teamSizes=args.length>1?Arrays.stream(args[1].split(",")).mapToInt(Integer::parseInt).toArray():new int[]{7,11,1};
        header();
        for(int m=0;m<MapData.ALL.length;m++)for(int size:teamSizes)for(int level=0;level<3;level++)
            for(int seed:SEEDS)for(boolean outside:new boolean[]{false,true}){
                Round r=drive(MapData.ALL[m],level,seed,size,outside);
                row(revision,m,size,level,seed,outside,r);
            }
    }
    static void header(){
        System.out.println("revision,map,bots,difficulty,seed,route,end_s,winner,player_hp,player_kills,player_shots,player_hits,player_walk,player_hp_at20,player_first_damage,player_death,amber_shots_to_player,amber_hits_to_player,amber_damage_to_player,amber_responders,first_npc_view,first_npc_attempt,median_reply,reply_windows,tracking_sec,open_view_sec,max_npc_yaw_deg_s,mint_shots,mint_hits,mint_damage,amber_shots,amber_hits,amber_damage,mint_left10,mint_center10,mint_right10,amber_left10,amber_center10,amber_right10,mint_walk_bands,amber_walk_bands,mint_peak_node,amber_peak_node,npc_same_target_same_tick,npc_same_target_min_gap_s,early_spawn_attempts,amber_hits_to_player_in_common_range");
    }
    static void row(String revision,int m,int size,int level,int seed,boolean outside,Round r){
        Simulation s=r.s;
        System.out.printf(Locale.US,"%s,%d,%d,%d,%d,%s,%.2f,%d,%d,%d,%d,%d,%.2f,%.0f,%.2f,%.2f,%d,%d,%d,%d,%.2f,%.2f,%.3f,%d,%.3f,%.3f,%.2f,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.3f,%d,%d%n",
            revision,m,size,level,seed,outside?"side":"center",r.time,s.winner,s.actors[0].hp,s.roundEliminations,s.shotSeq,s.hitSeq,r.playerTravel,r.hpAt20,r.firstDamage,r.deadAt,
            r.shotsAtPlayer,r.hitsOnPlayer,r.hpFromNPC,r.distinctResponders,r.firstContact,r.firstShot,r.medianReply(),r.reply.size(),
            r.trackedTime,r.exposedTime,r.maxTurn,r.shots[0],r.hits[0],r.damage[0],r.shots[1],r.hits[1],r.damage[1],
            r.lanes10[0][1],r.lanes10[0][2],r.lanes10[0][3],r.lanes10[1][1],r.lanes10[1][2],r.lanes10[1][3],
            r.movementLanes[0],r.movementLanes[1],r.peaks[0],r.peaks[1],r.duplicateTick,
            Float.isFinite(r.minTargetGap)?r.minTargetGap:-1f,r.earlySpawn,r.commonHitsToPlayer);
    }

}
