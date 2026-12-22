package com.dotstudio.frontgrid;

/** UI-thread observer. It never writes an actor, a kit, or game input. */
final class SpectatorCamera {
    private static final float FOLLOW=3.45f, PAD=.16f, PROBE=.10f, VIEW=25f;
    private static final float[] OFFSETS={-14,0,14,-37,37,-61,61,-84,84};
    private final Simulation s;
    private int round=-1,id=-1,count,ordinal,shoulder=-1;
    private boolean steady;
    private float x,y,z,yaw,pitch,heading;
    private float desiredX,desiredY,desiredZ,best;

    SpectatorCamera(Simulation s){this.s=s;}
    boolean on(){return !s.actors[0].alive();}
    int id(){return id;}
    int count(){return count;}
    int ordinal(){return ordinal;}
    float x(){return x;}
    float y(){return y;}
    float z(){return z;}
    float yaw(){return yaw;}
    float pitch(){return pitch;}
    Simulation.Actor target(){return valid(id)?s.actors[id]:null;}

    private boolean valid(int index){
        return index>0&&index<s.actors.length&&s.actors[index].team==s.actors[0].team&&s.actors[index].alive();
    }
    private int next(int from,int step){
        int n=s.actors.length-1;
        if(n<1)return -1;
        // ID zero always belongs to the player. Walk in team-slot order and skip every
        // missing/dead or opposing piece, with the same wrap in either direction.
        int i=from<1?(step>0?0:1):from;
        for(int hops=0;hops<n;hops++){
            i+=step;
            if(i<1)i=n;else if(i>n)i=1;
            if(valid(i))return i;
        }
        return -1;
    }
    boolean switchBy(int direction){
        if(!on()||s.phase!=Simulation.ACTIVE||direction==0)return false;
        int previous=id;
        id=next(id,direction<0?-1:1);
        if(id==previous)return false;
        steady=false;update(0);return id>=0;
    }
    void update(float dt){
        if(round!=s.round){round=s.round;id=-1;shoulder=-1;steady=false;}
        count=ordinal=0;
        if(!on()){
            id=-1;steady=false;
            Simulation.Actor a=s.actors[0];
            x=a.x;y=a.eyeY();z=a.z;yaw=s.cameraYaw();pitch=s.cameraPitch();
            return;
        }
        if(!valid(id)){id=next(id,1);steady=false;}
        Simulation.Actor a=target();
        if(a==null){ // Don't hand the spectator camera to the opposing side.
            Simulation.Actor gone=s.actors[0];
            x=gone.x;y=1.98f;z=gone.z;yaw=gone.yaw;pitch=-7f;
            return;
        }
        for(int i=1;i<s.actors.length;i++)if(valid(i)){
            count++;
            if(i==id)ordinal=count;
        }

        // Ease camera turns as an ally moves, but never let the follow direction
        // swing ahead of them. A manual/automatic target change cuts to its new pose.
        float blend=Simulation.clamp(dt*8.6f,0,1);
        if(!steady)heading=a.yaw;
        else{
            float turn=angleDelta(heading,a.yaw);
            heading=Simulation.wrap(heading+turn*blend);
            float lag=angleDelta(a.yaw,heading);
            if(Math.abs(lag)>27f)heading=Simulation.wrap(a.yaw+Math.copySign(27f,lag));
        }
        best=-Float.MAX_VALUE;
        desiredX=a.x;desiredY=2.49f;desiredZ=a.z; // tucked-in fallback in a one-cell cap.
        int oldShoulder=shoulder;
        for(float offset:OFFSETS){
            float along=heading+180f+offset;
            // Keep even the emergency angled view beside/behind the ally's real turn.
            if(Math.abs(angleDelta(a.yaw+180f,along))>92f)continue;
            probe(a,along,offset,oldShoulder);
        }
        if(steady){
            float nx=x+(desiredX-x)*blend,ny=y+(desiredY-y)*blend,nz=z+(desiredZ-z)*blend;
            float dx=nx-a.x,dz=nz-a.z;
            boolean notAhead=dx*Simulation.sin(a.yaw)+dz*Simulation.cos(a.yaw)<.16f;
            if(notAhead&&fits(nx,nz)&&clearCameraLine(a,nx,ny,nz)&&clearSegment(x,z,nx,nz)){
                x=nx;y=ny;z=nz;
            }else{x=desiredX;y=desiredY;z=desiredZ;}
        }else{x=desiredX;y=desiredY;z=desiredZ;steady=true;}

        float distance=(float)Math.hypot(x-a.x,z-a.z);
        float ahead=Simulation.clamp((distance-.42f)*.18f,.035f,.46f);
        float tx=a.x+Simulation.sin(a.yaw)*ahead,tz=a.z+Simulation.cos(a.yaw)*ahead;
        // Aim a little down at the full model, with the arena visible ahead.
        // When cramped, target the model itself rather than the next tile.
        if(!s.line(x,y,z,tx,1.04f,tz)){tx=a.x;tz=a.z;}
        yaw=Simulation.angle(tx-x,tz-z);
        pitch=Simulation.clamp((float)Math.toDegrees(Math.atan2(1.04f-y,Math.hypot(tx-x,tz-z))),-84f,15f);
    }
    private void probe(Simulation.Actor a,float direction,float offset,int oldShoulder){
        float ux=Simulation.sin(direction),uz=Simulation.cos(direction);
        float length=0;
        for(float d=PROBE;d<=FOLLOW+.001f;d+=PROBE){
            if(!fits(a.x+ux*d,a.z+uz*d))break;
            length=d;
        }
        if(length<.075f)return;
        // A shorter arm rises enough to show head and shoulders instead of walking
        // through a wall or settling inside the observed model.
        float elev=2.14f+Simulation.clamp((2.55f-length)*.20f,0,.37f);
        float px=a.x+ux*length,pz=a.z+uz*length;
        if(!clearCameraLine(a,px,elev,pz))return;
        int side=offset==0?0:offset<0?-1:1;
        float score=length-Math.abs(Math.abs(offset)-14f)*.015f+(side==oldShoulder?.18f:0);
        if(score<=best)return;
        best=score;desiredX=px;desiredY=elev;desiredZ=pz;
        if(side!=0)shoulder=side;
    }
    private boolean clearCameraLine(Simulation.Actor a,float nx,float ny,float nz){
        return s.line(nx,ny,nz,a.x,1.19f,a.z);
    }
    private boolean fits(float x,float z){
        int l=(int)Math.floor(x-PAD),r=(int)Math.floor(x+PAD);
        int n=(int)Math.floor(z-PAD),f=(int)Math.floor(z+PAD);
        return !s.map.solid(l,n)&&!s.map.solid(r,n)&&!s.map.solid(l,f)&&!s.map.solid(r,f);
    }
    private boolean clearSegment(float ax,float az,float bx,float bz){
        float dx=bx-ax,dz=bz-az,d=(float)Math.hypot(dx,dz);
        int steps=Math.max(1,(int)Math.ceil(d/PROBE));
        for(int i=0;i<=steps;i++)if(!fits(ax+dx*i/steps,az+dz*i/steps))return false;
        return true;
    }

    /** Filter at the watched ally's own eye, not at the offset camera. */
    boolean shows(Simulation.Actor actor){
        if(!on())return true;
        Simulation.Actor observer=target();
        if(observer==null||!actor.alive())return false;
        if(actor.team==observer.team)return true;
        return point(observer,actor.x,1.28f,actor.z,true);
    }
    boolean showsPoint(float tx,float ty,float tz,boolean mistBlocks){
        if(!on())return true;
        Simulation.Actor observer=target();
        return observer!=null&&point(observer,tx,ty,tz,mistBlocks);
    }
    private boolean point(Simulation.Actor observer,float tx,float ty,float tz,boolean mistBlocks){
        float dx=tx-observer.x,dz=tz-observer.z,d=dx*dx+dz*dz;
        if(d>VIEW*VIEW)return false;
        if(d>2.25f&&dx*Simulation.sin(observer.yaw)+dz*Simulation.cos(observer.yaw)<.30f*Math.sqrt(d))return false;
        return mistBlocks?s.canSee(observer.x,1.30f,observer.z,tx,ty,tz):
            s.line(observer.x,1.30f,observer.z,tx,ty,tz);
    }
    private static float angleDelta(float from,float to){return (to-from+540f)%360f-180f;}
}
