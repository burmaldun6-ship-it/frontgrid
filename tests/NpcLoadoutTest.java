package com.dotstudio.frontgrid;

import java.util.Arrays;
import java.util.Random;

/** Uses the match spawn, actual frame publication and real NPC shot/reload ticks. */
public final class NpcLoadoutTest {
    private static final float DT=.04f,EYE=BotDirector.SIGHT_HEIGHT;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static Simulation.Spec spec(int slot){
        Arsenal.Weapon w=Arsenal.ALL[slot];
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
            w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot);
    }
    private static void step(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    private static int[] slots(Simulation s){
        int[] assignment=new int[s.roster.botCount];
        for(int i=1;i<s.actors.length;i++)assignment[i-1]=s.actors[i].kit.slot;
        return assignment;
    }
    private static void draft(){
        boolean[][] seen=new boolean[2][Arsenal.ALL.length];
        int[][] tally=new int[2][Arsenal.ALL.length];
        int redeals=0,assignments=0;
        for(MapData m:MapData.ALL)for(int mode=0;mode<3;mode++)for(int n=1;n<=11;n++)for(int seed=0;seed<8;seed++){
            int own=(seed+n*5)%Arsenal.ALL.length;
            long actualSeed=8723L+seed*7043L;
            Simulation s=new Simulation(m,spec(own),actualSeed,n,seed%3,mode,18);
            Simulation mirror=new Simulation(m,spec(own),actualSeed,n,(seed+1)%3,mode,18);
            int[] prior=null;
            for(int round=0;round<3;round++){
                if(round>0){s.beginRound();mirror.beginRound();}
                int[] now=slots(s);
                must(Arrays.equals(now,slots(mirror)),"loadout must be seed-driven, not by difficulty");
                boolean[] used=new boolean[Arsenal.ALL.length];used[own]=true;
                Game.Frame f=new Game.Frame(s,false);
                must(f.actors.length==n,"all start-of-round NPC visuals published");
                for(int id=1;id<=n;id++){
                    Simulation.Actor a=s.actors[id];
                    NpcLoadout kit=a.kit;
                    must(kit.item==Arsenal.ALL[kit.slot]&&kit.rounds==kit.item.mag&&kit.item.mag>0,
                        "catalog match and full magazine");
                    must(!used[kit.slot],"duplicate catalog slot in round "+round);
                    used[kit.slot]=true;
                    must(prior==null||kit.slot!=prior[id-1],"new round changes every NPC's model");
                    Game.ActorView view=f.actors[id-1];
                    must(view.team==a.team&&view.weapon==kit.slot&&view.weaponSkin==kit.skin&&
                        kit.skin>=0&&kit.skin<kit.item.skins.length,
                        "immutable frame carries the actual model and finish");
                    seen[a.team][kit.slot]=true;tally[a.team][kit.slot]++;assignments++;
                }
                prior=now;redeals++;
            }
        }
        for(int team=0;team<2;team++)for(int slot=0;slot<Arsenal.ALL.length;slot++)
            must(seen[team][slot],"no seeded draft chose slot "+slot+" for team "+team);
        Simulation r=new Simulation(MapData.ALL[0],spec(8),157,11);
        Random old=new Random(157);old.nextInt(); // TeamPlanner.reset() only
        must(r.rng.nextLong()==old.nextLong(),"cosmetic/kit draws must not consume gameplay PRNG");
        System.out.printf("Draft: %d rounds, %d assignments, all %d catalog models on both teams; min counts %d/%d.%n",
            redeals,assignments,Arsenal.ALL.length,Arrays.stream(tally[0]).min().getAsInt(),Arrays.stream(tally[1]).min().getAsInt());
    }
    private static Simulation lane(MapData m,String model){
        int wanted=Arsenal.indexOf(model);
        Simulation s=null;
        for(int seed=1;seed<300;seed++){
            Simulation p=new Simulation(m,spec(8),47291L+seed,1,1);
            if(p.actors[1].kit.slot==wanted){s=p;break;}
        }
        if(s==null)throw new AssertionError("representative model not drafted");
        while(s.phase==Simulation.COUNTDOWN)step(s);
        Simulation.Actor npc=s.actors[1],me=s.actors[0];
        int home=s.director.planner.target(npc,false);
        npc.x=home%m.width+.5f;npc.z=home/m.width+.5f;npc.wait=0;npc.canThrow=false;
        for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-2;x++){
            float xx=x+.5f,zz=z+.5f,d=(float)Math.hypot(npc.x-xx,npc.z-zz);
            if(d<3.70f||d>6||m.solid(x,z)||!s.canSee(npc.x,EYE,npc.z,xx,EYE,zz))continue;
            me.x=xx;me.z=zz;npc.yaw=Simulation.angle(xx-npc.x,zz-npc.z);
            return s;
        }
        throw new AssertionError("open island near the job");
    }
    private static float lightCadence(MapData m,String model){
        Simulation s=lane(m,model);
        Simulation.Actor a=s.actors[1];NpcLoadout kit=a.kit;
        float first=-1;
        for(int i=1;i<=200;i++){
            int prior=s.director.reactionShots,ammo=kit.rounds,noise=s.botSeq;
            step(s);
            if(s.director.reactionShots>prior){
                must(kit.rounds==ammo-1,"a visible shot/hit or miss must spend one actual magazine count");
                must(s.botSeq==noise+1&&s.actors[s.botDirection].kit.slot==kit.slot,"sound event refers to the same equipped actor");
                if(first>=0)return i*DT-first;
                first=i*DT;
            }
        }
        throw new AssertionError("second active shot");
    }
    private static void reload(MapData m){
        Simulation s=lane(m,"double-barrel");
        Simulation.Actor a=s.actors[1];NpcLoadout kit=a.kit;
        must(kit.rounds==2,"two-slot game profile");
        int empty=-1;
        for(int i=1;i<=300;i++){
            int prior=s.director.reactionShots;
            step(s);
            if(empty<0&&kit.rounds==0){
                must(s.director.reactionShots==2,"real shots emptied the selected magazine");
                empty=i;
            }else if(empty>=0){
                float elapsed=(i-empty)*DT;
                if(elapsed+1e-4f<kit.item.reload)
                    must(kit.rounds==0&&s.director.reactionShots==prior,"no NPC fire during catalog reload duration");
                if(s.director.reactionShots==3){
                    must(elapsed+1e-4f>=kit.item.reload&&elapsed<kit.item.reload+.22f&&kit.rounds==1,
                        "same NPC resumes only after its item's reload");
                    return;
                }
            }
        }
        throw new AssertionError("reload then fire during ordinary open contact");
    }
    private static void spectator(){
        Simulation s=new Simulation(MapData.ALL[0],spec(8),719,11);
        while(s.phase==Simulation.COUNTDOWN)step(s);
        s.hurt(s.actors[0],100);
        SpectatorCamera camera=new SpectatorCamera(s);camera.update(.05f);
        Game.Frame first=new Game.Frame(s,false,camera);
        must(first.spectating&&first.watchedId>0&&first.watchedWeapon==s.actors[first.watchedId].kit.slot,
            "third-person target info names the same equipment as its model");
        must(camera.switchBy(1),"another living ally");
        Game.Frame next=new Game.Frame(s,false,camera);
        must(next.watchedId!=first.watchedId&&next.watchedWeapon!=first.watchedWeapon&&
            next.watchedWeapon==s.actors[next.watchedId].kit.slot,"target switch changes the equipped label");
    }
    public static void main(String[] args){
        draft();
        for(MapData m:MapData.ALL){
            float fast=lightCadence(m,"m249"),slow=lightCadence(m,"awp");
            must(slow>fast+.10f,"catalog cadence divergence on repeat, not first LOS response");
            reload(m);
            System.out.printf("%s: second shot after %.2f/%.2f game seconds by model; real spent/reloaded game magazine.%n",
                m.name,fast,slow);
        }
        spectator();
        System.out.println("NpcLoadoutTest: no duplicates in either team, real shots, stable world frame and spectator label.");
    }
}
