package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Compare the real 3D submissions against the independent screen projection drawn by the production CPU art renderer. */
public final class NpcHeldMeshTest {
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static boolean contains(float[][] rings,float x,float y){
        boolean inside=false;
        for(float[] polygon:rings)for(int i=0;i<polygon.length;i+=2){
            int j=(i+2)%polygon.length;
            float ax=polygon[i],ay=polygon[i+1],bx=polygon[j],by=polygon[j+1];
            if((ay>y)!=(by>y)&&x<(bx-ax)*(y-ay)/(by-ay)+ax)inside=!inside;
        }
        return inside;
    }
    private static final class Triangle {
        final float ax,ay,bx,by,cx,cy,lo,hi,top,bottom,winding;
        Triangle(float[] mesh,int i){
            ax=mesh[i+2];ay=mesh[i+1];bx=mesh[i+8];by=mesh[i+7];cx=mesh[i+14];cy=mesh[i+13];
            lo=Math.min(ax,Math.min(bx,cx));hi=Math.max(ax,Math.max(bx,cx));
            top=Math.min(ay,Math.min(by,cy));bottom=Math.max(ay,Math.max(by,cy));
            winding=(bx-ax)*(cy-ay)-(cx-ax)*(by-ay);
        }
        boolean contains(float x,float y){
            if(x<lo||x>hi||y<top||y>bottom)return false;
            float s=(bx-ax)*(y-ay)-(by-ay)*(x-ax),t=(cx-bx)*(y-by)-(cy-by)*(x-bx);
            float u=(ax-cx)*(y-cy)-(ay-cy)*(x-cx);
            return winding<0?(s<=1e-8f&&t<=1e-8f&&u<=1e-8f):(s>=-1e-8f&&t>=-1e-8f&&u>=-1e-8f);
        }
    }
    public static void main(String[] args){
        Set<Long> masks=new HashSet<>();
        float worst=1;int minTriangles=Integer.MAX_VALUE,maxTriangles=0;
        for(int slot=0;slot<Arsenal.ALL.length;slot++){
            RosterArt.Figure f=RosterArt.figure(slot);
            WorldRenderer.Mesh first=new WorldRenderer.Mesh(2048),second=new WorldRenderer.Mesh(2048);
            NpcHeldMesh.append(first,slot,0,0,0,0,0);NpcHeldMesh.append(second,slot,1,0,0,0,0);
            must(first.size>0&&first.size==second.size&&first.size%18==0,"both skins use one model's actual mesh");
            minTriangles=Math.min(minTriangles,first.size/18);maxTriangles=Math.max(maxTriangles,first.size/18);
            boolean tinted=false;
            for(int i=0;i<first.size;i+=6)for(int j=0;j<6;j++){
                must(Float.isFinite(first.data[i+j]),"finite mesh coordinate/color");
                if(j<3)must(first.data[i+j]==second.data[i+j],"shape cannot change as a finish");
                else if(first.data[i+j]!=second.data[i+j])tinted=true;
            }
            must(tinted,"actual skin changes the materials");
            int start=f.twin?first.size/2:0;
            if(f.twin){
                must(NpcHeldMesh.hasSecond(slot)&&first.data[0]<-.10f&&first.data[start]>.10f,"paired items in separate hands");
            }
            ArrayList<Triangle> triangles=new ArrayList<>(300);
            for(int i=start;i<first.size;i+=18){
                Triangle t=new Triangle(first.data,i);
                if(Math.abs(t.winding)>1e-9f)triangles.add(t);
            }
            PropSculpt.Model sculpt=PropSculpt.model(slot);
            int materials=0;boolean[] used=new boolean[12];
            for(PropSculpt.Face face:sculpt.faces)if(!used[face.material]){used[face.material]=true;materials++;}
            must(sculpt.solids>=5&&materials>=4,"not a recolored slab: "+f.id);
            float factor=(NpcLoadout.carryZ(f,f.hi)-NpcLoadout.carryZ(f,f.lo))/(sculpt.xmax-sculpt.xmin);
            SculptView.Camera camera=SculptView.cardCamera(true);
            SculptView.Tile tile=SculptView.raster(slot,0,false,true,false,camera,6f);
            long hash=1469598103934665603L;
            int both=0,either=0;
            for(int y=0;y<52;y++)for(int x=0;x<112;x++){
                float sx=sculpt.xmin+(sculpt.xmax-sculpt.xmin)*(x+.37f)/112;
                float sy=sculpt.ymin+(sculpt.ymax-sculpt.ymin)*(y+.39f)/52;
                int xx=(int)Math.floor(camera.x(sx,sy,0)*6f-tile.left),yy=(int)Math.floor(camera.y(sx,sy,0)*6f-tile.top);
                boolean drawn=(tile.image.getPixel(xx,yy)>>>24)>128,projected=false;
                // Compare precisely the same pixel center; testing the pre-rounded
                // point against the raster pixel quantizes the two samples differently.
                sx=camera.anchor+(xx+tile.left+.5f)/tile.scale;
                sy=-(yy+tile.top+.5f)/tile.scale;
                float z=NpcLoadout.carryZ(f,f.lo)+(sx-sculpt.xmin)*factor,h=NpcLoadout.TIP_Y+sy*factor;
                for(Triangle t:triangles)if(t.contains(z,h)){projected=true;break;}
                if(projected&&drawn)both++;
                if(projected||drawn)either++;
                hash=(hash^(projected?1:0))*1099511628211L;
            }
            float iou=both/(float)either;worst=Math.min(worst,iou);
            must(iou>.985f,"rendered shape deviates from "+f.id+" including openings: "+iou);
            must(masks.add(hash),"a generic duplicate replaces "+f.id);
        }
        System.out.printf("NpcHeldMeshTest: %d distinct world silhouettes, both skins, min world-to-screen mask IoU %.4f, %d–%d triangles per mesh incl. pairs.%n",
            masks.size(),worst,minTriangles,maxTriangles);
    }
}
