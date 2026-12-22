package com.dotstudio.frontgrid;

/** Short gameplay sounds from the live listener's heading, not from screen axes or team IDs. */
final class GameAudio {
    static final int FRONT=0, REAR=1, WALL=2;
    private static final float SHOT_RANGE=27f, STEP_RANGE=13f, EAR=.95f;
    interface Sink {
        void worldShot(int weapon,int tone,float left,float right,int priority);
        void worldStep(int voice,int tone,float left,float right,int priority);
    }
    static final class Mix {
        float left,right;
        int tone,priority;
    }
    private final Mix mix=new Mix();

    void playPending(Simulation s,SpectatorCamera camera,boolean enabled,Sink playback){
        AudioEvents q=s.audioEvents;
        if(!enabled||q.size()==0){q.clear();return;}
        boolean watching=camera.on();
        Simulation.Actor listener=watching?camera.target():s.actors[0];
        if(listener==null){q.clear();return;}
        float x=camera.x(),y=camera.y()*EAR,z=camera.z();
        float sin=Simulation.sin(camera.yaw()),cos=Simulation.cos(camera.yaw());
        for(int i=0;i<q.size();i++){
            int who=q.actor(i);
            if(who<1||who>=s.actors.length)continue;
            Simulation.Actor actor=s.actors[who];
            float px=q.x(i),pz=q.z(i);
            boolean step=q.kind(i)==AudioEvents.STEP;
            boolean friendly=actor.team==listener.team;
            // Do not turn observation into a way to locate hidden opponents.
            // Check both the current actor and the position the event originally came from.
            if(watching&&!friendly&&(!camera.shows(actor)||!camera.showsPoint(px,1.28f,pz,true)))continue;
            if(!route(s,x,y,z,sin,cos,px,pz,step,friendly,mix))continue;
            if(step)playback.worldStep(q.voice(i),mix.tone,mix.left,mix.right,mix.priority);
            else playback.worldShot(q.voice(i),mix.tone,mix.left,mix.right,mix.priority);
        }
        q.clear();
    }

    static boolean route(Simulation s,float x,float y,float z,float sin,float cos,float px,float pz,
                         boolean step,boolean friendly,Mix out){
        float dx=px-x,dz=pz-z,dist=(float)Math.sqrt(dx*dx+dz*dz);
        if(dist>=(step?STEP_RANGE:SHOT_RANGE))return false;
        // A low barrier can block the sole of a foot while a cue above it stays open.
        boolean wall=!s.line(x,y,z,px,step?.28f:1.28f,pz);
        return mix(dx,dz,dist,sin,cos,step,friendly,wall,out);
    }
    static boolean mix(float dx,float dz,float dist,float sin,float cos,boolean step,boolean friendly,
                       boolean wall,Mix out){
        float range=step?STEP_RANGE:SHOT_RANGE;
        if(dist>=range)return false;
        float depth=dist/(step?4.8f:8.6f);
        float gain=Simulation.clamp(1.95f*(1-dist/range),0,1)/(1+depth*depth);
        if(wall)gain*=step?.38f:.47f;
        if(friendly)gain*=.61f;
        if(gain<.012f)return false;
        float unit=1/Math.max(.70f,dist);
        float side=(dx*cos-dz*sin)*unit;
        float forward=(dx*sin+dz*cos)*unit;
        boolean rear=forward<-.24f;
        out.tone=(wall?WALL:FRONT)|(rear?REAR:FRONT);
        // Equal-power stereo. A blocked source stays audible, but its side is less pointed.
        float pan=Simulation.clamp(side,-1,1)*(wall?.66f:.94f);
        out.left=gain*(float)Math.sqrt(.5f*(1-pan));
        out.right=gain*(float)Math.sqrt(.5f*(1+pan));
        out.priority=2+(int)((step?9:13)*gain);
        return true;
    }
}
