package com.dotstudio.frontgrid;

import java.util.Locale;

/** Real view kicks and shot endpoints, not just crosshair geometry. Uses the same 0.6 engine as the APK. */
public final class AimBurstTest {
    private static final float DT=1f/60;
    private static void must(boolean pass,String s){if(!pass)throw new AssertionError(s);}
    private static void near(float v,float w,float e,String msg){must(Math.abs(v-w)<e,msg+" ("+v+" vs "+w+")");}
    static void settle(Simulation s,boolean aim){
        for(int i=0;i<42;i++)s.step(DT,0,0,0,0,false,false,false,aim);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-1;
        s.actors[1].hp=10000;s.actors[1].wait=999;
    }
    static void frame(Simulation s,float strafe,float walk,boolean aim,boolean held,boolean tap){
        s.actors[1].wait=999;
        s.step(DT,strafe,walk,0,0,held,tap,false,aim);
    }
    private static float verifiedRay(Simulation s, boolean aim, boolean held, boolean tap){
        float keep=AimTuning.viewRecovery(DT,held,s.gun.precision);
        float yaw=s.actors[0].yaw+s.kickH*keep,pitch=Simulation.clamp(s.actors[0].pitch+s.kickV*keep,-75,75);
        float previousCone=s.aimCone(aim);
        int seq=s.shotSeq;frame(s,0,0,aim,held,tap);
        if(s.shotSeq==seq)return -1;
        float deviation=AimMovementProbe.rayDeviation(s,yaw,pitch);
        // Existing setup is stationary; this tick can only recover from previous cone before firing.
        must(AimTuning.tangent(deviation)<=previousCone+.00035f,"resolved direction exceeds the displayed cone");
        return deviation;
    }
    private static void bursts(){
        double cold=0,repeat=0,settled=0,firstGap=0,burstGap=0,peakKick=0;
        for(int seed=0;seed<112;seed++){
            Simulation s=AimMovementProbe.fixture("vortex-m",0xb61cb246L+seed*32416189793L);
            settle(s,false);
            final float base=s.aimCone(false);
            firstGap+=base;
            cold+=verifiedRay(s,false,true,true);
            must(s.shotSeq==1&&s.kickV>0&&s.cameraPitch()>s.actors[0].pitch,"the world camera moves after a live shot");
            int first=0;double later=0;
            while(s.shotSeq<9&&first++<120){
                float a=verifiedRay(s,false,true,false);
                if(a>=0&&s.shotSeq>=5)later+=a;
            }
            must(s.shotSeq==9&&s.aimCone(false)>base*2f,"sustained fire builds real spread");
            repeat+=later/5;
            burstGap+=s.aimCone(false);
            peakKick+=s.cameraPitch()-s.actors[0].pitch;
            float prior=s.aimCone(false);
            for(int i=0;i<157;i++){
                frame(s,0,0,false,false,false);
                must(s.aimCone(false)<=prior+.000001f,"cone never rises on release while idle");
                prior=s.aimCone(false);
            }
            near(s.aimCone(false),base,.000005f,"idle resets shot memory to the cold cone");
            near(s.cameraYaw(),s.actors[0].yaw,.001f,"horizontal return");
            near(s.cameraPitch(),s.actors[0].pitch,.001f,"vertical return");
            settled+=verifiedRay(s,false,true,true);
            s.beginRound();
            near(s.aimCone(false),base,.000005f,"round restart removes accumulated spread");
            must(s.kickV==0&&s.kickH==0&&s.aimBlend()==0,"round restart removes camera/ADS history");
        }
        final int n=112;
        must(repeat>cold*1.52&&repeat>settled*1.52,"actual held shot endpoints widen and contract after idle");
        must(Math.abs(settled-cold)<cold*.2,"rested first-shot paths return to the same distribution");
        System.out.printf(Locale.ROOT,"Vortex automatic: mean ray offset %.3f → %.3f (shots 5–9) → %.3f (after rest) game°; cone %.3f→%.3f; mean peak camera rise %.3f.%n",
            cold/n,repeat/n,settled/n,Math.toDegrees(Math.atan(firstGap/n)),Math.toDegrees(Math.atan(burstGap/n)),peakKick/n);
    }
    private static void followUp(){
        double cold=0,next=0;
        for(int seed=0;seed<90;seed++){
            Simulation s=AimMovementProbe.fixture("awp",0x41833d6dL+seed*11400714819L);
            settle(s,true);
            float base=s.aimCone(true);
            cold+=verifiedRay(s,true,false,true);
            must(s.aimCone(true)>base*8,"scoped reticle opens even after the first settled tap");
            while(s.cooldown>DT)frame(s,0,0,true,false,false);
            must(s.aimCone(true)>base*1.5f,"the earliest legal follow-up still has recoil memory");
            float a=verifiedRay(s,true,false,true);
            must(a>=0&&s.shotSeq==2,"an actual second shot was resolved");next+=a;
        }
        must(next>cold*1.6,"earliest scoped return fires along broader actual paths");
        System.out.printf(Locale.ROOT,"AWP scoped from rest: earliest legal follow-up actually changes mean ray offset %.3f → %.3f game° over 90 paired runs.%n",cold/90,next/90);
    }
    private static void gapsAndWalls(){
        Simulation s=AimMovementProbe.fixture("awp",208L);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        float previous=s.aimBlend();
        for(int i=0;i<18;i++){
            frame(s,0,0,true,false,false);
            must(s.aimBlend()>previous,"FOV/held alignment has gradual ADS ramp");
            previous=s.aimBlend();
        }
        must(previous>.98f&&previous<1,"first frame does not snap into ADS");
        float cold=s.aimCone(true);
        frame(s,1,1,true,false,false);
        must(s.aimCone(true)>10*cold,"even the first real diagonal move expands the aim spread");
        float wide=s.aimCone(true);
        frame(s,0,0,true,false,false);
        must(s.aimCone(true)>cold&&s.aimCone(true)<wide,"letting go contracts smoothly over time");
        for(int i=0;i<50;i++)frame(s,0,0,true,false,false);
        near(s.aimCone(true),cold,.0002f,"stopping fully recovers the first-shot cone");
        Simulation wall=AimMovementProbe.fixture("awp",210L);settle(wall,true);
        outer: for(int z=2;z<wall.map.height-2;z++)for(int x=2;x<wall.map.width-2;x++)
            if(!wall.map.solid(x,z)&&wall.map.tile(x+1,z)=='#'){
                wall.actors[0].x=x+.79f;wall.actors[0].z=z+.50f;break outer;
            }
        float at=wall.actors[0].x,cone=wall.aimCone(true);
        for(int i=0;i<8;i++)frame(wall,0,1,true,false,false);
        near(wall.actors[0].x,at,.0001f,"joystick really blocked by a tile");
        near(wall.aimCone(true),cone,.0001f,"stationary against a wall is not actual movement");
        wall.changeGun(AimMovementProbe.kit("vortex-m"));
        must(wall.aimBlend()==0&&wall.kickV==0&&wall.kickH==0,"selection clears previous aim history");
        Simulation tilted=AimMovementProbe.fixture("awp",866L);settle(tilted,true);
        tilted.actors[0].pitch=65;
        frame(tilted,1,0,true,false,false);
        float wallCone=tilted.aimCone(true);
        frame(tilted,1,0,true,false,true);
        must(tilted.shotSeq==1&&AimTuning.tangent(AimMovementProbe.rayDeviation(tilted,90,65))<wallCone+.0005f,
            "camera-plane projection remains faithful at high pitch");
    }
    public static void main(String[] args){bursts();followUp();gapsAndWalls();System.out.println("PASS AimBurstTest: live endpoints, camera climb + reset, real movement/collision, reticle envelope and smoother ADS.");}
}
