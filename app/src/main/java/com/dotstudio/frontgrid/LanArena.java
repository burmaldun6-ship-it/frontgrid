package com.dotstudio.frontgrid;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Match boundary. Only commands enter the host; nobody can submit a position, a hit, a clock
 * or a score. A snapshot owns its records and serialization never shares mutable world data.
 * Coordinates are the renderer’s native X/Z tile plane, Y feet height, angles in degrees.
 */
public final class LanArena {
    public static final int FIRE=1, RELOAD=2, AIM=4, JUMP=8, CROUCH=16, USE=32, SMOKE=64, PULSE=128;
    public static final int MAX_PLAYERS=4, MAX_EFFECTS=MAX_PLAYERS*2;
    private static final int SNAP_SCHEMA=1;
    private final LanSimWorld world;

    public LanArena(int map,int mode,int capture,List<Seat> seats){
        this(map,mode,capture,seats,System.nanoTime());
    }
    // A repeatable seed is useful for independent loopback/replay tests; peers never choose it.
    LanArena(int map,int mode,int capture,List<Seat> seats,long seed){
        world=new LanSimWorld(map,mode,capture,seats,seed);
    }
    public synchronized void step(float dt){world.step(dt);}
    public synchronized void input(int id,Input in){world.input(id,in);}
    public synchronized void disconnected(int id){world.disconnected(id);}
    public synchronized Snap snapshot(){return new Snap(world);}

    public static final class Seat {
        public final int id,team;
        public final String name;
        public Seat(int id,String name,int team){
            if(id<0||id>65535||team<0||team>1)throw new IllegalArgumentException("Invalid human seat");
            this.id=id;this.team=team;
            String cleaned=cleanName(name);
            this.name=cleaned.length()==0?"Игрок "+id:cleaned;
        }
    }

    /** Continuous movement/aim/use; rising edges survive down+up arriving within one host tick. */
    public static final class Input {
        public final int seq,buttons,slot,skin;
        public final float strafe,forward,yaw,pitch;
        public Input(int seq,float strafe,float forward,float yaw,float pitch,int buttons,int slot){
            this(seq,strafe,forward,yaw,pitch,buttons,slot,0);
        }
        public Input(int seq,float strafe,float forward,float yaw,float pitch,int buttons,int slot,int skin){
            if(!finite(strafe)||!finite(forward)||!finite(yaw)||!finite(pitch))
                throw new IllegalArgumentException("Non-finite controls");
            this.seq=seq;this.strafe=clamp(strafe,-1,1);this.forward=clamp(forward,-1,1);
            this.yaw=Simulation.wrap(yaw);this.pitch=clamp(pitch,-72,72);this.buttons=buttons&255;
            this.slot=slot>=0&&slot<Arsenal.ALL.length?slot:-1;this.skin=skin==1?1:0;
        }
        public void write(DataOutput out)throws IOException{
            out.writeInt(seq);out.writeFloat(strafe);out.writeFloat(forward);
            out.writeFloat(yaw);out.writeFloat(pitch);out.writeByte(buttons);out.writeByte(slot);out.writeByte(skin);
        }
        public static Input read(DataInput in)throws IOException{
            int seq=in.readInt();float side=number(in,-1,1),front=number(in,-1,1);
            float yaw=number(in,0,360),pitch=number(in,-72,72);
            int buttons=in.readUnsignedByte(),slot=bound(in.readByte(),-1,Arsenal.ALL.length-1);
            int skin=bound(in.readUnsignedByte(),0,1);
            return new Input(seq,side,front,yaw,pitch,buttons,slot,skin);
        }
    }

    public static final class Actor {
        public final int id,team,hp,kills,deaths,damage,ammo,reserve,slot,skin,pulseStock,smokeStock;
        public final int shotSeq,stepSeq,hitSeq,reloadSeq;
        public final String name;
        public final boolean alive,connected,crouch,aim,shotHit;
        public final float x,y,z,yaw,pitch,stance,flash,reloadTime,walkBlend,hurt,aimBlend;
        public final float reticleX,reticleY,cone,recoilYaw,recoilPitch,shotEndX,shotEndY,shotEndZ,travel;

