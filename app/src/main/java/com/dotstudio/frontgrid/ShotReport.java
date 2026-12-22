package com.dotstudio.frontgrid;

import java.util.Random;

/** Original percussion for the game: a snap, a short weighted knock, and a dry textured decay.
 * Recipes describe the sound mix only. No recordings, external assets or physical weapon model. */
final class ShotReport {
    static final int PRECISION=0, SUPPORT=1, RIFLE=2, SCATTER=3, COMPACT=4, SIDEARM=5;
    static final int QUIET_PRECISION=6, QUIET_RIFLE=7, QUIET_COMPACT=8, QUIET_SIDEARM=9;
    private static final double TAU=2*Math.PI;
    private static final double PEAK=.91;
    private static final class Recipe {
        final double snap,edge,weight,grain,rootHz,bodyMs,grainMs,tickMs,rms48;
        final int ms;
        Recipe(double snap,double edge,double weight,double grain,double rootHz,
               double bodyMs,double grainMs,double tickMs,int ms,double rms48){
            this.snap=snap;this.edge=edge;this.weight=weight;this.grain=grain;this.rootHz=rootHz;
            this.bodyMs=bodyMs;this.grainMs=grainMs;this.tickMs=tickMs;this.ms=ms;this.rms48=rms48;
        }
    }
    private static final Recipe[] RECIPES={
        new Recipe(1.34,.83,.94,.33,151,15,12,25,118,.216), // precision: hard leading snap, spare tail
        new Recipe(1.09,.61,1.08,.51,166,14,13,16,113,.221), // support: dense, subtly raspy
        new Recipe(1.24,.88,.79,.49,188,11,12,20,102,.193), // rifle: clear edge and taut body
        new Recipe( .84,.45,1.23,.67,131,19,17,28,133,.269), // scatter: the broad, soft-edged thud
        new Recipe(1.36,1.03,.56,.45,244, 7, 7,12, 81,.170), // compact: dry and quick to clear a series
        new Recipe(1.33,1.10,.66,.28,222, 8, 8,15, 88,.177), // sidearm: high snap + short knock
        new Recipe( .43,.20,.53,.34,197, 8, 7,17, 74,.107), // quiet: short, soft air over a dry tick
        new Recipe( .46,.23,.47,.29,230, 7, 7,14, 70,.105),
        new Recipe( .51,.27,.39,.27,273, 6, 6,11, 64,.096),
        new Recipe( .48,.25,.41,.26,256, 6, 7,12, 67,.098)
    };

    private ShotReport(){}
    private static double limit(double x){return PEAK*x/Math.sqrt(1+x*x);}
    static int milliseconds(int family,int tag){
        return RECIPES[family].ms+(family<QUIET_PRECISION?Math.floorMod(tag,7)*2:0);
    }

    static short[] render(int family,int tag,int rate,int frames,double levelOverride){
        Recipe s=RECIPES[family];
        boolean quiet=family>=QUIET_PRECISION;
        double shape=(Math.floorMod(tag,13)-6)/6.0;
        double hue=(Math.floorMod(tag*7+3,17)-8)/8.0;
        double root=s.rootHz*(1+.11*shape);
        double tickAt=s.tickMs+hue*2.7;
        double tickVolume=quiet?.23:family==SUPPORT?.145:.11;
        double soften=quiet?.63:1.0;
        double popMs=quiet?3.2:1.65+(1-s.edge)*1.45;
        double massMs=s.bodyMs*(1+.075*hue), grainMs=s.grainMs*(1+.10*shape);
        double[] work=new double[frames];
        Random noise=new Random(0x5e26f414L+tag*281L);
        int window=Math.min(frames,rate*48/1000);
        double dark=0, mid=0, fast=0, previous=0;
        for(int i=0;i<frames;i++){
            double t=i*1000.0/rate, w=noise.nextDouble()*2-1;
            dark+=(w-dark)*.058;mid+=(w-mid)*.227;fast+=(w-fast)*.58;
            double air=(fast-mid)*1.40, flesh=(mid-dark)*1.62, crest=(w-previous)*.67;
            previous=w;
            double snap=s.snap*(soften*s.edge*crest+air*.76+flesh*.28)*Math.exp(-t/popMs);
            double knit=quiet?0:.18*Math.sin(TAU*(340+.82*root)*t*.001)*Math.exp(-t/10);
            double thump=s.weight*(.59*flesh+.50*dark+.49*Math.sin(TAU*root*t*.001)
                    +.20*Math.sin(TAU*root*1.69*(t+.43)*.001)*Math.exp(-t/9)+knit)
                    *Math.exp(-t/massMs);
            double rough=s.grain*(.64*flesh+.29*air+.38*dark)
                    *Math.min(1,t/2.5)*Math.exp(-t/grainMs);
            double tick=t-tickAt;
            if(tick>0)rough+=tickVolume*(.84*air+.28*crest+.26*flesh)
                    *Math.min(1,tick*1.5)*Math.exp(-tick/(quiet?3.1:4.7));
            double onset=Math.min(1,t/(quiet?.80:.44));
            double ending=Math.min(1,(frames-1-i)/(rate*.009));
            work[i]=(snap+thump+rough)*onset*ending;
        }
        // Match the existing mix around the transient, with a smooth soft ceiling rather than clipping.
        double target=levelOverride>0?levelOverride:s.rms48*(1+(Math.floorMod(tag,9)-4)*.006);
        double lo=0,hi=12;
        for(int pass=0;pass<14;pass++){
            double guess=(lo+hi)*.5,power=0;
            for(int i=0;i<window;i++){double q=limit(guess*work[i]);power+=q*q;}
            if(power<target*target*window)lo=guess;else hi=guess;
        }
        double gain=(lo+hi)*.5;
        short[] pcm=new short[frames];
        for(int i=0;i<frames;i++)pcm[i]=(short)Math.round(32767*limit(gain*work[i]));
        return pcm;
    }
}
