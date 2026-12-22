package com.dotstudio.frontgrid;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class SoundReportProbe {
    private static final int RATE=24000;
    private static void must(boolean c,String message){if(!c)throw new AssertionError(message);}
    private static String tag(byte[] b,int at){return new String(b,at,4,java.nio.charset.StandardCharsets.US_ASCII);}
    private static short[] read(File file,int frames)throws Exception{
        byte[] b=Files.readAllBytes(file.toPath());
        ByteBuffer v=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        must(b.length==44+frames*2&&"RIFF".equals(tag(b,0))&&"WAVE".equals(tag(b,8))&&"data".equals(tag(b,36))
            &&v.getInt(4)==b.length-8&&v.getShort(20)==1&&v.getShort(22)==1&&v.getInt(24)==RATE&&
            v.getShort(34)==16&&v.getInt(40)==frames*2,"valid 24 kHz mono PCM header "+file);
        short[] out=new short[frames];
        v.position(44);
        v.asShortBuffer().get(out);
        return out;
    }
    private static double energy(short[] pcm,int fromMs,int toMs){
        double e=0;
        for(int i=Math.min(pcm.length,fromMs*24);i<Math.min(pcm.length,toMs*24);i++)e+=pcm[i]*(double)pcm[i];
        return e;
    }
    private static double rms48(short[] pcm){return Math.sqrt(energy(pcm,0,48)/(24*48))/32768;}
    private static double broadPeak(short[] pcm){
        int max=0;for(short v:pcm)max=Math.max(max,Math.abs((int)v));return max/32768.0;
    }
    private static void namespace(Path dest,Method inspect)throws Exception{
        Method directory=Sfx.class.getDeclaredMethod("cacheDirectory",File.class);
        File from=Files.createDirectories(dest.resolve("frontgrid-sfx-v3")).toFile();
        File old=new File(from,"effect-0.wav");
        // Even when the old file would pass the byte-length check, the loader points elsewhere.
        Files.copy(dest.resolve("effect-0.wav"),old.toPath(),StandardCopyOption.REPLACE_EXISTING);
        File now=(File)directory.invoke(null,dest.toFile());
        must("frontgrid-sfx-v4".equals(now.getName())&&!new File(now,old.getName()).exists(),
            "old cache cannot short circuit re-render");
        must((int)inspect.invoke(null,0)>=0,"first cached clip is a report");
        Files.delete(old.toPath());Files.delete(from.toPath());
    }
    public static void main(String[] args)throws Exception{
        Locale.setDefault(Locale.US);
        boolean baseline=args.length>1&&"baseline".equals(args[1]);
        Path dest=args.length>0?Files.createDirectories(Path.of(args[0])):Files.createTempDirectory("frontgrid-report-test");
        Field d=Sfx.class.getDeclaredField("DURATION_MS");d.setAccessible(true);
        int[] duration=(int[])d.get(null);
        Method make=Sfx.class.getDeclaredMethod("synthesize",File.class,int.class,int.class);make.setAccessible(true);
        Method inspect=baseline?null:Sfx.class.getDeclaredMethod("reportFamily",int.class);
        short[][] pcm=new short[duration.length][];
        double[] familyEarly=new double[10],familyTail=new double[10];
        int[] familyCount=new int[10];
        Set<Integer> distinct=new HashSet<>();
        for(int i=0;i<duration.length;i++){
            int n=duration[i]*24;File f=dest.resolve("effect-"+i+".wav").toFile();
            make.invoke(null,f,i,n);
            pcm[i]=read(f,n);
            if(!baseline){
                int family=(int)inspect.invoke(null,i);
                if(family<0)continue;
                double total=energy(pcm[i],0,duration[i]),peak=broadPeak(pcm[i]),rms=rms48(pcm[i]);
                boolean quiet=family>=6;
                must(distinct.add(Arrays.hashCode(pcm[i])),"distinct render "+i);
                must(pcm[i][0]==0&&pcm[i][n-1]==0&&peak<.92&&peak>(quiet?.22:.50),"bounded click-free PCM "+i+" peak="+peak);
                must((quiet?rms>=.086&&rms<=.116:rms>=.145&&rms<=.325),"no accidentally faint, clipped or over-loud clip "+i+" rms="+rms);
                must(duration[i]<=145&&energy(pcm[i],64,1000)/total<.031,"dry tail "+i);
                familyCount[family]++; familyEarly[family]+=rms;familyTail[family]+=energy(pcm[i],22,64)/total;
            }
        }
        StringBuilder map=new StringBuilder("slot,id,group,clip,quiet,duration_ms,rms_48,peak,energy_late\n");
        Set<Integer> mapped=new HashSet<>(),quietMapped=new HashSet<>();
        int supported=0;
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon w=Arsenal.ALL[i];int normal=Sfx.soundForSlot(i),quiet=Sfx.soundForSlot(i,true);
            must(mapped.add(normal),"separate standard report "+w.id);
            must(w.supportsQuietModule==(quiet!=normal),"quiet selection "+w.id);
            if(quiet!=normal){
                supported++;quietMapped.add(quiet);
                if(!baseline)must(rms48(pcm[quiet])<rms48(pcm[normal])*.63,"quiet distinct in actual selected stem "+w.id);
            }
            for(int j:new int[]{normal,quiet}){
                if(j==normal&&quiet==normal&&map.indexOf("\n"+i+",")>=0)continue;
                short[] wave=pcm[j];
                map.append(String.format(Locale.US,"%d,%s,%d,%d,%d,%d,%.5f,%.5f,%.5f%n",i,w.id,w.group,j,j==quiet&&j!=normal?1:0,
                    duration[j],rms48(wave),broadPeak(wave),energy(wave,64,1000)/energy(wave,0,1000)));
            }
        }
        must(mapped.size()==48&&supported==8&&quietMapped.size()==4,"48 kit reports and 4 quiet mix families restricted to eight slots");
        Files.writeString(dest.resolve("sound-mapping.csv"),map);
        if(!baseline){
            namespace(dest,inspect);
            must(distinct.size()==53,"48 regular, 4 quiet mix families and legacy quiet fallback");
            double scatter=familyEarly[3]/familyCount[3],compact=familyEarly[4]/familyCount[4];
            must(scatter>compact*1.24&&familyTail[3]/familyCount[3]>1.65*familyTail[4]/familyCount[4],
                "sound families differ in perceived weight and decay shape");
            System.out.printf("PASS SoundReportProbe: %d distinct reports; scatter/compact RMS48 %.3f/%.3f and late-shape %.3f/%.3f; updated cache isolated.%n",
                distinct.size(),scatter,compact,familyTail[3]/familyCount[3],familyTail[4]/familyCount[4]);
        } else System.out.println("Baseline WAV export: "+duration.length+" deterministic PCM clips.");
        if(args.length==0){
            Files.delete(dest.resolve("sound-mapping.csv"));
            for(int i=0;i<duration.length;i++)Files.delete(dest.resolve("effect-"+i+".wav"));
            Files.delete(dest);
        }
    }
}