        Actor(LanSimWorld.Player p){
            Simulation.Actor b=p.body;
            id=p.seat.id;team=p.seat.team;name=p.seat.name;hp=b.hp;
            connected=p.connected;alive=connected&&hp>0;crouch=b.crouched;aim=p.aim;shotHit=p.shotHit;
            kills=p.kills;deaths=p.deaths;damage=p.damage;ammo=p.ammo;reserve=p.reserve;slot=p.slot;skin=p.skin;
            pulseStock=p.pulseStock;smokeStock=p.smokeStock;
            shotSeq=p.shotSeq;stepSeq=p.stepSeq;hitSeq=p.hitSeq;reloadSeq=p.reloadSeq;
            x=b.x;y=b.feet;z=b.z;yaw=b.yaw;pitch=b.pitch;stance=b.stanceBlend;flash=p.flash;
            reloadTime=p.reloadTime;walkBlend=b.walkBlend;hurt=b.hurt;aimBlend=p.accuracy.focus();
            reticleY=cone=p.accuracy.cone(p.gun,p.aim);reticleX=reticleY+AimTuning.maxFan(p.gun,p.aim);
            recoilYaw=p.kickH;recoilPitch=p.kickV;shotEndX=p.endX;shotEndY=p.endY;shotEndZ=p.endZ;travel=b.travel;
        }
        private Actor(DataInput in,MapData map)throws IOException{
            id=in.readUnsignedShort();team=bound(in.readUnsignedByte(),0,1);name=readText(in,128);
            if(name.length()==0||!cleanName(name).equals(name))throw new IOException("Invalid player name");
            int flags=bound(in.readUnsignedByte(),0,15);
            connected=(flags&1)!=0;crouch=(flags&2)!=0;aim=(flags&4)!=0;shotHit=(flags&8)!=0;
            hp=bound(in.readUnsignedByte(),0,100);alive=hp>0;
            if(!connected&&alive)throw new IOException("Invalid departed player");
            kills=counter(in);deaths=counter(in);damage=counter(in);
            slot=bound(in.readUnsignedByte(),0,Arsenal.ALL.length-1);
            skin=bound(in.readUnsignedByte(),0,Arsenal.ALL[slot].skins.length-1);
            ammo=bound(in.readUnsignedShort(),0,Arsenal.ALL[slot].mag);
            reserve=bound(in.readUnsignedShort(),0,Arsenal.ALL[slot].reserve);
            pulseStock=bound(in.readUnsignedByte(),0,1);smokeStock=bound(in.readUnsignedByte(),0,1);
            shotSeq=counter(in);stepSeq=counter(in);hitSeq=counter(in);reloadSeq=counter(in);
            x=number(in,0,map.width);y=number(in,0,Simulation.CEILING);z=number(in,0,map.height);
            yaw=number(in,0,360);pitch=number(in,-72,72);stance=number(in,0,1);
            flash=number(in,0,.2f);reloadTime=number(in,0,Arsenal.ALL[slot].reload+.001f);
            walkBlend=number(in,0,1);hurt=number(in,0,1);aimBlend=number(in,0,1);
            reticleX=number(in,0,1);reticleY=cone=number(in,0,1);
            recoilYaw=number(in,-6,6);recoilPitch=number(in,0,15);shotEndX=number(in,0,map.width);
            shotEndY=number(in,0,Simulation.CEILING);shotEndZ=number(in,0,map.height);
            travel=number(in,0,Float.MAX_VALUE);
        }
        private void write(DataOutput out)throws IOException{
            out.writeShort(id);out.writeByte(team);writeText(out,name);
            out.writeByte((connected?1:0)|(crouch?2:0)|(aim?4:0)|(shotHit?8:0));out.writeByte(hp);
            out.writeInt(kills);out.writeInt(deaths);out.writeInt(damage);out.writeByte(slot);out.writeByte(skin);
            out.writeShort(ammo);out.writeShort(reserve);out.writeByte(pulseStock);out.writeByte(smokeStock);
            out.writeInt(shotSeq);out.writeInt(stepSeq);out.writeInt(hitSeq);out.writeInt(reloadSeq);
            out.writeFloat(x);out.writeFloat(y);out.writeFloat(z);out.writeFloat(yaw);out.writeFloat(pitch);
            out.writeFloat(stance);out.writeFloat(flash);out.writeFloat(reloadTime);out.writeFloat(walkBlend);
            out.writeFloat(hurt);out.writeFloat(aimBlend);out.writeFloat(reticleX);out.writeFloat(reticleY);
            out.writeFloat(recoilYaw);out.writeFloat(recoilPitch);out.writeFloat(shotEndX);
            out.writeFloat(shotEndY);out.writeFloat(shotEndZ);out.writeFloat(travel);
        }
    }

