package com.dotstudio.frontgrid;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Random;

/** Offline synthesized arcade sound effects. Playback and loading never block the game loop. */
public final class Sfx implements GameAudio.Sink {
    private static final int SHOT_PULSE=0, SHOT_BURST=1, SHOT_CONTOUR=2, SHOT_BOOM=3,
            ACT_RELOAD=4, ACT_STEP=5, ACT_HIT=6, ROUND_START=7, ROUND_WIN=8, ROUND_LOSE=9,
            TOSS_PULSE=10, TOSS_MIST=11, BURST_PULSE=12, BURST_MIST=13, CLAIM=14,
            SHOT_PAIR=15, SHOT_LOOM=16, SHOT_PRISM=17, SHOT_CHIME=18,
            MODULE_SHOT=19, MODULE_ON=20, MODULE_OFF=21;
    private static final int[] SHOT_FOR_SLOT={SHOT_PULSE,SHOT_BURST,SHOT_CONTOUR,SHOT_BOOM,
            SHOT_PAIR,SHOT_LOOM,SHOT_PRISM,SHOT_CHIME};
    private static final int NEW_STEM=22;
    private static final int QUIET_STEM=NEW_STEM+40;
    private static final int WORLD_REPORT=QUIET_STEM+4;
    private static final int WORLD_STEP=WORLD_REPORT+30, STEP_ALT=WORLD_STEP+6;
    private static final int[] REPRESENTATIVE={SHOT_CHIME,SHOT_LOOM,SHOT_CONTOUR,SHOT_BOOM,SHOT_BURST,SHOT_PULSE,
        QUIET_STEM,QUIET_STEM+1,QUIET_STEM+2,QUIET_STEM+3};
    static final String CACHE_VERSION="frontgrid-sfx-v4";
    private static final int[] DURATION_MS=durations();
    private static int[] durations(){
        // Index stability for old cues; only reports get new envelope lengths.
        int[] legacy={148,107,178,235,294,86,125,347,502,444,175,234,316,394,435,132,147,192,282,104,158,142};
        int[] stems=Arrays.copyOf(legacy,STEP_ALT+1);
        for(int i=0;i<WORLD_REPORT;i++){
            int family=reportFamily(i);
            if(family>=0)stems[i]=ShotReport.milliseconds(family,i);
        }
        for(int family=0;family<REPRESENTATIVE.length;family++)
            for(int tone=1;tone<=3;tone++)
                stems[WORLD_REPORT+family*3+tone-1]=stems[REPRESENTATIVE[family]]+34;
        stems[ACT_STEP]=128;stems[STEP_ALT]=132;
        for(int v=0;v<=1;v++)for(int tone=1;tone<=3;tone++)
            stems[WORLD_STEP+v*3+tone-1]=(v==0?128:132)+32;
        return stems;
    }
    static int reportFamily(int clip){
        if(clip>=QUIET_STEM&&clip<QUIET_STEM+4)return ShotReport.QUIET_PRECISION+clip-QUIET_STEM;
        if(clip>=NEW_STEM&&clip<QUIET_STEM)return ExpeditionArt.effectFamily(clip-NEW_STEM);
        switch(clip){
            case SHOT_PULSE: case SHOT_PAIR: return ShotReport.SIDEARM;
            case SHOT_BURST: return ShotReport.COMPACT;
            case SHOT_CONTOUR: return ShotReport.RIFLE;
            case SHOT_BOOM: case SHOT_PRISM: return ShotReport.SCATTER;
            case SHOT_LOOM: return ShotReport.SUPPORT;
            case SHOT_CHIME: return ShotReport.PRECISION;
            case MODULE_SHOT: return ShotReport.QUIET_RIFLE;
            default: return -1;
        }
    }
    private static double legacyLevel(int clip){
        // Keep the eight original profiles close to their opening-hit levels before the remix.
        switch(clip){
            case SHOT_PULSE:return .255;
            case SHOT_BURST:return .174;
            case SHOT_CONTOUR:return .252;
            case SHOT_BOOM:return .318;
            case SHOT_PAIR:return .182;
            case SHOT_LOOM:return .222;
            case SHOT_PRISM:return .168;
            case SHOT_CHIME:return .149;
            default:return 0;
        }
    }
    private static final int RATE=24000;
    private static final double TWOPI=6.283185307179586;
    private final Object lock=new Object();
    private final int[] sampleIds=new int[DURATION_MS.length];
    private final boolean[] available=new boolean[DURATION_MS.length];
    private final int[] streams=new int[128];
    private final SoundPool pool;
    private volatile boolean released;
    private boolean enabled=true;
    private int streamCursor;

