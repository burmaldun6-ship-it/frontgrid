package com.dotstudio.frontgrid;

import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;

public final class SpatialAudioTest {
    private static final int RATE=24000,SLOT=2;
    private static final int SHOT=AudioEvents.SHOT,STEP=AudioEvents.STEP;
    private static final float EAR=Simulation.EYE*.95f;
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static final class Heard {
        final short[] pcm; final float l,r; final int tone,priority;
        Heard(int clip,int color,float l,float r,int p){
            this.pcm=Sfx.pcm(clip);this.l=l;this.r=r;this.tone=color;this.priority=p;
        }
    }
    private static final class Tape implements GameAudio.Sink {
        final ArrayList<Heard> events=new ArrayList<>();
        public void worldShot(int weapon,int tone,float l,float r,int p){
            float g=Sfx.worldReportLevel(weapon);
            events.add(new Heard(Sfx.worldReportClip(weapon,tone),tone,l*g,r*g,p));
        }
        public void worldStep(int v,int tone,float l,float r,int p){
            events.add(new Heard(Sfx.worldStepClip(v,tone),tone,l*Sfx.WORLD_STEP_LEVEL,r*Sfx.WORLD_STEP_LEVEL,p));
        }
    }
    private static void must(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void near(float a,float b){must(Math.abs(a-b)<.00001,"channels should mirror: "+a+" "+b);}
    private static Simulation scenario(){return scenario(MapData.ALL[0]);}
    private static Simulation scenario(MapData map){
        Simulation s=new Simulation(map,KIT,72,5,1,MatchMode.DEATHMATCH,18);
        s.phase=Simulation.ACTIVE;
        return s;
    }
    private static boolean open(Simulation s,float x,float z,float tx,float tz){
        return !s.map.solid((int)x,(int)z)&&!s.map.solid((int)tx,(int)tz)&&s.line(x,EAR,z,tx,.28f,tz);
    }
    private static float[] anchor(Simulation s,int kind){
        for(int z=2;z<s.map.height-2;z++)for(int x=2;x<s.map.width-2;x++){
            float a=x+.5f,b=z+.5f;
            if(kind==0&&open(s,a,b,a-4,b)&&open(s,a,b,a+4,b)&&open(s,a,b,a,b-5)&&open(s,a,b,a,b+5))
                return new float[]{a,b};
            if(kind==1&&!s.map.solid(x,z)&&!s.map.solid(x+4,z)&&!s.line(a,EAR,b,a+4,1.28f,b))
                return new float[]{a,b};
            if(kind==2&&open(s,a,b,a+13,b))return new float[]{a,b};
        }
        throw new AssertionError("map fixture "+kind);
    }
    private static Heard route(Simulation s,float[] a,float yaw,float dx,float dz,boolean step){
        GameAudio.Mix m=new GameAudio.Mix();Tape tape=new Tape();
        must(GameAudio.route(s,a[0],EAR,a[1],Simulation.sin(yaw),Simulation.cos(yaw),
            a[0]+dx,a[1]+dz,step,false,m),"expected audible source");
        if(step)tape.worldStep(0,m.tone,m.left,m.right,m.priority);
        else tape.worldShot(SLOT,m.tone,m.left,m.right,m.priority);
        return tape.events.get(0);
    }
    private static double[] measure(Heard e){
        double power=0,edge=0;
        for(int i=1;i<e.pcm.length;i++){
            int n=e.pcm[i],d=n-e.pcm[i-1];
            power+=(double)n*n;edge+=(double)d*d;
        }
        double rms=Math.sqrt(power/e.pcm.length)/32768;
        return new double[]{rms*e.l,rms*e.r,edge/power,rms*(e.l+e.r)*.5};
    }
    private static void le16(DataOutputStream out,int n)throws Exception{
        out.writeByte(n);out.writeByte(n>>>8);
    }
    private static void le32(DataOutputStream out,int n)throws Exception{le16(out,n);le16(out,n>>>16);}
    private static void wav(Path file,Heard[] events,boolean mono)throws Exception{
        int per=RATE*16/10,channels=mono?1:2,block=channels*2,bytes=per*events.length*block;
        try(DataOutputStream out=new DataOutputStream(Files.newOutputStream(file))){
            out.writeBytes("RIFF");le32(out,36+bytes);out.writeBytes("WAVEfmt ");le32(out,16);
            le16(out,1);le16(out,channels);le32(out,RATE);le32(out,RATE*block);le16(out,block);le16(out,16);
            out.writeBytes("data");le32(out,bytes);
            for(Heard e:events)for(int i=0;i<per;i++){
                short q=i<e.pcm.length?e.pcm[i]:0;
                if(mono)le16(out,Math.round(q*(e.l+e.r)*.5f));
                else {le16(out,Math.round(q*e.l));le16(out,Math.round(q*e.r));}
            }
        }
    }
    private static void patterns(Path proof)throws Exception{
        Simulation s=scenario();
        float[] a=anchor(s,0),wall=anchor(s,1),dist=anchor(s,2);
        Heard left=route(s,a,0,-4,0,false),right=route(s,a,0,4,0,false);
        Heard front=route(s,a,0,0,4,false),rear=route(s,a,0,0,-4,false);
        Heard turn=route(s,a,90,4,0,false),blocked=route(s,wall,0,4,0,false),far=route(s,dist,0,13,0,false);
        Heard stepL=route(s,a,0,-4,0,true),stepR=route(s,a,0,4,0,true),stepRear=route(s,a,0,0,-4,true);
        near(left.l,right.r);near(left.r,right.l);near(front.l,front.r);near(rear.l,rear.r);near(turn.l,front.l);near(turn.r,front.r);
        must(left.l>left.r*5&&right.r>right.l*5&&stepL.l>stepL.r*5&&stepR.r>stepR.l*5,"strong mirrored side cues");
        must(rear.tone==GameAudio.REAR&&stepRear.tone==GameAudio.REAR&&blocked.tone==GameAudio.WALL,"tone routes");
        double[] f=measure(front),b=measure(rear),o=measure(blocked),r=measure(right),d=measure(far);
        must(b[2]<f[2]*.55&&measure(stepRear)[2]<measure(stepR)[2]*.75,"rear color is distinct including mono");
        must(o[1]<r[1]*.45&&o[2]<r[2]*.65&&blocked.l/blocked.r>right.l/right.r,
            "wall occlusion lowers and narrows the source without swapping its side");
        must(d[1]<r[1]*.5&&d[1]>.005&&far.priority<right.priority,"near dominates distant of equal family");
        must(!GameAudio.route(s,a[0],EAR,a[1],0,1,a[0]+27,a[1],false,false,new GameAudio.Mix()),"shot hard range");
        must(!GameAudio.route(s,a[0],EAR,a[1],0,1,a[0]+13,a[1],true,false,new GameAudio.Mix()),"closer step range");
        near((float)measure(left)[3],(float)r[3]); // True mono cannot retain left/right.
        String[] cases={"shot-left","shot-front","shot-right","shot-rear","shot-wall-right","shot-far-right","step-left","step-right"};
        Heard[] cues={left,front,right,rear,blocked,far,stepL,stepR};
        StringBuilder csv=new StringBuilder("case,left_rms,right_rms,edge_ratio,mono_rms\n");
        for(int i=0;i<cues.length;i++){
            double[] v=measure(cues[i]);
            csv.append(String.format(Locale.ROOT,"%s,%.6f,%.6f,%.5f,%.6f%n",cases[i],v[0],v[1],v[2],v[3]));
        }
        System.out.print(csv);
        if(proof!=null){
            Files.createDirectories(proof);Files.writeString(proof.resolve("channel-levels.csv"),csv);
            wav(proof.resolve("directional-stereo.wav"),cues,false);wav(proof.resolve("directional-mono.wav"),cues,true);
        }
    }
    private static void pending(){
        Simulation s=scenario();float[] a=anchor(s,0);
        Simulation.Actor me=s.actors[0],ally=s.actors[1],enemy=s.actors[s.roster.mint];
        me.x=a[0];me.z=a[1];me.yaw=0;
        SpectatorCamera camera=new SpectatorCamera(s);camera.update(0);
        GameAudio audio=new GameAudio();Tape tape=new Tape();AudioEvents q=s.audioEvents;
        q.put(SHOT,enemy.id,SLOT,a[0]-4,a[1]);q.put(SHOT,enemy.id,SLOT,a[0]+4,a[1]);q.put(STEP,enemy.id,0,a[0],a[1]+4);
        audio.playPending(s,camera,true,tape);
        must(tape.events.size()==3&&q.size()==0,"independent shot and step events in one frame");
        must(tape.events.get(0).l>tape.events.get(0).r&&tape.events.get(1).r>tape.events.get(1).l,"don't collapse sides");
        q.put(SHOT,enemy.id,SLOT,a[0]+4,a[1]);audio.playPending(s,camera,false,tape);
        audio.playPending(s,camera,true,tape);
        must(tape.events.size()==3&&q.size()==0,"no backlog while muted");

        me.hp=0;ally.x=a[0];ally.z=a[1];ally.yaw=0;
        enemy.x=a[0];enemy.z=a[1]+5;
        camera.update(0);
        must(camera.shows(enemy),"visible observer target fixture");
        q.put(SHOT,enemy.id,SLOT,enemy.x,enemy.z);
        q.put(SHOT,enemy.id,SLOT,enemy.x,a[1]-5); // Previous origin not in watched ally sight.
        audio.playPending(s,camera,true,tape);
        must(tape.events.size()==4&&q.size()==0,"spectator hears authorized visible origin only");
        ArenaSystems.Effect smoke=new ArenaSystems.Effect(ArenaSystems.CLOUD,enemy.team,a[0],.115f,a[1]+2.5f,2.38f,8.35f);
        smoke.life-=2;s.arena.effects.add(smoke);
        must(!camera.shows(enemy),"observer cannot see through smoke");
        q.put(SHOT,enemy.id,SLOT,enemy.x,enemy.z);audio.playPending(s,camera,true,tape);
        must(tape.events.size()==4,"spectator cannot locate concealed enemy through audio");
        for(int i=0;i<220;i++)q.put(STEP,enemy.id,i,a[0],a[1]);
        must(q.size()==128&&q.voice(0)==92&&q.voice(127)==219,"burst events have a bounded fixed-sized batch");
        s.beginRound();must(q.size()==0,"no sound carries across a round reset");
    }
    private static void actualActions(MapData map){
        Simulation s=scenario(map);float[] a=anchor(s,0);
        Simulation.Actor me=s.actors[0],npc=s.actors[s.roster.mint];
        for(Simulation.Actor other:s.actors)if(other!=npc&&other!=me)other.hp=0;
        me.x=a[0];me.z=a[1]-3;me.yaw=0;
        npc.x=a[0]-2;npc.z=a[1];
        for(int i=0;i<90;i++)s.move(npc,0,0);
        must(s.audioEvents.size()==0,"stationary NPC cannot play periodic fake footsteps");
        for(int i=0;i<14;i++)s.move(npc,.16f,0);
        must(s.audioEvents.size()==2&&s.audioEvents.kind(0)==STEP&&s.audioEvents.kind(1)==STEP
            &&s.audioEvents.voice(0)!=s.audioEvents.voice(1),"actual traversed path clocks two alternating steps");
        s.audioEvents.clear();
        me.z=a[1];npc.x=a[0];npc.z=a[1]+4;npc.yaw=180;
        GameAudio audio=new GameAudio();Tape tape=new Tape();SpectatorCamera camera=new SpectatorCamera(s);
        int emitted=0,initial=s.director.reactionShots;
        int n=0;
        while(emitted<2&&n++<480&&s.phase==Simulation.ACTIVE){
            s.step(.016f,0,0,0,0,false,false,false,false);
            for(int i=0;i<s.audioEvents.size();i++)if(s.audioEvents.kind(i)==SHOT){
                must(s.audioEvents.actor(i)==npc.id&&s.audioEvents.voice(i)==npc.kit.slot,"real NPC shot uses its equipped voice");
                emitted++;
            }
            camera.update(.016f);audio.playPending(s,camera,true,tape);
        }
        must(emitted>=2&&emitted==s.director.reactionShots-initial&&!tape.events.isEmpty(),"actual NPC gameplay delivers every report");
        System.out.println(map.name+" actual simulation: "+emitted+" shots latched individually, "+tape.events.size()+" audible events including footsteps");
    }
    public static void main(String[] args)throws Exception{
        patterns(args.length>0?Path.of(args[0]):null);
        pending();for(MapData map:MapData.ALL)actualActions(map);
        System.out.println("PASS SpatialAudioTest: heading, mirrored stereo, rear color, cover, distance, mute, real NPC actions and filtered observation.");
    }
}
