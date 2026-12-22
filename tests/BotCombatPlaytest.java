package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Arrays;

/**
 * Autonomous rounds through Simulation.step; the optional human driver supplies real
 * touch-like inputs, never changes HP, actor positions, timers, stocks or outcomes.
 * The shell runner records exact attempts by instrumenting BotDirector in a test copy only.
 */
public final class BotCombatPlaytest {
    static final Simulation.Spec ITEM=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    static final int[] SEEDS={17,42,99,151,2027,4051,8079,9347};
    private static final float DT=.04f, EYE=1.30f;
    private static Round record;
    private static final class Round {
        final Simulation s;
        final double[] contact={0,0},idleTotal={0,0},maxIdle={0,0};
        final int[] shots={0,0},hits={0,0},contactShots={0,0},contactHits={0,0},damage={0,0},humanShots={0,0},humanHits={0,0},idleWindows={0,0},idleOverOne={0,0};
        final int[][] throwsByKind=new int[2][2],fuses=new int[2][2],visibleTrails=new int[2][2],effectProof=new int[2][2];
        final float[] idle;
        final boolean[] justFired,trailSeen,proofSeen;
        private final ArrayList<ArenaSystems.Effect> flights=new ArrayList<>(16),ends=new ArrayList<>(16);
        final ArrayList<Float>[] delays;
        final float[] firstContact={-1,-1},firstFire={-1,-1};
        float time,end;
        int oldAudio, audioSignals, wins=-1,outcome;
        @SuppressWarnings({"unchecked","rawtypes"})
        Round(Simulation s){
            this.s=s;int n=s.actors.length;
            idle=new float[n];justFired=new boolean[n];delays=(ArrayList<Float>[])new ArrayList[2];
            delays[0]=new ArrayList<>();delays[1]=new ArrayList<>();
            trailSeen=new boolean[n];proofSeen=new boolean[n];
        }

        // Common, fixed exposure denominator for both policies: one opposing figure
        // inside a broad forward arcade cone, at most 12 tiles away, with unobscured LOS.
        // Very close figures are also counted regardless of which way the model faces.
        private boolean contact(Simulation.Actor a){
            float ux=Simulation.sin(a.yaw),uz=Simulation.cos(a.yaw);
            for(Simulation.Actor o:s.actors){
                if(!o.alive()||o.team==a.team)continue;
                float dx=o.x-a.x,dz=o.z-a.z,d=dx*dx+dz*dz;
                if(d>144 || (d>2.6f*2.6f && dx*ux+dz*uz<.40f*(float)Math.sqrt(d)))continue;
                if(s.canSee(a.x,EYE,a.z,o.x,EYE,o.z))return true;
            }
            return false;
        }
        void sample(){
            if(oldAudio!=s.botSeq){audioSignals++;oldAudio=s.botSeq;}
            for(Simulation.Actor a:s.actors){
                if(a.id==0)continue;
                if(a.alive()&&s.map.solid((int)a.x,(int)a.z))throw new AssertionError("an NPC entered a non-walkable cell");
                int t=a.team;
                boolean exposed=a.alive()&&contact(a);
                if(exposed){
                    contact[t]+=DT;idle[a.id]+=DT;
                    if(firstContact[t]<0)firstContact[t]=time;
                }
                if(justFired[a.id]&&idle[a.id]>.01f)delays[t].add(idle[a.id]);
                if(!exposed||justFired[a.id])flushIdle(a);
                justFired[a.id]=false;
            }
            for(ArenaSystems.Effect e:s.arena.effects){
                if(e.owner<1)continue;
                int t=e.team,k=e.kind;
                if(k<=ArenaSystems.MIST){
                    if(!flights.contains(e)){flights.add(e);throwsByKind[t][k]++;}
                    float[] trail=e.snapshotTrail();
                    if(trail.length>=6&&Math.hypot(trail[0]-trail[trail.length-3],trail[2]-trail[trail.length-1])>.35f&&
                        !trailSeen[e.owner]){trailSeen[e.owner]=true;visibleTrails[t][k]++;}
                }else if(!ends.contains(e)){ends.add(e);fuses[t][k-2]++;}
                if(k==ArenaSystems.CLOUD&&!proofSeen[e.owner]){
                    // Counts real cloud occlusion of an otherwise unobstructed pair.
                    for(Simulation.Actor a:s.actors)if(a.alive()&&a.team!=e.team&&
                            Math.hypot(a.x-e.x,a.z-e.z)<e.radius+.8f)
                        for(Simulation.Actor b:s.actors)if(b.alive()&&a.team!=b.team&&
                                Math.hypot(a.x-b.x,a.z-b.z)<9f&&blocks(e,a,b)&&s.line(a.x,EYE,a.z,b.x,EYE,b.z)&&
                                !s.canSee(a.x,EYE,a.z,b.x,EYE,b.z)&&!proofSeen[e.owner]){
                            proofSeen[e.owner]=true;effectProof[t][1]++;
                        }
                }
            }
        }
        private boolean blocks(ArenaSystems.Effect e,Simulation.Actor a,Simulation.Actor b){
            // Validate that this specific board effect overlaps the two figures' unobstructed
            // line, not merely that another cloud somewhere blocked the same pair.
            float size=e.radius*Simulation.clamp((e.maxLife-e.life)/1.2f,.32f,1f)*Simulation.clamp(e.life,.30f,1f);
            float dx=b.x-a.x,dz=b.z-a.z,len=dx*dx+dz*dz;
            float t=len<.00001f?0:Simulation.clamp(((e.x-a.x)*dx+(e.z-a.z)*dz)/len,0f,1f);
            float x=a.x+t*dx-e.x,z=a.z+t*dz-e.z;
            return x*x+z*z<size*size&&Math.abs(EYE-(e.y+.66f))<.32f+size*.60f;
        }
        void flushIdle(Simulation.Actor a){
            float t=idle[a.id];if(t<=0)return;idle[a.id]=0;
            int side=a.team;maxIdle[side]=Math.max(t,maxIdle[side]);idleTotal[side]+=t;idleWindows[side]++;
            if(t>=1f)idleOverOne[side]++;
        }
        void finish(){
            for(Simulation.Actor a:s.actors)if(a.id!=0)flushIdle(a);
            end=time;wins=s.winner;outcome=s.arena.claimed>=0?0:s.alive(0)==0||s.alive(1)==0?1:2;
            if(audioSignals==0&&shots[0]+shots[1]>0)throw new AssertionError("shots had no gameplay audio signal");
            for(int t=0;t<2;t++)for(int k=0;k<2;k++){
                if(fuses[t][k]>throwsByKind[t][k]||visibleTrails[t][k]>throwsByKind[t][k])
                    throw new AssertionError("invalid round utility counts");
            }
        }
        float median(int t){
            if(delays[t].isEmpty())return -1;delays[t].sort(null);return delays[t].get(delays[t].size()/2);
        }
    }

