package com.dotstudio.frontgrid;

/** Five input rhythms for imaginary arena instruments. All times and scores are game values.
 * One instance belongs to a player's current kit; the catalog and skins hold no mutable state. */
final class WeaponRhythm {
    static final int CLASSIC=0, PAIR=1, LOOM=2, PRISM=3, CHIME=4;
    private static final float CHIME_PAUSE=1.15f;
    private int spool;
    private float rest=CHIME_PAUSE;
    private boolean echo;

    void reset(){echo=false;spool=0;rest=CHIME_PAUSE;}
    void interrupt(){echo=false;spool=0;}
    void tick(float dt,int mode,boolean held){
        if(!held)spool=0;
        if(mode==CHIME)rest=Math.min(CHIME_PAUSE,rest+dt);
    }
    boolean wants(int mode,boolean automatic,boolean held,boolean tapped){
        return tapped || (held&&automatic) || (mode==PAIR&&echo);
    }
    boolean charged(){return rest>=CHIME_PAUSE;}
    int spool(){return spool;}
    float chargeFraction(){return rest/CHIME_PAUSE;}

    static int rays(int mode,int base,boolean aim){return mode==PRISM&&aim?1:base;}
    static float scatter(int mode,float base,boolean aim){
        if(mode!=PRISM)return base;
        // A wide, fixed paper-fan plus a little texture; the sight folds it to a single point.
        return aim?.16f:base*.10f;
    }
    static float fan(int mode,int i,int count,boolean aim,float width){
        if(mode!=PRISM||aim||count<2||i==0)return 0;
        int offset=((i+1)/2)*(i%2==1?-1:1);
        return width*offset/(count/2);
    }
    int score(int mode,int base,boolean aim){
        if(mode==PRISM&&aim)return base*3;
        if(mode==CHIME&&charged())return base*3;
        return base;
    }
    float bounce(int mode){
        return mode==CHIME?(charged()?1.02f:.48f):mode==LOOM?1f-spool*.06f:1f;
    }
    /** Called once per resolved pulse, after reading its score and bounce. Never queues empty shots. */
    float after(int mode,float baseInterval,int remaining){
        if(mode==PAIR){
            boolean first=!echo;
            echo=first&&remaining>0;
            return echo?.105f:baseInterval;
        }
        if(mode==LOOM){
            int stage=spool;spool=Math.min(5,spool+1);
            return baseInterval*(1f-.14f*stage);
        }
        if(mode==CHIME)rest=0;
        return baseInterval;
    }
}
