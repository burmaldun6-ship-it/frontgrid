package com.dotstudio.frontgrid;

/** Prediction must not write live state and its endpoint/bounces must agree with the actual arena. */
public final class UtilityGuideTest {
    private static final float DT=1f/120f;
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static final MapData MAP=MapData.ALL[0];
    private static void must(boolean pass,String s){if(!pass)throw new AssertionError(s);}
    private static void near(float v,float w,float e,String msg){must(Math.abs(v-w)<e,msg+" ("+v+" vs "+w+")");}
    private static Simulation scenario(float x,float z,float yaw,float pitch){
        Simulation s=new Simulation(MAP,KIT,91,1,0);s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-1;
        s.actors[0].x=x;s.actors[0].z=z;s.actors[0].yaw=yaw;s.actors[0].pitch=pitch;s.actors[1].wait=999;
        return s;
    }
    private static void compare(Simulation s,int kind,float strength,boolean wall){
        ArenaSystems a=s.arena;
        int stock=a.stock[kind],seq=a.tossSeq,wave=a.burstSeq;
        UtilityGuide g=null;
        for(int i=0;i<180;i++)g=a.predictPlayer(kind,strength);
        must(g!=null&&g.count>12&&g.alpha>.5f,"dense disposable forecast");
        must(a.effects.isEmpty()&&a.playerEffect==null&&a.stock[kind]==stock&&a.tossSeq==seq&&a.burstSeq==wave,
            "holding a guide can't spend stock, create a pod, or touch live counters");
        UtilityGesture touch=new UtilityGesture();
        must(touch.press(kind,77,320,500,500),"owner presses");
        must(!touch.release(12,1200)&&touch.owns(77)&&a.stock[kind]==stock,"different pointer cannot commit charge");
        must(touch.release(77,900)&&touch.advance(.08f)<0&&touch.advance(.08f)==kind,"owner commits once after release");
        must(a.throwPlayer(kind,strength),"actual launch");ArenaSystems.Effect live=a.playerEffect;
        near(live.x,g.x(0),.00001f,"same first x");near(live.y,g.y(0),.00001f,"same first y");near(live.z,g.z(0),.00001f,"same first z");
        UtilityGuide soon=a.predictAfterRelease();
        must(soon!=null&&soon.alpha<g.alpha&&live.snapshotTrail().length==3,"fresh guide is weaker, not inserted into the one-sample past trail");
        for(int i=0;i<36;i++)a.step(DT);
        UtilityGuide continuation=a.predictAfterRelease();
        must(continuation!=null&&continuation.alpha<soon.alpha,"fades from actual state");
        near(continuation.x(0),live.x,.00001f,"follow-up begins at live pod");
        near(continuation.y(0),live.y,.00001f,"follow-up begins at live height");
        for(int i=0;i<25;i++)a.step(DT);
        must(a.predictAfterRelease()==null&&live.snapshotTrail().length>4,"short guide finishes before real trail");
        int guard=0;
        while(a.playerEffect==live&&guard++<250)a.step(DT);
        int end=g.count-1;
        must(a.burstSeq==wave+1&&(g.note(end)&UtilityGuide.END)!=0,"ends at live field/activation point");
        near(live.x,g.x(end),.028f,"forecast final x");near(live.y,g.y(end),.028f,"forecast final y");near(live.z,g.z(end),.028f,"forecast final z");
        if(wall){
            boolean marked=false;
            for(int i=1;i<g.count;i++){
                must(g.x(i)<=15f-ArenaSystems.EDGE+.005f,"guide stays before wall");
                if((g.note(i)&UtilityGuide.BOUNCE)!=0&&g.x(i)>14.3f)marked=true;
            }
            must(marked&&live.wallBounces>0,"a predicted wall rebound resolves in the actual game");
        }else must(g.bounces>0&&live.floorBounces>0,"both forecast and actual charge rebound off floor");
        must(a.stock[kind]==stock-1&&a.tossSeq==seq+1&&a.predictPlayer(kind,strength)==null,
            "exhausted stock cannot display an unavailable throw");
    }
    public static void main(String[] args){
        String[] old=MAP.rows.clone();
        try{
            for(int z=0;z<MAP.height;z++){
                char[] row=new char[MAP.width];
                java.util.Arrays.fill(row,(z==0||z==MAP.height-1)?'#':'.');row[0]=row[MAP.width-1]='#';
                if(z==14)row[15]='#';
                MAP.rows[z]=new String(row);
            }
            Simulation rr=scenario(8.5f,6.5f,0,0),ll=scenario(8.5f,6.5f,0,0);
            Settings settings=new Settings(new android.content.Context());
            settings.leftWeaponHand=false;UtilityGuide r=rr.arena.predictPlayer(0,.64f);
            settings.leftWeaponHand=true;settings.save();UtilityGuide l=ll.arena.predictPlayer(0,.64f);
            must(r.count==l.count&&r.bounces==l.bounces,"same utility trajectory for either weapon hand");
            for(int i=0;i<r.count;i++){
                near(r.x(i),l.x(i),.000001f,"left weapon changes no launch/prediction x");
                near(r.y(i),l.y(i),.000001f,"same arc height");near(r.z(i),l.z(i),.000001f,"same travel distance");
            }
            near(r.x(0),8.5f+ArenaSystems.HAND_SIDE,.00001f,"same 0.6.3 utility socket");
            compare(rr,0,.64f,false);compare(ll,1,.64f,false);
            settings.leftWeaponHand=false;compare(scenario(12.5f,14.55f,90,0),0,.68f,true);
            settings.leftWeaponHand=true;compare(scenario(12.5f,14.55f,90,0),0,.68f,true);
            Simulation inactive=scenario(4.5f,4.5f,90,0);inactive.phase=Simulation.COUNTDOWN;
            must(inactive.arena.predictPlayer(0,.4f)==null,"no path during prep");
            inactive.phase=Simulation.ACTIVE;inactive.actors[0].hp=0;
            must(inactive.arena.predictPlayer(0,.4f)==null,"no path in observation");
            System.out.println("PASS UtilityGuideTest: identical fixed socket for both hands, source-only paths, real floor and wall rebounds, short release follow-up, and separate end/stock/touch state.");
        }finally{System.arraycopy(old,0,MAP.rows,0,old.length);}
    }
}
