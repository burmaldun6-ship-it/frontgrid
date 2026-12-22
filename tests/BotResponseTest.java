package com.dotstudio.frontgrid;

/** Targeted supplements to the real-round playtest. No fixture changes anybody's HP. */
public final class BotResponseTest {
    private static final float DT=.04f,EYE=BotDirector.SIGHT_HEIGHT;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static void tick(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    private static Simulation post(MapData m,int level){
        Simulation s=new Simulation(m,BotFieldTest.ITEM,4401,1,level);
        while(s.phase==Simulation.COUNTDOWN)tick(s);
        Simulation.Actor npc=s.actors[1];
        int tile=s.director.planner.target(npc,false);
        npc.x=tile%m.width+.5f;npc.z=tile/m.width+.5f;npc.wait=0f;
        return s;
    }
    private static void placePlayer(Simulation s,boolean visible){
        Simulation.Actor npc=s.actors[1],human=s.actors[0];
        for(int z=2;z<s.map.height-2;z++)for(int x=2;x<s.map.width-2;x++){
            float xx=x+.5f,zz=z+.5f,d=(float)Math.hypot(npc.x-xx,npc.z-zz);
            if(d<3.45f||d>(visible?6f:8.7f)||s.map.solid(x,z)||s.canSee(npc.x,EYE,npc.z,xx,EYE,zz)!=visible)continue;
            human.x=xx;human.z=zz;npc.yaw=Simulation.angle(xx-npc.x,zz-npc.z);return;
        }
        throw new AssertionError(s.map.name+" no suitable "+(visible?"open":"occluded")+" fixture by relay");
    }
    private static float firstFlash(Simulation s,float limit){
        int shots=s.director.reactionShots;
        for(int i=1;i<=Math.ceil(limit/DT);i++){
            tick(s);BotDirector.Flash f=s.director.flash(1);
            if(f!=null){
                must(s.director.reactionShots>shots&&f.life>0&&
                    s.line(f.x,EYE,f.z,f.endX,EYE,f.endZ),"world shot references real and clear action");
                return i*DT;
            }
        }
        return -1;
    }
    private static void flashAndMist(MapData m){
        float[] time=new float[3];
        for(int level=0;level<3;level++){
            Simulation s=post(m,level);
            placePlayer(s,true);
            Simulation.Actor a=s.actors[1],o=s.actors[0];
            float mx=(a.x+o.x)*.5f,mz=(a.z+o.z)*.5f;
            ArenaSystems.Effect cloud=new ArenaSystems.Effect(ArenaSystems.CLOUD,0,mx,.115f,mz,2.38f,8.35f);
            s.arena.effects.add(cloud);
            float suppressed=firstFlash(s,1.52f);
            must(suppressed<0&&s.botSeq==0&&o.hp==100&&a.canThrow,m.name+" smoke: no NPC shot/miss/throw on "+level);
            s.arena.effects.clear();a.yaw=Simulation.angle(o.x-a.x,o.z-a.z);
            time[level]=firstFlash(s,.72f);
            must(time[level]>0&&s.botSeq>0,m.name+" visible contact creates world flash and audible output on "+level);
        }
        must(time[0]>time[1]&&time[1]>time[2],m.name+" difficulty did not change verified response delay");
        Simulation s=post(m,2);
        Simulation.Actor a=s.actors[1],o=s.actors[0];
        o.x=a.x+.44f;o.z=a.z;
        s.arena.effects.add(new ArenaSystems.Effect(ArenaSystems.CLOUD,0,a.x+.22f,.115f,a.z,2.38f,8.35f));
        must(s.line(a.x,EYE,a.z,o.x,EYE,o.z)&&!s.canSee(a.x,EYE,a.z,o.x,EYE,o.z),"even very close contact is occluded");
        must(firstFlash(s,1.0f)<0&&o.hp==100,m.name+" close mist is not treated as a transparent gap");
    }
    private static void wallSound(MapData m){
        Simulation s=post(m,2),quiet=post(m,2);
        Simulation.Actor a=s.actors[1],o=s.actors[0];
        boolean found=false;
        for(int[] spawn:m.spawnB){
            a.x=spawn[0]+.5f;a.z=spawn[1]+.5f;
            int[] path=s.director.planner.path(a,s.cell(a.x,a.z),s.director.planner.target(a,false),-1);
            if(path.length<4)continue;
            outer: for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-2;x++){
                float xx=x+.5f,zz=z+.5f,d=(float)Math.hypot(a.x-xx,a.z-zz);
                if(d<3.45f||d>8.85f||m.solid(x,z))continue;
                for(int i=0;i<4;i++)if(s.canSee(path[i]%m.width+.5f,EYE,path[i]/m.width+.5f,xx,EYE,zz))continue outer;
                o.x=xx;o.z=zz;found=true;break outer;
            }
            if(found)break;
        }
        must(found,m.name+" stable hidden/noise fixture");
        a.yaw=Simulation.wrap(Simulation.angle(o.x-a.x,o.z-a.z)+74f);
        quiet.actors[1].x=a.x;quiet.actors[1].z=a.z;quiet.actors[1].yaw=a.yaw;
        quiet.actors[0].x=o.x;quiet.actors[0].z=o.z;
        // Real source snapshot. It may make the actor turn toward the estimated
        // tile, never shoot the source if its actual line is blocked.
        s.lastPlayerNoiseSeq++;s.playerNoiseRadius=14f;s.playerNoiseX=o.x;s.playerNoiseZ=o.z;
        tick(s);tick(quiet);
        must(Math.abs(a.yaw-quiet.actors[1].yaw)>.4f,m.name+" noise does nudge the model's attention");
        must(firstFlash(s,.62f)<0&&s.director.utilityThrows==0&&o.hp==100,m.name+" no blind fire based on noise");
    }
    private static void botUtilityChecks(MapData map){
        for(int level=0;level<3;level++){
            Simulation s=new Simulation(map,BotFieldTest.ITEM,22,1,level);
            s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-8f;
            Simulation.Actor me=s.actors[0],npc=s.actors[1];
            int post=s.director.planner.target(npc,false);
            npc.x=post%map.width+.5f;npc.z=post/map.width+.5f;npc.wait=0f;
            boolean found=false;
            outer: for(int z=2;z<map.height-2;z++)for(int x=2;x<map.width-2;x++){
                float d=(float)Math.hypot(x+.5f-npc.x,z+.5f-npc.z);
                if(d<3.6f||d>5f||map.solid(x,z)||!s.canSee(npc.x,1.3f,npc.z,x+.5f,1.3f,z+.5f))continue;
                me.x=x+.5f;me.z=z+.5f;npc.yaw=Simulation.angle(me.x-npc.x,me.z-npc.z);found=true;break outer;
            }
            must(found,map.name+" utility fixture is visible at the NPC job post");
            boolean trail=false,wave=false;
            for(int i=0;i<100&&s.phase==Simulation.ACTIVE;i++){
                s.step(.035f,0f,0f,0f,0f,false,false,false,false);
                for(ArenaSystems.Effect e:s.arena.effects)if(e.owner==npc.id){
                    if(e.kind==ArenaSystems.PULSE&&e.snapshotTrail().length>=9)trail=true;
                    if(e.kind==ArenaSystems.WAVE)wave=true;
                }
            }
            must(s.director.utilityThrows==1&&s.arena.tossSeq==1&&!npc.canThrow,
                map.name+" lone NPC uses exactly one visible charge on level "+level);
            must(trail&&wave&&s.arena.stock[0]==1&&s.arena.stock[1]==1,
                map.name+" NPC's charge leaves a trail and activates without using player stock");
            s.beginRound();must(s.actors[1].canThrow&&s.arena.effects.isEmpty(),"bot kit resets at next round");
        }
    }
    public static void main(String[] args){
        for(MapData m:MapData.ALL){flashAndMist(m);wallSound(m);botUtilityChecks(m);
            System.out.println(m.name+" :: all three difficulty response windows, visible world cue, smoke (including close), wall/noise safety, and 1x1 stock/trail/effect");}
    }
}
