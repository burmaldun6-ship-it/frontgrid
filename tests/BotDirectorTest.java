package com.dotstudio.frontgrid;

public final class BotDirectorTest {
    private static final Simulation.Spec GUN=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
    private static void tick(Simulation s){s.step(.04f,0,0,0,0,false,false,false,false);}
    private static int firstResponse(MapData m,int level){
        Simulation s=new Simulation(m,GUN,4051,1,level);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        boolean placed=false;
        for(int z=2;z<m.height-2&&!placed;z++)for(int x=2;x<m.width-7&&!placed;x++){
            boolean walk=true;
            for(int i=0;i<6;i++)walk &= !m.solid(x+i,z);
            if(!walk)continue;
            Simulation.Actor me=s.actors[0],npc=s.actors[1];
            me.x=x+.5f;me.z=z+.5f;
            npc.x=x+4.5f;npc.z=z+.5f;npc.yaw=270;npc.wait=0;placed=true;
        }
        must(placed,m.name+" suitable visible fixture");
        for(int i=1;i<=100;i++){tick(s);if(s.director.reactionShots>0)return i;}
        throw new AssertionError(m.name+" NPC did not respond for level "+level);
    }
    private static void liveness(MapData m,int level){
        boolean reached=false;
        int shots=0,flanks=0,shared=0;
        for(int seed=42;seed<44;seed++){
            Simulation s=new Simulation(m,GUN,seed,7,level);
            s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
            for(int i=0;i<1800&&s.phase==Simulation.ACTIVE;i++){
                tick(s);
                for(Simulation.Actor a:s.actors){
                    must(!m.solid((int)a.x,(int)a.z),m.name+" actor left walkable tiles");
                    if(a.id>0&&Math.hypot(a.x-m.relayX-.5,a.z-m.relayZ-.5)<2.2)reached=true;
                }
            }
            shots+=s.director.reactionShots;flanks+=s.director.flankMoves;shared+=s.director.sharedCalls;
        }
        must(reached&&shots>0,m.name+" bots must advance to relay and engage on all difficulties");
        if(level==2)must(flanks>0&&shared>0,m.name+" hard bots must use waypoints and shared observations");
        else must(flanks==0&&shared==0,m.name+" easy/normal should not use hard coordination");
    }
    private static void coverResponse(MapData m){
        // Locate a tiny deterministic arrangement with visible contact and one screened side tile.
        Simulation probe=new Simulation(m,GUN,4051,1,1);
        for(int z=3;z<m.height-3;z++)for(int x=3;x<m.width-7;x++){
            if(m.solid(x,z)||m.solid(x+4,z))continue;
            if(!probe.line(x+.5f,1.3f,z+.5f,x+4.5f,1.3f,z+.5f))continue;
            boolean found=false;
            for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=2;dx++){
                if(m.solid(x+dx,z+dz)||probe.line(x+4.5f,1.3f,z+.5f,x+dx+.5f,1.3f,z+dz+.5f))continue;
                int[] route=probe.route(z*m.width+x,(z+dz)*m.width+x+dx);
                if(route.length>=2&&route.length<=6)found=true;
            }
            if(!found)continue;
            int[] choice=new int[3];
            for(int level=0;level<3;level++){
                Simulation s=new Simulation(m,GUN,4051,1,level);
                s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
                Simulation.Actor me=s.actors[0],npc=s.actors[1];
                me.x=x+4.5f;me.z=z+.5f;npc.x=x+.5f;npc.z=z+.5f;
                npc.yaw=90;npc.hp=30;npc.wait=5;
                for(int i=0;i<10;i++)tick(s);
                choice[level]=s.director.coverMoves;
            }
            if(choice[1]>0&&choice[2]>0){
                must(choice[0]==0,m.name+" easy bots should not use priority cover");
                return;
            }
        }
        throw new AssertionError(m.name+" normal and hard bots did not choose a screened tile");
    }
    public static void main(String[] args){
        for(MapData m:MapData.ALL){
            int easy=firstResponse(m,0),normal=firstResponse(m,1),hard=firstResponse(m,2);
            must(easy>normal&&normal>hard,m.name+" expected strict ordering for reaction ("+easy+", "+normal+", "+hard+")");
            for(int level=0;level<3;level++)liveness(m,level);
            coverResponse(m);
            System.out.printf("%s :: response ticks %d/%d/%d, relay movement/contacts and hard-only teamwork passed%n",m.name,easy,normal,hard);
        }
    }
}

