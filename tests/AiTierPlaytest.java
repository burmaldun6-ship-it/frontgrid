package com.dotstudio.frontgrid;

import java.util.Arrays;

/** The shared seeded controller drives the same shipped match entry for every tier. */
public final class AiTierPlaytest {
    public static void main(String[] args){
        String revision=args[0];
        int[] sizes=Arrays.stream(args[1].split(",")).mapToInt(Integer::parseInt).toArray();
        boolean solo="solo".equals(args[2]);
        int slot=Arsenal.indexOf("m24");
        Arsenal.Weapon w=Arsenal.ALL[slot];
        Simulation.Spec spec=new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
            w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot);
        M24BotBenchmark.header();
        for(int m=0;m<MapData.ALL.length;m++)for(int size:sizes)for(int tier=2;tier<=4;tier++)
            for(int seed:M24BotBenchmark.SEEDS)for(boolean outside:new boolean[]{false,true}){
                Simulation s=new Simulation(MapData.ALL[m],spec,seed,size,tier,MatchMode.FLAG,18,solo);
                M24BotBenchmark.Round r=M24BotBenchmark.drive(s,seed,outside);
                if(r.earlySpawn!=0||r.duplicateTick!=0)
                    throw new AssertionError("opening or stagger guard broken: "+s.map.name+" tier "+tier);
                M24BotBenchmark.row(revision,m,size,tier,seed,outside,r);
            }
    }
}
