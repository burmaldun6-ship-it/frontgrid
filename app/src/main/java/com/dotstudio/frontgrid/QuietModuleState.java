package com.dotstudio.frontgrid;

/** Animation and rules for a fictional arcade item. Knobs are screen/game values, not real equipment. */
final class QuietModuleState {
    static final int IDLE=0, ADD=1, REMOVE=2;
    static final float DURATION=.78f;
    static final float OPEN_CUE_RADIUS=13f, QUIET_CUE_RADIUS=5.5f;
    private boolean supported, installed;
    private int transition, startSeq, commitSeq;
    private float elapsed;

    void configure(boolean supported,boolean saved){
        cancel();
        this.supported=supported;
        installed=supported&&saved;
    }
    boolean start(){
        if(!supported||busy())return false;
        transition=installed?REMOVE:ADD;elapsed=0;startSeq++;
        return true;
    }
    void tick(float dt){
        if(!busy()||dt<=0||Float.isNaN(dt)||Float.isInfinite(dt))return;
        elapsed=Math.min(DURATION,elapsed+dt);
        if(elapsed+1e-5f>=DURATION){
            installed=transition==ADD;commitSeq++;cancel();
        }
    }
    void cancel(){transition=IDLE;elapsed=0;}
    boolean supported(){return supported;}
    boolean installed(){return installed;}
    boolean busy(){return transition!=IDLE;}
    int transition(){return transition;}
    int startSeq(){return startSeq;}
    int commitSeq(){return commitSeq;}
    float progress(){return elapsed/DURATION;}
    float cueRadius(){return installed?QUIET_CUE_RADIUS:OPEN_CUE_RADIUS;}
}
