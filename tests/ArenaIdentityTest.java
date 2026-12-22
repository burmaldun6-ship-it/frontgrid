package com.dotstudio.frontgrid;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Collision-data regressions: catch colour-only reskins, severed role routes and lost landmarks in plan. */
public final class ArenaIdentityTest {
    private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
    private static int[] distances(MapData m,int from){
        int[] dist=new int[m.width*m.height],queue=new int[dist.length];
        Arrays.fill(dist,-1);dist[from]=0;queue[0]=from;
        int a=0,b=1;
        while(a<b){
            int k=queue[a++],x=k%m.width,z=k/m.width;
            for(int d=0;d<4;d++){
                int nx=x+(d==0?1:d==1?-1:0),nz=z+(d==2?1:d==3?-1:0);
                if(m.solid(nx,nz))continue;
                int off=nz*m.width+nx;if(dist[off]>=0)continue;
                dist[off]=dist[k]+1;queue[b++]=off;
            }
        }
        return dist;
    }
    private static void rolePins(MapData m){
        Set<Integer> unique=new HashSet<>();
        int[] fromRelay=distances(m,m.relayZ*m.width+m.relayX);
        for(int team=0;team<2;team++){
            int[][] spawns=team==0?m.spawnA:m.spawnB;
            int lo=m.routePin(team,-1),center=m.routePin(team,0),hi=m.routePin(team,1);
            for(int pin:new int[]{lo,center,hi}){
                must(unique.add(pin)&&fromRelay[pin]>0,"blocked, repeated or central role pin in "+m.name);
                for(int[] spawn:spawns)must(distances(m,spawn[1]*m.width+spawn[0])[pin]>0,"pin not reachable from slot");
            }
            must(Math.hypot((lo%m.width)-(hi%m.width),(lo/m.width)-(hi/m.width))>10,
                "two outside lanes have collapsed into one");
            must(fromRelay[center]<Math.max(fromRelay[lo],fromRelay[hi]),"direct route pin is not near the relay");
        }
    }
    private static int[] angularMask(MapData m,float radius){
        int open=0,runs=0;boolean[] a=new boolean[360];
        for(int i=0;i<360;i++){
            double t=Math.toRadians(i);
            a[i]=!m.solid((int)(m.relayX+.5+radius*Math.cos(t)),(int)(m.relayZ+.5+radius*Math.sin(t)));
            if(a[i])open++;
        }
        for(int i=0;i<360;i++)if(a[i]&&!a[(i+359)%360])runs++;
        return new int[]{runs,open};
    }
    private static int irregularIslands(MapData m){
        boolean[] seen=new boolean[m.width*m.height];int irregular=0;
        for(int z=0;z<m.height;z++)for(int x=0;x<m.width;x++){
            int start=z*m.width+x;if(seen[start]||m.tile(x,z)!='#')continue;
            ArrayDeque<Integer> q=new ArrayDeque<>();q.add(start);seen[start]=true;
            int count=0,x0=x,x1=x,z0=z,z1=z;
            while(!q.isEmpty()){
                int v=q.remove(),xx=v%m.width,zz=v/m.width;count++;
                x0=Math.min(x0,xx);x1=Math.max(x1,xx);z0=Math.min(z0,zz);z1=Math.max(z1,zz);
                for(int d=0;d<4;d++){
                    int nx=xx+(d==0?1:d==1?-1:0),nz=zz+(d==2?1:d==3?-1:0);
                    if(nx<0||nz<0||nx>=m.width||nz>=m.height)continue;
                    int at=nz*m.width+nx;if(!seen[at]&&m.tile(nx,nz)=='#'){q.add(at);seen[at]=true;}
                }
            }
            int box=(x1+1-x0)*(z1+1-z0);
            if(x0>0&&z0>0&&x1<m.width-1&&z1<m.height-1&&count>=20&&count<box*.80)irregular++;
        }
        return irregular;
    }
    /** Best match after normalization, reflection and quarter-turns, not just index-by-index comparison. */
    private static double delta(MapData a,MapData b){
        final int samples=61,n=samples*samples;int min=n;
        for(int k=0;k<8;k++){
            int mismatch=0;
            for(int z=0;z<samples;z++)for(int x=0;x<samples;x++){
                double u=(x+.5)/samples,v=(z+.5)/samples;
                double p=(k&4)==0?u:v,q=(k&4)==0?v:u;
                if((k&1)!=0)p=1-p;if((k&2)!=0)q=1-q;
                if(a.solid((int)(u*a.width),(int)(v*a.height))!=b.solid((int)(p*b.width),(int)(q*b.height)))mismatch++;
            }
            min=Math.min(min,mismatch);
        }
        return min/(double)n;
    }
    public static void main(String[] args){
        for(MapData m:MapData.ALL)rolePins(m);
        MapData rift=MapData.ALL[0],dock=MapData.ALL[1],orbit=MapData.ALL[2];
        int masses=irregularIslands(rift);
        must(masses>=4,"quarry should contain irregular, detached rock masses");
        int waterEdge=0,longest=0;
        for(int x=1;x<dock.width-1;x++)if(dock.tile(x,1)=='o'&&!dock.solid(x,2))waterEdge++;
        for(int z=1;z<dock.height-1;z++){int len=0;for(int x=1;x<dock.width-1;x++){
            len=dock.solid(x,z)?0:len+1;longest=Math.max(longest,len);}}
        must(waterEdge>=40&&longest>=45&&dock.width>dock.height*1.50f,"long waterfront removed");
        int inner=angularMask(orbit,9.3f)[0],outer=angularMask(orbit,16.3f)[0];
        must(inner==4&&outer==6,"radial gateways should have four and six separated openings, not a row of boxes");
        must(angularMask(orbit,12.7f)[1]>335&&angularMask(orbit,19.5f)[1]>345,"galleries interrupted");
        System.out.printf("Rift %d irregular plateaus; dock %d waterfront cells / %d uninterrupted; observatory %d inner / %d outer doors.%n",masses,waterEdge,longest,inner,outer);
        for(int i=0;i<MapData.ALL.length;i++)for(int j=i+1;j<MapData.ALL.length;j++){
            double d=delta(MapData.ALL[i],MapData.ALL[j]);
            must(d>.22,"arenas became rotated/recoloured copies");
            System.out.printf(java.util.Locale.ROOT,"%s / %s: %.1f%% minimum solid/open disagreement in 8 aligned orientations.%n",MapData.ALL[i].name,MapData.ALL[j].name,100*d);
        }
        System.out.printf("ArenaIdentityTest: %d slot-to-authored-pin routes and %d pin-to-relay continuations connected.%n", MapData.ALL.length*36,MapData.ALL.length*6);
    }
}
