package com.dotstudio.frontgrid;

import java.util.Arrays;
import java.util.Random;

/** Two-team arena simulation. Units are game tiles, not physical measurements. */
final class Simulation {
    static final int COUNTDOWN=0, ACTIVE=1, RESULT=2;
    static final float PREP_SECONDS=6.5f, ROUND_SECONDS=106f, EYE=1.56f, COVER=.90f, CEILING=2.83f;
    static final int FIRST_TO=4, DRAW=-1;
    static final int START_CREDITS=5000, CREDIT_CAP=32000, WIN_AWARD=3500, OTHER_AWARD=2500;
    static final int BOUGHT=0, NO_PREP=1, NOT_ENOUGH=2, STOCK_FULL=3, INVALID_ITEM=4;
    private static final float RAD=(float)(Math.PI/180.0);
    static final class Spec {
        final int mag,reserve,pellets,damage;
        final float interval,reload,kickPitch,kickYaw,spread;
        final boolean automatic,precision; final int mode,catalogSlot;
        Spec(int mag,int reserve,int pellets,int damage,float interval,float reload,float kickPitch,
                float kickYaw,float spread,boolean automatic) {
            this(mag,reserve,pellets,damage,interval,reload,kickPitch,kickYaw,spread,automatic,WeaponRhythm.CLASSIC);
        }
        Spec(int mag,int reserve,int pellets,int damage,float interval,float reload,float kickPitch,
                float kickYaw,float spread,boolean automatic,int mode) {
            this(mag,reserve,pellets,damage,interval,reload,kickPitch,kickYaw,spread,automatic,mode,false);
        }
        Spec(int mag,int reserve,int pellets,int damage,float interval,float reload,float kickPitch,
                float kickYaw,float spread,boolean automatic,int mode,boolean precision) {
            this(mag,reserve,pellets,damage,interval,reload,kickPitch,kickYaw,spread,automatic,mode,precision,-1);
        }
        Spec(int mag,int reserve,int pellets,int damage,float interval,float reload,float kickPitch,
                float kickYaw,float spread,boolean automatic,int mode,boolean precision,int catalogSlot) {
            this.catalogSlot=catalogSlot;this.mode=mode;this.precision=precision;this.mag=mag;this.reserve=reserve;this.pellets=pellets;this.damage=damage;
            this.interval=interval;this.reload=reload;this.kickPitch=kickPitch;this.kickYaw=kickYaw;
            this.spread=spread;this.automatic=automatic;
        }
    }
    static final class Actor {
        final int team,id; float x,z,yaw,pitch,hurt,wait,pathWait,travel,walkBlend;
        int hp=100; boolean canThrow=true;
        float npcAudioStride; int npcAudioStep;
        // NPCs keep the default standing/grounded pose; the local player owns control input.
        float feet,verticalSpeed,stanceBlend;
        boolean crouched,grounded=true,jumpInput,crouchInput;
        final RoundArmor armor=new RoundArmor();
        final NpcLoadout kit;
        Actor(int team,int id,float x,float z,float yaw,NpcLoadout kit) {
            this.kit=kit;
            this.team=team;this.id=id;this.x=x;this.z=z;this.yaw=yaw;
            this.wait=.25f+.10f*(id%4);
        }
        boolean alive() { return hp>0; }
        float stanceY(float standing){return feet+standing*PlayerMotion.heightScale(stanceBlend);}
        float eyeY(){return stanceY(EYE);}
        float topY(){return stanceY(PlayerMotion.STANDING_TOP);}
        boolean adjustedStance(){return feet>.001f||stanceBlend>.001f;}
        float zoneY(int zone){return stanceY(zone==RoundArmor.HEAD?1.49f:zone==RoundArmor.LOW?.70f:1.10f);}
    }

