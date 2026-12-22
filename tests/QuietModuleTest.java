package com.dotstudio.frontgrid;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Arrays;

/** Tests the real simulation, including atomic transition, action conflicts and synthetic effects. */
public final class QuietModuleTest {
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,29,.17f,.44f,2f,.65f,0,true);
    private static float DT=1f/60f;
    private static void must(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static Simulation scenario(){
        Simulation s=new Simulation(MapData.ALL[0],KIT,28,1,0);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-1f;s.actors[1].wait=999;
        return s;
    }
    private static void step(Simulation s,int n,boolean fire,boolean load){
        for(int i=0;i<n;i++)s.step(DT,0,0,0,0,fire,fire,load,false);
    }
    private static void stateAndGates(){
        Simulation s=scenario();QuietModuleState m=s.quietModule;
        s.configureQuietModule(false,true);
        must(!m.installed()&&!s.requestQuietModule(false,false),"unsupported ignores stale saved true and input");
        s.configureQuietModule(true,false);
        s.phase=Simulation.COUNTDOWN;
        must(!s.requestQuietModule(false,false),"no changing during preparation/overlay");
        s.phase=Simulation.ACTIVE;
        must(!s.requestQuietModule(true,false)&&!s.requestQuietModule(false,true),
            "holding or throwing a utility; a pending fire/reload intent wins");
        s.ammo--;s.requestReload();must(s.magTime>0&&!s.requestQuietModule(false,false),"reload blocks change");
        step(s,42,false,false);must(s.magTime==0&&s.ammo==KIT.mag,"reload completes normally");
        step(s,1,true,false);must(!s.requestQuietModule(false,false),"ongoing shot cooldown blocks change");
        step(s,16,false,false);
        int stock=s.ammo,before=s.shotSeq,noise=s.lastPlayerNoiseSeq;
        must(s.requestQuietModule(false,false)&&m.startSeq()==1&&m.transition()==QuietModuleState.ADD,"begin attach exactly once");
        must(!s.requestQuietModule(false,false),"a repeated tap cannot queue a second transition");
        s.requestReload();must(s.magTime==0,"direct reload also excluded");
        step(s,24,true,true);
        must(m.busy()&&m.progress()>.4f&&m.progress()<.7f&&!m.installed(),"halfway is animation only");
        must(s.shotSeq==before&&s.lastPlayerNoiseSeq==noise&&s.magTime==0&&s.ammo==stock,"no shots, sound pings or reload in transition");
        step(s,23,true,true);
        must(!m.busy()&&m.installed()&&m.commitSeq()==1,"commits once at the end");
        must(s.shotSeq==before&&s.ammo==stock,"transition completion frame still rejects fire");
        step(s,1,true,false);
        must(s.shotSeq==before+1&&s.lastPlayerNoiseSeq==noise+1&&s.lastPlayerShotQuiet,"next genuine shot is quiet");
        must(s.playerNoiseRadius==QuietModuleState.QUIET_CUE_RADIUS,"published toy sound radius");
        must(s.playerNoiseX==s.actors[0].x&&s.playerNoiseZ==s.actors[0].z,"noise from actual shooter location");
        step(s,17,false,false);
        must(s.requestQuietModule(false,false)&&m.transition()==QuietModuleState.REMOVE,"remove begins");
        step(s,46,true,true);
        must(m.installed()&&m.busy()&&m.commitSeq()==1,"still installed before removal completes");
        step(s,1,true,true);
        must(!m.installed()&&!m.busy()&&m.commitSeq()==2,"removal completes once");
        step(s,1,true,false);
        must(!s.lastPlayerShotQuiet&&s.playerNoiseRadius==QuietModuleState.OPEN_CUE_RADIUS,"ordinary sound restored after removal");
    }
    private static void cancellation(){
        Simulation s=scenario();QuietModuleState m=s.quietModule;
        s.configureQuietModule(true,false);must(s.requestQuietModule(false,false),"start attach");
        step(s,22,false,false);m.cancel(); // Game's pause hook
        step(s,70,false,false);must(!m.installed()&&!m.busy()&&m.commitSeq()==0,"pause does not finish in background");
        s.configureQuietModule(true,true);must(s.requestQuietModule(false,false),"start detach");
        step(s,22,false,false);m.cancel();step(s,70,false,false);
        must(m.installed()&&m.commitSeq()==0,"pause preserves last completed state");
        must(s.requestQuietModule(false,false),"again");step(s,22,false,false);s.changeGun(KIT);
        must(!m.installed()&&!m.busy()&&!m.supported()&&m.commitSeq()==0,"changing selection discards old in-flight action");
        s.configureQuietModule(true,true);must(s.requestQuietModule(false,false),"start for this round");
        step(s,46,false,false);s.clock=.002f;step(s,1,false,false);
        must(s.phase==Simulation.RESULT&&m.installed()&&!m.busy()&&m.commitSeq()==0,"round ending cancels even on last animation tick");
        s.beginRound();must(m.installed()&&s.playerNoiseRadius==0,"a new round keeps completed setting, not old noise");
        s.phase=Simulation.ACTIVE;must(s.requestQuietModule(false,false),"start after new round");
        s.hurt(s.actors[0],1000);step(s,1,false,false);
        must(m.installed()&&!m.busy()&&m.commitSeq()==0,"death before commit rolls back");
    }
    private static void unchangedCombat(){
        Simulation open=scenario(),quiet=scenario();
        open.configureQuietModule(true,false);quiet.configureQuietModule(true,true);
        for(Simulation s:new Simulation[]{open,quiet}){
            Simulation.Actor a=s.actors[0],b=s.actors[1];
            a.x=b.x=4.5f;a.z=17.5f;b.z=19.5f;a.yaw=0;a.pitch=-4;
            step(s,1,true,false);
        }
        must(open.actors[1].hp<100&&open.actors[1].hp==quiet.actors[1].hp&&open.ammo==quiet.ammo&&open.shotHit==quiet.shotHit,
            "only sound/appearance change, not damage, ammo or hit checks");
        must(quiet.playerNoiseRadius<open.playerNoiseRadius*.6f,"clear difference for bot cue, not full silence");
    }
    private static void audio() throws Exception{
        Method synth=Sfx.class.getDeclaredMethod("synthesize",File.class,int.class,int.class);
        synth.setAccessible(true);
        File tmp=File.createTempFile("fg-arcade-audio-", ".wav");
        try{
            byte[][] wave=new byte[4][];
            String[] ids={"SHOT_PULSE","MODULE_SHOT","MODULE_ON","MODULE_OFF"};
            for(int i=0;i<wave.length;i++){
                java.lang.reflect.Field field=Sfx.class.getDeclaredField(ids[i]);field.setAccessible(true);
                synth.invoke(null,tmp,field.getInt(null),2400);wave[i]=Files.readAllBytes(tmp.toPath());
                must(wave[i].length==4844&&wave[i][0]=='R'&&rms(wave[i])>50,"valid nonempty WAV "+i);
                for(int j=0;j<i;j++)must(!Arrays.equals(wave[i],wave[j]),"digital confirmation/dry shot are distinct");
            }
            must(rms(wave[1])<.67*rms(wave[0]),"quiet digital shot has less RMS than ordinary baseline");
        }finally{if(!tmp.delete())tmp.deleteOnExit();}
    }
    private static double rms(byte[] frames){
        double sum=0;
        for(int i=44;i+1<frames.length;i+=2){short pcm=(short)((frames[i]&255)|(frames[i+1]<<8));sum+=pcm*(double)pcm;}
        return Math.sqrt(sum/((frames.length-44)/2));
    }
    public static void main(String[] args) throws Exception{
        stateAndGates();cancellation();unchangedCombat();audio();
        System.out.println("PASS QuietModuleTest: actual timed simulator, conflicts + cancellation, same hit results and distinct synthetic WAVs.");
    }
}
