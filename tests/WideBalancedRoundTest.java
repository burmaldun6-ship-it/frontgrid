package com.dotstudio.frontgrid;

import java.util.Arrays;
import java.util.Locale;

/** The real "Поровну" constructor can differ from legacy fixture team sizes at even bot counts. */
public final class WideBalancedRoundTest {
    private static void must(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        int count=0;
        for(int map=3;map<MapData.ALL.length;map++){
            MapData arena=ArenaSelection.at(map);float slowest=0;
            for(int bots=MatchRoster.MIN_BOTS;bots<=MatchRoster.MAX_BOTS;bots++)for(int tier=0;tier<Settings.DIFFICULTIES.length;tier++){
                int seed=2027+bots*43+tier;
                Simulation s=new Simulation(arena,BotFieldTest.ITEM,seed,bots,tier,MatchMode.DEATHMATCH,18,false);
                int rosterA=1+bots/2,rosterB=bots-bots/2;
                must(s.roster.mint==rosterA&&s.roster.amber==rosterB,"actual balanced entry must split NPCs");
                Simulation.Actor[] people=s.actors.clone();
                while(s.phase==Simulation.COUNTDOWN)s.step(.05f,0,0,0,0,false,false,false,false);
                for(int tick=0;tick<7800&&s.phase==Simulation.ACTIVE;tick++)s.step(.05f,0,0,0,0,false,false,false,false);
                must(s.phase==Simulation.RESULT,arena.name+" wide balanced DM did not resolve: "+bots+" bots, tier "+tier+", seed "+seed);
                must(s.alive(0)==0||s.alive(1)==0,"elimination match cannot be concluded by a time limit");
                must(Arrays.equals(people,s.actors),"elimination match cannot respawn or swap NPCs midway");
                slowest=Math.max(slowest,s.clock);count++;
            }
            System.out.printf(Locale.ROOT,"%s: %d unmodified wide balanced DM rounds, slowest %.2f game s.%n",
                arena.name,Settings.DIFFICULTIES.length*(MatchRoster.MAX_BOTS-MatchRoster.MIN_BOTS+1),slowest);
        }
        must(count==110,"two large grounds × 11 real lobby sizes × five bot levels");
        System.out.println("PASS: public roster counts, natural elimination, no timer victory or respawn.");
    }
}