    final MapData map; Spec gun; final Random rng;
    private final Random npcDraft;
    final ArenaSystems arena;
    final AudioEvents audioEvents=new AudioEvents();
    final ArcadeDevice device;
    final int mode,flagSeconds;
    final WeaponRhythm rhythm=new WeaponRhythm();
    final AimTuning accuracy=new AimTuning();
    final QuietModuleState quietModule=new QuietModuleState();
    final BotDirector director;
    int credits=START_CREDITS;
    String resultReason="";
    final MatchRoster roster;
    private final int[][] opponentStarts;
    final Actor[] actors;
    final int[] previous,queue;
    int phase,round,scoreA,scoreB,ammo,reserve,winner=-1;
    float clock,magTime,cooldown,kickV,kickH,viewKick,hitLife,damageLife,foot,botSoundWait;
    float shotX,shotY,shotZ,shotEndX,shotEndY,shotEndZ,shotLife;
    boolean shotHit,lastPlayerShotQuiet;
    int lastPlayerNoiseSeq;
    float playerNoiseRadius,playerNoiseX,playerNoiseZ;
    int shotSeq,botSeq,botDirection,hitSeq,reloadSeq,reloadCancelSeq,stepSeq,startSeq;
    // Keep at most the tap that already interrupted a partial refill, not generic pre-buffering.
    private boolean reloadFireQueued;
    int burst,roundEliminations,totalEliminations;
    private final float walkSpeed=3.35f;
    Simulation(MapData map,Spec gun,long seed) {
        this(map,gun,seed,MatchRoster.DEFAULT_BOTS);
    }
    Simulation(MapData map,Spec gun,long seed,int bots) {this(map,gun,seed,bots,1);}
    Simulation(MapData map,Spec gun,long seed,int bots,int difficulty) {
        this(map,gun,seed,bots,difficulty,MatchMode.FLAG,MatchMode.DEFAULT_FLAG_SECONDS);
    }
    Simulation(MapData map,Spec gun,long seed,int bots,int difficulty,int mode,int flagSeconds) {
        this(map,gun,seed,difficulty,mode,flagSeconds,new MatchRoster(bots));
    }
    Simulation(MapData map,Spec gun,long seed,int bots,int difficulty,int mode,int flagSeconds,boolean solo) {
        this(map,gun,seed,difficulty,mode,flagSeconds,new MatchRoster(bots,solo));
    }
    private Simulation(MapData map,Spec gun,long seed,int difficulty,int mode,int flagSeconds,MatchRoster roster) {
        this.map=map;this.gun=gun;this.rng=new Random(seed);this.roster=roster;
        npcDraft=new Random(seed^0x746e64b39cdbd4a9L);
        this.mode=MatchMode.clamp(mode);this.flagSeconds=MatchMode.clampFlagSeconds(flagSeconds);
        opponentStarts=map.blueStarts(roster.amber);
        if(roster.mint>map.spawnA.length||roster.amber>opponentStarts.length)
            throw new IllegalArgumentException("Match roster exceeds map spawn capacity");
        actors=new Actor[roster.botCount+1];
        previous=new int[map.width*map.height];queue=new int[previous.length];
        arena=new ArenaSystems(this);device=new ArcadeDevice(this);
        director=new BotDirector(this,difficulty,new int[][]{
            {map.routePin(0,-1),map.routePin(0,1)},{map.routePin(1,-1),map.routePin(1,1)}});
        beginRound();
    }
    void beginRound() {
        round++; phase=COUNTDOWN; clock=PREP_SECONDS; winner=DRAW; botSoundWait=0; resultReason="";
        ammo=gun.mag; reserve=gun.reserve; magTime=0; cooldown=0; burst=0; reloadFireQueued=false; rhythm.reset();accuracy.reset();
        kickV=kickH=viewKick=hitLife=damageLife=shotLife=foot=0;
        quietModule.cancel();
        shotHit=lastPlayerShotQuiet=false; roundEliminations=0;
        playerNoiseRadius=playerNoiseX=playerNoiseZ=0;
        boolean[] used=new boolean[Arsenal.ALL.length];
        if(gun.catalogSlot>=0&&gun.catalogSlot<used.length)used[gun.catalogSlot]=true;
        spawnTeam(0,0,roster.mint,map.spawnA,used);
        spawnTeam(1,roster.mint,roster.amber,opponentStarts,used);
        audioEvents.clear();arena.beginRound();device.beginRound();director.beginRound();
    }
    private void spawnTeam(int team,int start,int count,int[][] sites,boolean[] used) {
        float cz=map.height*.5f,cx=map.width*.5f;
        for(int i=0;i<count;i++){
            int site=(i+2*((round-1)%sites.length))%sites.length;
            int id=start+i;
            float x=sites[site][0]+.5f,z=sites[site][1]+.5f;
            Actor last=actors[id];
            NpcLoadout kit=id==0?null:NpcLoadout.draw(npcDraft,used,last==null?-1:last.kit.slot);
            actors[id]=new Actor(team,id,x,z,id==0?openingView(site):angle(cx-x,cz-z),kit);
        }
    }
    boolean atOpeningTile(Actor a){
        int x=(int)a.x,z=(int)a.z;
        char c=map.tile(x,z);
        return c=='A'||c=='B'||opponentStarts!=map.spawnB&&map.blueReserve(x,z);
    }
    private float openingView(int spawn) {
        return map.openingYawA;
    }
    float roundLength(){return ROUND_SECONDS;}

