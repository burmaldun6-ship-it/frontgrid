package com.dotstudio.frontgrid;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Smoke test for the original catalog and deterministic offline game audio. */
public final class ArsenalSmokeTest {
    private static void must(boolean condition,String name) {
        if(!condition)throw new AssertionError(name);
    }

    public static void main(String[] args) throws Exception {
        must(Arsenal.ALL.length==48,"8 original + 40 catalog slots");
        String[] old={"Кварц-7","Вихрь-М","Контур-4","Гром-2","Бином","Ткач","Витраж","Камертон"};
        String[] oldSkins={"Ледорез","Гранатовый ток","Спектр","Зелёный шум","Медный шторм","Синяя орбита","Искры","Полярная ночь",
            "Два берега","Семафор","Муар","Узелки","Роза ветров","Соты","Капелла","Солнечный круг"};
        int[] oldPrices={0,850,1250,1000,650,1450,1150,1550};
        String[] expected={"M24","Scout","M16A1 Sniper","SVD","AWP","M249","RPK","Pecheneg","M16","AK47","M4A4",
            "HK416","G36c","Aug","Famas","AK74M","VAL","AK12","M4A1-M203","AK74-GP30","Double Barrel","Winchester",
            "Spas12","M4Super90","TMP","MP5","MP7A1","P90","UMP45","Bizon","2Mac10","PM","P228","Glock","P99",
            "DesertEagle","USP","Anaconda","2Infinity","2DesertEagle"};
        int[] prices={1500,3000,5000,5000,5000,5000,8000,12000,2500,2500,3000,3500,4000,4000,4500,5000,6000,8000,
            12000,12000,1000,2500,2500,3500,1000,1500,1700,2100,2100,2100,2100,300,500,700,700,700,700,700,1400,1400};
        Set<String> quiet=new HashSet<>(Arrays.asList("USP","P90","AK47","M4A4","Aug","AK74M","M24","SVD"));
        Set<Integer> routed=new HashSet<>(),quietRoutes=new HashSet<>();
        Set<String> ids=new HashSet<>(),names=new HashSet<>(),skinNames=new HashSet<>(),stats=new HashSet<>();
        Set<Integer> patterns=new HashSet<>();int[] counts=new int[Arsenal.GROUP_LABELS.length];
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon w=Arsenal.ALL[i];
            if(i<old.length){
                must(old[i].equals(w.name)&&w.price==oldPrices[i]&&w.group==Arsenal.COLLECTION,"legacy slot and price");
                for(int j=0;j<2;j++)must(oldSkins[2*i+j].equals(w.skins[j].name),"legacy skin identity");
            }else{
                int k=i-old.length;
                must(expected[k].equals(w.name)&&prices[k]==w.price,"correct screenshot SKU and price "+w.name);
                must(w.group>0&&w.group<counts.length,"catalog group "+w.name);
                must(w.supportsQuietModule==quiet.contains(w.name),"SFG2 3.6 eligibility "+w.name);
                must(w.alternateEffect==(k==18||k==19),"only two separate fixed-effect profiles");
            }
            counts[w.group]++;
            must(ids.add(w.id)&&Arsenal.indexOf(w.id)==i&&names.add(w.name),"stable unique slot "+i);
            must(w.interval>0&&w.reload>w.interval&&w.mag>0&&w.reserve>=w.mag,"weapon balance values");
            must(w.pellets>=1&&w.damage>0&&w.spread>0&&w.kickYaw>0,"weapon gameplay values");
            must(stats.add(w.interval+":"+w.reload+":"+w.mag+":"+w.damage+":"+w.kickPitch+":"+w.kickYaw),
                "not a stat duplicate "+w.name);
            must(w.skins.length==2,"two skins per entry");
            for(Arsenal.Skin s:w.skins) {
                must(skinNames.add(s.name),"skin names distinct");
                must(patterns.add(s.pattern),"skin patterns distinct");
                must(s.accent!=s.base,"skin contrast");
            }
            int clip=Sfx.soundForSlot(i),withQuiet=Sfx.soundForSlot(i,true);
            must((clip<4||clip>=15)&&routed.add(clip),"distinct shot mapping, never a gadget sound");
            must((withQuiet!=clip)==w.supportsQuietModule,"quiet sound cannot attach to other slots");
            if(withQuiet!=clip)quietRoutes.add(withQuiet);
        }
        must(Arsenal.indexOf("not-a-slot")==-1&&Arsenal.indexOf(null)==-1,"unknown ID rejected");
        must(Arrays.equals(counts,new int[]{8,9,7,4,12,5,3}),"all six screenshot categories and originals");
        must(quietRoutes.size()==4&&routed.size()==48&&patterns.size()==96,"each route, quiet family, cosmetic");
        must(Arsenal.ALL[3].pellets>1&&Arsenal.ALL[1].automatic&&!Arsenal.ALL[0].automatic,"class-specific traits");

        Method synth=Sfx.class.getDeclaredMethod("synthesize",File.class,int.class,int.class);
        synth.setAccessible(true);
        java.lang.reflect.Field duration=Sfx.class.getDeclaredField("DURATION_MS");
        duration.setAccessible(true);
        int[] millis=(int[])duration.get(null);
        must(millis.length==103,"original voices, steps, and sound-family spatial layers");
        Set<Integer> clips=new HashSet<>();
        for(int i=0;i<millis.length;i++) {
            final int frames=24000*millis[i]/1000;
            File sample=File.createTempFile("fg-sfx-test-", ".wav");
            try {
                synth.invoke(null,sample,i,frames);
                must(sample.length()==44+2L*frames,"WAV size");
                try(AudioInputStream stream=AudioSystem.getAudioInputStream(sample)) {
                    must(stream.getFormat().getSampleRate()==24000,"24000 Hz");
                    must(stream.getFormat().getSampleSizeInBits()==16,"16-bit PCM");
                    must(stream.getFormat().getChannels()==1,"mono");
                    must(stream.getFrameLength()==frames,"exact frame count");
                    byte[] data=stream.readAllBytes();
                    must(clips.add(Arrays.hashCode(data)),"unique sound sample");
                    int peak=0;long sum=0;
                    for(int j=0;j<data.length;j+=2){
                        short q=(short)(((data[j+1]&255)<<8)|(data[j]&255));
                        peak=Math.max(peak,Math.abs((int)q));sum+=(long)q*q;
                    }
                    must(peak>2000&&peak<30601,"audible unclipped PCM");
                    must(Math.sqrt(sum/(double)frames)>100,"non-silent waveform");
                }
            } finally {sample.delete();}
        }
        System.out.println("ArsenalSmokeTest: 48 IDs, 96 unique skins, all screenshot prices, eight eligible modules and 103 valid distinct PCM clips.");
    }
}

