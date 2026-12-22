package com.dotstudio.frontgrid;

import java.util.Random;

/** Fictional percussion and authored ear cues, rendered once by the background WAV loader. */
final class SpatialTone {
    private static final double TAU=2*Math.PI;
    private SpatialTone(){}

    static short[] footfall(int voice,int rate,int frames){
        short[] pcm=new short[frames];
        Random rng=new Random(0x18bddL+voice*7351L);
        double grain=0,dust=0;
        for(int i=0;i<frames;i++){
            double t=i/(double)rate,noise=rng.nextDouble()*2-1;
            grain+=(noise-grain)*.27;dust+=(noise-dust)*.053;
            double heel=Math.sin(TAU*(voice==0?146:131)*t)*Math.exp(-t*36);
            double thud=(heel*.57+.87*dust)*Math.exp(-t*15);
            double grit=(grain-dust)*.72*Math.exp(-t*48);
            double d=t-(voice==0?.034:.029);
            double sole=d<0?0:(grain*.61+dust*.45+Math.sin(TAU*217*d)*.15)
                    *Math.min(1,d*410)*Math.exp(-d*47);
            double onset=Math.min(1,t*800),end=Math.min(1,(frames-i-1)/(rate*.012));
            pcm[i]=(short)Math.round(23700*Math.tanh((thud+grit+sole)*onset*end));
        }
        return pcm;
    }

    static short[] color(short[] mono,int rate,int tone){
        if(tone==GameAudio.FRONT)return mono;
        boolean rear=(tone&GameAudio.REAR)!=0,wall=(tone&GameAudio.WALL)!=0;
        double alpha=wall?.104:.233,dry=wall?.018:.126;
        // The small distinct shoulder reflection stays audible in a mono downmix.
        int gap=rate*(rear?26:14)/1000;
        short[] pcm=new short[mono.length];
        double first=0,low=0;
        for(int i=0;i<mono.length;i++){
            first+=(mono[i]-first)*alpha;low+=(first-low)*alpha;
            double reflection=i>=gap?pcm[i-gap]*(rear?.26:.068):0;
            double end=Math.min(1,(mono.length-1-i)/(rate*.009));
            double sample=(low*(wall?.95:.97)+mono[i]*dry+reflection)*end;
            pcm[i]=(short)Math.round(Math.max(-30000,Math.min(30000,sample)));
        }
        return pcm;
    }
}
