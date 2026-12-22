package com.dotstudio.frontgrid;

import java.util.Arrays;

/** Per-round NPC controller for a fictional tile game. All values are units of game feel. */
final class BotDirector {
    static final int HARD=2, EXPERT=3, MASTER=4;
    static final float SIGHT_HEIGHT=1.30f, FLASH_SECONDS=.17f;
    private static final float HARD_SPARK_RANGE=27f, HARD_OPENING=1.15f;
    // Append-only arcade profiles. Old presets retain their exact timing and range.
    private static final float[] SIGHT={12f,15f,23.5f,23.5f,23.5f}, FOV={64f,76f,86f,86f,86f},
        SCAN={.158f,.100f,.070f,.060f,.048f}, REACTION={.39f,.21f,.115f,.093f,.071f},
        TURN={180f,258f,308f,322f,344f},
        GAP={.86f,.57f,.39f}, JITTER={.28f,.22f,.16f}, CONE={17f,14f,12f,12f,12f},
        ACCURACY={.53f,.65f,.76f}, SPEED={1.64f,2.0f,2.28f,2.43f,2.55f},
        POD_CONTACT={.64f,.44f,.30f,.25f,.205f}, TEAM_REST={3.1f,2.6f,2.22f,2.08f,1.98f},
        POD_FROM={3.1f,2.6f,2.2f,2.2f,2.2f};
    /** Longest valid contact including the action cue used by upper presets. */
    static float maxContactRange(int tier){
        int i=Math.max(0,Math.min(MASTER,tier));
        return i>=HARD?HARD_SPARK_RANGE:SIGHT[i];
    }
    private final Simulation s;
    private final MapData m;
    private final int difficulty,relay;
    final TeamPlanner planner;
    private final State[] states;
    private final Ping[] pings={new Ping(),new Ping()};
    private final int[][] charges=new int[2][2];
    private final float[] podRest=new float[2];
    private final float[] incomingBeat;
    private float elapsed;
    private int heardSeq,nextAudible;
    private float audibleDistance,soundNear;
    int coverMoves,flankMoves,sharedCalls,reactionShots,utilityThrows,blockReroutes,contactReroutes;

    static final class Flash {
        float x,z,endX,endY=SIGHT_HEIGHT,endZ,life;
        final int team;
        Flash(int team){this.team=team;}
    }
    private static final class State {
        final Flash flash;
        int oldSeat=-1,cover=-1,goal=-1,seen=-1,recent=-1,memory=-1,cursor,avoid=-1,lastContact=-1,back=-1,heard=-1;
        int[] path;
        float scan,noticed,remember,coverTime,coverRest,stalled,avoidTime,contactDelay,alternate,backTime;
        float attention,noiseLife,podRetry,previousX,previousZ,visibleMotion;
        float switchHold,retake,farLight,slideRest;
        final float[] activeCue,directCue;
        int rally,slideSide,jamCount,jamTile=-1;
        State(int team,int actors,boolean hard){
            flash=new Flash(team);activeCue=hard?new float[actors]:null;directCue=hard?new float[actors]:null;
        }
    }
    private static final class Ping {
        int cell=-1,source=-1;
        float life;
        void clear(){cell=source=-1;life=0;}
    }

    BotDirector(Simulation simulation,int requested){
        this(simulation,requested,null);
    }
    BotDirector(Simulation simulation,int requested,int[][] authoredRoutePins){
        s=simulation;m=s.map;difficulty=Math.max(0,Math.min(MASTER,requested));
        states=new State[s.actors.length];relay=m.relayZ*m.width+m.relayX;
        incomingBeat=new float[states.length];
        planner=new TeamPlanner(s,difficulty,authoredRoutePins);
    }
    void beginRound(){
        Arrays.fill(states,null);
        for(Ping p:pings)p.clear();
        planner.reset();
        heardSeq=s.lastPlayerNoiseSeq;
        elapsed=0;
        Arrays.fill(incomingBeat,0);
        for(int team=0;team<2;team++){
            int n=team==0?s.roster.allies():s.roster.amber;
            charges[team][ArenaSystems.PULSE]=n==0?0:1+(difficulty>=HARD&&n>=4?1:0);
            charges[team][ArenaSystems.MIST]=n==0?0:1+(difficulty>0&&n>=5?1:0);
            if(difficulty>=EXPERT&&n>=3)charges[team][ArenaSystems.MIST]=2;
            if(difficulty>=MASTER&&n>=3)charges[team][ArenaSystems.PULSE]=2;
            podRest[team]=0f;
        }
        for(int i=1;i<s.actors.length;i++){
            State st=new State(s.actors[i].team,states.length,difficulty>=HARD);st.scan=.011f*(i%9);st.slideSide=(i&1)==0?1:-1;states[i]=st;
        }
    }

