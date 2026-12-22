package com.dotstudio.frontgrid;

import java.lang.reflect.Method;
import java.util.Locale;

/** Real product kit and fixed routes on each game map, independent of the tuning internals. */
public final class AimEntryComparison {
    private static final int RUNS=144, WARM=24;
    private static final float DT=.02f, DIST=13f;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static int[] lane(MapData map){
        for(int z=2;z<map.height-2;z++)for(int x=2;x<map.width-2;x++)
            for(int[] d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}){
                boolean clean=true;
                for(int i=0;i<17;i++){
                    char q=map.tile(x+d[0]*i,z+d[1]*i);
                    if(q!='.'&&q!='A'&&q!='B'&&q!='C'){clean=false;break;}
                }
                if(clean)return new int[]{x,z,d[0],d[1]};
            }
        throw new AssertionError("Needs an unobstructed arcade test lane "+map.name);
    }
    private static boolean once(MapData map,Simulation.Spec kit,long seed,boolean walk,boolean aim,int[] lane){
        Simulation sim=new Simulation(map,kit,seed,1,0);
        Simulation.Actor player=sim.actors[0], foe=sim.actors[1];
        sim.phase=Simulation.ACTIVE; sim.clock=Simulation.ROUND_SECONDS;
        final float x=lane[0]+.5f,z=lane[1]+.5f;
        player.x=x;player.z=z;player.yaw=Simulation.angle(lane[2],lane[3]);player.pitch=0;
        foe.wait=1000;foe.hp=1000;foe.canThrow=false;
        for(int i=0;i<WARM;i++){
            // Keep the comparison about dispersion, not accidental target movement away from the screen centre.
            foe.x=player.x+lane[2]*DIST;foe.z=player.z+lane[3]*DIST;
            sim.step(DT,0,walk?1:0,0,0,false,false,false,aim);
        }
        final double travelled=Math.hypot(player.x-x,player.z-z);
        must(walk?travelled>.50:travelled<.0001,"touch intent must produce actual movement");
        foe.x=player.x+lane[2]*DIST;foe.z=player.z+lane[3]*DIST;
        must(sim.canSee(player.x,Simulation.EYE,player.z,foe.x,1.49f,foe.z),"no obscured sight line");
        final int before=sim.ammo, health=foe.hp, shot=sim.shotSeq;
        sim.step(DT,0,walk?1:0,0,0,true,true,false,aim);
        must(sim.shotSeq==shot+1&&sim.ammo==before-1,"real production shot consumed stock");
        must(sim.shotHit==(foe.hp<health),"actual hit score, not a cursor or audio proxy");
        return sim.shotHit;
    }
    public static void main(String[] args)throws Exception{
        int wp=Arsenal.indexOf("awp");
        must(wp>=0,"AWP kit exists");
        Method spec=Game.class.getDeclaredMethod("spec",Arsenal.Weapon.class);
        spec.setAccessible(true);
        Simulation.Spec kit=(Simulation.Spec)spec.invoke(null,Arsenal.ALL[wp]);
        System.out.println("map,motion,sight,hits,attempts,rate");
        int count=args.length==0?MapData.ALL.length:Math.min(MapData.ALL.length,Integer.parseInt(args[0]));
        for(int m=0;m<count;m++){
            MapData map=MapData.ALL[m];int[] lane=lane(map);
            for(boolean walk:new boolean[]{false,true})for(boolean aim:new boolean[]{false,true}){
                int hit=0;
                for(int n=0;n<RUNS;n++)if(once(map,kit,0x4519abL+m*10007L+n*3917L,walk,aim,lane))hit++;
                System.out.printf(Locale.ROOT,"%d,%s,%s,%d,%d,%.5f%n",m,walk?"walk":"still",aim?"ads":"hip",hit,RUNS,hit/(double)RUNS);
            }
        }
    }
}
