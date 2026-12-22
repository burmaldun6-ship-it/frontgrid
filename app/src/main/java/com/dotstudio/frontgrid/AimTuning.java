package com.dotstudio.frontgrid;

/** Shared arcade aim state. Angles, motion, and cone sizes exist only in this game's camera. */
final class AimTuning {
    private static final float RAD=(float)(Math.PI/180);
    private float motion,focus,bloom,hold,steadied;
    private boolean airborne;

    void reset(){motion=focus=bloom=hold=steadied=0;airborne=false;}
    void updateFocus(float dt,boolean aimed){
        float target=aimed?1:0;
        focus=target+(focus-target)*decay(dt,aimed?17:19);
        if(Math.abs(target-focus)<.004f)focus=target;
    }
    void step(float dt,float speed,boolean precision){
        step(dt,speed,precision,0,false);
    }
    void step(float dt,float speed,boolean precision,float crouch,boolean air){
        airborne=air;steadied=air?0:unit(crouch);
        // Enter the penalty on the first actually moving tick; settling takes a few frames.
        motion=Math.max(unit(speed),motion*decay(dt,13));
        if(motion<.009f)motion=0;
        float recovery=Math.max(0,dt-hold);
        hold=Math.max(0,hold-dt);
        bloom*=decay(recovery,precision?2.45f:3.60f);
        if(bloom<.012f)bloom=0;
    }
    void fired(Simulation.Spec gun,float pulse){
        float add=(gun.precision?.87f:.43f)+.28f*Math.min(4.5f,gun.kickPitch)*pulse;
        bloom=Math.min(gun.precision?5.4f:4.7f,bloom+add*lerp(1,.71f,steadied));
        hold=gun.precision?.158f:.078f;
    }
    float focus(){return focus;}
    float recoilScale(){return airborne?1.10f:lerp(1,.72f,steadied);}
    /** Radius in camera-plane units. The hit test samples this exact disk; the HUD projects it. */
    float cone(Simulation.Spec gun,boolean aimed){
        float base=WeaponRhythm.scatter(gun.mode,gun.spread,aimed);
        if(gun.precision)base=lerp(Math.max(.86f,base*1.14f),Math.max(.074f,base*.55f),focus);
        else base*=lerp(1,.55f,focus);
        float speedPush=gun.precision?3.20f+.88f*unit(gun.kickPitch/4):
            .93f+.25f*Math.min(3,WeaponRhythm.scatter(gun.mode,gun.spread,aimed));
        float sprint=motion*(.58f+.42f*motion)*speedPush*lerp(1,gun.precision?.91f:.78f,focus);
        float pitch=base+sprint+bloom*lerp(1,.82f,focus);
        if(airborne)pitch+=gun.precision?2.3f:1.65f;
        else pitch*=lerp(1,.76f,steadied);
        return tangent(Math.min(13f,pitch));
    }
    static float fan(Simulation.Spec gun,int ray,int count,boolean aimed){
        return tangent(WeaponRhythm.fan(gun.mode,ray,count,aimed,gun.spread));
    }
    static float maxFan(Simulation.Spec gun,boolean aimed){
        int count=WeaponRhythm.rays(gun.mode,gun.pellets,aimed);
        float far=0;
        if(gun.mode==WeaponRhythm.PRISM&&!aimed)
            for(int i=1;i<count;i++)far=Math.max(far,Math.abs(fan(gun,i,count,aimed)));
        return far;
    }
    static float viewRecovery(float dt,boolean held,boolean precision){
        return decay(dt,precision?7.4f:held?6.0f:10.1f);
    }
    static float modelRecovery(float dt){return decay(dt,8.6f);}
    static float zoom(float focus){return lerp(1f,.76f,unit(focus));}
    static float focal(float width,float horizontalFov,float zoom){
        return width*.5f/(tangent(Math.max(55f,Math.min(105f,horizontalFov))*.5f)*Math.max(.1f,zoom));
    }
    static float tangent(float degrees){return (float)Math.tan(degrees*RAD);}
    private static float unit(float x){return Math.max(0,Math.min(1,x));}
    private static float lerp(float a,float b,float t){return a+(b-a)*t;}
    private static float decay(float dt,float rate){return (float)Math.exp(-dt*rate);}
}
