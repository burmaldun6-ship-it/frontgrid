package com.dotstudio.frontgrid;

import java.util.HashSet;
import java.util.Set;

public final class BotRosterTest {
    private static final Simulation.Spec GUN=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
    private static void tick(Simulation s,float dt){s.step(dt,0,0,0,0,false,false,false,false);}
    private static void silenceBots(Simulation s){for(int i=1;i<s.actors.length;i++)s.actors[i].wait=100f;}
    private static void active(Simulation s){for(int i=0;i<Math.round(Simulation.PREP_SECONDS/.04f)+5;i++)tick(s,.04f);must(s.phase==Simulation.ACTIVE,"countdown must end");}
    private static void uniqueSpawns(Simulation s){
        Set<Integer> cells=new HashSet<>();
        for(Simulation.Actor a:s.actors){
            int x=(int)a.x,z=(int)a.z;
            must(cells.add(s.cell(a.x,a.z)),"duplicate spawn");
            must(a.hp==100&&!s.map.solid(x,z)&&s.map.tile(x,z)==(a.team==0?'A':'B'),"bad spawn or wrong team");
            must((a.id<s.roster.mint)==(a.team==0),"actor indexed into wrong team");
        }
        must(s.alive(0)==s.roster.mint&&s.alive(1)==s.roster.amber,"full team counts on respawn");
    }
    private static void matches(MapData m,int bots){
        Simulation s=new Simulation(m,GUN,93474+bots,bots);
        String label=m.name+" / bots "+bots;
        int mint=(1+bots)/2,amber=1+bots-mint;
        must(s.actors.length==bots+1&&s.roster.allies()==mint-1&&s.roster.mint==mint&&s.roster.amber==amber,label);
        int hit=0;
        for(int round=1;round<=Simulation.FIRST_TO;round++){
            if(round>1)s.beginRound();
            must(s.round==round&&s.phase==Simulation.COUNTDOWN&&s.scoreA==round-1&&s.scoreB==0,label+" round advance");
            must(s.ammo==GUN.mag&&s.reserve==GUN.reserve&&s.magTime==0,label+" ammo reset");
            uniqueSpawns(s);
            for(Simulation.Actor a:s.actors){
                Simulation.Actor other=s.actors[a.team==0?mint:0];
                int from=s.cell(a.x,a.z),to=s.cell(other.x,other.z);
                int[] route=s.route(from,to);
                must(route.length>1&&route[0]==from&&route[route.length-1]==to,label+" path");
                for(int i=1;i<route.length;i++)
                    must(Math.abs(route[i]%m.width-route[i-1]%m.width)+Math.abs(route[i]/m.width-route[i-1]/m.width)==1,
                         label+" adjacent path");
            }
            active(s);silenceBots(s);
            Simulation.Actor enemy=s.actors[mint];float x=enemy.x,z=enemy.z;
            s.actors[0].hp=90;
            for(int i=0;i<75;i++){
                tick(s,.04f);
                for(Simulation.Actor a:s.actors)
                    must(!m.solid((int)a.x,(int)a.z),label+" actor never enters a wall");
            }
            if(Math.hypot(enemy.x-x,enemy.z-z)>.3)hit++;
            for(Simulation.Actor a:s.actors)if(a.team==1)a.hp=0;
            tick(s,.02f);tick(s,.03f);
            must(s.phase==Simulation.RESULT&&s.winner==0&&s.scoreA==round&&s.scoreB==0,label+" result");
        }
        must(hit>0,label+" live bot movement");
        must(s.matchOver()&&s.scoreA==Simulation.FIRST_TO,label+" first to four");

        // On uneven teams, full surviving fractions and equal average health mean a draw.
        Simulation t=new Simulation(m,GUN,33,bots);
        active(t);silenceBots(t);t.clock=.001f;
        tick(t,.02f);
        must(t.winner==Simulation.DRAW&&t.scoreA==0&&t.scoreB==0,label+" timeout draw");
        t.beginRound();active(t);silenceBots(t);
        t.actors[0].hp=60;t.clock=.001f;
        tick(t,.02f);
        must(t.winner==1&&t.scoreB==1,label+" normalized remaining health");
        t.beginRound();active(t);silenceBots(t);
        for(Simulation.Actor a:t.actors)if(a.team==0)a.hp=0;
        tick(t,.02f);
        must(t.winner==1&&t.scoreB==2&&t.phase==Simulation.RESULT,label+" no living allies");
    }
    public static void main(String[] args){
        must(new MatchRoster(-200).botCount==1&&new MatchRoster(200).botCount==11,"range clamp");
        must(new MatchRoster(7).sizeLabel().equals("4×4")&&MatchRoster.DEFAULT_BOTS==7,"default 4×4");
        must(new MatchRoster(6).sizeLabel().equals("3×4"),"even bot count has extra rival");
        for(MapData map:MapData.ALL) {
            for(int bots=MatchRoster.MIN_BOTS;bots<=MatchRoster.MAX_BOTS;bots++)matches(map,bots);
            System.out.println(map.name+" :: all 11 bot counts / distinct respawns / paths / bot movement / scoring / timed draws");
        }
        System.out.printf("BotRosterTest: %d map/roster combinations, 4 rotated rounds per combination; default 4×4 preserved.%n",MapData.ALL.length*11);
    }
}