    public Sfx(Context context) {
        AudioAttributes attrs=new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool=new SoundPool.Builder().setMaxStreams(16).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((soundPool,id,status)->{
            if(status!=0)return;
            synchronized(lock) {
                if(released)return;
                for(int i=0;i<sampleIds.length;i++) if(sampleIds[i]==id) available[i]=true;
            }
        });
        final File cacheRoot=context.getApplicationContext().getCacheDir();
        Thread loader=new Thread(()->loadSamples(cacheDirectory(cacheRoot)), "frontgrid-audio-loader");
        loader.setDaemon(true);
        loader.start();
    }

    static File cacheDirectory(File parent){return new File(parent,CACHE_VERSION);}

    private void loadSamples(File directory) {
        if(!directory.isDirectory()&&!directory.mkdirs()&&!directory.isDirectory())return;
        for(int i=0;i<DURATION_MS.length;i++) {
            if(released)return;
            File wav=new File(directory,"effect-"+i+".wav");
            try {
                int frames=RATE*DURATION_MS[i]/1000;
                if(wav.length()!=44L+frames*2L) {
                    File part=File.createTempFile("effect-"+i+"-", ".part",directory);
                    try {
                        synthesize(part,i,frames);
                        if(!part.renameTo(wav)&&wav.length()!=44L+frames*2L)continue;
                    } finally {
                        if(part.exists())part.delete();
                    }
                }
                synchronized(lock) {
                    if(released)return;
                    sampleIds[i]=pool.load(wav.getAbsolutePath(),1);
                }
            } catch(IOException | RuntimeException ignored) {
                // A failed effect never prevents a match.
            }
        }
    }

    public void enabled(boolean value) {
        synchronized(lock) {
            enabled=value;
            if(!value)stopStreams();
        }
    }
    public void silence(){synchronized(lock){stopStreams();}}
    private void stopStreams(){
        if(released)return;
        for(int i=0;i<streams.length;i++)if(streams[i]!=0){
            pool.stop(streams[i]);streams[i]=0;
        }
        streamCursor=0;
    }

    private void play(int type,float volume,float rate,int priority) {
        play(type,volume,volume,rate,priority);
    }
    private void play(int type,float left,float right,float rate,int priority) {
        synchronized(lock) {
            if(released||!enabled||!available[type])return;
            int id=pool.play(sampleIds[type],left,right,priority,0,rate);
            if(id!=0){
                streams[streamCursor++]=id;
                if(streamCursor==streams.length)streamCursor=0;
            }
        }
    }

