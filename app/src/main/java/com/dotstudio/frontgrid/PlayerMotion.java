package com.dotstudio.frontgrid;

/** Simulation-only collision and posture. Lengths are board tiles, not real measurements. */
final class PlayerMotion {
    static final float RADIUS=.205f, STANDING_TOP=1.72f;
    private static final float RISE=5.35f, FALL=12.8f, EPS=.0006f;
    private static final float STANCE_SPEED=8.7f;

    private PlayerMotion(){}

    static float heightScale(float stance){return 1f-stance/3f;}
    static float speedScale(float stance){return 1f-.45f*stance;}
    static boolean canJump(Simulation.Actor a){
        return a.grounded&&Simulation.CEILING-a.topY()>.075f;
    }

    static void advance(MapData map,Simulation.Actor a,float dt,boolean jumpInput,boolean crouchInput){
        boolean jump=jumpInput&&!a.jumpInput, toggle=crouchInput&&!a.crouchInput;
        a.jumpInput=jumpInput;a.crouchInput=crouchInput;
        // Don't queue a stand under a ceiling. A later tap is explicit, never a delayed movement.
        if(toggle&&(!a.crouched||a.feet+STANDING_TOP<=Simulation.CEILING+EPS))a.crouched=!a.crouched;
        float target=a.crouched?1f:0f,slip=dt*STANCE_SPEED;
        float next=a.stanceBlend+Simulation.clamp(target-a.stanceBlend,-slip,slip);
        float fit=3f*(a.feet+STANDING_TOP-Simulation.CEILING)/STANDING_TOP;
        a.stanceBlend=Simulation.clamp(Math.max(next,fit),0f,1f);

        float floor=support(map,a);
        a.grounded=a.verticalSpeed<=0&&a.feet<=floor+EPS;
        if(a.grounded){
            a.feet=floor;a.verticalSpeed=0;
            if(!jump||!canJump(a))return;
            a.verticalSpeed=RISE;a.grounded=false;
        }

        // Analytic integration gives the same free arc at 30, 45, 60 or a short resumed frame.
        float nextY=a.feet+a.verticalSpeed*dt-.5f*FALL*dt*dt;
        a.verticalSpeed-=FALL*dt;
        float roof=Simulation.CEILING-STANDING_TOP*heightScale(a.stanceBlend);
        if(nextY>=roof){
            a.feet=roof;
            if(a.verticalSpeed>0)a.verticalSpeed=0;
        }else if(nextY<=floor&&a.verticalSpeed<=0){
            a.feet=floor;a.verticalSpeed=0;a.grounded=true;
        }else a.feet=nextY;
    }

    static void afterMove(MapData map,Simulation.Actor a){
        if(a.verticalSpeed>0)return;
        float floor=support(map,a);
        a.grounded=a.feet<=floor+EPS;
        if(a.grounded){a.feet=floor;a.verticalSpeed=0;}
    }

    static boolean crossesCell(char tile,float feet){
        return tile=='#'||tile=='o'&&feet<Simulation.COVER-EPS;
    }
    private static float support(MapData map,Simulation.Actor a){
        if(a.feet<Simulation.COVER-EPS)return 0;
        int left=(int)Math.floor(a.x-RADIUS),right=(int)Math.floor(a.x+RADIUS);
        int near=(int)Math.floor(a.z-RADIUS),far=(int)Math.floor(a.z+RADIUS);
        return map.tile(left,near)=='o'||map.tile(left,far)=='o'||map.tile(right,near)=='o'||
            map.tile(right,far)=='o'?Simulation.COVER:0;
    }
}
