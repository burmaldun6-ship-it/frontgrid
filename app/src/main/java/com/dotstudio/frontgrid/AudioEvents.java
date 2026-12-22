package com.dotstudio.frontgrid;

/** UI-thread, bounded batch. Keep each action's origin, even across several physics ticks. */
final class AudioEvents {
    static final int SHOT=0, STEP=1;
    private static final int CAP=128, MASK=CAP-1;
    private final int[] kind=new int[CAP], actor=new int[CAP], voice=new int[CAP];
    private final float[] x=new float[CAP],z=new float[CAP];
    private int start,size;
    void put(int type,int id,int slot,float px,float pz){
        if(size==CAP){start=(start+1)&MASK;size--;}
        int at=(start+size++)&MASK;
        kind[at]=type;actor[at]=id;voice[at]=slot;x[at]=px;z[at]=pz;
    }
    void clear(){start=size=0;}
    int size(){return size;}
    int kind(int i){return kind[(start+i)&MASK];}
    int actor(int i){return actor[(start+i)&MASK];}
    int voice(int i){return voice[(start+i)&MASK];}
    float x(int i){return x[(start+i)&MASK];}
    float z(int i){return z[(start+i)&MASK];}
}
