package com.dotstudio.frontgrid;

import java.util.Arrays;
import java.util.IdentityHashMap;

/** One world batch, two levels of the same illustrator-authored exterior. */
final class NpcHeldMesh {
    interface Sink{void vert(float x,float y,float z,float r,float g,float b);}
    private static final WorldProp[][] CACHE=new WorldProp[2][48];
    private static final float[] CHANNEL=new float[256];
    static{for(int i=0;i<256;i++)CHANNEL[i]=i/255f;}

    private static final class WorldProp {
        final boolean twin;
        final float[] xyz;final char[] corners;final int[][] color;
        WorldProp(int slot,boolean detailed) {
            RosterArt.Figure f=RosterArt.figure(slot);
            PropSculpt.Model m=PropSculpt.worldModel(slot,detailed);
            twin=f.twin;
            // Keep the illustrated roots/hand/flash placement identical across LOD.
            // These are game positions. Omitted tiny decorations never rescale the object.
            float scale=(NpcLoadout.carryZ(f,f.hi)-NpcLoadout.carryZ(f,f.lo))/(m.sourceHi-m.sourceLo);
            float start=NpcLoadout.carryZ(f,f.lo);
            corners=new char[m.faces.length*3];color=m.colors;
            // Adjacent faces share Pt instances at a ring/edge; keep that positional
            // sharing. Corner colour can remain distinct on either side of a crease.
            float[] positions=new float[corners.length*3];
            IdentityHashMap<PropSculpt.Pt,Integer> unique=new IdentityHashMap<>();
            int number=0;
            for(int i=0;i<m.faces.length;i++){
                PropSculpt.Face t=m.faces[i];
                for(int j=0;j<3;j++){
                    PropSculpt.Pt p=j==0?t.a:j==1?t.b:t.c;
                    Integer found=unique.get(p);int idx;
                    if(found!=null)idx=found;
                    else{
                        idx=number++;if(idx>65535)throw new IllegalStateException("prop exceeds compact index: "+slot);
                        unique.put(p,idx);int at=3*idx;
                        positions[at]=p.z*scale;positions[at+1]=NpcLoadout.TIP_Y+p.y*scale;
                        positions[at+2]=start+(p.x-m.sourceLo)*scale;
                    }
                    corners[i*3+j]=(char)idx;
                }
            }
            xyz=Arrays.copyOf(positions,number*3);
        }
        long bytes(){return xyz.length*4L+corners.length*2L+(color[0].length+color[1].length)*4L;}
    }
    private static synchronized WorldProp lookup(int slot,boolean detailed){
        WorldProp[] layer=CACHE[detailed?1:0];
        if(layer[slot]==null)layer[slot]=new WorldProp(slot,detailed);
        return layer[slot];
    }
    /** Exact primitive array payload of resident world entries; excludes headers/HUD/model objects. */
    static synchronized long cachedArrayBytes(boolean detailed){
        long n=0;for(WorldProp o:CACHE[detailed?1:0])if(o!=null)n+=o.bytes();return n;
    }
    static boolean hasSecond(int slot){return RosterArt.figure(slot).twin;}
    static boolean compact(int slot){return RosterArt.figure(slot).compact;}
    /** Existing export/tests contract: no quality argument means the original detailed geometry. */
    static void append(Sink mesh,int slot,int style,float x,float z,float yaw,float bob){
        append(mesh,slot,style,x,z,yaw,bob,true);
    }
    static int append(Sink mesh,int slot,int style,float x,float z,float yaw,float bob,boolean detailed){
        WorldProp m=lookup(slot,detailed);
        float c=(float)Math.cos(Math.toRadians(yaw)),s=(float)Math.sin(Math.toRadians(yaw));
        if(m.twin)draw(mesh,m,style,x,z,c,s,-NpcLoadout.HOLD_X,bob+.018f,-.044f,.82f);
        draw(mesh,m,style,x,z,c,s,NpcLoadout.HOLD_X,bob,0,1);
        return m.corners.length*(m.twin?2:1);
    }
    private static void draw(Sink mesh,WorldProp m,int style,float x,float z,float c,float s,float side,float bob,float toward,float exposure){
        float[] p=m.xyz;int[] colors=m.color[style];char[] corners=m.corners;
        float sx=x+side*c+toward*s,sz=z-side*s+toward*c;
        for(int i=0;i<corners.length;i++){int j=corners[i]*3;float u=p[j],v=p[j+2];int rgb=colors[i];
            mesh.vert(sx+u*c+v*s,bob+p[j+1],sz-u*s+v*c,
                CHANNEL[(rgb>>>16)&255]*exposure,CHANNEL[(rgb>>>8)&255]*exposure,CHANNEL[rgb&255]*exposure);}
    }
    private NpcHeldMesh(){}
}
