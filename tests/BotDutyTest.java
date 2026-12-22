package com.dotstudio.frontgrid;

/** Objective handoffs, real obstruction/visible-contact detours, and no tracking through walls. */
public final class BotDutyTest {
    private static void must(boolean v,String msg){if(!v)throw new AssertionError(msg);}
    private static Simulation active(MapData m,int bots,int level,int seed){
        Simulation s=new Simulation(m,BotFieldTest.ITEM,seed,bots,level);
        while(s.phase==Simulation.COUNTDOWN)BotFieldTest.step(s);
        return s;
    }
    private static int cell(Simulation s,Simulation.Actor a){return s.cell(a.x,a.z);}
    private static void put(Simulation s,Simulation.Actor a,int tile){
        a.x=tile%s.map.width+.5f;a.z=tile/s.map.width+.5f;
    }
    private static Simulation.Actor job(Simulation s,int team,int kind){
        for(Simulation.Actor a:s.actors)if(a.id!=0&&a.team==team&&a.alive()&&s.director.planner.job(a.id).kind==kind)return a;
        return null;
    }
    private static void roster(MapData m){
        for(int total=1;total<=11;total++)for(int level=0;level<3;level++){
            Simulation s=active(m,total,level,total*7);
            TeamPlanner p=s.director.planner;
            for(int team=0;team<2;team++){
                int bots=team==0?s.roster.mint-1:s.roster.amber;
                for(int left=bots;left>=0;left--){
                    p.updateRoster();
                    int assigned=0,cap=0;boolean[] taken=new boolean[6];
                    for(Simulation.Actor a:s.actors)if(a.id>0&&a.team==team&&a.alive()){
                        TeamPlanner.Job j=p.job(a.id);must(j.kind>=0&&j.kind<left&&!taken[j.kind],m.name+" duplicate/missing job");
                        taken[j.kind]=true;assigned++;int goal=p.target(a,false);
                        if(p.isRunner(a.id))cap++;
                        must(s.route(cell(s,a),goal).length>0,m.name+" reachable job");
                    }
                    must(assigned==left&&cap==Math.min(1,left),m.name+" no phantom capturer / one primary");
                    if(left>=3){
                        int a=p.job(job(s,team,1).id).side,b=p.job(job(s,team,2).id).side;
                        must(a==-b,m.name+" distinct wings survive losses");
                    }
                    if(left>0)job(s,team,TeamPlanner.RUNNER).hp=0;
                }
            }
        }
    }
    private static int activeClaimants(Simulation s,int team){
        int n=0;TeamPlanner p=s.director.planner;
        for(Simulation.Actor a:s.actors)if(a.id>0&&a.team==team&&a.alive()){
            int t=p.target(a,false);if(s.arena.inRelay(t%s.map.width+.5f,t/s.map.width+.5f))n++;
        }
        return n;
    }
    private static void publicRelay(MapData m,int team){
        Simulation s=active(m,11,2,42);
        TeamPlanner p=s.director.planner;s.clock=Simulation.ROUND_SECONDS-10f;
        Simulation.Actor carrier=job(s,team,TeamPlanner.RUNNER),owner=job(s,1-team,TeamPlanner.RUNNER);
        int relay=s.map.relayZ*s.map.width+s.map.relayX;
        must(activeClaimants(s,team)==1,m.name+" initial capture cap");
        int old=cell(s,carrier);
        put(s,carrier,relay);s.arena.step(.05f);
        must(s.arena.holder==team&&activeClaimants(s,team)==1,m.name+" secure without mass collapse");
        for(int k=1;k<=2;k++){
            Simulation.Actor wing=job(s,team,k);must(p.job(wing.id).goal==p.job(wing.id).guard,m.name+" wings hold outer exits");
        }
        put(s,carrier,old);put(s,owner,relay);s.arena.step(.37f*s.flagSeconds);
        must(s.arena.holder==1-team&&activeClaimants(s,team)==2,m.name+" urgent recovery reserves only one extra");
        put(s,carrier,relay);s.arena.step(.05f);
        must(s.arena.contested&&activeClaimants(s,team)==2,m.name+" contested does not pull all jobs");
        for(int k=1;k<=2;k++){
            TeamPlanner.Job wing=p.job(job(s,team,k).id);must(wing.goal==wing.reply,m.name+" contested uses outer posts");
        }
        // Capture really ends this ruleset; there is no invented post-capture combat.
        put(s,carrier,old);
        if(1-team==0)s.arena.captureA=.999f;else s.arena.captureB=.999f;
        BotFieldTest.step(s);must(s.phase==Simulation.RESULT&&s.winner==1-team,m.name+" capture completes");
        float[] x=new float[s.actors.length],z=x.clone();for(Simulation.Actor a:s.actors){x[a.id]=a.x;z[a.id]=a.z;}
        for(int i=0;i<30;i++)BotFieldTest.step(s);
        for(Simulation.Actor a:s.actors)must(a.x==x[a.id]&&a.z==z[a.id],m.name+" result frozen");
        s.beginRound();must(s.phase==Simulation.COUNTDOWN&&s.arena.holder<0&&s.arena.claimed<0,m.name+" next round reset");
        must(activeClaimants(s,team)==1,m.name+" no stale support job");
    }
    private static void humanAlreadyScores(MapData m){
        Simulation s=active(m,7,2,42);s.clock=Simulation.ROUND_SECONDS-10f;
        put(s,s.actors[0],m.relayZ*m.width+m.relayX);s.arena.step(.05f);
        must(activeClaimants(s,0)==0&&activeClaimants(s,1)==1,m.name+" human scores: ally guards exit instead of stacking");
        put(s,s.actors[0],m.spawnA[0][1]*m.width+m.spawnA[0][0]);s.arena.step(.05f);
        must(activeClaimants(s,0)==1,m.name+" human leaves: NPC takes over");
    }
    /** Independent BFS: straight-line closeness is not map progress in a station with zig-zag barriers. */
    private static int[] walkRemaining(MapData m,int goal,int impassable){
        int[] dist=new int[m.width*m.height],queue=new int[dist.length];
        java.util.Arrays.fill(dist,-1);
        int head=0,tail=0;queue[tail++]=goal;dist[goal]=0;
        while(head<tail){
            int k=queue[head++],x=k%m.width,z=k/m.width;
            for(int d=0;d<4;d++){
                int nx=x+(d==0?1:d==1?-1:0),nz=z+(d==2?1:d==3?-1:0);
                if(m.solid(nx,nz))continue;
                int next=nz*m.width+nx;
                if(next!=impassable&&dist[next]<0){dist[next]=dist[k]+1;queue[tail++]=next;}
            }
        }
        return dist;
    }
    private static void blocked(MapData m){
        Simulation s=active(m,3,2,42);Simulation.Actor a=s.actors[1],human=s.actors[0];
        TeamPlanner p=s.director.planner;int wanted=p.target(a,false);
        // Insert a stationary friend only AFTER the mover has committed to its original path.
        // Look for a real square branch on this authored board, not a mock navigation function.
        for(int v=0;v<m.width*m.height;v++){
            if(m.solid(v%m.width,v/m.width))continue;
            double radius=Math.hypot(v%m.width-m.relayX,v/m.width-m.relayZ);
            if(radius<6||radius>10)continue;
            int[] original=p.path(a,v,wanted,-1);if(original.length<6)continue;
            int block=original[1];int[] alternative=p.path(a,v,wanted,block);
            if(alternative.length<3||alternative[1]==block||alternative.length>original.length+4)continue;
            int[] remaining=walkRemaining(m,wanted,block);
            int startRemaining=remaining[v];
            must(startRemaining>=2,"alternate path is actually connected");
            put(s,a,v);p.target(a,false);
            BotFieldTest.step(s);
            put(s,human,block);
            boolean detour=false;int before=s.director.blockReroutes;
            for(int i=0;i<100&&s.phase==Simulation.ACTIVE;i++){
                BotFieldTest.step(s);int cur=cell(s,a);
                boolean onOriginal=false;for(int u:original)if(u==cur)onOriginal=true;
                if(!onOriginal&&s.director.blockReroutes>before)detour=true;
                if(detour&&cur!=block&&p.job(a.id).goal==wanted&&remaining[cur]>=0&&remaining[cur]<=startRemaining-2){
                    System.out.printf("%s :: physical detour to the same target, %d → %d remaining walkable edges within %d input ticks.%n",
                        m.name,startRemaining,remaining[cur],i+1);
                    return;
                }
            }
            throw new AssertionError(m.name+" stationary blockage did not cause actual alternate cells and graph progress: "+
                v+" / "+block+" end "+cell(s,a)+" remaining "+startRemaining+" -> "+remaining[cell(s,a)]+
                " goal "+p.job(a.id).goal+" / "+wanted+" detour "+detour+" reroutes="+(s.director.blockReroutes-before));
        }
        throw new AssertionError(m.name+" no physical block fixture");
    }
    private static void visibleContact(MapData m){
        // Put a wing at its actual assigned outer post and present a visible tile-piece
        // there. The spare station must lead to real motion, not only an action counter.
        for(int seed=42;seed<48;seed++){
            Simulation s=active(m,7,2,seed);TeamPlanner p=s.director.planner;
            Simulation.Actor wing=job(s,1,1);TeamPlanner.Job j=p.job(wing.id);
            for(Simulation.Actor a:s.actors){if(a.id>0&&a.team==0)a.hp=0;a.wait=1000;}
            put(s,wing,j.post);j.entryDone=true;
            int start=cell(s,wing);
            for(int v=0;v<m.width*m.height;v++){
                float x=v%m.width+.5f,z=v/m.width+.5f,d=(float)Math.hypot(x-wing.x,z-wing.z);
                if(d<3f||d>6.3f||m.solid(v%m.width,v/m.width)||s.arena.inRelay(x,z)
                        ||!s.canSee(wing.x,1.3f,wing.z,x,1.3f,z))continue;
                put(s,s.actors[0],v);wing.yaw=Simulation.angle(x-wing.x,z-wing.z);
                float wx=wing.x,wz=wing.z;boolean spare=false;
                for(int i=0;i<24;i++){
                    BotFieldTest.step(s);
                    if(j.goal==j.extra)spare=true;
                    if(spare&&s.director.contactReroutes>0&&cell(s,wing)!=start&&Math.hypot(wing.x-wx,wing.z-wz)>.7)return;
                }
                break;
            }
        }
        throw new AssertionError(m.name+" no physical local detour after visible outer-post contact");
    }
    private static void hiddenContact(MapData m){
        Simulation one=active(m,1,2,99),two=active(m,1,2,99);
        Simulation.Actor npc=one.actors[1];
        int[] hidden={-1,-1};int found=0;
        for(int v=0;v<m.width*m.height&&found<2;v++){
            float x=v%m.width+.5f,z=v/m.width+.5f,d=(float)Math.hypot(x-npc.x,z-npc.z);
            if(d<4||d>14||m.solid(v%m.width,v/m.width)||one.arena.inRelay(x,z))continue;
            if(found==1&&Math.hypot(v%m.width-hidden[0]%m.width,v/m.width-hidden[0]/m.width)<3)continue;
            // Keep the entire first movement segment screened, not just its start.
            int[] path=one.director.planner.path(npc,cell(one,npc),one.director.planner.target(npc,false),-1);
            boolean concealed=true;for(int i=0;i<Math.min(4,path.length);i++)
                if(one.canSee(path[i]%m.width+.5f,1.3f,path[i]/m.width+.5f,x,1.3f,z))concealed=false;
            if(concealed)hidden[found++]=v;
        }
        must(found==2,m.name+" hidden test setup");put(one,one.actors[0],hidden[0]);put(two,two.actors[0],hidden[1]);
        for(int i=0;i<18;i++){
            for(Simulation s:new Simulation[]{one,two})must(!s.canSee(s.actors[1].x,1.3f,s.actors[1].z,s.actors[0].x,1.3f,s.actors[0].z),
                m.name+" hidden setup lost wall screen");
            BotFieldTest.step(one);BotFieldTest.step(two);
            Simulation.Actor a=one.actors[1],b=two.actors[1];
            must(a.x==b.x&&a.z==b.z&&a.yaw==b.yaw&&one.director.sharedCalls==0&&two.director.sharedCalls==0,
                m.name+" hidden positions influenced actor");
        }
    }
    public static void main(String[] args){
        for(MapData m:MapData.ALL){
            roster(m);publicRelay(m,0);publicRelay(m,1);humanAlreadyScores(m);blocked(m);visibleContact(m);hiddenContact(m);
            System.out.println(m.name+" :: rosters 1–11 and losses | capture/guard/recovery/freeze | physical detours | concealed-position invariance");
        }
    }
}
