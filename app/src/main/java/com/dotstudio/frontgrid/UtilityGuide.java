package com.dotstudio.frontgrid;

import java.util.Arrays;

/** Immutable upcoming points of a fictional arena pod. Never stored in its travelled trail. */
final class UtilityGuide {
    static final int BOUNCE=1, END=2, RESTING=4;
    final int kind,count,bounces;
    final float alpha;
    private final float[] xyz;
    private final byte[] notes;
    UtilityGuide(int kind,float alpha,int bounces,int count,float[] xyz,byte[] notes){
        this.kind=kind;this.alpha=alpha;this.count=count;this.bounces=bounces;
        this.xyz=Arrays.copyOf(xyz,count*3);this.notes=Arrays.copyOf(notes,count);
    }
    float x(int i){return xyz[i*3];}
    float y(int i){return xyz[i*3+1];}
    float z(int i){return xyz[i*3+2];}
    int note(int i){return notes[i];}
}