    /** Test-copy injection uses the real actor states at the precise engine event. */
    static void attempt(Simulation s,Simulation.Actor shooter,Simulation.Actor target,int before){
        if(!s.canSee(shooter.x,EYE,shooter.z,target.x,EYE,target.z))
            throw new AssertionError("NPC shot through opaque geometry or mist");
        Round r=record;if(r==null||r.s!=s)return;
        int side=shooter.team,dealt=before-target.hp;
        r.shots[side]++;r.justFired[shooter.id]=true;
        if(Math.hypot(shooter.x-target.x,shooter.z-target.z)<=12f){r.contactShots[side]++;if(dealt>0)r.contactHits[side]++;}
        if(r.firstFire[side]<0)r.firstFire[side]=r.time;
        if(target.id==0){r.humanShots[side]++;if(dealt>0)r.humanHits[side]++;}
        if(dealt>0){r.hits[side]++;r.damage[side]+=dealt;}
    }
    static void pulseDamage(Simulation s,ArenaSystems.Effect e){
        Round r=record;if(r!=null&&r.s==s&&e.owner>0&&!r.proofSeen[e.owner]){
            r.proofSeen[e.owner]=true;r.effectProof[e.team][0]++;
        }
    }

    private static final class Walker {
        final Simulation s;final int preference;
        int goal=-1,cursor,stage,stall=-1,previous=-1;
        float failed;
        int[] path={};
        Walker(Simulation s,int seed){this.s=s;preference=(seed&1)==0?-1:1;}
        void step(){
            Simulation.Actor a=s.actors[0];
            float dx=0,dz=0,targetYaw=a.yaw;
            if(a.alive()&&s.phase==Simulation.ACTIVE){
                int cell=s.cell(a.x,a.z);
                if(goal<0)choose(0);
                if(path.length==0 || stage<2&&Math.hypot(goal%s.map.width+.5f-a.x,goal/s.map.width+.5f-a.z)<.32f)choose(Math.min(2,stage+1));
                if(path.length>0){
                    while(cursor+1<path.length&&Math.hypot(path[cursor]%s.map.width+.5f-a.x,
                            path[cursor]/s.map.width+.5f-a.z)<.15f)cursor++;
                    dx=path[cursor]%s.map.width+.5f-a.x;dz=path[cursor]/s.map.width+.5f-a.z;
                    if(Math.hypot(dx,dz)>.15f)targetYaw=Simulation.angle(dx,dz);
                    else{dx=dz=0;targetYaw=Simulation.angle(s.arena.relayX-a.x,s.arena.relayZ-a.z);}
                    if(previous==cell&&(dx!=0||dz!=0))failed+=DT;else failed=0;
                    previous=cell;
                    if(failed>1.45f&&stall!=cell){stall=cell;failed=0;choose(Math.min(2,stage+1));}
                }
            }
            float look=Simulation.clamp((targetYaw-a.yaw+540)%360-180,-9,9),yaw=a.yaw+look;
            float len=(float)Math.hypot(dx,dz),power=len<.01f?0:Math.min(.84f,len/(3.35f*DT));
            if(len<.01f)len=1f;
            float forward=(dx*Simulation.sin(yaw)+dz*Simulation.cos(yaw))*power/len;
            float side=(dx*Simulation.cos(yaw)-dz*Simulation.sin(yaw))*power/len;
            s.step(DT,side,forward,look,0,false,false,false,false);
        }
        void choose(int wanted){
            stage=wanted;Simulation.Actor a=s.actors[0];
            if(wanted==2){goal=s.map.relayZ*s.map.width+s.map.relayX;}
            else if(wanted==0){goal=s.map.routePin(0,(preference<0?0:preference));}
            else{goal=s.map.routePin(0,0);}
            path=s.route(s.cell(a.x,a.z),goal);cursor=path.length>1?1:0;
        }
    }