    static int soundForSlot(int slot){
        if(slot<0||slot>=Arsenal.ALL.length)return SHOT_PULSE;
        if(slot<SHOT_FOR_SLOT.length)return SHOT_FOR_SLOT[slot];
        return NEW_STEM+Arsenal.ALL[slot].profile;
    }
    static int soundForSlot(int slot,boolean quiet){
        int standard=soundForSlot(slot);
        if(!quiet||slot<0||slot>=Arsenal.ALL.length||!Arsenal.ALL[slot].supportsQuietModule)return standard;
        int g=Arsenal.ALL[slot].group;
        return QUIET_STEM+(g==Arsenal.PRECISION?0:g==Arsenal.RIFLE?1:g==Arsenal.SMG?2:3);
    }
    public void shot(int weapon) {shot(weapon,false);}
    public void shot(int weapon,boolean quiet) {
        int i=soundForSlot(weapon,quiet);
        play(i,i>=QUIET_STEM?.38f:heavy(i)?.62f:.53f,1f,3);
    }
    private static boolean heavy(int sample){
        if(sample==SHOT_BOOM)return true;
        if(sample<NEW_STEM||sample>=QUIET_STEM)return false;
        int family=ExpeditionArt.effectFamily(sample-NEW_STEM);
        return family==1||family==3;
    }
    public void distant(int weapon){distant(weapon,0f,false);}
    public void distant(int weapon,float proximity){distant(weapon,proximity,false);}
    public void distant(int weapon,float proximity,boolean quiet){
        int i=soundForSlot(weapon,quiet);
        float near=Math.max(0,Math.min(1,proximity));
        float low=i>=QUIET_STEM?.075f:heavy(i)?.145f:.105f;
        float high=i>=QUIET_STEM?.22f:heavy(i)?.38f:.34f;
        play(i,low+near*(high-low),.87f+.09f*near,near>.62f?2:1);
    }
    static int worldReportClip(int slot,int tone){
        int clean=soundForSlot(slot);
        int family=reportFamily(clean);
        return tone==GameAudio.FRONT||family<0?clean:WORLD_REPORT+family*3+tone-1;
    }
    static int worldStepClip(int voice,int tone){
        int v=voice&1;
        return tone==GameAudio.FRONT?(v==0?ACT_STEP:STEP_ALT):WORLD_STEP+v*3+tone-1;
    }
    static float worldReportLevel(int slot){return heavy(soundForSlot(slot))?.64f:.58f;}
    static final float WORLD_STEP_LEVEL=.49f;
    @Override public void worldShot(int weapon,int tone,float left,float right,int priority){
        float gain=worldReportLevel(weapon);
        play(worldReportClip(weapon,tone),left*gain,right*gain,1f,priority);
    }
    @Override public void worldStep(int voice,int tone,float left,float right,int priority){
        play(worldStepClip(voice,tone),left*WORLD_STEP_LEVEL,right*WORLD_STEP_LEVEL,1f,priority);
    }
    public void moduleCue(boolean installed){play(installed?MODULE_ON:MODULE_OFF,.34f,1f,3);}
    public void reload() { play(ACT_RELOAD,.41f,1f,2); }
    private int stepVoice;
    public void step(){step(false);}
    public void step(boolean crouched){
        play(worldStepClip(stepVoice++,GameAudio.FRONT),crouched?.10f:.255f,1f,2);
    }
    public void hit() { play(ACT_HIT,.44f,1f,4); }
    public void start() { play(ROUND_START,.50f,1f,4); }
    public void win() { play(ROUND_WIN,.55f,1f,4); }
    public void lose() { play(ROUND_LOSE,.49f,1f,4); }
    public void toss(int type) {
        if(type==0)play(TOSS_PULSE,.28f,1f,2);
        else if(type==1)play(TOSS_MIST,.28f,1f,2);
    }
    public void burst(int type) {
        if(type==0)play(BURST_PULSE,.36f,1f,4);
        else if(type==1)play(BURST_MIST,.35f,1f,3);
    }
    public void claim() { play(CLAIM,.39f,1f,4); }


    public void release() {
        synchronized(lock) {
            if(released)return;
            released=true;
            pool.setOnLoadCompleteListener(null);
            pool.release();
        }
    }

    private static void integer(OutputStream out,int n) throws IOException {
        out.write(n&255); out.write((n>>>8)&255); out.write((n>>>16)&255); out.write((n>>>24)&255);
    }

    private static void littleshort(OutputStream out,int n) throws IOException {
        out.write(n&255);out.write((n>>>8)&255);
    }

    static short[] pcm(int kind){return renderPcm(kind,RATE*DURATION_MS[kind]/1000);}
    private static short[] renderPcm(int kind,int frames){
        if(kind>=WORLD_REPORT&&kind<WORLD_STEP){
            int id=kind-WORLD_REPORT,family=id/3,tag=REPRESENTATIVE[family];
            return SpatialTone.color(ShotReport.render(family,tag,RATE,frames,legacyLevel(tag)),RATE,id%3+1);
        }
        if(kind>=WORLD_STEP&&kind<STEP_ALT){
            int id=kind-WORLD_STEP;
            return SpatialTone.color(SpatialTone.footfall(id/3,RATE,frames),RATE,id%3+1);
        }
        if(kind==ACT_STEP||kind==STEP_ALT)return SpatialTone.footfall(kind==ACT_STEP?0:1,RATE,frames);
        int family=reportFamily(kind);
        if(family>=0)return ShotReport.render(family,kind,RATE,frames,legacyLevel(kind));
        short[] pcm=new short[frames];
        final Random rng=new Random(0xd0714L+kind*113L);
        double lowpass=0,previous=0;
        for(int i=0;i<frames;i++){
            double t=i/(double)RATE,w=rng.nextDouble()*2-1;
            lowpass=lowpass*.83+w*.17;
            double diff=(w-previous)*.5;previous=w;
            double val=sample(kind,t,lowpass,diff);
            double ramps=Math.min(1,i/32.0)*Math.min(1,(frames-i-1)/180.0);
            pcm[i]=(short)Math.round(30600*ramps*Math.tanh(val));
        }
        return pcm;
    }

