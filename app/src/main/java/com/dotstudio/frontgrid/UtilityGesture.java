package com.dotstudio.frontgrid;

/** Pointer-owned wind-up, release and recovery. No Android wall clock or synthetic automatic release. */
final class UtilityGesture {
    static final int IDLE=0, HELD=1, SEND=2, OPEN=3;
    static final float WINDUP=.16f, RECOVERY=.29f;
    int phase=IDLE,kind=-1,pointer=-1;
    float x,y,elapsed,committedPower;
    long pressedAt;

    boolean press(int type,int id,float x,float y,long now) {
        if(phase!=IDLE||(type!=0&&type!=1))return false;
        phase=HELD;kind=type;pointer=id;pressedAt=now;this.x=x;this.y=y;elapsed=committedPower=0;
        return true;
    }
    boolean owns(int id){return phase==HELD&&id==pointer;}
    boolean busy(){return phase!=IDLE;}
    float power(long now){return phase==HELD?Math.min(1f,Math.max(0L,now-pressedAt)/680f):committedPower;}
    boolean release(int id,long eventTime){
        if(!owns(id))return false;
        committedPower=power(eventTime);pointer=-1;phase=SEND;elapsed=0;return true;
    }
    void tap(int type,long now){if(press(type,-2,0,0,now))release(-2,now);}
    // Launch once, after touch has actually been released and the palm has swung into place.
    int advance(float dt){
        if(phase==SEND){
            elapsed+=Math.min(.08f,Math.max(0,dt));
            if(elapsed+1e-6f>=WINDUP){phase=OPEN;elapsed=0;return kind;}
        }else if(phase==OPEN){
            elapsed+=Math.min(.10f,Math.max(0,dt));if(elapsed>=RECOVERY)reset();
        }
        return -1;
    }
    void reset(){phase=IDLE;kind=pointer=-1;elapsed=committedPower=0;}
}