    static Round drive(MapData map,int level,int seed,int bots,boolean walking){
        Simulation s=new Simulation(map,ITEM,seed,bots,level);
        record=new Round(s);
        Walker w=walking?new Walker(s,seed):null;
        while(s.phase==Simulation.COUNTDOWN)s.step(DT,0,0,0,0,false,false,false,false);
        for(int i=1;s.phase==Simulation.ACTIVE&&i<=2700;i++){
            record.time=i*DT;
            if(w!=null)w.step();else s.step(DT,0,0,0,0,false,false,false,false);
            record.sample();
        }
        if(s.phase!=Simulation.RESULT)throw new AssertionError("round ran indefinitely");
        record.finish();Round out=record;record=null;return out;
    }
    public static void main(String[] args){
        String revision=args.length>0?args[0]:"unknown";
        System.out.println("revision,map,difficulty,seed,bots,player,team,shots,hits,damage,at_player,hit_player,exposure_s,contact_shots,contact_hits,shots_min_contact,hits_min_contact,idle_mean_s,idle_longest_s,idle_windows_1s,first_contact_s,first_fire_s,median_fire_gap_s,pulse_launch,mist_launch,pulse_trail,mist_trail,pulse_fuse,mist_fuse,pulse_damage_fuse,mist_occludes,any_audible_events,end_s,winner,end_kind,player_hp");
        int[] sizes=args.length>1?Arrays.stream(args[1].split(",")).mapToInt(Integer::parseInt).toArray():new int[]{7,11};
        for(int m=0;m<MapData.ALL.length;m++)for(int d=0;d<3;d++)for(int seed:SEEDS)for(int bots:sizes)
            for(boolean walk:new boolean[]{false,true}){
                Round r=drive(MapData.ALL[m],d,seed,bots,walk);
                for(int t=0;t<2;t++)System.out.printf(Locale.US,
                    "%s,%d,%d,%d,%d,%s,%d,%d,%d,%d,%d,%d,%.3f,%d,%d,%.2f,%.2f,%.3f,%.3f,%d,%.2f,%.2f,%.2f,%d,%d,%d,%d,%d,%d,%d,%d,%d,%.2f,%d,%s,%d%n",
                    revision,m,d,seed,bots,walk?"walk":"idle",t,r.shots[t],r.hits[t],r.damage[t],r.humanShots[t],r.humanHits[t],
                    r.contact[t],r.contactShots[t],r.contactHits[t],
                    60*r.contactShots[t]/Math.max(DT,r.contact[t]),60*r.contactHits[t]/Math.max(DT,r.contact[t]),
                    r.idleTotal[t]/Math.max(1,r.idleWindows[t]),r.maxIdle[t],r.idleOverOne[t],r.firstContact[t],r.firstFire[t],r.median(t),
                    r.throwsByKind[t][0],r.throwsByKind[t][1],r.visibleTrails[t][0],r.visibleTrails[t][1],r.fuses[t][0],r.fuses[t][1],
                    r.effectProof[t][0],r.effectProof[t][1],r.audioSignals,r.end,r.wins,new String[]{"capture","elimination","clock"}[r.outcome],r.s.actors[0].hp);
            }
    }
}
