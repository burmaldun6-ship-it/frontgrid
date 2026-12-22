package com.dotstudio.frontgrid;

import java.util.ArrayList;

/** Fictional energy effects simulated in tile-space, plus the arena relay objective. */
final class ArenaSystems {
    static final int PULSE=0, MIST=1, WAVE=2, CLOUD=3;
    static final float ARM_DELAY=8f, HOLD_SECONDS=MatchMode.DEFAULT_FLAG_SECONDS;
    static final float RELAY_RADIUS=1.85f;
    static final int STOCK_CAP=2;
    // Dimensionless playfield tuning. These pods, rebounds and lifetimes are arcade effects.
    static final float HAND_FORWARD=.68f, HAND_SIDE=.16f, HAND_DROP=.114f;
    static final float EDGE=.115f;
    private static final float FALL=8.5f, FLOOR_LOSS=.50f, WALL_LOSS=.57f;
    private static final float SAMPLE_PERIOD=.05f, AIR_TICK=1f/120f;
    private static final float GUIDE_AFTER=.45f;
    private static final float PULSE_RADIUS=2.45f;
    private static final int PULSE_CENTER_DAMAGE=72;
    static final int TRAIL_POINTS=12;
    static final float[] NO_TRAIL=new float[0];

    static final class Effect {
        final int kind,team; final float maxLife;
        float x,y,z,vx,vy,vz,radius,life;
        int bounces,wallBounces,floorBounces,owner=-1;
        float contactX,contactY,contactZ,contactTime;
        boolean grounded;
        private final float[] trace;
        private int write, count;
        private float untilSample=SAMPLE_PERIOD;
        Effect(int kind,int team,float x,float y,float z,float radius,float life){
            this(kind,team,x,y,z,radius,life,true);
        }
        Effect(int kind,int team,float x,float y,float z,float radius,float life,boolean traceHistory){
            this.kind=kind;this.team=team;this.x=x;this.y=y;this.z=z;this.radius=radius;
            this.life=maxLife=life;
            this.trace=kind<=MIST&&traceHistory?new float[TRAIL_POINTS*3]:NO_TRAIL;
            record();
        }
        private void record(){
            if(trace.length==0)return;
            int i=write*3;trace[i]=x;trace[i+1]=y;trace[i+2]=z;
            write=(write+1)%TRAIL_POINTS;count=Math.min(TRAIL_POINTS,count+1);
        }
        void sample(float dt){
            untilSample-=dt;
            if(untilSample<=0){untilSample+=SAMPLE_PERIOD;record();}
        }
        // Oldest to newest; the GL thread must never hold the mutable simulation buffer.
        float[] snapshotTrail(){
            if(count==0)return NO_TRAIL;
            float[] out=new float[count*3];
            int a=(write-count+TRAIL_POINTS)%TRAIL_POINTS,n=Math.min(count,TRAIL_POINTS-a)*3;
            System.arraycopy(trace,a*3,out,0,n);
            if(n<out.length)System.arraycopy(trace,0,out,n,out.length-n);
            return out;
        }
        void contact(boolean floor){
            bounces++;
            if(floor)floorBounces++;else wallBounces++;
            contactX=x;contactY=y;contactZ=z;contactTime=.23f;
            record();untilSample=SAMPLE_PERIOD;
        }
    }

    final Simulation sim;
    final float relayX,relayZ;
    final ArrayList<Effect> effects=new ArrayList<>(18);
    final int[] stock={1,1};
    Effect playerEffect; // identity, not team: bot throws do not replace the local throw readout.
    float captureA,captureB;
    boolean contested;
    float flagHeight;
    int holder=-1,claimed=-1,flagSide=-1;
    int tossSeq,burstSeq,claimSeq,lastToss,lastBurst;
    ArenaSystems(Simulation sim){this.sim=sim;relayX=sim.map.relayX+.5f;relayZ=sim.map.relayZ+.5f;}