    /** A local resource ID and transform; no meshes or user-supplied assets go over the wire. */
    public static final class Effect {
        public final int id,kind,team,owner;
        public final float x,y,z,radius,life,maxLife;
        Effect(LanSimWorld.Fx source){
            id=source.id;kind=source.kind;team=source.owner.seat.team;owner=source.owner.seat.id;
            x=source.x;y=source.y;z=source.z;radius=source.radius;life=source.life;maxLife=source.maxLife;
        }
        private Effect(DataInput in,MapData map)throws IOException{
            id=bound(in.readInt(),1,Integer.MAX_VALUE);kind=bound(in.readUnsignedByte(),0,3);
            team=bound(in.readUnsignedByte(),0,1);owner=in.readUnsignedShort();
            x=number(in,0,map.width);y=number(in,0,Simulation.CEILING);z=number(in,0,map.height);
            radius=number(in,0,3);maxLife=number(in,0,9);life=number(in,0,maxLife);
        }
        private void write(DataOutput out)throws IOException{
            out.writeInt(id);out.writeByte(kind);out.writeByte(team);out.writeShort(owner);
            out.writeFloat(x);out.writeFloat(y);out.writeFloat(z);out.writeFloat(radius);
            out.writeFloat(maxLife);out.writeFloat(life);
        }
    }

    /**
     * Records are final value objects. The array fields are detached compatibility views for
     * GL; mutation of the views cannot affect wire bytes, lookup, the match or any other frame.
     * Prefer actorAt()/effectAt() and the counts when passing a Snap across subsystem boundaries.
     */
    public static final class Snap {
        public final int mapIndex,mode,round,phase,redScore,blueScore,winner,attacker,worker,flagSide,captureSeconds,tick,deviceState;
        public final boolean finished,planted,contested;
        public final float roundTime,flagBalance,flagRed,flagBlue,flagHeight,deviceTime,useProgress;
        public final String reason;
        public final Actor[] actors; public final Effect[] effects;
        private final Actor[] entries;private final Effect[] visuals;

        private Snap(LanSimWorld w){
            mapIndex=w.mapIndex;mode=w.mode;round=w.round;phase=w.phase;
            redScore=w.redScore;blueScore=w.blueScore;winner=w.winner;attacker=(round-1)&1;
            worker=w.worker;flagSide=w.flagSide;captureSeconds=w.capture;tick=w.tick;deviceState=w.deviceState;
            finished=w.finished;planted=deviceState==ArcadeDevice.ACTIVE;contested=w.contested;
            roundTime=(float)w.clock;flagRed=w.flagRed;flagBlue=w.flagBlue;flagBalance=flagRed-flagBlue;flagHeight=w.flagHeight;
            deviceTime=(float)w.deviceTime;useProgress=w.useProgress();reason=w.reason;
            entries=new Actor[w.people.length];for(int i=0;i<entries.length;i++)entries[i]=new Actor(w.people[i]);
            visuals=new Effect[w.fx.size()];for(int i=0;i<visuals.length;i++)visuals[i]=new Effect(w.fx.get(i));
            actors=entries.clone();effects=visuals.clone();
        }
        private Snap(DataInput in)throws IOException{
            if(in.readUnsignedByte()!=SNAP_SCHEMA)throw new IOException("Incompatible match snapshot");
            mapIndex=bound(in.readUnsignedByte(),0,MapData.ALL.length-1);MapData map=MapData.ALL[mapIndex];
            mode=bound(in.readUnsignedByte(),0,2);captureSeconds=bound(in.readUnsignedByte(),MatchMode.MIN_FLAG_SECONDS,MatchMode.MAX_FLAG_SECONDS);
            tick=counter(in);round=bound(in.readInt(),1,Integer.MAX_VALUE);
            phase=bound(in.readUnsignedByte(),0,2);redScore=bound(in.readUnsignedByte(),0,Simulation.FIRST_TO);
            blueScore=bound(in.readUnsignedByte(),0,Simulation.FIRST_TO);winner=bound(in.readByte(),-1,1);
            int flags=bound(in.readUnsignedByte(),0,3);finished=(flags&1)!=0;contested=(flags&2)!=0;
            flagSide=bound(in.readByte(),-1,1);deviceState=bound(in.readUnsignedByte(),0,3);
            planted=deviceState==ArcadeDevice.ACTIVE;attacker=(round-1)&1;worker=bound(in.readInt(),-1,65535);
            if(finished&&phase!=Simulation.RESULT||phase!=Simulation.RESULT&&winner!=-1
                ||mode!=MatchMode.DEVICE&&(deviceState!=ArcadeDevice.READY||worker!=-1))
                throw new IOException("Inconsistent match phase");
            roundTime=number(in,0,Float.MAX_VALUE);flagRed=number(in,0,1);flagBlue=number(in,0,1);
            flagBalance=flagRed-flagBlue;flagHeight=number(in,0,1);
            deviceTime=number(in,0,(float)ArcadeDevice.SIGNAL_SECONDS);useProgress=number(in,0,1);
            reason=readText(in,192);
            int n=bound(in.readUnsignedByte(),2,MAX_PLAYERS),mask=0;
            entries=new Actor[n];
            for(int i=0;i<n;i++){
                Actor a=new Actor(in,map);mask|=1<<a.team;
                for(int j=0;j<i;j++)if(entries[j].id==a.id)throw new IOException("Duplicate player ID");
                entries[i]=a;
            }
            if(mask!=3||worker>=0&&actor(worker)==null)throw new IOException("Invalid match roster");
            visuals=new Effect[bound(in.readUnsignedByte(),0,MAX_EFFECTS)];
            for(int i=0;i<visuals.length;i++){
                Effect e=new Effect(in,map);Actor owner=actor(e.owner);
                if(owner==null||owner.team!=e.team)throw new IOException("Invalid effect owner");
                for(int j=0;j<i;j++)if(visuals[j].id==e.id)throw new IOException("Duplicate effect ID");
                visuals[i]=e;
            }
            actors=entries.clone();effects=visuals.clone();
        }
        public Actor actor(int id){for(Actor a:entries)if(a.id==id)return a;return null;}
        public Actor actorAt(int index){return entries[index];}
        public Effect effectAt(int index){return visuals[index];}
        public int actorCount(){return entries.length;}
        public int effectCount(){return visuals.length;}
        public void write(DataOutput out)throws IOException{
            out.writeByte(SNAP_SCHEMA);out.writeByte(mapIndex);out.writeByte(mode);out.writeByte(captureSeconds);
            out.writeInt(tick);out.writeInt(round);out.writeByte(phase);out.writeByte(redScore);out.writeByte(blueScore);
            out.writeByte(winner);out.writeByte((finished?1:0)|(contested?2:0));out.writeByte(flagSide);
            out.writeByte(deviceState);out.writeInt(worker);out.writeFloat(roundTime);
            out.writeFloat(flagRed);out.writeFloat(flagBlue);out.writeFloat(flagHeight);
            out.writeFloat(deviceTime);out.writeFloat(useProgress);writeText(out,reason);
            out.writeByte(entries.length);for(Actor a:entries)a.write(out);
            out.writeByte(visuals.length);for(Effect e:visuals)e.write(out);
        }
        public static Snap read(DataInput in)throws IOException{return new Snap(in);}
    }

