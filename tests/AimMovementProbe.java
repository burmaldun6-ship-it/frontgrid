package com.dotstudio.frontgrid;

import java.lang.reflect.Constructor;
import java.util.Locale;

/** The same seeded touch-equivalent Simulation.step fixture runs unmodified on 0.5.0 and 0.6. */
public final class AimMovementProbe {
    private static final float DT=1f/60, RANGE=12;
    private static final int RUNS=192;
    private static void must(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    static Simulation.Spec kit(String id){
        Arsenal.Weapon w=Arsenal.ALL[Arsenal.indexOf(id)];
        try{
            Constructor<Simulation.Spec> current=Simulation.Spec.class.getDeclaredConstructor(
                int.class,int.class,int.class,int.class,float.class,float.class,float.class,float.class,float.class,
                boolean.class,int.class,boolean.class);
            return current.newInstance(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,w.kickPitch,w.kickYaw,
                w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION);
        }catch(NoSuchMethodException old){
            return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,w.kickPitch,
                w.kickYaw,w.spread,w.automatic,w.mode);
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    static Simulation fixture(String id,long seed){
        Simulation s=new Simulation(MapData.ALL[0],kit(id),seed,1,0);
        Simulation.Actor me=s.actors[0],bot=s.actors[1];
        // Real authored west-to-east lane of the Copper Rift, no world replaced with a mock.
        me.x=6.5f;me.z=17.5f;me.yaw=90;me.pitch=0;
        bot.x=me.x+RANGE;bot.z=me.z;bot.hp=100;bot.wait=999;bot.canThrow=false;
        for(int x=(int)me.x;x<22;x++)must(!s.map.solid(x,17),"fixture lane at x="+x);
        return s;
    }
    static float rayDeviation(Simulation s,float yaw,float pitch){
        final Simulation.Actor me=s.actors[0];
        double dx=s.shotEndX-me.x,dy=s.shotEndY-Simulation.EYE,dz=s.shotEndZ-me.z;
        double fx=Simulation.sin(yaw)*Simulation.cos(pitch),fy=Simulation.sin(pitch),
            fz=Simulation.cos(yaw)*Simulation.cos(pitch);
        double dot=dx*fx+dy*fy+dz*fz;
        double ox=dy*fz-dz*fy,oy=dz*fx-dx*fz,oz=dx*fy-dy*fx;
        return (float)Math.toDegrees(Math.atan2(Math.sqrt(ox*ox+oy*oy+oz*oz),dot));
    }
    static final class Result{
        int hits;double traveled,sum,peak;
        void add(Simulation s,float move){
            if(s.shotHit)hits++;
            traveled+=move;
            double offset=rayDeviation(s,90,0);
            sum+=offset;peak=Math.max(peak,offset);
        }
    }
    private static Result run(boolean aim,boolean move){
        Result r=new Result();
        for(int i=0;i<RUNS;i++){
            // Random uses external seed; distribute leading PRNG outputs over its state space.
            Simulation s=fixture("awp",0x1064a301L+i*2654435761L);
            Simulation.Actor me=s.actors[0],bot=s.actors[1];
            for(int t=0;t<42;t++)s.step(DT,0,0,0,0,false,false,false,aim);
            s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-1;
            float start=me.x;
            if(move)for(int t=0;t<9;t++)s.step(DT,0,1,0,0,false,false,false,aim);
            float dx=move?3.35f*(aim?.61f:1)*DT:0;
            bot.x=me.x+dx+RANGE;bot.z=me.z;bot.wait=999;
            s.step(DT,0,move?1:0,0,0,false,true,false,aim);
            must(s.shotSeq==1,"one actual shot");
            must(Math.abs(bot.z-me.z)<.08,"fixture did not drift off ray before resolution");
            must(move?me.x-start>.24f:me.x==start,"actual displacement only for active joystick");
            r.add(s,me.x-start);
        }
        System.out.printf(Locale.ROOT,"AWP %-6s %-6s | hits %3d/%d | mean ray offset %.3f game° | max %.3f | walked %.3f game tiles%n",
            aim?"scoped":"hip",move?"moving":"still",r.hits,RUNS,r.sum/RUNS,r.peak,r.traveled/RUNS);
        return r;
    }
    public static void main(String[] args){
        Result hip=run(false,false),hipMove=run(false,true),scope=run(true,false),scopeMove=run(true,true);
        if(args.length>0&&args[0].equals("verify")){
            must(hip.hits>RUNS*.78f&&scope.hits>=hip.hits,"rested first shot preserves earned precision");
            must(hipMove.hits<hip.hits*.55f&&scopeMove.hits<scope.hits*.62f,
                "same aimed input while actually moving must miss far more often");
            must(scopeMove.hits>4&&hipMove.hits>4,"penalty is spread, not forced misses");
            must(scopeMove.sum>scope.sum*5&&hipMove.sum>hip.sum*3,
                "real hit-ray deviations grow, not just the reticle");
        }
    }
}
