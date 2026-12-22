package com.dotstudio.frontgrid;

/** The imaginary timed board marker. This is a match state machine, not a physical object. */
final class ArcadeDevice {
    static final int READY=0, ACTIVE=1, DISABLED=2, COMPLETE=3;
    static final double PLACE_SECONDS=3.0, DISABLE_SECONDS=5.7, SIGNAL_SECONDS=40.0;
    private static final double EPS=.00001;
    private final Simulation s;
    private int requested=-1;
    private double held,remaining;
    int state=READY,worker=-1,signalSeq;

    ArcadeDevice(Simulation s){this.s=s;}
    int attacker(){return (s.round-1)&1;}
    int defender(){return 1-attacker();}
    int operatingTeam(){return state==READY?attacker():state==ACTIVE?defender():-1;}
    double remaining(){return remaining;}
    double held(){return held;}
    double actionSeconds(){return state==ACTIVE?DISABLE_SECONDS:PLACE_SECONDS;}
    float progress(){return (float)Math.min(1,held/actionSeconds());}
    boolean isRunning(){return state==ACTIVE;}

    void beginRound(){state=READY;requested=worker=-1;held=remaining=0;}
    void beginTick(){requested=-1;}
    boolean canWork(Simulation.Actor a){
        return s.mode==MatchMode.DEVICE&&s.phase==Simulation.ACTIVE&&a.alive()&&a.grounded&&
            a.team==operatingTeam()&&s.arena.inRelay(a.x,a.z)&&
            s.line(a.x,1.05f,a.z,s.arena.relayX,.35f,s.arena.relayZ);
    }
    boolean request(Simulation.Actor a){
        // Local input is evaluated before NPCs. Neither a crowd nor a different
        // character can advance the existing hold.
        if(!canWork(a)||requested>=0&&requested!=a.id)return false;
        requested=a.id;return true;
    }
    boolean requestedByPlayer(){return requested==0;}

    void tick(float dt,float regulationLeft){
        if(s.mode!=MatchMode.DEVICE)return;
        if(requested<0||!canWork(s.actors[requested])){
            worker=-1;held=0;
        }else if(worker!=requested){
            worker=requested;held=0;
        }
        if(state==READY){
            if(worker>=0&&regulationLeft>0){
                held+=Math.min(dt,regulationLeft);
                if(held+EPS>=PLACE_SECONDS){
                    // Lock in at the game-tick boundary; the FULL 40.0 s begins now.
                    state=ACTIVE;remaining=SIGNAL_SECONDS;held=0;worker=-1;signalSeq++;
                }
            }
        }else if(state==ACTIVE){
            double slice=Math.min(dt,remaining);
            if(worker>=0&&held+slice+EPS>=DISABLE_SECONDS){
                // If both finish on the same tick/time, the completed hold beats zero.
                remaining=Math.max(0,remaining-Math.min(slice,DISABLE_SECONDS-held));
                state=DISABLED;held=0;worker=-1;signalSeq++;
                return;
            }
            if(worker>=0)held+=slice;
            remaining=Math.max(0,remaining-slice);
            if(remaining<=EPS){remaining=0;state=COMPLETE;held=0;worker=-1;signalSeq++;}
        }
    }
}
