package com.dotstudio.frontgrid;

final class SmokeOcclusionTest {
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static SmokeOcclusion setup(float eyeY,float life,float height){
        SmokeOcclusion s=new SmokeOcclusion();s.reset(0,eyeY,0);s.add(0,height,5,2.38f,life,8.35f);return s;
    }
    public static void main(String[] args){
        SmokeOcclusion s=setup(1.56f,5.1f,.14f);
        must(s.hidesActor(0,5)&&s.hidesActor(0,10),"inside and fully behind the dense center");
        for(float y:new float[]{.007f,.10f,.38f,.76f,.93f,1.30f,1.56f})
            must(s.hidesPoint(0,y,8),"ground through head/flash are masked at "+y);
        must(!s.hidesActor(0,1.8f)&&!s.hidesActor(0,2.6f)&&!s.hidesActor(5.9f,8),
                "near side and completely separate ray stay visible");
        must(!s.hidesActor(3.05f,5.1f),"decorative fringe is not opaque");
        must(s.hidesActor(0,3.55f)&&!s.hidesPoint(0,1.30f,2.77f),"hidden owner and clear protruding visual tip are distinct");
        must(s.traceFraction(0,1.3f,8,2f,1.3f,1)==0,"a cue from a covered actor stays gone");
        float entry=s.traceFraction(0,1.3f,1,0,1.3f,10);
        must(entry>.14f&&entry<.30f,"visible trace ends at dense interior");
        must(s.traceFraction(4,1.3f,2,6,1.3f,10)==1,"unobstructed cue survives");
        // This trace is entirely beyond the cloud and passes into its silhouette
        // in screen space, without ever touching it in world space.
        float screen=s.traceFraction(6,1.3f,9,0,1.3f,9);
        must(screen>0&&screen<1,"view-dependent clipping handles a trace behind the effect");

        must(!setup(1.56f,8.25f,.14f).hidesActor(0,8),"first wisps stay transparent");
        must(!setup(1.56f,.09f,.14f).hidesActor(0,8),"last wisps stay transparent");
        must(!setup(1.56f,5.1f,4.30f).hidesActor(0,8),"a high cloud is not an invisible ground cylinder");
        SmokeOcclusion shoulder=setup(2.40f,5.1f,.14f);
        must(shoulder.hidesActor(0,8)&&!shoulder.hidesActor(0,1.1f),"observer camera also uses true view ray");
        SmokeOcclusion inner=new SmokeOcclusion();inner.reset(0,1.56f,5.3f);inner.add(0,.14f,5,2.38f,5.1f,8.35f);
        must(inner.hidesActor(0,8)&&inner.hidesActor(0,5.9f),"inside the dense core cannot see shoulders or ankles");
        must(!inner.hidesPoint(0,1.56f,5.31f),"near-zero sight segment has no numerical false positive");
        SmokeOcclusion many=new SmokeOcclusion();many.reset(0,1.56f,0);
        for(int i=0;i<8;i++)many.add(30+i,.14f,5,2.38f,5.1f,8.35f);
        many.add(0,.14f,5,2.38f,5.1f,8.35f);
        must(many.hidesActor(0,8),"all independent clouds are considered, not just first six");
        many.reset(0,1.56f,0);
        must(!many.hidesActor(0,8)&&many.traceFraction(0,1.3f,1,0,1.3f,10)==1,"no stale frame fog");
        System.out.println("PASS SmokeOcclusionTest: whole silhouettes through the mature ground core, no concealment before/beside, opacity phases, air/inside/observer, and world-cue clipping.");
    }
}