    static boolean finite(float f){return !Float.isNaN(f)&&!Float.isInfinite(f);}
    static float clamp(float x,float lo,float hi){return Math.max(lo,Math.min(x,hi));}
    private static float number(DataInput in,float lo,float hi)throws IOException{
        float v=in.readFloat();if(!finite(v)||v<lo||v>hi)throw new IOException("Out-of-range match number");return v;
    }
    private static int counter(DataInput in)throws IOException{return bound(in.readInt(),0,Integer.MAX_VALUE);}
    private static int bound(int n,int lo,int hi)throws IOException{
        if(n<lo||n>hi)throw new IOException("Out-of-range match value");return n;
    }
    private static void writeText(DataOutput out,String s)throws IOException{
        byte[] b=s.getBytes(StandardCharsets.UTF_8);if(b.length>192)throw new IOException("Match string too long");
        out.writeByte(b.length);out.write(b);
    }
    private static String readText(DataInput in,int max)throws IOException{
        byte[] bytes=new byte[bound(in.readUnsignedByte(),0,max)];in.readFully(bytes);
        try{
            String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
            for(int i=0;i<text.length();){int c=text.codePointAt(i);i+=Character.charCount(c);
                if(badText(c))throw new IOException("Invalid match text");}
            return text;
        }catch(CharacterCodingException e){throw new IOException("Invalid match UTF-8",e);}
    }
    private static boolean badText(int c){
        return Character.isISOControl(c)||Character.getType(c)==Character.FORMAT||
            Character.getType(c)==Character.LINE_SEPARATOR||Character.getType(c)==Character.PARAGRAPH_SEPARATOR||
            c>=0xd800&&c<=0xdfff;
    }
    private static String cleanName(String name){
        if(name==null)return "";
        StringBuilder b=new StringBuilder();int added=0;
        for(int i=0;i<name.length()&&added<32;){
            int c=name.codePointAt(i);i+=Character.charCount(c);
            if(!badText(c)){b.appendCodePoint(c);added++;}
        }
        return b.toString().trim();
    }
}