    void beginRound(){
        effects.clear();playerEffect=null;stock[0]=1;stock[1]=1;
        captureA=captureB=flagHeight=0;contested=false;holder=claimed=flagSide=-1;
    }
    boolean armed(){return sim.mode==MatchMode.FLAG&&sim.phase!=Simulation.COUNTDOWN&&elapsed()>=ARM_DELAY;}
    float elapsed(){
        if(sim.phase==Simulation.COUNTDOWN)return 0;
        return sim.mode==MatchMode.DEATHMATCH?sim.clock:sim.roundLength()-sim.clock;
    }
    boolean throwPlayer(int kind){return throwPlayer(kind,0f);}
    boolean throwPlayer(int kind,float strength){
        if(!playerCanThrow(kind))return false;
        Effect e=playerLaunch(kind,strength,true);
        effects.add(e);playerEffect=e;lastToss=kind;tossSeq++;stock[kind]--;
        return true;
    }
    private boolean playerCanThrow(int kind){
        return valid(kind)&&sim.phase==Simulation.ACTIVE&&sim.actors[0].alive()&&
            !sim.device.requestedByPlayer()&&stock[kind]>0&&canAdd();
    }
    private Effect playerLaunch(int kind,float strength,boolean traceHistory){
        Simulation.Actor me=sim.actors[0];
        float yaw=sim.cameraYaw(),pitch=sim.cameraPitch(),amount=Simulation.clamp(strength,0,1);
        float sy=Simulation.sin(yaw),cy=Simulation.cos(yaw),sp=Simulation.sin(pitch),cp=Simulation.cos(pitch);
        // Same right/down camera-space release socket used by UtilityVisuals' open palm.
        // Hand preference affects only the illustrated weapon. Utility launch is unchanged.
        float forward=cp*HAND_FORWARD+sp*HAND_DROP;
        float hx=sy*forward+cy*HAND_SIDE,hy=sp*HAND_FORWARD-cp*HAND_DROP,hz=cy*forward-sy*HAND_SIDE;
        float f=1f,eye=me.eyeY();
        while(f>.04f && (eye+hy*f<=EDGE || wallAt(me.x+hx*f,eye+hy*f,me.z+hz*f)))f-=.065f;
        f=Math.max(0,f);
        Effect e=new Effect(kind,me.team,me.x+hx*f,eye+hy*f,me.z+hz*f,EDGE,kind==PULSE?1.55f:1.75f,traceHistory);
        float speed=4.4f+2.35f*amount,flat=cp*speed;
        // A little upward lift makes a readable arc. A long hold travels farther; it never
        // shortens the timer. The small inward fan lets the hand-off cross toward the reticle.
        e.vx=sy*flat-cy*.25f;e.vz=cy*flat+sy*.25f;e.vy=2.90f+.43f*amount+sp*speed;
        e.owner=me.id;return e;
    }
    UtilityGuide predictPlayer(int kind,float strength){
        return playerCanThrow(kind)?predict(playerLaunch(kind,strength,false),.90f):null;
    }
    UtilityGuide predictAfterRelease(){
        Effect real=playerEffect;
        if(real==null||real.kind>MIST||sim.phase!=Simulation.ACTIVE||!sim.actors[0].alive())return null;
        float opacity=1-(real.maxLife-real.life)/GUIDE_AFTER;
        if(opacity<=0)return null;
        Effect next=new Effect(real.kind,real.team,real.x,real.y,real.z,real.radius,real.life,false);
        next.vx=real.vx;next.vy=real.vy;next.vz=real.vz;next.grounded=real.grounded;
        return predict(next,.72f*opacity);
    }
    private UtilityGuide predict(Effect cursor,float alpha){
        // Isolated disposable cursor; same collision, floor, rebounds and launch as live play.
        // Consume its future fuse time only as a sampling budget. No world tick, activation, or RNG.
        final int max=57;
        float[] xyz=new float[max*3];byte[] notes=new byte[max];
        int n=append(xyz,notes,0,cursor.x,cursor.y,cursor.z,0);
        float remaining=cursor.life;
        int ticks=0;
        while(remaining>1e-5f){
            int before=cursor.bounces;
            float dt=Math.min(remaining,AIR_TICK);remaining-=dt;
            airStep(cursor,dt);ticks++;
            if(cursor.bounces!=before)
                n=append(xyz,notes,n,cursor.contactX,cursor.contactY,cursor.contactZ,UtilityGuide.BOUNCE);
            if(ticks%6==0||remaining<=1e-5f)
                n=append(xyz,notes,n,cursor.x,cursor.y,cursor.z,0);
        }
        n=append(xyz,notes,n,cursor.x,cursor.y,cursor.z,UtilityGuide.END|(cursor.grounded?UtilityGuide.RESTING:0));
        return new UtilityGuide(cursor.kind,alpha,cursor.bounces,n,xyz,notes);
    }
    private static int append(float[] xyz,byte[] notes,int n,float x,float y,float z,int note){
        if(n>0){
            int i=(n-1)*3;float dx=x-xyz[i],dy=y-xyz[i+1],dz=z-xyz[i+2];
            if(dx*dx+dy*dy+dz*dz<.000015f){
                notes[n-1]|=(byte)note;
                if((note&UtilityGuide.END)!=0){xyz[i]=x;xyz[i+1]=y;xyz[i+2]=z;}
                return n;
            }
        }
        if(n>=notes.length){
            if((note&UtilityGuide.END)==0)return n;
            n=notes.length-1;
        }
        int i=n*3;xyz[i]=x;xyz[i+1]=y;xyz[i+2]=z;notes[n]=(byte)note;
        return n+1;
    }
    boolean throwBot(Simulation.Actor a,int kind,float x,float z){
        if(!valid(kind)||a.id==0||!a.canThrow||!a.alive()||sim.phase!=Simulation.ACTIVE||!canAdd())return false;
        final float height=BotDirector.SIGHT_HEIGHT;
        float dx=x-a.x,dz=z-a.z,len=(float)Math.hypot(dx,dz);
        if(len<2.8f||len>8.8f||!sim.canSee(a.x,height,a.z,x,height,z))return false;
        // Arcade pods reuse exactly the player's visible trail/fuse/rebound system.
        // Softer rolls settle in the observed board cell rather than always passing it.
        float fuse=kind==PULSE?1.52f:1.75f;
        float flat=(len-.28f)/(kind==PULSE?1.37f:1.46f);
        float sy=a.x+dx/len*.20f,sz=a.z+dz/len*.20f;
        if(wallAt(sy,height,sz))return false;
        Effect e=new Effect(kind,a.team,sy,height,sz,EDGE,fuse);
        e.vx=flat*dx/len;e.vz=flat*dz/len;e.vy=2.8f;
        e.owner=a.id;effects.add(e);lastToss=kind;tossSeq++;a.canThrow=false;
        return true;
    }
    private boolean valid(int type){return type==PULSE||type==MIST;}
    private boolean canAdd(){return effects.size()<17;}
    void step(float dt){
        if(dt<=0)return;
        for(int i=effects.size()-1;i>=0;i--){
            Effect e=effects.get(i);
            if(e.kind<=MIST){
                float flight=Math.min(dt,e.life);
                int steps=Math.max(1,(int)Math.ceil(flight/AIR_TICK));float sub=flight/steps;
                for(int j=0;j<steps;j++){airStep(e,sub);e.sample(sub);}
            }
            e.life-=dt;
            if(e.life<=0){effects.remove(i);if(e.kind<=MIST)activate(e);else if(playerEffect==e)playerEffect=null;}
        }
        checkRelay(dt);
    }
    private void airStep(Effect e,float dt){
        e.contactTime=Math.max(0,e.contactTime-dt);
        if(!e.grounded)e.vy-=FALL*dt;
        float xx=e.x+e.vx*dt,zz=e.z+e.vz*dt;
        if(Math.abs(e.vx)>.0001f&&wallAt(xx,e.y,e.z)){
            e.vx*=-WALL_LOSS;e.vz*=.89f;e.contact(false);
        }else e.x=xx;
        if(Math.abs(e.vz)>.0001f&&wallAt(e.x,e.y,zz)){
            e.vz*=-WALL_LOSS;e.vx*=.89f;e.contact(false);
        }else e.z=zz;
        float base=support(e.x,e.z)+EDGE;
        if(e.grounded && e.y>base+.012f){e.grounded=false;e.vy=0;} // leave a ledge
        if(e.grounded){
            e.y=base;
            float drag=Math.max(0,1-4.1f*dt);e.vx*=drag;e.vz*=drag;
            if(Math.abs(e.vx)+Math.abs(e.vz)<.10f)e.vx=e.vz=0;
            return;
        }
        float yy=e.y+e.vy*dt;
        if(yy<=base && e.vy<=0){
            e.y=base;
            if(-e.vy>1.16f){e.vy=-e.vy*FLOOR_LOSS;e.vx*=.70f;e.vz*=.70f;e.contact(true);}
            else {e.vy=0;e.grounded=true;}
        }else e.y=yy;
    }
    private float tileHeight(int x,int z){
        // The outer border bounds the playable board even when a pod arcs over interior cover.
        if(x<=0||z<=0||x>=sim.map.width-1||z>=sim.map.height-1)return 100f;
        char tile=sim.map.tile(x,z);
        return tile=='#'?2.8f:tile=='o'?Simulation.COVER:0;
    }
    private float support(float x,float z){
        int l=(int)Math.floor(x-EDGE),r=(int)Math.floor(x+EDGE);
        int n=(int)Math.floor(z-EDGE),f=(int)Math.floor(z+EDGE);
        return Math.max(Math.max(tileHeight(l,n),tileHeight(r,n)),Math.max(tileHeight(l,f),tileHeight(r,f)));
    }
    private boolean wallAt(float x,float y,float z){return support(x,z)>y-EDGE+.004f;}
    private void activate(Effect e){
        lastBurst=e.kind;burstSeq++;
        Effect end=new Effect(e.kind==MIST?CLOUD:WAVE,e.team,e.x,e.y,e.z,
            e.kind==MIST?2.38f:2.35f,e.kind==MIST?8.35f:.89f);
        end.owner=e.owner;effects.add(end);if(playerEffect==e)playerEffect=end;
        if(e.kind==MIST)return;
        for(Simulation.Actor a:sim.actors)if(a.alive()&&a.team!=e.team){
            float d=(float)Math.hypot(a.x-e.x,a.z-e.z);
            if(d<PULSE_RADIUS && sim.line(e.x,Math.max(.28f,e.y),e.z,a.x,.90f,a.z)){
                // Close hits add up to a knockout in two; the outer edge tapers to zero.
                // Utility continues to bypass shot-zone armor on either team.
                int points=Math.round(PULSE_CENTER_DAMAGE*(1f-d/PULSE_RADIUS));
                if(points>0){
                    // The loop only visits living rivals. Credit only the local owner
                    // and only the single transition to elimination, just like a shot.
                    sim.hurt(a,points);
                    if(e.owner==sim.actors[0].id&&!a.alive())sim.creditPlayerElimination();
                }
                a.wait=Math.max(a.wait,.65f*(1-d/3.3f));
            }
        }
    }
    boolean masks(float ax,float ay,float az,float bx,float by,float bz){
        float dx=bx-ax,dz=bz-az,len=dx*dx+dz*dz;

        for(Effect e:effects)if(e.kind==CLOUD){
            float age=e.maxLife-e.life;
            float size=e.radius*Simulation.clamp(age/1.2f,.32f,1f)*Simulation.clamp(e.life,.30f,1f);
            float t=len<.00001f?0f:Simulation.clamp(((e.x-ax)*dx+(e.z-az)*dz)/len,0,1);
            float x=ax+t*dx-e.x,z=az+t*dz-e.z,y=ay+(by-ay)*t;
            if(x*x+z*z<size*size&&Math.abs(y-(e.y+.66f))<.32f+size*.60f)return true;
        }
        return false;
    }
    boolean inRelay(float x,float z){float dx=x-relayX,dz=z-relayZ;return dx*dx+dz*dz<=RELAY_RADIUS*RELAY_RADIUS;}
    private void checkRelay(float dt){
        if(!armed()||claimed>=0)return;
        boolean a=false,b=false;
        for(Simulation.Actor c:sim.actors)if(c.alive()&&inRelay(c.x,c.z)){if(c.team==0)a=true;else b=true;}
        contested=a&&b;holder=a==b?-1:a?0:1;
        float gain=dt/sim.flagSeconds;
        if(holder==0){captureA=Math.min(1,captureA+gain);captureB=Math.max(0,captureB-gain*.46f);}
        if(holder==1){captureB=Math.min(1,captureB+gain);captureA=Math.max(0,captureA-gain*.46f);}
        if(holder>=0){
            if(flagSide!=holder){flagSide=holder;flagHeight=0;}
            float progress=holder==0?captureA:captureB;
            flagHeight=Math.min(.33f+progress*.67f,flagHeight+dt*.88f);
        }else{
            flagHeight=Math.max(0,flagHeight-dt*.70f);
            if(flagHeight<=0)flagSide=-1;
        }
        if(captureA>=.999992f||captureB>=.999992f){
            claimed=captureA>=.999992f?0:1;flagSide=claimed;flagHeight=1;
            if(claimed==0)captureA=1;else captureB=1;
            claimSeq++;
        }
    }
}
