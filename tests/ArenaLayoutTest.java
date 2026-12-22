package com.dotstudio.frontgrid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class ArenaLayoutTest {
    private static void must(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
    private static final int[] DX={1,-1,0,0}, DZ={0,0,1,-1};
    private static final class Arc {
        final int to,rev;
        int cap;
        Arc(int to,int rev,int cap){this.to=to;this.rev=rev;this.cap=cap;}
    }
    private static void add(ArrayList<Arc>[] g,int a,int b,int cap){
        Arc straight=new Arc(b,g[b].size(),cap),back=new Arc(a,g[a].size(),0);
        g[a].add(straight);g[b].add(back);
    }
    @SuppressWarnings("unchecked")
    private static int approaches(MapData map,int[][] spawns){
        int area=map.width*map.height,source=2*area,sink=source+1;
        ArrayList<Arc>[] g=(ArrayList<Arc>[])new ArrayList<?>[2*area+2];
        for(int i=0;i<g.length;i++)g[i]=new ArrayList<>();
        int objective=map.relayZ*map.width+map.relayX;
        for(int z=0;z<map.height;z++)for(int x=0;x<map.width;x++)if(!map.solid(x,z)){
            int a=z*map.width+x;
            add(g,2*a,2*a+1,a==objective?4:1);
            for(int i=0;i<4;i++){int b=(z+DZ[i])*map.width+x+DX[i];if(!map.solid(x+DX[i],z+DZ[i]))add(g,2*a+1,2*b,1);}
        }
        for(int[] spawn:spawns)add(g,source,2*(spawn[1]*map.width+spawn[0]),1);
        add(g,2*objective+1,sink,4);
        int flow=0;
        int[] previous=new int[g.length];Arc[] from=new Arc[g.length];
        while(flow<4){
            Arrays.fill(previous,-1);
            ArrayDeque<Integer> q=new ArrayDeque<>();q.add(source);previous[source]=source;
            while(!q.isEmpty()&&previous[sink]<0){
                int a=q.remove();
                for(Arc e:g[a])if(e.cap>0&&previous[e.to]<0){previous[e.to]=a;from[e.to]=e;q.add(e.to);}
            }
            if(previous[sink]<0)break;
            for(int t=sink;t!=source;t=previous[t]){Arc e=from[t];e.cap--;g[t].get(e.rev).cap++;}
            flow++;
        }
        return flow;
    }
    private static void check(MapData map){
        must(map.width>=36&&map.height>=32,map.name+" is not a large arena");
        must(map.tile(map.relayX,map.relayZ)=='C'&&!map.solid(map.relayX,map.relayZ),"invalid objective");
        must(map.spawnA.length==6&&map.spawnB.length==6,"invalid spawn count");
        int area=map.width*map.height,open=0;
        for(int z=0;z<map.height;z++)for(int x=0;x<map.width;x++){
            boolean boundary=x==0||z==0||x==map.width-1||z==map.height-1;
            if(boundary)must(map.tile(x,z)=='#',"boundary is open");
            if(!map.solid(x,z))open++;
        }
        boolean[] hit=new boolean[area];ArrayDeque<Integer> q=new ArrayDeque<>();
        int start=map.relayZ*map.width+map.relayX,count=0;
        q.add(start);hit[start]=true;
        while(!q.isEmpty()){
            int k=q.remove(),x=k%map.width,z=k/map.width;count++;
            for(int i=0;i<4;i++){
                int a=x+DX[i],b=z+DZ[i],v=b*map.width+a;
                if(!map.solid(a,b)&&!hit[v]){hit[v]=true;q.add(v);}
            }
        }
        must(open>=650&&count==open,"unreachable playable cells");
        Set<String> names=new HashSet<>();
        for(MapData.Zone a:map.zones){
            must(!map.solid((int)a.x,(int)a.z)&&names.add(a.label),"bad or repeated zone");
            must(a.label.equals(map.zoneAt(a.x,a.z)),"zone lookup mismatch");
        }
        must(names.size()>=4,"not enough named zones");
        for(int[] spawn:map.spawnA)for(int i=1;i<=5;i++){
            double yaw=Math.toRadians(map.openingYawA);
            int x=(int)Math.floor(spawn[0]+.5+i*Math.sin(yaw));
            int z=(int)Math.floor(spawn[1]+.5+i*Math.cos(yaw));
            must(!map.solid(x,z),"player opening blocked");
        }
        int a=approaches(map,map.spawnA),b=approaches(map,map.spawnB);
        must(a>=2&&b>=2,"single approach to objective");
        System.out.printf("%s: %d×%d, %,d walkable, %d zones, %d/%d disjoint relay approaches%n",
            map.name,map.width,map.height,open,map.zones.length,a,b);
    }
    public static void main(String[] args){
        must(MapData.ALL.length==5,"expected three preserved maps and two additions");
        int[] old={967,1193,1169};
        int largest=0;
        for(int i=0;i<old.length;i++){
            int size=ArenaSelection.walkable(ArenaSelection.at(i));
            must(size==old[i],"an old arena's walking surface changed");
            largest=Math.max(largest,size);
        }
        for(int i=0;i<MapData.ALL.length;i++){
            MapData m=ArenaSelection.at(i);
            check(m);  // connectivity from relay, spawns, route diversity, opening lanes and borders
            if(i>=old.length)must(ArenaSelection.walkable(m)>largest,m.name+" adds a frame, not playable area");
        }
        must(ArenaSelection.at(3)!=ArenaSelection.at(4),"new selectors point to the same arena");
    }
}
