package com.dotstudio.frontgrid;

import android.opengl.GLES20;
import java.util.BitSet;
import java.util.Locale;

/** Real world mesh submissions; stub GLES only counts, it does not measure phone FPS. */
public final class NpcSculptLodTest {
    private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
    private static final int W=176,H=104;

    private static final class Projection {
        final float[] x,y;
        float lx=Float.POSITIVE_INFINITY,hx=Float.NEGATIVE_INFINITY,ly=lx,hy=hx;
        Projection(WorldRenderer.Mesh mesh,int slot,float yaw,float pitch){
            int start=NpcHeldMesh.hasSecond(slot)?mesh.size/2:0,n=(mesh.size-start)/6;
            x=new float[n];y=new float[n];
            float c=(float)Math.cos(yaw),s=(float)Math.sin(yaw),u=(float)Math.cos(pitch),v=(float)Math.sin(pitch);
            for(int i=0;i<n;i++){int j=start+i*6;
                float across=mesh.data[j]-NpcLoadout.HOLD_X,up=mesh.data[j+1]-NpcLoadout.TIP_Y,along=mesh.data[j+2];
                float xx=c*along+s*across,yy=u*up+v*(-s*along+c*across);
                x[i]=xx;y[i]=yy;lx=Math.min(lx,xx);hx=Math.max(hx,xx);ly=Math.min(ly,yy);hy=Math.max(hy,yy);
            }
        }
        BitSet mask(float midX,float midY,float gain){
            BitSet out=new BitSet(W*H);
            for(int i=0;i<x.length;i++){x[i]=(x[i]-midX)*gain+W*.5f;y[i]=(y[i]-midY)*gain+H*.5f;}
            for(int i=0;i<x.length;i+=3){
                float ax=x[i],ay=y[i],bx=x[i+1],by=y[i+1],cx=x[i+2],cy=y[i+2];
                float area=(bx-ax)*(cy-ay)-(by-ay)*(cx-ax);if(Math.abs(area)<1e-6f)continue;
                int left=Math.max(0,(int)Math.ceil(Math.min(ax,Math.min(bx,cx))-.5));
                int right=Math.min(W-1,(int)Math.floor(Math.max(ax,Math.max(bx,cx))-.5));
                int top=Math.max(0,(int)Math.ceil(Math.min(ay,Math.min(by,cy))-.5));
                int bottom=Math.min(H-1,(int)Math.floor(Math.max(ay,Math.max(by,cy))-.5));
                float a=(by-cy)/area,b=(cx-bx)/area,c=(cy-ay)/area,d=(ax-cx)/area;
                for(int yy=top;yy<=bottom;yy++)for(int xx=left;xx<=right;xx++){
                    float dx=xx+.5f-cx,dy=yy+.5f-cy;
                    float p=a*dx+b*dy,q=c*dx+d*dy;
                    if(p>=-.00002f&&q>=-.00002f&&1-p-q>=-.00002f)out.set(yy*W+xx);
                }
            }
            return out;
        }
    }
    private static float overlap(WorldRenderer.Mesh a,WorldRenderer.Mesh b,int slot,float yaw,float pitch){
        Projection hi=new Projection(a,slot,yaw,pitch),lo=new Projection(b,slot,yaw,pitch);
        float left=Math.min(hi.lx,lo.lx),right=Math.max(hi.hx,lo.hx),bottom=Math.min(hi.ly,lo.ly),top=Math.max(hi.hy,lo.hy),
            midX=(left+right)*.5f,midY=(top+bottom)*.5f,gain=Math.min((W-6)/(right-left),(H-6)/(top-bottom));
        BitSet ma=hi.mask(midX,midY,gain),mb=lo.mask(midX,midY,gain),inter=(BitSet)ma.clone();
        inter.and(mb);ma.or(mb);must(ma.cardinality()>0,"empty projected model");return inter.cardinality()/(float)ma.cardinality();
    }
    private static final class Choice{
        int sum;long hi,lo;
        Choice(int sum,long hi,long lo){this.sum=sum;this.hi=hi;this.lo=lo;}
    }
    // Exact maximum with eleven distinct inventory choices and k detailed.
    // Reconstruct that catalogue assignment and place those actors in a real test frame.
    private static Choice worst(int[] hi,int[] lo,int k){
        Choice[][] d=new Choice[k+1][12-k];d[0][0]=new Choice(0,0,0);
        for(int i=0;i<hi.length;i++)for(int a=k;a>=0;a--)for(int b=11-k;b>=0;b--){
            Choice val=d[a][b];if(val==null)continue;long bit=1L<<i;
            if(a<k&&(d[a+1][b]==null||d[a+1][b].sum<val.sum+hi[i]))d[a+1][b]=new Choice(val.sum+hi[i],val.hi|bit,val.lo);
            if(b<11-k&&(d[a][b+1]==null||d[a][b+1].sum<val.sum+lo[i]))d[a][b+1]=new Choice(val.sum+lo[i],val.hi,val.lo|bit);
        }
        return d[k][11-k];
    }
    private static int submit(WorldRenderer w){
        GLES20.calls=0;GLES20.triangles=0;w.onDrawFrame(null);
        must(w.stats().drawCalls==GLES20.calls&&w.stats().triangles==GLES20.triangles,"GLES counters");return GLES20.calls;
    }
    private static void verifyFrames(int[] hi,int[] lo){
        Game g=new Game();WorldRenderer w=new WorldRenderer(g);w.onSurfaceCreated(null,null);w.onSurfaceChanged(null,960,540);
        g.f.map=MapData.ALL[0];g.f.x=g.f.map.relayX+.5f;g.f.z=g.f.map.relayZ+.5f;g.f.yaw=0;g.f.mode=MatchMode.DEATHMATCH;
        int allHigh=worst(hi,lo,11).sum;int[] cap={0,0,2,3,4};
        for(int t=0;t<5;t++){
            Choice use=worst(hi,lo,cap[t]);g.settings.applyPreset(t);
            // Isolate submission count: every body and its carried prop shares the same one batch.
            g.settings.shadows=false;g.f.actors=new Game.ActorView[0];int emptyCalls=submit(w);
            g.f.actors=new Game.ActorView[11];int idx=0;
            for(int group=0;group<2;group++){long set=group==0?use.hi:use.lo;
                for(int slot=0;slot<48;slot++)if((set&(1L<<slot))!=0){
                    Game.ActorView a=new Game.ActorView();a.x=g.f.x+.07f*(idx%3);
                    a.z=g.f.z+1.00f+.12f*idx;a.team=idx%2;a.weapon=slot;a.weaponSkin=idx%2;g.f.actors[idx++]=a;
                }
            }
            must(idx==11,"reconstructed no-repeat group");int withCalls=submit(w);WorldRenderer.Stats stats=w.stats();
            must(stats.detailedProps==cap[t]&&stats.liteProps==11-cap[t],"near prop budget "+t);
            must(stats.propVertices==use.sum,"actual max permitted distinct submissions tier "+t+": "+stats.propVertices+" vs "+use.sum);
            must(withCalls==emptyCalls+1,"props did not create an extra call"); 
            System.out.printf(Locale.US,"tier %d: %d high + %d lite / 11 near; propV=%d versus all-high upper bound %d; complete frame %d vertices, draws %d (empty %d).%n",
                t,stats.detailedProps,stats.liteProps,stats.propVertices,allHigh,stats.triangles*3,withCalls,emptyCalls);
        }
        // Distance and direction cannot remove an actor; they can move all props to lite.
        for(int i=0;i<g.f.actors.length;i++){Game.ActorView a=g.f.actors[i];a.z=g.f.z-3.5f-.1f*i;}
        submit(w);must(w.stats().detailedProps==0&&w.stats().liteProps==11&&w.stats().propVertices>0,"behind camera: still batched but lite");
        g.f.actors[9].watched=true;submit(w);must(w.stats().detailedProps==1&&w.stats().liteProps==10,"watched actor reserves near detail");
        for(int i=0;i<g.f.actors.length;i++){Game.ActorView a=g.f.actors[i];a.z=g.f.z+14.5f+.1f*i;a.watched=false;}
        submit(w);must(w.stats().detailedProps==0&&w.stats().liteProps==11,"far: silhouettes remain");
    }
    public static void main(String[] args){
        int[] hi=new int[48],lo=new int[48];int highTotal=0,lowTotal=0;long old=0;float[] mins={1,1,1};
        for(int i=0;i<48;i++){
            WorldRenderer.Mesh a=new WorldRenderer.Mesh(2048),b=new WorldRenderer.Mesh(2048),alternate=new WorldRenderer.Mesh(2048);
            hi[i]=NpcHeldMesh.append(a,i,0,0,0,0,0,true);lo[i]=NpcHeldMesh.append(b,i,0,0,0,0,0,false);
            int alt=NpcHeldMesh.append(alternate,i,1,0,0,0,0,false);
            must(hi[i]==a.size/6&&lo[i]==b.size/6&&alt==lo[i]&&lo[i]<hi[i]*.60f,"at least 40% cut in every distant model, lod geometry "+i);
            boolean tinted=false;
            for(int j=0;j<b.size;j++) {
                must(Float.isFinite(b.data[j])&&Float.isFinite(alternate.data[j]),"finite");
                if(j%6<3)must(b.data[j]==alternate.data[j],"skins change geometry "+i);
                else if(b.data[j]!=alternate.data[j])tinted=true;
            }
            must(tinted,"lost both finishes "+i);
            float[] overlaps={overlap(a,b,i,0,0),overlap(a,b,i,.48f,.33f),overlap(a,b,i,1.22f,.48f)};
            for(int j=0;j<overlaps.length;j++){mins[j]=Math.min(mins[j],overlaps[j]);must(overlaps[j]>=(j==0?.945f:.93f),"unrecognizable silhouette "+i+" angle "+j+" IoU="+overlaps[j]);}
            highTotal+=hi[i];lowTotal+=lo[i];
            old+=(hi[i]/(NpcHeldMesh.hasSecond(i)?2:1))*36L; // xyz + two RGB triplets, three floats each
            System.out.printf(Locale.US,"%02d %-17s highV=%5d liteV=%5d side/3q/end3q %.3f %.3f %.3f%n",i,Arsenal.ALL[i].id,hi[i],lo[i],overlaps[0],overlaps[1],overlaps[2]);
        }
        System.out.printf(Locale.US,"sum submissions %d -> %d; min 3 mask IoUs: %.4f/%.4f/%.4f%n",highTotal,lowTotal,mins[0],mins[1],mins[2]);
        long h=NpcHeldMesh.cachedArrayBytes(true),l=NpcHeldMesh.cachedArrayBytes(false);
        System.out.printf(Locale.US,"NPC retained primitive payload: high %d + lite %d = %d bytes; original high-only expanded payload %d; shared channel table 1024 bytes excluded.%n",h,l,h+l,old);
        must(h+l<old,"extra LOD should not expand the world cache beyond old high-only arrays");
        verifyFrames(hi,lo);
    }
    private NpcSculptLodTest(){}
}
