package com.dotstudio.frontgrid;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class LargeArenaContractTest {
    private static final float DT=.05f;
    private static final Simulation.Spec KIT=BotFieldTest.ITEM;
    private static int tests;
    private static void must(boolean v,String m){tests++;if(!v)throw new AssertionError(m);}
    private static int cell(MapData m,int x,int z){return z*m.width+x;}
    private static int[] flood(MapData m,int x,int z,boolean cutCenter){
        int[] dist=new int[m.width*m.height];Arrays.fill(dist,-1);
        ArrayDeque<Integer> q=new ArrayDeque<>();int first=cell(m,x,z);
        dist[first]=0;q.add(first);
        while(!q.isEmpty()){
            int at=q.remove(),xx=at%m.width,zz=at/m.width;
            for(int i=0;i<4;i++){
                int nx=xx+(i==0?1:i==1?-1:0),nz=zz+(i==2?1:i==3?-1:0);
                if(m.solid(nx,nz)||(cutCenter&&Math.hypot(nx-m.relayX,nz-m.relayZ)<7.0))continue;
                int next=cell(m,nx,nz);
                if(dist[next]<0){dist[next]=dist[at]+1;q.add(next);}
            }
        }
        return dist;
    }
    private static boolean contains(int[][] cells,int x,int z){
        for(int[] p:cells)if(p[0]==x&&p[1]==z)return true;
        return false;
    }
    private static int ground(MapData m){
        int count=0;for(int z=0;z<m.height;z++)for(int x=0;x<m.width;x++)if(!m.solid(x,z))count++;return count;
    }
    private static void tick(Simulation s,boolean work){
        s.step(DT,0,0,0,0,false,false,false,false,work);
    }
    private static void layout(MapData m,int limit,int width,int height){
        int open=ground(m),low=0;
        int[] d=flood(m,m.relayX,m.relayZ,false);
        for(int to:d)if(to>=0) low++;
        must(open>limit*1.35&&m.width>width&&m.height>height,"arena not materially larger");
        must(open==low,"isolated normal ground");
        int reds=0,blues=0;
        for(int[] a:m.spawnA)reds+=d[cell(m,a[0],a[1])];
        for(int[] b:m.spawnB)blues+=d[cell(m,b[0],b[1])];
        must(Math.abs(reds-blues)<=12,"objective first reach heavily favours a team");
        for(int[] a:m.spawnA){
            int[] around=flood(m,a[0],a[1],true);
            for(int[] b:m.blueStarts(11))
                must(around[cell(m,b[0],b[1])]>=0,"cannot reach all opposing starts when center is cut");
        }
        for(int z=m.relayZ-2;z<=m.relayZ+2;z++)for(int x=m.relayX-2;x<=m.relayX+2;x++)
            must(!m.solid(x,z),"cramped or covered goal zone");
        for(int team=0;team<2;team++)for(int side=-1;side<=1;side++){
            int p=m.routePin(team,side);must(d[p]>=2,"route pin lacks arena access");
        }
        System.out.printf(java.util.Locale.ROOT,"%s %d×%d: %d dry tiles +%.1f%%, mean path: %.2f / %.2f%n",
            m.name,m.width,m.height,open,100.0*(open/ (double)limit-1),reds/6.0,blues/6.0);
    }
    private static void deployment(MapData m,int mode,boolean solo){
        Simulation s=new Simulation(m,KIT,1027,11,1,mode,18,solo);
        Set<Integer> home=new HashSet<>(),blue=new HashSet<>();
        int count=solo?11:6;
        for(int i=0;i<count;i++){
            int[] expect=solo?new int[]{1,11}:new int[]{6,6};
            must(s.phase==Simulation.COUNTDOWN&&s.alive(0)==expect[0]&&s.alive(1)==expect[1],"wrong spawn roster");
            Set<Integer> taken=new HashSet<>();int reserve=0;
            for(Simulation.Actor a:s.actors){
                int x=(int)a.x,z=(int)a.z,at=s.cell(a.x,a.z);
                must(taken.add(at)&&s.atOpeningTile(a)&&s.pass(a,a.x,a.z),"blocked, duplicate, or mislabeled spawn");
                must(contains(a.team==0?m.spawnA:m.blueStarts(expect[1]),x,z),"outside own deployment");
                if(a.id==0)home.add(at);
                if(a.team==1){blue.add(at);if(m.blueReserve(x,z))reserve++;}
            }
            must(reserve==(solo?5:0),"reserve slot leaked into balanced or missing in solo");
            for(int[] a:m.spawnA)for(int[] b:m.blueStarts(expect[1]))
                must(!s.line(a[0]+.5f,Simulation.EYE,a[1]+.5f,b[0]+.5f,Simulation.EYE,b[1]+.5f),
                     "spawn lanes see each other through the entire arena");
            while(s.phase==Simulation.COUNTDOWN)tick(s,false);
            must(s.phase==Simulation.ACTIVE,"countdown cannot enter the active mode");
            for(int frame=0;frame<100;frame++)tick(s,false);
            for(Simulation.Actor a:s.actors)if(a.alive())must(s.pass(a,a.x,a.z),"actual actor left walkable map");
            if(i+1<count)s.beginRound();
        }
        must(home.size()==3&&blue.size()==(solo?11:6),"round rotations not exercised");
    }
    private static void objectives(MapData m){
        // Isolated fixture only: use a public goal cell and park opponents at the real outer seats.
        // Every interaction and mode transition still goes through the normal simulation update.
        for(int mode=0;mode<3;mode++){
            Simulation s=new Simulation(m,KIT,618,1,1,mode,8,true);
            while(s.phase==Simulation.COUNTDOWN)tick(s,false);
            Simulation.Actor me=s.actors[0];
            me.x=s.arena.relayX;me.z=s.arena.relayZ;s.actors[1].wait=120f;
            must(s.pass(me,me.x,me.z)&&s.arena.inRelay(me.x,me.z),"goal isn't a usable terrain tile");
            if(mode==MatchMode.DEVICE){
                must(s.device.canWork(me),"user cannot operate the public goal");
                for(int f=0;f<60;f++)tick(s,true);
                must(s.device.isRunning()&&s.device.remaining()==40.0,"device not activated at this goal");
            }else if(mode==MatchMode.FLAG){
                for(int i=0;i<400&&s.phase==Simulation.ACTIVE;i++)tick(s,false);
                must(s.phase==Simulation.RESULT&&s.winner==0&&s.arena.claimed==0,"flag capture on goal failed");
            }else{
                for(int f=0;f<168;f++)tick(s,true);
                must(s.phase==Simulation.ACTIVE&&!s.arena.armed()&&!s.device.isRunning(),"nonexistent objective in team elimination");
            }
        }
    }
    public static void main(String[] args){
        must(MapData.ALL.length==5,"two appended arenas expected");
        int w=0,h=0,n=0;
        for(int i=0;i<3;i++){MapData m=MapData.ALL[i];w=Math.max(w,m.width);h=Math.max(h,m.height);n=Math.max(n,ground(m));}
        for(int i=3;i<5;i++){
            MapData m=MapData.ALL[i];layout(m,n,w,h);
            for(int mode=0;mode<3;mode++){deployment(m,mode,false);deployment(m,mode,true);}
            objectives(m);
        }
        System.out.printf("PASS: %d large-arena geometry, spawn, live movement and goal checks; 102 deployments in three modes, both 6×6 and 1×11.%n",tests);
    }
}