    void step(float dt,float strafe,float walk,float lookX,float lookY,boolean held,boolean tapped,boolean reload,boolean aim){
        step(dt,strafe,walk,lookX,lookY,held,tapped,reload,aim,false);
    }
    void step(float dt,float strafe,float walk,float lookX,float lookY,boolean held,boolean tapped,boolean reload,boolean aim,boolean interact){
        step(dt,strafe,walk,lookX,lookY,held,tapped,reload,aim,interact,false,false);
    }
    void step(float dt,float strafe,float walk,float lookX,float lookY,boolean held,boolean tapped,boolean reload,
              boolean aim,boolean interact,boolean jump,boolean crouch){
        dt=clamp(dt,.001f,.06f);
        if(phase==RESULT){quietModule.cancel();clearReloadFireRequest();return;}
        shotLife=Math.max(0,shotLife-dt); hitLife=Math.max(0,hitLife-dt); damageLife=Math.max(0,damageLife-dt);
        botSoundWait=Math.max(0,botSoundWait-dt);
        for(Actor a:actors){a.hurt=Math.max(0,a.hurt-dt*3.1f);a.walkBlend=Math.max(0,a.walkBlend-dt*4.4f);}
        Actor me=actors[0];
        accuracy.updateFocus(dt,me.alive()&&aim);
        if(me.alive()){
            me.yaw=wrap(me.yaw+lookX);me.pitch=clamp(me.pitch+lookY,-72,72);
        }
        if(phase==COUNTDOWN){
            me.jumpInput=jump;me.crouchInput=crouch;
            quietModule.cancel();
            clock-=dt;
            if(clock<=0){phase=ACTIVE;clock=mode==MatchMode.DEATHMATCH?0:roundLength();startSeq++;}
            return;
        }
        device.beginTick();
        if(me.alive()){
            PlayerMotion.advance(map,me,dt,jump,crouch);
            float fullSpeed=walkSpeed*(aim?.61f:1)*dt, traveled=0;
            if(Math.abs(strafe)>.06f||Math.abs(walk)>.06f){
                float v=fullSpeed*PlayerMotion.speedScale(me.stanceBlend);
                float ce=cos(me.yaw),se=sin(me.yaw), norm=Math.max(1,(float)Math.hypot(strafe,walk));
                float a=me.x,b=me.z;
                move(me,v*(ce*strafe+se*walk)/norm,v*(ce*walk-se*strafe)/norm);
                traveled=(float)Math.hypot(me.x-a,me.z-b);
                PlayerMotion.afterMove(map,me);
                if(me.grounded){
                    foot+=traveled;
                    if(foot>.94f){foot=0;stepSeq++;}
                }
            }
            accuracy.step(dt,traveled/fullSpeed,gun.precision,me.stanceBlend,!me.grounded);
            boolean changingModule=quietModule.busy();
            boolean working=interact&&!changingModule&&device.request(me);
            if(changingModule||working){
                held=tapped=reload=false;clearReloadFireRequest();
                if(working)rhythm.interrupt();
            }
            cooldown=Math.max(0,cooldown-dt);rhythm.tick(dt,gun.mode,held);
            float ds=AimTuning.viewRecovery(dt,held,gun.precision);
            kickV*=ds; kickH*=ds; viewKick*=AimTuning.modelRecovery(dt);
            if(Math.abs(kickV)<.001f)kickV=0;
            if(Math.abs(kickH)<.001f)kickH=0;
            if(viewKick<.001f)viewKick=0;
            if(!held)burst=0;
            triggerPlayer(dt,held,tapped,reload,aim,!changingModule&&!working);
        }else{quietModule.cancel();clearReloadFireRequest();}
        director.update(dt);
        float regulationLeft=clock;
        clock=mode==MatchMode.DEATHMATCH?clock+dt:Math.max(0,clock-dt);
        arena.step(dt);
        int a=alive(0),b=alive(1);
        if(mode==MatchMode.DEVICE){
            resolveDevice(dt,regulationLeft,a,b);
        }else if(a==0||b==0){
            finishElimination(a,b);
        }else if(mode==MatchMode.FLAG&&arena.claimed>=0){
            finishRound(arena.claimed,"Флаг поднят");
        }else if(mode==MatchMode.FLAG&&clock<=0){
            float difference=arena.captureA-arena.captureB;
            finishRound(Math.abs(difference)>.03f?(difference>0?0:1):roundWinner(a,b),
                Math.abs(difference)>.03f?"Преимущество по флагу":"Время вышло");
        }
        // No persistence or sound for an animation interrupted by elimination or a round result.
        if(phase==ACTIVE&&me.alive())quietModule.tick(dt);
        else{quietModule.cancel();clearReloadFireRequest();}
    }
    private void finishElimination(int a,int b){
        finishRound(roundWinner(a,b),a==0&&b==0?"Обе команды выбыли":
            "Выбыли: "+TeamBrand.name(a==0?0:1));
    }
    private void resolveDevice(float dt,float regulationLeft,int a,int b){
        int attackers=device.attacker()==0?a:b,defenders=device.defender()==0?a:b;
        if(defenders==0){
            if(attackers==0&&!device.isRunning())finishElimination(a,b);
            else finishRound(device.attacker(),"Защитники выбыли");
            return;
        }
        if(!device.isRunning()&&attackers==0){
            finishRound(device.defender(),"Устанавливающая команда выбыла");return;
        }
        device.tick(dt,regulationLeft);
        if(device.state==ArcadeDevice.DISABLED)finishRound(device.defender(),"Маяк отключён");
        else if(device.state==ArcadeDevice.COMPLETE)finishRound(device.attacker(),"Маяк передал сигнал");
        else if(!device.isRunning()&&clock<=0)finishRound(device.defender(),"Маяк не был установлен");
    }
    private void finishRound(int winner,String reason){
        this.winner=winner;resultReason=reason;
        if(winner==0)scoreA++;
        else if(winner==1)scoreB++;
        credits=Math.min(CREDIT_CAP,credits+(winner==0?WIN_AWARD:OTHER_AWARD));
        phase=RESULT;quietModule.cancel();
    }
    void changeGun(Spec newGun){
        quietModule.configure(false,false);
        gun=newGun;ammo=gun.mag;reserve=gun.reserve;magTime=0;cooldown=0;burst=0;clearReloadFireRequest();rhythm.reset();
        accuracy.reset();kickH=kickV=viewKick=0;
    }
    void configureQuietModule(boolean compatible,boolean installed){quietModule.configure(compatible,installed);}
    boolean canRequestQuietModule(boolean utilityBusy,boolean fireIntent){
        return phase==ACTIVE&&actors[0].alive()&&quietModule.supported()&&!quietModule.busy()
            &&!device.requestedByPlayer()&&!utilityBusy&&!fireIntent&&!reloadFireQueued&&magTime<=0&&shotLife<=0&&cooldown<=.04f;
    }
    boolean requestQuietModule(boolean utilityBusy,boolean fireIntent){
        if(!canRequestQuietModule(utilityBusy,fireIntent)||!quietModule.start())return false;
        rhythm.interrupt();return true;
    }
    private int charge(int cost){
        if(phase!=COUNTDOWN)return NO_PREP;
        if(cost<0)return INVALID_ITEM;
        if(credits<cost)return NOT_ENOUGH;
        credits-=cost;return BOUGHT;
    }
    int purchaseGun(Spec kit,int cost){
        if(kit==null)return INVALID_ITEM;
        int result=charge(cost);if(result==BOUGHT)changeGun(kit);
        return result;
    }
    int purchaseOrb(int kind,int cost){
        if(kind<0||kind>=arena.stock.length)return INVALID_ITEM;
        if(phase!=COUNTDOWN)return NO_PREP;
        if(arena.stock[kind]>=ArenaSystems.STOCK_CAP)return STOCK_FULL;
        int result=charge(cost);if(result==BOUGHT)arena.stock[kind]++;
        return result;
    }
    int armorTier(){return actors[0].armor.tier();}
    int armorTorso(){return actors[0].armor.torso();}
    int armorHelmet(){return actors[0].armor.helmet();}
    int armorPrice(int tier){return actors[0].armor.upgradePrice(tier);}
    int purchaseArmor(int tier){
        if(!RoundArmor.sold(tier))return INVALID_ITEM;
        if(phase!=COUNTDOWN||!actors[0].alive())return NO_PREP;
        RoundArmor armor=actors[0].armor;
        if(tier<=armor.tier())return STOCK_FULL;
        int result=charge(armor.upgradePrice(tier));
        if(result==BOUGHT)armor.equip(tier);
        return result;
    }
    boolean tryBotOrb(Actor a,int kind,float x,float z){return arena.throwBot(a,kind,x,z);}
    boolean canSee(float x,float y,float z,float tx,float ty,float tz){
        return line(x,y,z,tx,ty,tz)&&!arena.masks(x,y,z,tx,ty,tz);
    }
    private int roundWinner(int a,int b){
        if(a==0&&b==0)return DRAW;
        if(a==0)return 1;
        if(b==0)return 0;
        // Compare fractions, not absolute team sizes at the time limit.
        int merit=a*roster.amber-b*roster.mint;
        if(merit==0){
            int healthA=0,healthB=0;
            for(Actor c:actors)if(c.team==0)healthA+=c.hp;else healthB+=c.hp;
            merit=healthA*roster.amber-healthB*roster.mint;
        }
        return merit>0?0:merit<0?1:DRAW;
    }
    boolean matchOver(){return scoreA>=FIRST_TO||scoreB>=FIRST_TO;}
    int alive(int team){int n=0;for(Actor a:actors)if(a.team==team&&a.alive())n++;return n;}
    Actor camera(){
        if(actors[0].alive())return actors[0];
        for(Actor a:actors)if(a.team==0&&a.alive())return a;
        return actors[0];
    }
    float aimBlend(){return accuracy.focus();}
    float aimCone(boolean aim){return accuracy.cone(gun,aim);}
    float cameraYaw(){Actor a=camera();return a==actors[0]?a.yaw+kickH:a.yaw;}
    float cameraPitch(){Actor a=camera();return a==actors[0]&&a.alive()?clamp(a.pitch+kickV,-75,75):0;}
    void clearReloadFireRequest(){reloadFireQueued=false;}
    void requestReload(){
        if(!quietModule.busy()&&magTime<=0&&ammo<gun.mag&&reserve>0){
            magTime=gun.reload;reloadSeq++;clearReloadFireRequest();rhythm.interrupt();
        }
    }