    Flash flash(int id){return id<=0||states[id].flash.life<=0?null:states[id].flash;}
    float soundNear(){return soundNear;}
    void update(float dt){
        if(s.phase!=Simulation.ACTIVE)return;
        planner.updateRoster();
        elapsed+=dt;
        if(difficulty>=HARD){
            for(int i=0;i<states.length;i++)incomingBeat[i]=Math.max(0,incomingBeat[i]-dt);
        }
        final boolean noise=s.lastPlayerNoiseSeq!=heardSeq;
        heardSeq=s.lastPlayerNoiseSeq;
        for(Ping p:pings)p.life=Math.max(0,p.life-dt);
        for(int t=0;t<2;t++)podRest[t]=Math.max(0,podRest[t]-dt);
        nextAudible=-1;audibleDistance=Float.POSITIVE_INFINITY;
        for(int i=1;i<s.actors.length;i++){
            Simulation.Actor a=s.actors[i];State st=states[i];
            st.flash.life=Math.max(0,st.flash.life-dt);
            if(a.alive()){
                a.kit.tick(dt);
                if(noise)hear(a,st);
                update(a,st,dt);
            }
        }
        if(nextAudible>=0){
            s.botSeq++;s.botDirection=nextAudible;s.botSoundWait=.122f;
            soundNear=Simulation.clamp(1f-audibleDistance/18f,0f,1f);
        }
    }
    private void hear(Simulation.Actor a,State st){
        float x=s.playerNoiseX,z=s.playerNoiseZ;
        float d=distance(a.x,a.z,x,z);
        float radius=s.playerNoiseRadius*(difficulty==0?.86f:difficulty==1?1f:1.08f);
        if(d>radius||radius<=0)return;
        if(!s.line(a.x,SIGHT_HEIGHT,a.z,x,SIGHT_HEIGHT,z)&&d>radius*.61f)return;
        // A noise only turns attention toward a coarse tile once. It never sets a target.
        st.heard=s.cell(x,z);st.noiseLife=difficulty==0?.58f:.79f;st.scan=Math.min(st.scan,.045f);
    }
    private void update(Simulation.Actor a,State st,float dt){
        final int level=difficulty;
        TeamPlanner.Job j=planner.job(a.id);
        if(st.oldSeat!=j.seat){
            st.oldSeat=j.seat;st.goal=-1;st.path=null;st.cover=-1;st.avoid=-1;st.back=-1;st.alternate=0;st.stalled=0;
        }
        a.wait=Math.max(0,a.wait-dt);
        st.scan-=dt;st.remember=Math.max(0,st.remember-dt);
        st.coverTime=Math.max(0,st.coverTime-dt);st.coverRest=Math.max(0,st.coverRest-dt);
        st.contactDelay=Math.max(0,st.contactDelay-dt);st.alternate=Math.max(0,st.alternate-dt);
        st.avoidTime=Math.max(0,st.avoidTime-dt);st.noiseLife=Math.max(0,st.noiseLife-dt);
        st.podRetry=Math.max(0,st.podRetry-dt);st.attention=Math.max(0,st.attention-dt);
        if(st.avoidTime<=0)st.avoid=-1;
        if(level>=HARD){
            st.switchHold=Math.max(0,st.switchHold-dt);st.retake=Math.max(0,st.retake-dt);
            st.farLight=Math.max(0,st.farLight-dt);
            st.slideRest=Math.max(0,st.slideRest-dt);
        }

        Simulation.Actor target=st.seen<0?null:s.actors[st.seen];
        if(target!=null&&!clearView(a,target,level,st.farLight>0)){
            st.seen=-1;target=null;
        }
        boolean scanned=st.scan<=0;
        if(scanned){
            st.scan=SCAN[level]+(a.id%4)*.006f;
            // Keep a currently visible opponent; another model briefly crossing its
            // lane must not restart the action timer.
            if(level>=HARD){
                if(target==null||st.switchHold<=0&&st.retake<=0){
                    target=hardObserve(a,st,target);
                    st.retake=(level==MASTER?.10f:level==EXPERT?.12f:.14f)+.012f*(a.id%4);
                }
            }else if(target==null)target=acquire(a,level);
            if(target!=null)observe(a,st,target,level);
        }
        int goal=planner.target(a,st.alternate>0);
        if(s.mode==MatchMode.DEVICE&&j.kind==TeamPlanner.RUNNER&&s.device.canWork(a)){
            boolean finishNow=s.device.worker==a.id||
                s.device.isRunning()&&s.device.remaining()<=ArcadeDevice.DISABLE_SECONDS+1.3;
            if((finishNow||target==null||distance(a.x,a.z,target.x,target.z)>4.55f)&&s.device.request(a)){
                // An operating piece holds its post and cannot fire or throw until it stops.
                face(a,Simulation.angle(s.arena.relayX-a.x,s.arena.relayZ-a.z),dt*210f);
                return;
            }
        }
        if(target!=null){
            if(st.seen!=target.id){
                st.noticed=st.recent==target.id&&st.attention>0?
                    Math.min(st.noticed,REACTION[level]*.72f):0f;
                st.visibleMotion=0;
                if(level>=HARD)st.switchHold=(level==MASTER?.44f:level==EXPERT?.48f:.54f)+(a.id%4)*.045f;
            }else{
                float moved=distance(target.x,target.z,st.previousX,st.previousZ)/dt;
                st.visibleMotion=st.visibleMotion*.76f+moved*.24f;
            }
            st.previousX=target.x;st.previousZ=target.z;st.seen=st.recent=target.id;
            st.attention=.25f;st.noticed=Math.min(2f,st.noticed+dt);
            float focus=Simulation.angle(target.x-a.x,target.z-a.z);
            float look=focus;
            if(level>=HARD){
                // Small, bounded model motion. It must still turn, settle and clear
                // the visibility gate before any game response.
                look+=(1.2f+.62f*Math.min(3f,st.visibleMotion))*Simulation.sin(elapsed*296f+a.id*37f);
            }
            face(a,look,dt*TURN[level]);shoot(a,st,target,level,focus);
            if(scanned)utility(a,st,target,j,level);
            if(level>0&&st.coverTime<=0&&st.coverRest<=0&&scanned&&
                    (s.mode!=MatchMode.DEATHMATCH||a.hurt>.36f)&&
                    (a.hp<(level>=HARD?63:36)||(level>=HARD&&a.hurt>.8f&&a.wait>.30f))){
                int hiding=cover(a,target);
                // A claimant already on the node does not abandon a nearly finished hold.
                if(hiding>=0&&!(s.arena.inRelay(a.x,a.z)&&planner.isRunner(a.id)&&
                       (a.team==0?s.arena.captureA:s.arena.captureB)>.64f)){
                    st.cover=hiding;st.coverTime=level>=HARD?1.08f:.98f;
                    st.coverRest=level>=HARD?2.45f:3.60f;coverMoves++;
                }
            }
            if(level>=HARD&&scanned&&st.contactDelay<=0&&st.memory!=st.lastContact){
                // If this (observed) occupied tile cuts the next section of the route,
                // or an outer job meets contact at its station, take another local leg.
                boolean onWay=false;
                if(st.path!=null)for(int n=st.cursor;n<Math.min(st.cursor+6,st.path.length);n++){
                    int v=st.path[n];int d=Math.abs(v%m.width-st.memory%m.width)+Math.abs(v/m.width-st.memory/m.width);
                    if(d<=1){onWay=true;break;}
                }
                boolean atOuter=!planner.isRunner(a.id)&&j.entryDone&&
                    distance(a.x,a.z,cx(goal),cz(goal))<1.6f&&
                    distance(a.x,a.z,cx(st.memory),cz(st.memory))<7f;
                if(onWay||atOuter){
                    st.avoid=st.memory;st.avoidTime=2.2f;st.contactDelay=2.4f;st.lastContact=st.memory;st.path=null;
                    if(atOuter)st.alternate=3.0f;
                    goal=planner.target(a,st.alternate>0);contactReroutes++;
                }
            }
        }
        // Long-board patrols were leaving direct contact for far stations in
        // repeated laps. Let the lead finish an already visible arcade exchange;
        // it immediately resumes its ordinary public route if the view is lost.
        if(target!=null&&st.noticed>=REACTION[level]&&planner.isRunner(a.id)&&planner.lateLargeElimination())return;
        if(st.cover>=0){
            if(st.coverTime>0&&s.cell(a.x,a.z)!=st.cover){
                follow(a,st,st.cover,dt,SPEED[level]*(level>=HARD?1.12f:1f),target!=null);return;
            }
            if(st.coverTime>(level>=HARD?.62f:.34f)){
                if(target==null&&st.memory>=0)face(a,Simulation.angle(cx(st.memory)-a.x,cz(st.memory)-a.z),dt*185);
                return;
            }
            st.cover=-1;
        }
        // A private sighting or a noise only changes what the actor looks at. Its
        // motion remains assigned to its job and never targets hidden positions.
        boolean looking=target!=null;
        if(!looking&&st.attention>.09f&&st.memory>=0){
            face(a,Simulation.angle(cx(st.memory)-a.x,cz(st.memory)-a.z),dt*TURN[level]);looking=true;
        }else if(!looking&&st.noiseLife>0&&st.heard>=0){
            face(a,Simulation.angle(cx(st.heard)-a.x,cz(st.heard)-a.z),dt*TURN[level]);looking=true;
        }
        float home=distance(a.x,a.z,cx(goal),cz(goal));
        // A Hard NPC at its assigned post can make a short, readable step
        // during the inter-action pause, rather than stand still on the same pixel.
        // Never turns its own flank into a pursuit or leaves a capture circle.
        if(level>=HARD&&target!=null&&st.noticed>.18f&&home<.82f&&elapsed>2.6f&&
                postStep(a,st,target,goal,dt))return;

        Ping ally=pings[a.team];
        if(!looking&&level>=HARD&&ally.life>1.49f&&ally.source!=a.id&&planner.localPing(a,ally.cell)){
            // Team pings are last sightings, not target acquisition. The bot keeps its route.
            float angle=Simulation.angle(cx(ally.cell)-a.x,cz(ally.cell)-a.z);
            face(a,angle,dt*170f);looking=true;
        }
        if(home>.24f){
            if(level>=HARD&&!planner.isRunner(a.id)&&st.goal!=goal)flankMoves++;
            follow(a,st,goal,dt,SPEED[level]*(target!=null?.93f:1f),looking);
        }else if(!looking){
            int faceCell=st.remember>0?st.memory:
                level>=HARD&&ally.life>0&&ally.source!=a.id&&planner.localPing(a,ally.cell)?ally.cell:-1;
            if(faceCell>=0)face(a,Simulation.angle(cx(faceCell)-a.x,cz(faceCell)-a.z),dt*152f);
            else if(level>=HARD&&!planner.isRunner(a.id)){
                float board=Simulation.angle(cx(relay)-a.x,cz(relay)-a.z);
                float sweep=82f*Simulation.sin(elapsed*123f+a.id*87f);
                face(a,board+sweep,dt*198f);
            }else a.yaw=Simulation.wrap(a.yaw+j.side*(level==0?66:level==1?86:104)*dt);
        }
    }
    private boolean postStep(Simulation.Actor a,State st,Simulation.Actor target,int goal,float dt){
        if(st.slideRest>0||a.wait<=.025f)return false;
        final boolean onNode=s.arena.inRelay(a.x,a.z);
        if(planner.isRunner(a.id)&&!onNode)return false;
        float dx=target.x-a.x,dz=target.z-a.z,len=(float)Math.hypot(dx,dz);
        if(len<.75f)return false;
        float amount=dt*1.77f*st.slideSide/len;
        float x=a.x+dz*amount,z=a.z-dx*amount;
        if(distance(x,z,cx(goal),cz(goal))>.73f||
                s.arena.inRelay(x,z)!=onNode||!s.pass(a,x,z)){
            st.slideSide=-st.slideSide;st.slideRest=.14f+.025f*(a.id%3);return false;
        }
        s.move(a,x-a.x,z-a.z);return true;
    }
    private float visibleTargetY(Simulation.Actor observer,Simulation.Actor target){
        float from=observer.stanceY(SIGHT_HEIGHT),chest=target.stanceY(SIGHT_HEIGHT);
        if(s.canSee(observer.x,from,observer.z,target.x,chest,target.z))return chest;
        if(target.adjustedStance()){
            float top=target.zoneY(RoundArmor.HEAD);
            if(s.canSee(observer.x,from,observer.z,target.x,top,target.z))return top;
        }
        return Float.NaN;
    }
    private boolean clearView(Simulation.Actor a,Simulation.Actor o,int level,boolean farLight){
        float dx=o.x-a.x,dz=o.z-a.z,limit=farLight?HARD_SPARK_RANGE:SIGHT[level];
        return o.alive()&&dx*dx+dz*dz<=limit*limit&&
            !Float.isNaN(visibleTargetY(a,o));
    }
    private Simulation.Actor hardObserve(Simulation.Actor a,State st,Simulation.Actor locked){
        float frontX=Simulation.sin(a.yaw),frontZ=Simulation.cos(a.yaw),threshold=Simulation.cos(FOV[2]);
        float best=Float.NEGATIVE_INFINITY;
        Simulation.Actor found=null;
        for(Simulation.Actor o:s.actors){
            if(!o.alive()||o.team==a.team)continue;
            float dx=o.x-a.x,dz=o.z-a.z,d=(float)Math.hypot(dx,dz);
            boolean extended=o==locked&&st.farLight>0;
            if(d>HARD_SPARK_RANGE||o!=locked&&d>2.6f&&dx*frontX+dz*frontZ<d*threshold)continue;
            if(d>SIGHT[2]&&!extended&&!hasBrightAction(o))continue;
            if(Float.isNaN(visibleTargetY(a,o)))continue;
            boolean bright=trackAction(a,st,o);
            if(d>SIGHT[2]&&!extended&&!bright)continue;
            if(o==locked&&bright&&d>SIGHT[2])st.farLight=.57f;
            // Each observer remembers only sparks it could see, with more weight
            // for a visible streak that ended beside its own game figure.
            float score=-d+(st.activeCue[o.id]>elapsed?5.8f:0f)+(st.directCue[o.id]>elapsed?7.4f:0f)
                +(o==locked?2.45f:0f)+(s.mode!=MatchMode.DEATHMATCH&&s.arena.inRelay(o.x,o.z)?1.05f:0f);
            if(score>best){best=score;found=o;}
        }
        if(found!=null&&found!=locked)st.farLight=distance(a.x,a.z,found.x,found.z)>SIGHT[2]?.57f:0f;
        return found;
    }
    private boolean hasBrightAction(Simulation.Actor o){
        return o.id==0?s.shotLife>0&&!s.lastPlayerShotQuiet:states[o.id].flash.life>0;
    }
    private boolean trackAction(Simulation.Actor a,State st,Simulation.Actor o){
        if(elapsed<HARD_OPENING||!hasBrightAction(o))return false;
        Flash f=o.id==0?null:states[o.id].flash;
        float x=f==null?s.shotX:f.x,z=f==null?s.shotZ:f.z,y=f==null?s.shotY:SIGHT_HEIGHT;
        if(!s.canSee(a.x,SIGHT_HEIGHT,a.z,x,y,z))return false;
        st.activeCue[o.id]=elapsed+.64f;
        float tx=f==null?s.shotEndX:f.endX,tz=f==null?s.shotEndZ:f.endZ;
        if(distance(a.x,a.z,tx,tz)<1.9f)st.directCue[o.id]=elapsed+.85f;
        return true;
    }
    private Simulation.Actor acquire(Simulation.Actor a,int level){
        Simulation.Actor found=null;float best=SIGHT[level]*SIGHT[level];
        float fwdX=Simulation.sin(a.yaw),fwdZ=Simulation.cos(a.yaw),threshold=Simulation.cos(FOV[level]);
        for(Simulation.Actor o:s.actors){
            if(!o.alive()||o.team==a.team)continue;
            float dx=o.x-a.x,dz=o.z-a.z,d=dx*dx+dz*dz;
            if(d>=best)continue;
            if(d>2.6f*2.6f&&dx*fwdX+dz*fwdZ<(float)Math.sqrt(d)*threshold)continue;
            if(Float.isNaN(visibleTargetY(a,o)))continue;
            found=o;best=d;
        }
        return found;
    }
    private void observe(Simulation.Actor a,State st,Simulation.Actor foe,int level){
        st.memory=s.cell(foe.x,foe.z);st.remember=level>=HARD?1.90f:level==1?1.31f:.56f;
        if(level>=HARD){
            Ping p=pings[a.team];
            if(p.cell!=st.memory||p.life<.35f){
                p.cell=st.memory;p.source=a.id;p.life=2.2f;sharedCalls++;
            }
        }
    }
    private void shoot(Simulation.Actor a,State st,Simulation.Actor o,int level,float angle){
        float d=distance(a.x,a.z,o.x,o.z);
        float error=Math.abs(signedAngle(a.yaw,angle));
        float hardLimit=st.farLight>0?HARD_SPARK_RANGE:SIGHT[level];
        float settle=REACTION[level]+(level>=HARD&&d>20f?.055f:0f);
        if(d<=.27f||d>hardLimit||st.noticed<settle||a.wait>0||error>CONE[level]||!a.kit.ready())return;
        if(level>=HARD){
            if(incomingBeat[o.id]>0f)return;
            if(elapsed<HARD_OPENING&&(s.atOpeningTile(a)||s.atOpeningTile(o)))return;
        }
        float targetY=visibleTargetY(a,o);
        if(Float.isNaN(targetY))return;
        float roll=s.rng.nextFloat();
        if(level>=HARD){
            // Short pairs of beats and a readable longer pause. Same health and
            // damage rules on both sides; no simultaneous stack on a single figure.
            a.wait=level==MASTER?.194f+roll*.091f:level==EXPERT?.226f+roll*.100f:.271f+roll*.111f;
            if(++st.rally==(level==MASTER?4:3)){
                a.wait+=(level==MASTER?.245f:level==EXPERT?.315f:.38f)+.03f*(a.id%3);
                st.rally=0;
            }
            int n=a.team==0?s.roster.allies():s.roster.amber;
            incomingBeat[o.id]=n>=5?.148f:n>=3?.122f:.095f;
        }else a.wait=GAP[level]+roll*JITTER[level];
        a.wait*=a.kit.beatScale;
        a.kit.expend();
        s.audioEvents.put(AudioEvents.SHOT,a.id,a.kit.slot,a.x,a.z);
        if(s.botSoundWait<=0){
            Simulation.Actor camera=s.camera();
            float dist=distance(camera.x,camera.z,a.x,a.z);
            if(!s.line(camera.x,SIGHT_HEIGHT,camera.z,a.x,SIGHT_HEIGHT,a.z))dist+=4f;
            if(dist<audibleDistance){audibleDistance=dist;nextAudible=a.id;}
        }
        reactionShots++;
        float accuracy=Simulation.clamp(ACCURACY[Math.min(HARD,level)]-d*.016f,.17f,.76f);
        if(level>=HARD){
            accuracy=Simulation.clamp(.89f-d*.0106f-.016f*st.visibleMotion-.043f*a.walkBlend
                -.020f*Math.max(0,error-3f),.25f,.82f);
            // A modest reward only for sustained, visible arcade tracking. The
            // first shot and random misses are still kept, and never raise HP damage.
            if(level>=EXPERT&&st.noticed>=.26f)
                accuracy+=level==MASTER?.029f:.014f;
        }else if(o.id==0)accuracy*=level==0?.77f:.88f;
        // NPC_SHOT_BEFORE_PROBE
        float hitRoll=s.rng.nextFloat();
        boolean hit=hitRoll<accuracy;
        if(hit){
            int points=Math.round(((level>=HARD?12:6+level)+s.rng.nextInt(5))*a.kit.pointScale);
            int zone=RoundArmor.npcZone(hitRoll,accuracy,Math.min(HARD,level));
            if(o.adjustedStance()){
                float impactY=o.zoneY(zone);
                hit=s.canSee(a.x,SIGHT_HEIGHT,a.z,o.x,impactY,o.z);
                if(hit)targetY=impactY;
            }
            if(hit)s.bulletHurt(o,points,zone);
        }
        // NPC_SHOT_PROBE
        // Publish a short world-space visual for every real action, including misses;
        // it does not depend on the shared audio event budget or cosmetic quality.
        float ux=(o.x-a.x)/d,uz=(o.z-a.z)/d;
        float spread=hit?0f:((a.id+reactionShots)&1)==0?.48f:-.48f;
        float ex=o.x+uz*spread,ez=o.z-ux*spread;
        // A drawn miss must not appear through terrain or a cloud that hides its lane.
        if(!s.canSee(a.x,SIGHT_HEIGHT,a.z,ex,targetY,ez)){
            ex=a.x+(o.x-a.x)*.82f;ez=a.z+(o.z-a.z)*.82f;
            targetY=SIGHT_HEIGHT+(targetY-SIGHT_HEIGHT)*.82f;
        }
        // Start the cosmetic flash at this model's game-art tip. Keep the
        // already-validated trace if the pose's near side touches terrain or haze.
        float sy=Simulation.sin(a.yaw),cy=Simulation.cos(a.yaw);
        float fx=a.x+cy*NpcLoadout.HOLD_X+sy*a.kit.reach;
        float fz=a.z-sy*NpcLoadout.HOLD_X+cy*a.kit.reach;
        if(d>a.kit.reach+.23f&&s.canSee(a.x,SIGHT_HEIGHT,a.z,fx,SIGHT_HEIGHT,fz)&&
            s.canSee(fx,SIGHT_HEIGHT,fz,ex,targetY,ez)){
            st.flash.x=fx;st.flash.z=fz;
        }else{
            st.flash.x=a.x+ux*.20f;st.flash.z=a.z+uz*.20f;
        }
        st.flash.endX=ex;st.flash.endY=targetY;st.flash.endZ=ez;st.flash.life=FLASH_SECONDS;
    }
    private void utility(Simulation.Actor a,State st,Simulation.Actor o,TeamPlanner.Job j,int level){
        if(!a.canThrow||podRest[a.team]>0||st.podRetry>0||st.noticed<POD_CONTACT[level]||
                s.arena.elapsed()<POD_FROM[level])return;
        float d=distance(a.x,a.z,o.x,o.z);
        if(d<3.05f||d>(level==0?7.3f:level==1?7.9f:8.6f))return;
        final boolean nearNode=s.mode!=MatchMode.DEATHMATCH&&s.arena.inRelay(o.x,o.z);
        final boolean outer=j.kind!=TeamPlanner.RUNNER&&j.kind!=TeamPlanner.LINK;
        final boolean underPressure=a.hurt>.3f||a.hp<76;
        // Choose from the public board/own health and current own sight only.
        // On easy pods are mostly responses to stable contact. Higher levels react
        // sooner at the relay or use their alternate pod when moving between outer posts.
        if(level==0&&!underPressure&&!nearNode&&st.noticed<.90f)return;
        boolean screen=!nearNode&&!s.arena.inRelay(a.x,a.z)&&
            ((underPressure&&(outer||planner.lone(a.team)))||(level>0&&outer&&j.entryDone&&st.visibleMotion>1.2f));
        if(level>=EXPERT){
            // During a public objective's end phase, save mist for an actor on an
            // outside station and use the game impulse only against visible pieces.
            boolean closing=s.mode==MatchMode.DEVICE&&s.device.isRunning()&&
                s.device.remaining()<(level==MASTER?16.0:11.0);
            if(nearNode||closing&&j.kind==TeamPlanner.LINK)screen=false;
            else if(outer&&j.entryDone&&a.hurt>.24f&&charges[a.team][ArenaSystems.MIST]>0)
                screen=true;
        }
        int type=screen?ArenaSystems.MIST:ArenaSystems.PULSE;
        if(charges[a.team][type]<=0){
            if(st.noticed<POD_CONTACT[level]+.23f)return;
            type=1-type;
            if(charges[a.team][type]<=0)return;
        }
        st.podRetry=.56f;
        if(s.tryBotOrb(a,type,o.x,o.z)){
            charges[a.team][type]--;podRest[a.team]=TEAM_REST[level];utilityThrows++;
            a.wait=Math.max(a.wait,level==0?.36f:level==1?.28f:.19f);
        }
    }
    private int cover(Simulation.Actor a,Simulation.Actor threat){
        int ox=(int)a.x,oz=(int)a.z,chosen=-1;
        float best=Float.MAX_VALUE;
        for(int dz=-3;dz<=3;dz++)for(int dx=-3;dx<=3;dx++){
            if(Math.abs(dx)+Math.abs(dz)>4||(dx==0&&dz==0))continue;
            int x=ox+dx,z=oz+dz;
            if(m.solid(x,z)||(!m.solid(x-1,z)&&!m.solid(x+1,z)&&!m.solid(x,z-1)&&!m.solid(x,z+1)))continue;
            float tx=x+.5f,tz=z+.5f;
            if(occupied(a,tx,tz)||s.line(threat.x,threat.stanceY(SIGHT_HEIGHT),threat.z,tx,SIGHT_HEIGHT,tz))continue;
            float score=distance(a.x,a.z,tx,tz)+distance(tx,tz,cx(relay),cz(relay))*.11f;
            if(score<best){best=score;chosen=z*m.width+x;}
        }
        if(chosen<0)return -1;
        int[] route=s.route(s.cell(a.x,a.z),chosen);
        return route.length>=2&&route.length<=(difficulty>=HARD?5:9)?chosen:-1;
    }
    private boolean occupied(Simulation.Actor a,float x,float z){
        for(Simulation.Actor o:s.actors)if(o!=a&&o.team==a.team&&o.alive()&&distance(o.x,o.z,x,z)<.71f)return true;
        return false;
    }
    private void follow(Simulation.Actor a,State st,int goal,float dt,float speed,boolean keepsFacing){
        // The mover may already be partly inside the occupied tile. Step back to its
        // previous cell before running the detour, rather than recentering into the block.
        if(st.back>=0){
            float dx=cx(st.back)-a.x,dz=cz(st.back)-a.z,dist=distance(dx,dz,0,0);
            st.backTime-=dt;
            if(dist>.13f&&st.backTime>0){
                float k=Math.min(speed*dt,dist)/dist;s.move(a,dx*k,dz*k);return;
            }
            st.back=-1;
        }
        int from=s.cell(a.x,a.z);
        if(goal!=st.goal||st.path==null){
            st.path=planner.path(a,from,goal,st.avoid);st.goal=goal;
            // Keep the first cell when off its centre: never cut an L-shaped wall corner.
            st.cursor=st.path.length>1&&(from==st.avoid||distance(a.x,a.z,cx(from),cz(from))<.19f)?1:0;
        }
        if(st.path.length==0)return;
        while(st.cursor+1<st.path.length&&distance(a.x,a.z,cx(st.path[st.cursor]),cz(st.path[st.cursor]))<.12f)
            st.cursor++;
        int next=st.path[st.cursor];
        float dx=cx(next)-a.x,dz=cz(next)-a.z,len=distance(dx,dz,0,0);
        if(len<.05f)return;
        if(!keepsFacing)face(a,Simulation.angle(dx,dz),dt*227f);
        float amount=Math.min(speed*dt,len);
        s.move(a,dx*(amount/len),dz*(amount/len));
        float gain=len-distance(a.x,a.z,cx(next),cz(next));
        if(gain<amount*.24f)st.stalled+=dt;else st.stalled=Math.max(0,st.stalled-dt*.55f);
        if(st.stalled>.36f){
            // Remember the actual failed tile, not a hidden actor. A crowded final
            // station has a spare nearby; an intermediate block changes the path cost.
            int blocked=next;
            if(blocked==from&&st.cursor>0){st.back=st.path[st.cursor-1];st.backTime=.85f;}
            st.avoid=blocked;st.avoidTime=2.4f;st.path=null;st.stalled=0;blockReroutes++;
            if(next==goal&&!planner.isRunner(a.id))st.alternate=3.5f;
            if(s.mode==MatchMode.DEATHMATCH&&elapsed>18f){
                // If local motion keeps failing in one small area, give up this
                // leg for a different public stop. No contact knowledge or timer win.
                if(st.jamTile<0||distance(cx(from),cz(from),cx(st.jamTile),cz(st.jamTile))>2.2f){
                    st.jamTile=from;st.jamCount=0;
                }
                if(++st.jamCount>=(planner.isRunner(a.id)?7:4)){
                    planner.skipBlockedEliminationLeg(a);
                    st.jamCount=0;st.alternate=0;st.back=-1;
                }
            }
            // Two pieces can share the same cell but cell-centre navigation may stall;
            // a small in-cell sidestep resolves a one-cell-wide bottleneck.
            float k=amount*.82f*planner.job(a.id).side/len;
            float x=a.x,z=a.z;s.move(a,dz*k,-dx*k);
            if(distance(x,z,a.x,a.z)<.01f)s.move(a,-dz*k,dx*k);
        }
    }
    private float cx(int cell){return cell%m.width+.5f;}
    private float cz(int cell){return cell/m.width+.5f;}
    private static float signedAngle(float from,float to){return ((to-from+540f)%360f)-180f;}
    private static void face(Simulation.Actor a,float to,float max){
        a.yaw=Simulation.wrap(a.yaw+Simulation.clamp(signedAngle(a.yaw,to),-max,max));
    }
    private static float distance(float ax,float az,float bx,float bz){
        float dx=ax-bx,dz=az-bz;return (float)Math.sqrt(dx*dx+dz*dz);
    }
}

