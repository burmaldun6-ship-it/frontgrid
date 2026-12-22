package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Authoritative, human-only arcade world. It never schedules a bot or calls an Android API. */
final class LanSimWorld {
    static final float INPUT_LEASE=.60f;
    private static final float RESULT_SECONDS=3f,BASE_SPEED=3.35f,FLASH_SECONDS=.105f;
    private static final int EDGES=LanArena.FIRE|LanArena.RELOAD|LanArena.JUMP|LanArena.CROUCH|LanArena.SMOKE|LanArena.PULSE;
    private static final double EPS=.00001;
    final MapData map;final int mapIndex,mode,capture;
    final Player[] people;
    final ArrayList<Fx> fx=new ArrayList<>(LanArena.MAX_EFFECTS);
    private final ArrayList<Hit> volley=new ArrayList<>(20);
    private final Random rng;
    int tick,round,phase,redScore,blueScore,winner=-1,worker=-1,flagSide=-1,deviceState;
    private int priority,effectSeq;
    double clock,deviceTime,held;
    float flagRed,flagBlue,flagHeight;
    boolean contested,finished;
    String reason="";

    static final class Player {
        final LanArena.Seat seat;
        final AimTuning accuracy=new AimTuning();
        final WeaponRhythm rhythm=new WeaponRhythm();
        Simulation.Actor body;
        Simulation.Spec gun;
        LanArena.Input command;
        int previousButtons,pending,lastSeq;
        boolean seenSeq,connected=true,aim,shotHit,working,queued;
        int slot=2,skin,ammo,reserve,pulseStock,smokeStock,burst;
        int kills,deaths,damage,shotSeq,stepSeq,hitSeq,reloadSeq;
        float age,flash,cooldown,reloadTime,kickH,kickV,endX,endY,endZ,stepDistance;
        Player(LanArena.Seat seat){this.seat=seat;}
        boolean alive(){return connected&&body!=null&&body.alive();}
        void equip(int slot,int skin){
            this.slot=slot;this.skin=skin;
            Arsenal.Weapon w=Arsenal.ALL[slot];
            gun=new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
                w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot);
            ammo=gun.mag;reserve=gun.reserve;cooldown=reloadTime=kickH=kickV=0;burst=0;queued=false;
            rhythm.reset();accuracy.reset();
        }
        void neutral(){
            command=null;previousButtons=pending=0;aim=working=queued=false;
            rhythm.interrupt();
        }
        void spawn(float x,float z,float yaw){
            body=new Simulation.Actor(seat.team,seat.id,x,z,yaw,null);
            neutral();equip(slot,skin);pulseStock=smokeStock=1;age=flash=stepDistance=0;
            shotHit=false;endX=x;endY=body.eyeY();endZ=z;
        }
    }

    /** At most two hosted arcade pods per participant per round. IDs survive the burst transition. */
    static final class Fx {
        final int id,kind;final Player owner;final float radius,maxLife;
        float x,y,z,life,vx,vy,vz;boolean grounded;
        Fx(int id,int kind,Player owner,float x,float y,float z,float radius,float life){
            this.id=id;this.kind=kind;this.owner=owner;this.x=x;this.y=y;this.z=z;
            this.radius=radius;this.maxLife=this.life=life;
        }
    }
    private static final class Hit {
        final Player source,target;final int amount;
        Hit(Player p,Player q,int amount){source=p;target=q;this.amount=amount;}
    }

    LanSimWorld(int mapIndex,int mode,int capture,List<LanArena.Seat> seats,long seed){
        if(mapIndex<0||mapIndex>=MapData.ALL.length||mode!=MatchMode.clamp(mode))
            throw new IllegalArgumentException("Invalid match rules");
        if(seats==null||seats.size()<2||seats.size()>LanArena.MAX_PLAYERS)
            throw new IllegalArgumentException("A LAN match needs two to four people");
        this.mapIndex=mapIndex;this.map=MapData.ALL[mapIndex];this.mode=mode;
        this.capture=MatchMode.clampFlagSeconds(capture);
        rng=new Random(seed);people=new Player[seats.size()];int mask=0;
        for(int i=0;i<people.length;i++){
            LanArena.Seat s=seats.get(i);
            if(s==null)throw new IllegalArgumentException("Missing seat");
            for(int j=0;j<i;j++)if(people[j].seat.id==s.id)throw new IllegalArgumentException("Duplicate ID");
            people[i]=new Player(s);mask|=1<<s.team;
        }
        if(mask!=3)throw new IllegalArgumentException("Each team needs a human player");
        beginRound();
    }
    private void beginRound(){
        round=incr(round);phase=Simulation.COUNTDOWN;clock=Simulation.PREP_SECONDS;
        reason="";winner=worker=flagSide=-1;deviceState=ArcadeDevice.READY;
        flagRed=flagBlue=flagHeight=0;contested=false;deviceTime=held=0;
        fx.clear();volley.clear();int[] count={0,0};
        for(Player p:people)if(p.connected){
            int team=p.seat.team;int[][] sites=team==0?map.spawnA:map.spawnB;
            int[] tile=sites[(count[team]++ +2*((round-1)%sites.length))%sites.length];
            float x=tile[0]+.5f,z=tile[1]+.5f;
            float yaw=team==0?map.openingYawA:Simulation.wrap(map.openingYawA+180);
            p.spawn(x,z,yaw);
        }
    }
    private Player player(int id){for(Player p:people)if(p.seat.id==id)return p;return null;}

    void input(int id,LanArena.Input in){
        if(in==null||finished||phase==Simulation.RESULT)return;
        Player p=player(id);
        if(p==null||!p.alive()||p.seenSeq&&in.seq-p.lastSeq<=0)return;
        p.seenSeq=true;p.lastSeq=in.seq;
        if(worker==id&&(in.buttons&LanArena.USE)==0)resetWork();
        p.pending|=in.buttons&~p.previousButtons&EDGES;
        p.previousButtons=in.buttons;p.command=in;p.age=0;
        if(phase==Simulation.COUNTDOWN&&in.slot>=0&&(in.slot!=p.slot||in.skin!=p.skin))
            p.equip(in.slot,in.skin);
    }
    void disconnected(int id){
        Player p=player(id);if(finished||p==null||!p.connected)return;
        tick=incr(tick);p.connected=false;p.body.hp=0;p.neutral();p.flash=p.reloadTime=0;
        if(worker==id)resetWork();
        // Keep the scoreboard row and previous legitimate statistics, not an unattended avatar.
        for(int i=fx.size()-1;i>=0;i--)if(fx.get(i).owner==p&&fx.get(i).kind<=ArenaSystems.MIST)fx.remove(i);
        int red=connected(0),blue=connected(1);
        if(red==0||blue==0){
            winner=red==blue?-1:red==0?1:0;phase=Simulation.RESULT;finished=true;clock=0;
            reason=red==blue?"Все игроки вышли":red==0?"Красные покинули матч":"Синие покинули матч";
            resetWork();
        }
    }
    private int connected(int team){int n=0;for(Player p:people)if(p.connected&&p.seat.team==team)n++;return n;}
    private int alive(int team){int n=0;for(Player p:people)if(p.alive()&&p.seat.team==team)n++;return n;}

    void step(float dt){
        if(finished||!LanArena.finite(dt)||dt<=0)return;
        dt=Math.min(.25f,dt);int slices=Math.max(1,(int)Math.ceil(dt*30-.00001));
        tick=incr(tick);float part=dt/slices;
        for(int i=0;i<slices&&!finished;i++)advance(part);
    }
    private void advance(float dt){
        if(phase==Simulation.RESULT){
            clock=Math.max(0,clock-dt);
            if(clock<=EPS)beginRound();
            return;
        }
        for(Player p:people)if(p.alive()){
            if(p.command!=null){
                p.age+=dt;
                if(p.age>INPUT_LEASE){
                    if(p.seat.id==worker)resetWork();
                    p.neutral();
                }
            }
            if(p.command!=null){p.body.yaw=p.command.yaw;p.body.pitch=p.command.pitch;}
        }
        if(phase==Simulation.COUNTDOWN){
            // Selecting a loadout and looking around are allowed; prep shots/other tap intents
            // never leak forward into the first live host tick.
            for(Player p:people)p.pending=0;
            clock-=dt;
            if(clock<=EPS){phase=Simulation.ACTIVE;clock=mode==MatchMode.DEATHMATCH?0:Simulation.ROUND_SECONDS;}
            return;
        }
        priority=(priority+1)%people.length;
        for(int i=0;i<people.length;i++){
            Player p=people[(i+priority)%people.length];
            p.flash=Math.max(0,p.flash-dt);p.body.hurt=Math.max(0,p.body.hurt-dt*3.1f);
            p.body.walkBlend=Math.max(0,p.body.walkBlend-dt*4.4f);
            if(p.alive())move(p,dt);
        }
        // All movement is committed before the volley. Both players can legally exchange
        // their last shots on the same host tick; packet order is never a damage multiplier.
        for(int i=0;i<people.length;i++){
            Player p=people[(i+priority)%people.length];
            if(p.alive())combat(p,dt);
            p.pending=0;
        }
        for(Hit h:volley)damage(h.source,h.target,h.amount,true);
        volley.clear();effects(dt);
        double regulation=clock;
        clock=mode==MatchMode.DEATHMATCH?clock+dt:Math.max(0,clock-dt);
        int red=alive(0),blue=alive(1);
        if(mode==MatchMode.DEVICE){updateDevice(dt,regulation,red,blue);return;}
        if(red==0||blue==0){finish(red==blue?-1:red==0?1:0,red==blue?"Обе команды выбыли":red==0?"Красные выбыли":"Синие выбыли");return;}
        if(mode==MatchMode.FLAG){
            flag(dt);
            if(flagRed>=.999992f||flagBlue>=.999992f){
                int team=flagRed>=.999992f?0:1;if(team==0)flagRed=1;else flagBlue=1;
                flagHeight=1;flagSide=team;finish(team,"Флаг поднят");
            }else if(clock<=EPS){
                float diff=flagRed-flagBlue;
                finish(Math.abs(diff)>.03f?(diff>0?0:1):merit(red,blue),Math.abs(diff)>.03f?"Преимущество по флагу":"Время вышло");
            }
        }
    }
    private void move(Player p,float dt){
        LanArena.Input in=p.command;int buttons=in==null?0:in.buttons;Simulation.Actor b=p.body;
        p.aim=(buttons&LanArena.AIM)!=0;
        boolean jump=(p.pending&LanArena.JUMP)!=0,crouch=(p.pending&LanArena.CROUCH)!=0;
        // These are already latched network edges. A second press separated by an up event
        // within one 30Hz interval must still be a new input for PlayerMotion.
        if(jump)b.jumpInput=false;if(crouch)b.crouchInput=false;
        PlayerMotion.advance(map,b,dt,jump,crouch);p.accuracy.updateFocus(dt,p.aim);
        float speed=BASE_SPEED*(p.aim?.61f:1)*dt,dist=0;
        float side=in==null?0:in.strafe,forward=in==null?0:in.forward;
        if(Math.abs(side)>.06f||Math.abs(forward)>.06f){
            float v=speed*PlayerMotion.speedScale(b.stanceBlend)/Math.max(1,(float)Math.hypot(side,forward));
            float c=Simulation.cos(b.yaw),s=Simulation.sin(b.yaw);
            float dx=v*(c*side+s*forward),dz=v*(c*forward-s*side),x=b.x,z=b.z;
            if(pass(p,b.x+dx,b.z))b.x+=dx;
            if(pass(p,b.x,b.z+dz))b.z+=dz;
            PlayerMotion.afterMove(map,b);dist=(float)Math.hypot(b.x-x,b.z-z);
            b.travel+=dist;b.walkBlend=Math.min(1,b.walkBlend+dist*7.2f);
            if(b.grounded){p.stepDistance+=dist;if(p.stepDistance>.94f){p.stepSeq=incr(p.stepSeq);p.stepDistance-=.94f;}}
        }
        p.accuracy.step(dt,dist/speed,p.gun.precision,b.stanceBlend,!b.grounded);
    }
    private boolean pass(Player p,float x,float z){
        Simulation.Actor b=p.body;float r=PlayerMotion.RADIUS;
        int l=(int)Math.floor(x-r),rr=(int)Math.floor(x+r),n=(int)Math.floor(z-r),f=(int)Math.floor(z+r);
        for(int i=l;i<=rr;i++)for(int j=n;j<=f;j++)if(PlayerMotion.crossesCell(map.tile(i,j),b.feet))return false;
        for(Player q:people)if(q!=p&&q.alive()&&b.feet<q.body.topY()&&q.body.feet<b.topY()){
            float dx=x-q.body.x,dz=z-q.body.z,oldX=b.x-q.body.x,oldZ=b.z-q.body.z;
            float d=dx*dx+dz*dz;
            if(d<.105f&&d<oldX*oldX+oldZ*oldZ+.0001f)return false;
        }
        return true;
    }
    private void combat(Player p,float dt){
        int buttons=p.command==null?0:p.command.buttons;
        boolean fire=(buttons&LanArena.FIRE)!=0,tap=(p.pending&LanArena.FIRE)!=0;
        boolean reload=(p.pending&LanArena.RELOAD)!=0,repeat=fire&&p.gun.automatic;
        p.working=(buttons&LanArena.USE)!=0&&canWork(p);
        p.cooldown=Math.max(0,p.cooldown-dt);p.rhythm.tick(dt,p.gun.mode,fire);
        float recover=AimTuning.viewRecovery(dt,fire,p.gun.precision);p.kickH*=recover;p.kickV*=recover;
        if(Math.abs(p.kickH)<.001f)p.kickH=0;if(p.kickV<.001f)p.kickV=0;
        if(!fire)p.burst=0;
        boolean tossed=false;
        if(!p.working){
            if((p.pending&LanArena.PULSE)!=0)tossed=toss(p,ArenaSystems.PULSE);
            else if((p.pending&LanArena.SMOKE)!=0)tossed=toss(p,ArenaSystems.MIST);
        }
        boolean canFire=!p.working&&!tossed;
        if(!canFire){p.rhythm.interrupt();p.queued=false;tap=repeat=fire=reload=false;}
        if(p.reloadTime>0){
            if(canFire&&p.ammo>0&&(tap||repeat)){
                p.reloadTime=0;p.queued=tap;reload=false;p.reloadSeq=incr(p.reloadSeq);
            }else{
                p.reloadTime=Math.max(0,p.reloadTime-dt);
                if(p.reloadTime>0)return;
                if(p.ammo==0)tap=false;
                int q=Math.min(p.gun.mag-p.ammo,p.reserve);p.ammo+=q;p.reserve-=q;p.reloadSeq=incr(p.reloadSeq);
            }
        }
        if(!canFire)return;
        boolean wants=p.rhythm.wants(p.gun.mode,p.gun.automatic,fire,tap||p.queued);
        if((reload&&(!(tap||repeat||p.queued)||p.ammo==0)||wants&&p.ammo==0)&&p.ammo<p.gun.mag&&p.reserve>0){
            p.reloadTime=p.gun.reload;p.reloadSeq=incr(p.reloadSeq);p.rhythm.interrupt();p.queued=false;
        }
        if(p.reloadTime<=0&&p.ammo>0&&p.cooldown<=0&&wants){p.queued=false;fire(p);}
    }

    private void fire(Player p){
        Simulation.Actor b=p.body;Simulation.Spec gun=p.gun;
        p.ammo--;p.shotSeq=incr(p.shotSeq);p.burst=Math.min(p.burst+1,100);p.flash=FLASH_SECONDS;p.shotHit=false;
        int rays=WeaponRhythm.rays(gun.mode,gun.pellets,p.aim),score=p.rhythm.score(gun.mode,gun.damage,p.aim);
        float bounce=p.rhythm.bounce(gun.mode),cone=p.accuracy.cone(gun,p.aim);
        p.cooldown=p.rhythm.after(gun.mode,gun.interval,p.ammo);
        float yaw=b.yaw+p.kickH,pitch=LanArena.clamp(b.pitch+p.kickV,-75,75);
        float sy=Simulation.sin(yaw),cy=Simulation.cos(yaw),sp=Simulation.sin(pitch),cp=Simulation.cos(pitch),eye=b.eyeY();
        for(int i=0;i<rays;i++){
            float r=(float)Math.sqrt(rng.nextFloat())*cone,angle=rng.nextFloat()*360;
            float side=Simulation.cos(angle)*r+AimTuning.fan(gun,i,rays,p.aim),up=Simulation.sin(angle)*r;
            float scale=1f/(float)Math.sqrt(1+side*side+up*up);
            float dx=(sy*cp+cy*side-sy*sp*up)*scale,dy=(sp+cp*up)*scale,dz=(cy*cp-sy*side-cy*sp*up)*scale;
            float end=wallDistance(b.x,eye,b.z,dx,dy,dz,33);Player selected=null;
            // A teammate intercepts the cosmetic trace, but cannot take or earn any points.
            for(Player q:people)if(q!=p&&q.alive()){
                Simulation.Actor other=q.body;
                float torso=Simulation.actorHit(b.x,eye,b.z,dx,dy,dz,other,1.10f,.31f);
                float low=Simulation.actorHit(b.x,eye,b.z,dx,dy,dz,other,.70f,.27f);
                float high=Simulation.actorHit(b.x,eye,b.z,dx,dy,dz,other,1.49f,.225f);
                float nearest=torso;
                if(low>=0&&(nearest<0||low<nearest))nearest=low;
                if(high>=0&&(nearest<0||high<nearest))nearest=high;
                if(nearest>=0&&nearest<end){end=nearest;selected=q;}
            }
            if(selected!=null&&selected.seat.team!=p.seat.team){
                float factor=rays>1?LanArena.clamp(1-(end-3)*.07f,.25f,1):LanArena.clamp(1-(end-14)*.017f,.72f,1);
                volley.add(new Hit(p,selected,Math.max(2,Math.round(score*factor))));
            }
            if(i==0||selected!=null){
                p.endX=LanArena.clamp(b.x+dx*end,0,map.width);
                p.endY=LanArena.clamp(eye+dy*end,0,Simulation.CEILING);
                p.endZ=LanArena.clamp(b.z+dz*end,0,map.height);
            }
        }
        p.accuracy.fired(gun,bounce);
        float ease=p.accuracy.recoilScale(),pattern=(float)Math.sin(.4f+p.burst*1.35f)*.7f+(rng.nextFloat()-.5f)*.27f;
        p.kickH=LanArena.clamp(p.kickH+gun.kickYaw*pattern*bounce*ease,-6,6);
        p.kickV=LanArena.clamp(p.kickV+gun.kickPitch*bounce*ease*(p.aim?.83f:1)*(1+Math.min(p.burst,9)*.036f),0,15);
    }
    private void damage(Player source,Player target,int requested,boolean shot){
        if(requested<=0||!target.alive()||source.seat.team==target.seat.team)return;
        int actual=Math.min(target.body.hp,requested);
        target.body.hp-=actual;target.body.hurt=1;
        source.damage=(int)Math.min(Integer.MAX_VALUE,(long)source.damage+actual);
        source.hitSeq=incr(source.hitSeq);if(shot)source.shotHit=true;
        if(target.body.hp==0){
            target.deaths=incr(target.deaths);source.kills=incr(source.kills);
            target.neutral();target.reloadTime=0;
            if(worker==target.seat.id)resetWork();
        }
    }
    // Visit exactly the crossed tiles; within a tile the low cover, roof and floor are planar.
    // y bounds are game-camera ceilings, not mesh/unit conversions.
    private float wallDistance(float x,float y,float z,float dx,float dy,float dz,float limit){
        if(dy>0)limit=Math.min(limit,(Simulation.CEILING-y)/dy);
        if(dy<0)limit=Math.min(limit,-y/dy);
        limit=Math.max(0,limit);
        int cx=(int)Math.floor(x),cz=(int)Math.floor(z);
        int sx=dx>0?1:dx<0?-1:0,sz=dz>0?1:dz<0?-1:0;
        float ix=sx==0?Float.POSITIVE_INFINITY:Math.abs(1/dx),iz=sz==0?Float.POSITIVE_INFINITY:Math.abs(1/dz);
        float xx=sx==0?Float.POSITIVE_INFINITY:(sx>0?cx+1-x:x-cx)*ix;
        float zz=sz==0?Float.POSITIVE_INFINITY:(sz>0?cz+1-z:z-cz)*iz;
        float start=0;
        for(int n=0;n<map.width+map.height+4&&start<=limit;n++){
            float stop=Math.min(limit,Math.min(xx,zz));char tile=map.tile(cx,cz);
            if(tile=='#')return start;
            if(tile=='o'){
                if(y+dy*start<=Simulation.COVER)return start;
                if(dy<0&&y+dy*stop<=Simulation.COVER)return (Simulation.COVER-y)/dy;
            }
            if(stop>=limit)break;
            boolean crossX=xx<=zz,crossZ=zz<=xx;
            start=stop;
            if(crossX){cx+=sx;xx+=ix;}
            if(crossZ){cz+=sz;zz+=iz;}
        }
        return limit;
    }
    private boolean line(float x,float y,float z,float tx,float ty,float tz){
        float dx=tx-x,dy=ty-y,dz=tz-z,d=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        return d<.04f||wallDistance(x,y,z,dx/d,dy/d,dz/d,d)>=d-.025f;
    }

    private boolean toss(Player p,int kind){
        if(fx.size()>=LanArena.MAX_EFFECTS||(kind==ArenaSystems.PULSE?p.pulseStock:p.smokeStock)<=0)return false;
        Simulation.Actor b=p.body;float sy=Simulation.sin(b.yaw),cy=Simulation.cos(b.yaw),sp=Simulation.sin(b.pitch),cp=Simulation.cos(b.pitch);
        float forward=cp*ArenaSystems.HAND_FORWARD+sp*ArenaSystems.HAND_DROP;
        float xx=sy*forward+cy*ArenaSystems.HAND_SIDE,zz=cy*forward-sy*ArenaSystems.HAND_SIDE;
        float yy=sp*ArenaSystems.HAND_FORWARD-cp*ArenaSystems.HAND_DROP,eye=b.eyeY();
        float lead=1;
        while(lead>.01f){
            float testY=eye+yy*lead;
            if(testY>=ArenaSystems.EDGE&&testY<=Simulation.CEILING-ArenaSystems.EDGE&&
                support(b.x+xx*lead,b.z+zz*lead)<=testY-ArenaSystems.EDGE+.004f)break;
            lead-=.07f;
        }
        lead=Math.max(0,lead);effectSeq=incr(effectSeq);
        Fx e=new Fx(effectSeq,kind,p,b.x+xx*lead,eye+yy*lead,b.z+zz*lead,ArenaSystems.EDGE,
            kind==ArenaSystems.PULSE?1.55f:1.75f);
        e.vx=sy*cp*5.25f-cy*.25f;e.vz=cy*cp*5.25f+sy*.25f;e.vy=3.12f+sp*5.25f;
        if(kind==ArenaSystems.PULSE)p.pulseStock--;else p.smokeStock--;
        fx.add(e);return true;
    }
    private float tileHeight(int x,int z){
        char t=map.tile(x,z);return t=='#'?Simulation.CEILING:t=='o'?Simulation.COVER:0;
    }
    private float support(float x,float z){
        float r=ArenaSystems.EDGE;
        int l=(int)Math.floor(x-r),rr=(int)Math.floor(x+r),n=(int)Math.floor(z-r),f=(int)Math.floor(z+r);
        return Math.max(Math.max(tileHeight(l,n),tileHeight(rr,n)),Math.max(tileHeight(l,f),tileHeight(rr,f)));
    }
    private void fly(Fx e,float dt){
        if(!e.grounded)e.vy-=8.5f*dt;
        float r=ArenaSystems.EDGE,nx=e.x+e.vx*dt,nz=e.z+e.vz*dt;
        if(support(nx,e.z)>e.y-r+.004f){e.vx*=-.57f;e.vz*=.89f;}else e.x=nx;
        if(support(e.x,nz)>e.y-r+.004f){e.vz*=-.57f;e.vx*=.89f;}else e.z=nz;
        float base=support(e.x,e.z)+r;
        if(e.grounded&&e.y>base+.012f){e.grounded=false;e.vy=0;}
        if(e.grounded){
            e.y=base;float drag=Math.max(0,1-4.1f*dt);e.vx*=drag;e.vz*=drag;
        }else{
            float ny=e.y+e.vy*dt;
            if(ny>=Simulation.CEILING-r&&e.vy>0){e.y=Simulation.CEILING-r;e.vy*=-.48f;}
            else if(ny<=base&&e.vy<=0){
                e.y=base;if(-e.vy>1.16f){e.vy*=-.5f;e.vx*=.7f;e.vz*=.7f;}
                else{e.vy=0;e.grounded=true;}
            }else e.y=ny;
        }
    }
    private void effects(float dt){
        for(int i=fx.size()-1;i>=0;i--){
            Fx e=fx.get(i);
            if(e.kind<=ArenaSystems.MIST){
                float flight=Math.min(dt,e.life);int n=Math.max(1,(int)Math.ceil(flight*120));
                for(int j=0;j<n;j++)fly(e,flight/n);
            }
            e.life-=dt;if(e.life>0)continue;
            fx.remove(i);
            if(e.kind>ArenaSystems.MIST)continue;
            boolean smoke=e.kind==ArenaSystems.MIST;
            fx.add(new Fx(e.id,smoke?ArenaSystems.CLOUD:ArenaSystems.WAVE,e.owner,e.x,e.y,e.z,
                smoke?2.38f:2.35f,smoke?8.35f:.89f));
            if(!smoke)for(Player p:people)if(p.alive()&&p.seat.team!=e.owner.seat.team){
                float d=(float)Math.hypot(p.body.x-e.x,p.body.z-e.z);
                if(d<2.45f&&line(e.x,Math.max(e.y,.28f),e.z,p.body.x,p.body.stanceY(.90f),p.body.z))
                    damage(e.owner,p,Math.round(72*(1-d/2.45f)),false);
            }
        }
    }

    private boolean atRelay(Player p){
        float dx=p.body.x-map.relayX-.5f,dz=p.body.z-map.relayZ-.5f;
        return dx*dx+dz*dz<=ArenaSystems.RELAY_RADIUS*ArenaSystems.RELAY_RADIUS;
    }
    private void flag(float dt){
        double armedFor=Simulation.ROUND_SECONDS-clock-ArenaSystems.ARM_DELAY;
        if(armedFor<=0)return;
        float usable=(float)Math.min(dt,armedFor);boolean[] occupied={false,false};
        for(Player p:people)if(p.alive()&&atRelay(p))occupied[p.seat.team]=true;
        contested=occupied[0]&&occupied[1];
        int holder=occupied[0]==occupied[1]?-1:occupied[0]?0:1;
        float gain=usable/capture;
        if(holder==0){flagRed=Math.min(1,flagRed+gain);flagBlue=Math.max(0,flagBlue-gain*.46f);}
        if(holder==1){flagBlue=Math.min(1,flagBlue+gain);flagRed=Math.max(0,flagRed-gain*.46f);}
        if(holder>=0){
            if(flagSide!=holder){flagSide=holder;flagHeight=0;}
            flagHeight=Math.min(.33f+(holder==0?flagRed:flagBlue)*.67f,flagHeight+usable*.88f);
        }else{flagHeight=Math.max(0,flagHeight-usable*.7f);if(flagHeight<=0)flagSide=-1;}
    }
    private boolean canWork(Player p){
        if(mode!=MatchMode.DEVICE||!p.alive()||!p.body.grounded||!atRelay(p))return false;
        boolean attacker=p.seat.team==((round-1)&1);
        return (deviceState==ArcadeDevice.READY&&attacker||deviceState==ArcadeDevice.ACTIVE&&!attacker)
            &&line(p.body.x,p.body.stanceY(1.05f),p.body.z,map.relayX+.5f,.35f,map.relayZ+.5f);
    }
    private void resetWork(){worker=-1;held=0;}
    float useProgress(){
        return (float)Math.min(1,held/(deviceState==ArcadeDevice.ACTIVE?ArcadeDevice.DISABLE_SECONDS:ArcadeDevice.PLACE_SECONDS));
    }
    private void updateDevice(float dt,double regulation,int red,int blue){
        int attacker=(round-1)&1,defender=1-attacker,att=attacker==0?red:blue,def=attacker==0?blue:red;
        if(def==0){finish(att==0&&deviceState!=ArcadeDevice.ACTIVE?-1:attacker,
            att==0&&deviceState!=ArcadeDevice.ACTIVE?"Обе команды выбыли":"Защитники выбыли");return;}
        if(deviceState!=ArcadeDevice.ACTIVE&&att==0){finish(defender,"Устанавливающая команда выбыла");return;}
        Player active=worker<0?null:player(worker);
        if(active==null||!active.working||!canWork(active)){
            resetWork();
            // The same continuing person keeps the channel; a crowd never speeds it up.
            for(Player p:people)if(p.working&&canWork(p)){worker=p.seat.id;break;}
        }
        if(deviceState==ArcadeDevice.READY){
            if(worker>=0&&regulation>0){
                held+=Math.min(dt,regulation);
                if(held+EPS>=ArcadeDevice.PLACE_SECONDS){deviceState=ArcadeDevice.ACTIVE;
                    deviceTime=ArcadeDevice.SIGNAL_SECONDS;resetWork();return;}
            }
            if(clock<=EPS)finish(defender,"Маяк не был установлен");
        }else if(deviceState==ArcadeDevice.ACTIVE){
            double slice=Math.min(dt,deviceTime);
            // The completed hold wins an exact tie with the last point on the board timer.
            if(worker>=0&&held+slice+EPS>=ArcadeDevice.DISABLE_SECONDS){
                deviceTime=Math.max(0,deviceTime-Math.min(slice,ArcadeDevice.DISABLE_SECONDS-held));
                deviceState=ArcadeDevice.DISABLED;resetWork();finish(defender,"Маяк отключён");return;
            }
            if(worker>=0)held+=slice;
            deviceTime=Math.max(0,deviceTime-slice);
            if(deviceTime<=EPS){deviceTime=0;deviceState=ArcadeDevice.COMPLETE;resetWork();finish(attacker,"Маяк передал сигнал");}
        }
    }
    private int merit(int red,int blue){
        int nr=connected(0),nb=connected(1),value=red*nb-blue*nr;
        if(value==0){
            int hr=0,hb=0;for(Player p:people)if(p.alive()){if(p.seat.team==0)hr+=p.body.hp;else hb+=p.body.hp;}
            value=hr*nb-hb*nr;
        }
        return value>0?0:value<0?1:-1;
    }
    private void finish(int win,String why){
        winner=win;reason=why;phase=Simulation.RESULT;resetWork();
        if(win==0)redScore++;if(win==1)blueScore++;
        finished=redScore>=Simulation.FIRST_TO||blueScore>=Simulation.FIRST_TO;
        clock=finished?0:RESULT_SECONDS;
        for(Player p:people){p.neutral();p.flash=0;}
    }
    private static int incr(int v){return v<Integer.MAX_VALUE?v+1:v;}
}