    private void triggerPlayer(float dt,boolean held,boolean tapped,boolean reload,boolean aim,boolean canFire){
        // A scheduled echo is a weapon rhythm, not an actual press of Fire.
        boolean repeat=held&&gun.automatic;
        if(magTime>0){
            if(canFire&&ammo>0&&(tapped||repeat)){
                magTime=0;reloadCancelSeq++;
                // If still in normal cooldown, keep this one tap until its next legal shot.
                reloadFireQueued=tapped;
                reload=false;
            }else{
                magTime=Math.max(0,magTime-dt);
                if(magTime>0)return;
                // Do not turn a tap made against an empty magazine into a delayed shot.
                // A still-held automatic trigger can fire once this refill actually completes.
                if(ammo==0)tapped=false;
                int q=Math.min(gun.mag-ammo,reserve);
                ammo+=q;reserve-=q;reloadSeq++;
            }
        }
        if(!canFire)return;
        boolean wants=rhythm.wants(gun.mode,gun.automatic,held,tapped||reloadFireQueued);
        boolean explicit=tapped||repeat||reloadFireQueued;
        if((reload&&(!explicit||ammo==0))||(wants&&ammo==0))requestReload();
        if(magTime<=0&&ammo>0&&cooldown<=0&&wants){
            clearReloadFireRequest();fire(aim);
        }
    }

