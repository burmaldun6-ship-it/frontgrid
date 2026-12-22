package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** Audits actual scene submissions, not an independently recreated extrusion.
 * Run against a legacy source tree with --baseline for before/after numbers. */
public final class NpcHeldSeamTest {
    private static final class P {
        final float x,y,z;
        P(float[] v,int n){x=v[n];y=v[n+1];z=v[n+2];}
        String key(){return Float.floatToIntBits(x)+","+Float.floatToIntBits(y)+","+Float.floatToIntBits(z);}
    }
    private static final class E {
        final P a,b;final int tri;
        E(P a,P b,int tri){this.a=a;this.b=b;this.tri=tri;}
        String key(){String p=a.key(),q=b.key();return p.compareTo(q)<0?p+":"+q:q+":"+p;}
        double distance(double x,double y,double z){
            double dx=b.x-a.x,dy=b.y-a.y,dz=b.z-a.z,den=dx*dx+dy*dy+dz*dz;
            double t=den==0?0:Math.min(1,Math.max(0,((x-a.x)*dx+(y-a.y)*dy+(z-a.z)*dz)/den));
            dx=x-(a.x+t*dx);dy=y-(a.y+t*dy);dz=z-(a.z+t*dz);
            return Math.sqrt(dx*dx+dy*dy+dz*dz);
        }
    }
    public static void main(String[] args){
        boolean baseline=args.length>0&&args[0].equals("--baseline");
        int meshes=0,triangles=0,odd=0,nonmanifold=0,uncoveredEdges=0,uncoveredSamples=0,testedSamples=0,affected=0,apertures=0;
        double max=0;String worst="none";
        for(int slot=0;slot<Arsenal.ALL.length;slot++){
            RosterArt.Figure f=RosterArt.figure(slot);if(!baseline){
                try{Class<?> cls=Class.forName("com.dotstudio.frontgrid.PropSculpt");
                    Object m=cls.getDeclaredMethod("model",int.class).invoke(null,slot);apertures+=m.getClass().getDeclaredField("solids").getInt(m);
                }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
            }
            WorldRenderer.Mesh mesh=new WorldRenderer.Mesh(2048);
            NpcHeldMesh.append(mesh,slot,0,0,0,0,0);
            ArrayList<E> edges=new ArrayList<>();Map<String,Integer> counts=new HashMap<>();
            for(int i=f.twin?mesh.size/2:0;i<mesh.size;i+=18){
                P a=new P(mesh.data,i),b=new P(mesh.data,i+6),c=new P(mesh.data,i+12);
                for(E e:new E[]{new E(a,b,i),new E(b,c,i),new E(c,a,i)}){
                    edges.add(e);counts.merge(e.key(),1,Integer::sum);
                }
                triangles++;
            }
            int contacts=0;
            for(int n:counts.values()){if((n&1)!=0)odd++;if(n>2){nonmanifold++;contacts++;}}
            if(contacts>0&&!baseline)System.out.printf("  contour contact: %s (%d edges with >2 incident triangles)%n",f.id,contacts);
            boolean gap=false;
            for(E e:edges)if((counts.get(e.key())&1)!=0){
                boolean edgeGap=false;
                for(double t:new double[]{.125,.25,.375,.5,.625,.75,.875}){
                    double x=e.a.x+(e.b.x-e.a.x)*t,y=e.a.y+(e.b.y-e.a.y)*t,z=e.a.z+(e.b.z-e.a.z)*t;
                    double nearest=Double.POSITIVE_INFINITY;
                    for(E other:edges)if(other.tri!=e.tri)nearest=Math.min(nearest,other.distance(x,y,z));
                    testedSamples++;
                    if(nearest>max){max=nearest;worst=f.id;}
                    if(nearest>1e-6){uncoveredSamples++;gap=edgeGap=true;}
                }
                if(edgeGap)uncoveredEdges++;
            }
            if(gap)affected++;
            meshes++;
        }
        System.out.printf("NpcHeldSeamTest: %d models, %d authored exterior solids, %d primary triangles; %d odd-incidence geometric edges, %d edges incident to >2 triangles, %d unmatched-edge samples; %d uncovered edges / %d uncovered samples (>1e-6), %d affected models, max nearest-other-edge gap %.9f (%s).%n",
            meshes,apertures,triangles,odd,nonmanifold,testedSamples,uncoveredEdges,uncoveredSamples,affected,max,worst);
        if(!baseline&&(odd!=0||uncoveredEdges!=0))throw new AssertionError("mesh has edges without a matching geometric incidence");
    }
}