    private static void synthesize(File file,int kind,int frames) throws IOException {
        try(BufferedOutputStream out=new BufferedOutputStream(new FileOutputStream(file))) {
            out.write(new byte[]{'R','I','F','F'}); integer(out,36+frames*2);
            out.write(new byte[]{'W','A','V','E','f','m','t',' '}); integer(out,16);
            littleshort(out,1);littleshort(out,1);integer(out,RATE);integer(out,RATE*2);
            littleshort(out,2);littleshort(out,16);
            out.write(new byte[]{'d','a','t','a'});integer(out,frames*2);
            for(short value:renderPcm(kind,frames))littleshort(out,value);
        }
    }

    private static double swell(double t,double decay) { return t<0?0:Math.exp(-t*decay); }
    private static double pulse(double t,double initial,double end,double descent) {
        if(t<0)return 0;
        double phase=end*t +(initial-end)*(1-Math.exp(-descent*t))/descent;
        return Math.sin(TWOPI*phase);
    }
    private static double ping(double t,double hz,double decay) {
        return t<0?0:Math.sin(TWOPI*t*hz)*swell(t,decay)*Math.min(1,t*900);
    }

    private static double sample(int k,double t,double lows,double diff) {
        switch(k) {
            case MODULE_ON:
                return .26*ping(t,540,27)+.30*ping(t-.038,809,22)+.12*ping(t-.054,1081,29);
            case MODULE_OFF:
                return .28*ping(t,710,28)+.23*ping(t-.038,450,24)+.12*ping(t-.053,338,30);
            case ACT_RELOAD:
                return (.55*diff+.34*pulse(t,1500,790,46))*swell(t,135)+
                        (.52*diff+.50*pulse(t-.12,1250,581,80))*swell(t-.12,148)+
                        (.38*lows+.50*pulse(t-.21,710,177,70))*swell(t-.21,78);
            case ACT_HIT:
                return .56*ping(t,953,31)+.35*ping(t+.002,1403,59)+.14*ping(t-.035,1122,33);
            case ROUND_START:
                return .34*ping(t,330,13)+.38*ping(t-.083,495,13)+.40*ping(t-.156,660,12);
            case ROUND_WIN:
                return .35*ping(t,392,9)+.34*ping(t-.068,494,8)+.39*ping(t-.135,587,8)+
                        .40*ping(t-.225,784,9)+.20*ping(t-.23,988,12);
            case ROUND_LOSE:
                return .38*ping(t,403,9)+.34*ping(t-.091,303,9)+.37*ping(t-.19,196,10);
            case TOSS_PULSE:
                return .34*pulse(t,340,780,17)*swell(t,23)+.15*ping(t-.082,660,29);
            case TOSS_MIST:
                return (.29*lows+.16*pulse(t,410,220,15))*swell(t,14)+.13*ping(t-.065,467,21);
            case BURST_PULSE:
                return .48*pulse(t,266,82,16)*swell(t,14)+.17*ping(t,518,19)
                        +.20*pulse(t-.106,281,142,36)*swell(t-.106,23);
            case BURST_MIST:
                return (.45*lows+.16*diff+.12*pulse(t,340,134,13)) * Math.min(1,t*18)*swell(t,9)
                        +.16*ping(t-.043,287,14);
            case CLAIM:
                return .29*ping(t,523,10)+.30*ping(t-.075,659,10)+.32*ping(t-.152,784,9)
                        +.12*ping(t-.162,1047,13);
            default:
                return 0;
        }
    }
}