    private void fire(boolean aim){
        Actor me=actors[0];
        ammo--;shotSeq++;burst++;
        lastPlayerShotQuiet=quietModule.installed();
        playerNoiseRadius=quietModule.cueRadius();playerNoiseX=me.x;playerNoiseZ=me.z;lastPlayerNoiseSeq++;
        final int rays=WeaponRhythm.rays(gun.mode,gun.pellets,aim);
        final int score=rhythm.score(gun.mode,gun.damage,aim);
        final float bounce=rhythm.bounce(gun.mode);
        float yaw=cameraYaw(),pitch=cameraPitch(),cone=aimCone(aim),eye=me.eyeY();
        // Trace a disk on the camera's own plane, so the same projected size lines up
        // with the reticle even if the player is looking high or down at the tiles.
        float sy=sin(yaw),cy=cos(yaw),sp=sin(pitch),cp=cos(pitch);
        cooldown=rhythm.after(gun.mode,gun.interval,ammo);
        shotLife=.105f;shotHit=false;
        for(int n=0;n<rays;n++){
            float r=(float)Math.sqrt(rng.nextFloat())*cone, ah=rng.nextFloat()*360;
            float side=cos(ah)*r+AimTuning.fan(gun,n,rays,aim),up=sin(ah)*r;
            float nrm=1f/(float)Math.sqrt(1+side*side+up*up);
            float xx=(sy*cp+cy*side-sy*sp*up)*nrm,
                yy=(sp+cp*up)*nrm,zz=(cy*cp-sy*side-cy*sp*up)*nrm;
            float wall=wallDistance(me.x,eye,me.z,xx,yy,zz,33f);
            Actor struck=null;float d=wall;int zone=RoundArmor.TORSO;
            for(Actor a:actors) if(a.alive()&&a.team!=me.team){
                float hit=actorHit(me.x,eye,me.z,xx,yy,zz,a,1.10f,.31f);
                float mid=actorHit(me.x,eye,me.z,xx,yy,zz,a,.70f,.27f);
                float high=actorHit(me.x,eye,me.z,xx,yy,zz,a,1.49f,.225f);
                int nearest=RoundArmor.TORSO;
                if(mid>=0&&(hit<0||mid<hit)){hit=mid;nearest=RoundArmor.LOW;}
                if(high>=0&&(hit<0||high<hit)){hit=high;nearest=RoundArmor.HEAD;}
                if(hit>=0&&hit<d){struck=a;d=hit;zone=nearest;}
            }
            if(struck!=null){
                int actual=Math.max(2,Math.round(score*(rays>1?clamp(1-(d-3)*.07f,.25f,1):clamp(1-(d-14)*.017f,.72f,1))));
                bulletHurt(struck,actual,zone);
                if(!struck.alive())creditPlayerElimination();
                hitLife=.19f;hitSeq++;shotHit=true;
            }
            if(n==0||struck!=null){
                shotX=me.x+cos(yaw)*.095f;shotY=eye-.12f;shotZ=me.z-sin(yaw)*.095f;
                shotEndX=me.x+xx*d;shotEndY=eye+yy*d;shotEndZ=me.z+zz*d;
            }
        }
        accuracy.fired(gun,bounce);
        float pattern=(float)Math.sin(.4f+burst*1.35f)*.7f+(rng.nextFloat()-.5f)*.27f;
        float ease=accuracy.recoilScale();
        kickH=clamp(kickH+gun.kickYaw*pattern*bounce*ease,-6,6);
        kickV=clamp(kickV+gun.kickPitch*bounce*ease*(aim?.83f:1)*(1+Math.min(burst,9)*.036f),0,15);
        viewKick=clamp(viewKick+(.32f+gun.kickPitch*bounce*.20f)*ease,0,1);
    }
    void creditPlayerElimination(){
        roundEliminations++;totalEliminations++;
        credits=Math.min(CREDIT_CAP,credits+120);
    }
    void bulletHurt(Actor a,int raw,int zone){
        if(raw>0&&a.alive())hurt(a,a.armor.mitigate(raw,zone));
    }
    void hurt(Actor a,int n){
        a.hp=Math.max(0,a.hp-n);a.hurt=1;
        if(a.id==0){damageLife=.36f;if(!a.alive())quietModule.cancel();}
    }
    int cell(float x,float z){return ((int)z)*map.width+(int)x;}
    int[] route(int from,int to){
        if(from<0||from>=previous.length||to<0||to>=previous.length)return new int[0];
        if(from==to)return new int[]{to};
        Arrays.fill(previous,-1);
        int lo=0,hi=0;queue[hi++]=from;previous[from]=from;
        while(lo<hi && previous[to]<0){
            int v=queue[lo++],x=v%map.width,z=v/map.width;
            for(int d=0;d<4;d++){
                int nx=x+(d==0?1:d==1?-1:0),nz=z+(d==2?1:d==3?-1:0);
                if(map.solid(nx,nz))continue;
                int u=nz*map.width+nx;
                if(previous[u]>=0)continue;
                previous[u]=v;queue[hi++]=u;
            }
        }
        if(previous[to]<0)return new int[0];
        int n=1;
        for(int v=to;v!=from;v=previous[v])n++;
        int[] path=new int[n];
        for(int v=to,i=n-1;i>=0;i--,v=previous[v])path[i]=v;
        return path;
    }
    void move(Actor a,float dx,float dz){
        float px=a.x,pz=a.z;
        if(pass(a,a.x+dx,a.z))a.x+=dx;
        if(pass(a,a.x,a.z+dz))a.z+=dz;
        float walked=(float)Math.hypot(a.x-px,a.z-pz);
        a.travel+=walked;a.walkBlend=Math.min(1,a.walkBlend+walked*7.2f);
        if(a.id!=0&&phase==ACTIVE&&walked>.0001f){
            float stride=.85f+(a.id%5)*.045f;
            a.npcAudioStride+=walked;
            if(a.npcAudioStride>=stride){
                a.npcAudioStride%=stride;
                audioEvents.put(AudioEvents.STEP,a.id,(a.id+a.npcAudioStep++)&1,a.x,a.z);
            }
        }
    }
    boolean pass(Actor self,float x,float z){
        final float r=PlayerMotion.RADIUS;
        int left=(int)Math.floor(x-r),right=(int)Math.floor(x+r);
        int near=(int)Math.floor(z-r),far=(int)Math.floor(z+r);
        for(int xx=left;xx<=right;xx++)for(int zz=near;zz<=far;zz++)
            if(PlayerMotion.crossesCell(map.tile(xx,zz),self.feet))return false;
        for(Actor a:actors)if(a!=self&&a.alive()&&self.feet<a.topY()&&a.feet<self.topY()){
            float dx=x-a.x,dz=z-a.z;
            if(dx*dx+dz*dz<.105f){
                float fx=self.x-a.x,fz=self.z-a.z;
                if(dx*dx+dz*dz<fx*fx+fz*fz+.0001f)return false;
            }
        }
        return true;
    }
    boolean line(float x,float y,float z,float tx,float ty,float tz){
        float dx=tx-x,dy=ty-y,dz=tz-z,d=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        return d<.08f||wallDistance(x,y,z,dx/d,dy/d,dz/d,d)>=d-.07f;
    }
    float wallDistance(float x,float y,float z,float dx,float dy,float dz,float max){
        for(float t=.10f;t<max;t+=.065f){
            float yy=y+dy*t;
            if(yy<=0||yy>=CEILING)return t;
            char tile=map.tile((int)Math.floor(x+dx*t),(int)Math.floor(z+dz*t));
            if(tile=='#'||(tile=='o'&&yy<COVER))return t;
        }
        return max;
    }
    static float actorHit(float x,float y,float z,float dx,float dy,float dz,Actor a,float localY,float radius){
        float scale=PlayerMotion.heightScale(a.stanceBlend);
        if(scale==1f)return sphere(x,y-a.feet,z,dx,dy,dz,a.x,localY,a.z,radius);
        // Flatten only the vertical axis of the same three hit volumes. Horizontal width is unchanged.
        float vertical=dy/scale;
        float inverse=1f/(float)Math.sqrt(dx*dx+vertical*vertical+dz*dz);
        float hit=sphere(x,(y-a.feet)/scale,z,dx*inverse,vertical*inverse,dz*inverse,a.x,localY,a.z,radius);
        return hit<0?hit:hit*inverse;
    }
    private static float sphere(float x,float y,float z,float dx,float dy,float dz,float tx,float ty,float tz,float radius){
        float ax=tx-x,ay=ty-y,az=tz-z, b=dx*ax+dy*ay+dz*az;
        float q=radius*radius-(ax*ax+ay*ay+az*az-b*b);
        if(q<0||b<=0)return -1;
        return Math.max(0,b-(float)Math.sqrt(q));
    }
    static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
    static float wrap(float x){return ((x%360)+360)%360;}
    static float angle(float x,float z){return wrap((float)Math.toDegrees(Math.atan2(x,z)));}
    static float sin(float d){return (float)Math.sin(d*RAD);}
    static float cos(float d){return (float)Math.cos(d*RAD);}
}

