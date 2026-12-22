package com.dotstudio.frontgrid;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Seeded integration checks through only the public host command/snapshot API. Players travel
 * from the map's real deployment points. No state injection, teleports, bots or damage fixtures.
 */
public final class ArenaMatchTest {
    private static final float DT=1f/30;
    private static final int R=7,B=31,R2=230,B2=65535;
    private static int cases;
    private static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);}
    private static void near(float v,float expect,float eps,String msg){ok(Math.abs(v-expect)<=eps,msg+" got "+v+" expected "+expect);}
    private static void passed(String msg){System.out.println("OK "+(++cases)+": "+msg);}
    private static final class Driver {
        final LanArena arena; final MapData map;final int[] seq=new int[65536];
        Driver(int mapIndex,int mode,int capture,boolean four){
            this.map=MapData.ALL[mapIndex];
            List<LanArena.Seat> seats=new ArrayList<>(Arrays.asList(
                new LanArena.Seat(R,"Алиса",0),new LanArena.Seat(B,"Борис",1)));
            if(four){seats.add(new LanArena.Seat(R2,"♟ Лев",0));seats.add(new LanArena.Seat(B2,"Луна ☾",1));}
            arena=new LanArena(mapIndex,mode,capture,seats,270116);
        }
        LanArena.Snap snap(){return arena.snapshot();}
        LanArena.Actor a(int id){return snap().actor(id);}
        void input(int id,float s,float f,float yaw,float pitch,int mask,int slot,int skin){
            arena.input(id,new LanArena.Input(++seq[id],s,f,yaw,pitch,mask,slot,skin));
        }
        void leaveInput(int id){LanArena.Actor b=a(id);input(id,0,0,b.yaw,b.pitch,0,-1,0);}
        void hold(int id,float s,float f,float yaw,float pitch,int mask,int count){
            for(int i=0;i<count;i++){input(id,s,f,yaw,pitch,mask,-1,0);arena.step(DT);}
        }
        void jumpToPhase(int phase,int limit){
            for(int i=0;i<limit&&snap().phase!=phase;i++)arena.step(DT);
            ok(snap().phase==phase,"phase "+phase+" at round "+snap().round);
        }
        void activate(){jumpToPhase(Simulation.ACTIVE,400);}
        void nextActive(){jumpToPhase(Simulation.COUNTDOWN,110);activate();}
        void idle(int ticks){for(int i=0;i<ticks;i++)arena.step(DT);}
        void walk(int id,int tx,int tz){
            LanArena.Snap frame=snap();LanArena.Actor p=frame.actor(id);
            ok(p.alive&&frame.phase==Simulation.ACTIVE,"walker alive and active");
            ok(!map.solid(tx,tz),"walkable goal "+tx+","+tz);
            int start=(int)p.z*map.width+(int)p.x,end=tz*map.width+tx,n=map.width*map.height;
            int[] prev=new int[n],queue=new int[n];Arrays.fill(prev,-1);int h=0,t=0;
            prev[start]=start;queue[t++]=start;
            while(h<t&&prev[end]<0){
                int v=queue[h++],xx=v%map.width,zz=v/map.width;
                for(int d=0;d<4;d++){
                    int x=xx+(d==0?1:d==1?-1:0),z=zz+(d==2?1:d==3?-1:0);
                    if(map.solid(x,z))continue;
                    boolean occupied=false;
                    for(LanArena.Actor a:frame.actors)if(a.id!=id&&a.alive&&(int)a.x==x&&(int)a.z==z)occupied=true;
                    int u=z*map.width+x;if(occupied||prev[u]>=0)continue;
                    prev[u]=v;queue[t++]=u;
                }
            }
            ok(prev[end]>=0,"route to "+tx+","+tz);int len=1;
            for(int v=end;v!=start;v=prev[v])len++;
            int[] path=new int[len];int k=len;
            for(int v=end;;v=prev[v]){path[--k]=v;if(v==start)break;}
            for(int j=0;j<len;j++){
                float x=path[j]%map.width+.5f,z=path[j]/map.width+.5f;
                boolean reached=false;
                for(int i=0;i<50;i++){
                    p=a(id);float dx=x-p.x,dz=z-p.z,dist=(float)Math.hypot(dx,dz);
                    if(dist<.055f){reached=true;break;}
                    ok(snap().phase==Simulation.ACTIVE,"round changed during path");
                    float speed=Math.min(1,dist/(3.35f*DT));
                    input(id,0,speed,Simulation.angle(dx,dz),0,0,-1,0);arena.step(DT);
                }
                ok(reached,"blocked walker "+id+" at "+a(id).x+","+a(id).z+" seeking "+x+","+z);
            }
            leaveInput(id);
        }
        void aimAt(int source,int target,int bits){
            LanArena.Actor a=a(source),b=a(target);
            float dx=b.x-a.x,dz=b.z-a.z;
            float eye=a.y+Simulation.EYE*PlayerMotion.heightScale(a.stance);
            float center=b.y+1.10f*PlayerMotion.heightScale(b.stance);
            float pitch=(float)Math.toDegrees(Math.atan2(center-eye,Math.hypot(dx,dz)));
            input(source,0,0,Simulation.angle(dx,dz)-a.recoilYaw,pitch-a.recoilPitch,bits,-1,0);
        }
        void shoot(int source,int target,int limit){
            for(int i=0;i<limit&&a(target).alive&&snap().phase==Simulation.ACTIVE;i++){
                aimAt(source,target,LanArena.FIRE|LanArena.AIM);arena.step(DT);
            }
            leaveInput(source);
        }
    }

    private static byte[] bytes(LanArena.Snap s)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();s.write(new DataOutputStream(b));return b.toByteArray();
    }
    private static byte[] bytes(LanArena.Input s)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();s.write(new DataOutputStream(b));return b.toByteArray();
    }
    private static LanArena.Snap read(byte[] b)throws IOException{return LanArena.Snap.read(new DataInputStream(new ByteArrayInputStream(b)));}
    private static void roundTrip(LanArena.Snap s)throws IOException{
        byte[] b=bytes(s);LanArena.Snap peer=read(b);
        ok(Arrays.equals(bytes(peer),b),"snapshot lossless round trip");
        ok(peer.finished==s.finished&&peer.actorCount()==s.actorCount()&&peer.effectCount()==s.effectCount(),"snapshot semantics");
    }
    private static void mapsAndCodec()throws Exception{
        for(int m=0;m<MapData.ALL.length;m++)for(int mode=0;mode<3;mode++){
            Driver w=new Driver(m,mode,12,true);LanArena.Snap s=w.snap();
            ok(s.mapIndex==m&&s.mode==mode&&s.captureSeconds==12&&s.phase==0&&s.round==1,"rules");
            ok(s.actors.length==4&&s.effects.length==0&&!s.finished&&s.winner==-1,"no bot seats");
            for(LanArena.Actor a:s.actors){
                ok(a.hp==100&&a.alive&&a.connected&&a.deaths==0&&a.kills==0&&a.damage==0,"initial stats");
                ok(w.map.tile((int)a.x,(int)a.z)==(a.team==0?'A':'B'),"team spawn");
            }
            roundTrip(s);
        }
        Driver w=new Driver(0,1,18,true);LanArena.Snap s=w.snap();byte[] valid=bytes(s);
        s.actors[0]=null;roundTrip(s);ok(s.actor(R)!=null&&s.actorAt(0)!=null,"actor view isolated");
        for(int cut=0;cut<valid.length;cut++){
            boolean refused=false;try{read(Arrays.copyOf(valid,cut));}catch(IOException e){refused=true;}
            ok(refused,"truncated frame length "+cut);
        }
        byte[] wrong=valid.clone();wrong[1]=100;
        try{read(wrong);throw new AssertionError("map out of bounds");}catch(IOException expected){}
        LanArena.Input command=new LanArena.Input(123,5,-2,-90,100,513,2,1);
        byte[] input=bytes(command);ok(input.length==23,"bounded input size");
        LanArena.Input got=LanArena.Input.read(new DataInputStream(new ByteArrayInputStream(input)));
        ok(got.seq==123&&got.strafe==1&&got.forward==-1&&got.yaw==270&&got.pitch==72&&got.buttons==1&&got.skin==1,"canonical input");
        for(int at:new int[]{4,8,12,16}){
            byte[] x=input.clone();ByteBuffer.wrap(x).putFloat(at,Float.NaN);
            try{LanArena.Input.read(new DataInputStream(new ByteArrayInputStream(x)));throw new AssertionError("NaN accepted");}catch(IOException expected){}
        }
        passed("15 map/mode combinations, human-only roster, isolated snapshots, 23-byte intent codec, bounded invalid inputs");
    }
    private static void motionAndLoadouts()throws Exception{
        Driver w=new Driver(0,1,18,false);
        for(int s=0;s<Arsenal.ALL.length;s++){
            w.input(R,0,1,90,0,LanArena.FIRE,s,1);w.arena.step(.01f);
            LanArena.Actor p=w.a(R);ok(p.slot==s&&p.skin==1&&p.ammo==Arsenal.ALL[s].mag&&p.shotSeq==0,"prep slot "+s);
        }
        w.input(R,0,0,90,0,0,2,0);w.activate();
        LanArena.Actor start=w.a(R);w.hold(R,0,1,270,0,0,120);LanArena.Actor west=w.a(R);
        ok(start.x-west.x>2&&west.x>=1.20f&&!w.map.solid((int)west.x,(int)west.z),"boundary stops capsule");
        w.input(R,0,1,90,0,0,4,0);w.arena.step(DT);float x=w.a(R).x;
        w.arena.input(R,new LanArena.Input(w.seq[R]-1,0,1,270,0,0,7));
        w.idle(65);float idle=w.a(R).x;w.idle(60);near(w.a(R).x,idle,.001f,"lost stream comes to a stop");
        ok(idle>x&&idle-x<2.1f&&w.a(R).slot==2,"stale sequence/active loadout ignored");
        w.input(R,0,0,90,0,LanArena.JUMP|LanArena.CROUCH,-1,0);w.leaveInput(R);w.arena.step(DT);
        ok(w.a(R).crouch&&w.a(R).y>0,"sub-tick press/release retained");
        w.idle(40);near(w.a(R).y,0,.001f,"landed");ok(w.a(R).crouch,"crouch is a toggle");
        w.hold(R,0,0,90,0,LanArena.CROUCH,12);ok(!w.a(R).crouch,"only one toggle for a held button");
        w.leaveInput(R);w.arena.step(DT);
        w.input(R,0,0,90,0,LanArena.FIRE,-1,0);w.leaveInput(R);w.arena.step(DT);
        ok(w.a(R).shotSeq==1,"short fire tap not lost");w.idle(8);
        w.input(R,0,0,90,0,LanArena.RELOAD,-1,0);w.leaveInput(R);w.arena.step(DT);
        ok(w.a(R).reloadTime>1,"short reload tap retained");
        w.input(R,0,0,90,0,LanArena.FIRE,-1,0);w.leaveInput(R);w.arena.step(DT);
        ok(w.a(R).reloadTime==0&&w.a(R).ammo==Arsenal.ALL[2].mag-2&&w.a(R).shotSeq==2,"partial refill cancelled by shot");
        int before=w.a(R).shotSeq;
        for(int i=0;i<500;i++){w.input(R,0,0,90,0,LanArena.FIRE,-1,0);w.leaveInput(R);}
        w.arena.step(DT);ok(w.a(R).shotSeq<=before+1,"one host cooldown, even with repeated controls");
        w.hold(R,0,0,270,0,LanArena.FIRE,185);
        ok(w.a(R).reserve<Arsenal.ALL[2].reserve||w.a(R).reloadTime>0,"empty mag triggers normal reload");
        roundTrip(w.snap());passed("all 48 actual loadouts and skin; walls, movement lease, input edges, crouch/jump, reload/cooldown");
    }
    private static void scoringAndEnd()throws Exception{
        Driver w=new Driver(0,1,18,false);w.activate();w.idle(3250);
        ok(w.snap().phase==1&&!w.snap().finished&&w.snap().roundTime>106,"elimination has no timer");
        for(int round=1;round<=Simulation.FIRST_TO;round++){
            if(round>1)w.nextActive();
            ok(w.snap().round==round&&w.a(R).kills==round-1&&w.a(B).deaths==round-1,"cumulative round scores");
            w.walk(R,23,18);w.walk(B,26,18);
            w.shoot(R,B,100);LanArena.Snap s=w.snap();
            ok(s.winner==0&&s.phase==2&&s.redScore==round&&s.blueScore==0,"elimination win");
            ok(s.actor(B).hp==0&&!s.actor(B).alive&&s.actor(B).deaths==round,"downed once");
            ok(s.actor(R).damage==100*round&&s.actor(R).kills==round&&s.actor(B).damage==0,"actual HP only");
            roundTrip(s);
        }
        LanArena.Snap finalFrame=w.snap();ok(finalFrame.finished,"match finishes at four");
        byte[] done=bytes(finalFrame);w.arena.disconnected(B);w.idle(200);
        ok(Arrays.equals(done,bytes(w.snap())),"final scoreboard stable");
        passed("full four-round elimination match from real spawns; 4 kills/400 actual HP/4 deaths, frozen team result");
    }
    private static void blockersAndDeparture()throws Exception{
        Driver w=new Driver(0,1,18,true);w.activate();
        w.walk(R,16,20);w.walk(B,18,20);ok(w.map.solid(17,20),"wall fixture");
        w.shoot(R,B,35);ok(w.a(R).shotSeq>1&&w.a(R).damage==0&&w.a(B).hp==100,"wall occludes shots");
        w.walk(R,23,18);w.walk(R2,24,18);w.shoot(R,R2,32);
        ok(w.a(R2).hp==100&&w.a(R).damage==0&&w.a(R).kills==0,"no friendly damage or score");
        w.arena.disconnected(B);LanArena.Actor departed=w.a(B);
        ok(!departed.connected&&!departed.alive&&departed.deaths==0&&!w.snap().finished,"leave is not death");
        w.input(B,0,1,90,0,LanArena.FIRE,-1,0);w.idle(12);near(w.a(B).x,departed.x,0,"no ghost player");
        w.arena.disconnected(B2);LanArena.Snap s=w.snap();
        ok(s.finished&&s.winner==0&&s.redScore==0&&s.blueScore==0&&s.reason.contains("покинули"),"no invented round win");
        ok(s.actors.length==4&&s.actor(B2).deaths==0&&s.actor(B).damage==0,"all final rows retained");roundTrip(s);
        passed("walls and teammates intercept, departed rows retained, clean immediate match forfeit");
    }
    private static void flag()throws Exception{
        Driver w=new Driver(0,0,8,false);w.activate();
        w.walk(B,29,18);w.walk(R,24,18);
        w.idle(25);float red=w.snap().flagRed;ok(red>0&&red<1,"red holds flag");
        w.walk(B,26,18);ok(w.snap().contested,"flag contested");
        float a=w.snap().flagRed,b=w.snap().flagBlue;w.idle(50);
        near(w.snap().flagRed,a,.000001f,"red frozen when contested");near(w.snap().flagBlue,b,.000001f,"blue frozen when contested");
        roundTrip(w.snap());w.walk(B,29,18);
        float start=w.snap().flagRed;int n=0;
        while(w.snap().phase==1&&n<250){w.arena.step(DT);n++;}
        ok(w.snap().winner==0&&w.snap().reason.contains("Флаг")&&w.snap().flagHeight==1,"flag victory");
        near(n*DT,(1-start)*8,.045f,"actual configured capture time");
        w.nextActive();ok(w.snap().flagRed==0&&w.snap().flagBlue==0,"fresh flag each round");
        passed("contested flag freezes both sides; a real 8-second claim wins and the next round resets");
    }
    private static void device()throws Exception{
        Driver w=new Driver(0,2,18,false);w.activate();
        w.walk(B,26,18);w.walk(R,24,18);ok(w.snap().attacker==0,"first role");
        w.hold(R,0,0,90,0,LanArena.USE,71);
        ok(w.snap().worker==R&&w.snap().useProgress>.77f&&!w.snap().planted,"continuous plant");
        w.leaveInput(R);w.input(R,0,0,90,0,LanArena.USE,-1,0);w.arena.step(DT);
        ok(w.snap().useProgress<.02f,"even a sub-tick release interrupts hold");
        w.hold(R,0,0,90,0,LanArena.USE,89);w.leaveInput(R);
        ok(w.snap().planted&&w.snap().deviceTime>39.9f,"3 seconds places beacon");roundTrip(w.snap());
        w.hold(B,0,0,270,0,LanArena.USE,137);w.idle(32);
        ok(w.snap().planted&&w.snap().worker==-1&&w.snap().useProgress==0,"stale interaction cannot continue");
        w.hold(B,0,0,270,0,LanArena.USE,171);w.leaveInput(B);
        ok(w.snap().winner==1&&w.snap().reason.contains("отключён"),"defense wins after continuous 5.7s");
        w.nextActive();ok(w.snap().attacker==1,"roles alternate");
        w.walk(B,26,18);w.walk(R,24,18);
        while(w.snap().roundTime>3.18f)w.arena.step(DT);
        w.hold(B,0,0,270,0,LanArena.USE,90);w.leaveInput(B);
        ok(w.snap().planted&&w.snap().roundTime<.2f&&w.snap().deviceTime>39.9f,"full independent late clock");
        w.shoot(R,B,85);
        ok(w.snap().phase==1&&w.snap().planted&&w.a(B).deaths==1,"planted beacon survives attacker's elimination");
        w.jumpToPhase(Simulation.RESULT,1250);
        ok(w.snap().winner==1&&w.snap().reason.contains("сигнал")&&w.snap().deviceTime==0,"signal wins in overtime");
        roundTrip(w.snap());passed("beacon plant, interrupted use/lease, 5.7s defense, alternating role and full 40s post-plant overtime");
    }
    private static void utilities()throws Exception{
        Driver w=new Driver(0,1,18,true);w.activate();
        w.walk(B,24,18);w.walk(R,23,18);w.walk(R2,25,18);
        w.input(R,0,0,90,-72,LanArena.PULSE,-1,0);w.input(R2,0,0,270,-72,LanArena.PULSE,-1,0);
        w.arena.step(DT);w.leaveInput(R);w.leaveInput(R2);ok(w.snap().effects.length==2,"two replicated pods");
        for(int i=0;i<50;i++){roundTrip(w.snap());w.arena.step(DT);}
        ok(w.a(B).hp==0&&w.a(B).deaths==1&&w.a(R).damage+w.a(R2).damage==100,"pulse awards only real enemy HP");
        ok(w.a(R).kills+w.a(R2).kills==1&&w.a(R).hp==100&&w.a(R2).hp==100,"one elimination, no friendly HP");
        int prior=w.snap().effects.length;w.hold(R,0,0,90,-72,LanArena.PULSE,1);
        ok(w.a(R).pulseStock==0&&w.snap().effects.length<=prior,"no free extra pod");
        w.hold(B2,0,0,270,72,LanArena.SMOKE,1);w.leaveInput(B2);
        for(int i=0;i<58;i++){roundTrip(w.snap());w.arena.step(DT);}
        boolean cloud=false;for(LanArena.Effect e:w.snap().effects)cloud|=e.kind==ArenaSystems.CLOUD&&e.owner==B2;
        ok(cloud&&w.a(B2).smokeStock==0&&w.a(B2).damage==0,"actual harmless smoke effect");roundTrip(w.snap());
        passed("hosted pulse and smoke effects, credited capped area damage, unchanged friendly HP and limited stock");
    }
    private static void simultaneousAndSettings()throws Exception{
        Driver w=new Driver(0,1,18,false);
        int slot=Arsenal.indexOf("awp");
        ok(slot>=0,"one-shot arcade catalog fixture");
        w.input(R,0,0,90,0,0,slot,1);w.input(B,0,0,270,0,0,slot,0);w.activate();
        w.walk(R,23,18);w.walk(B,25,18);
        for(int i=0;i<30;i++){w.aimAt(R,B,LanArena.AIM);w.aimAt(B,R,LanArena.AIM);w.arena.step(DT);}
        w.aimAt(R,B,LanArena.FIRE|LanArena.AIM);w.aimAt(B,R,LanArena.FIRE|LanArena.AIM);w.arena.step(DT);
        LanArena.Snap s=w.snap();ok(s.phase==2&&s.winner==-1&&s.redScore==0&&s.blueScore==0,"simultaneous wipe draws");
        for(LanArena.Actor a:s.actors)ok(a.deaths==1&&a.kills==1&&a.damage==100&&!a.alive,"both real hits credited");
        roundTrip(s);
        Driver d=new Driver(3,2,45,false);int before=d.snap().tick;d.arena.disconnected(B);
        ok(d.snap().tick>before&&d.snap().finished&&d.snap().phase==2&&d.snap().redScore==0,"leave during prep publishes a fresh final");
        List<LanArena.Seat> duplicate=Arrays.asList(new LanArena.Seat(1,"A",0),new LanArena.Seat(1,"B",1));
        try{new LanArena(0,1,18,duplicate);throw new AssertionError("duplicate IDs");}catch(IllegalArgumentException expected){}
        List<LanArena.Seat> oneTeam=Arrays.asList(new LanArena.Seat(1,"A",0),new LanArena.Seat(2,"B",0));
        try{new LanArena(0,1,18,oneTeam);throw new AssertionError("empty team");}catch(IllegalArgumentException expected){}
        Driver timer=new Driver(1,2,18,false);timer.activate();timer.jumpToPhase(Simulation.RESULT,3300);
        ok(timer.snap().winner==1&&timer.snap().deviceState==ArcadeDevice.READY,"unplaced beacon regulation");
        Driver draw=new Driver(2,0,18,false);draw.activate();draw.jumpToPhase(Simulation.RESULT,3300);
        ok(draw.snap().winner==-1&&draw.snap().redScore==0&&draw.snap().blueScore==0,"tied flag regulation");
        passed("simultaneous legal hits draw fairly; distinct seat IDs, fresh forfeit and both regulation outcomes");
    }
    private static void allFlagMaps()throws Exception{
        for(int m=0;m<MapData.ALL.length;m++){
            int cap=8+m*6;
            Driver w=new Driver(m,0,cap,false);w.activate();
            w.walk(R,w.map.relayX,w.map.relayZ);
            w.jumpToPhase(Simulation.RESULT,(cap+10)*30);
            ok(w.snap().winner==0&&w.snap().flagRed==1&&w.snap().reason.contains("Флаг"),"real walk to flag on map "+m);
            roundTrip(w.snap());
        }
        passed("all five authored relay positions reached from spawn via human commands; varying capture times win");
    }
    public static void main(String[] args)throws Exception{
        mapsAndCodec();motionAndLoadouts();scoringAndEnd();blockersAndDeparture();flag();device();utilities();simultaneousAndSettings();allFlagMaps();
        System.out.println("PASS "+cases+" human LAN world scenarios");
    }
}
