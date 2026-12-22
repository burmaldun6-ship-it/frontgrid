package com.dotstudio.frontgrid;

import java.util.Random;

/** One catalog choice per NPC for the full round. All behavior derives from arcade values. */
final class NpcLoadout {
    final int slot,skin;
    final Arsenal.Weapon item;
    final float beatScale,pointScale;
    final float reach;
    int rounds;
    private float refill;

    private NpcLoadout(int slot,int skin){
        this.slot=slot;this.skin=skin;item=Arsenal.ALL[slot];
        rounds=item.mag;
        // The game catalog changes what a bot does, without removing human reaction
        // windows or copying the stronger player-only combat loops.
        beatScale=Simulation.clamp(.89f+.34f*item.interval,.92f,1.29f);
        float potency=item.damage*(1f+.21f*(item.pellets-1));
        pointScale=Simulation.clamp(.79f+potency*.0064f,.89f,1.24f);
        RosterArt.Figure figure=RosterArt.figure(slot);
        reach=carryZ(figure,figure.hi);
    }

    /** Sampling without replacement. A separate seed stream leaves AI/player RNG untouched. */
    static NpcLoadout draw(Random random,boolean[] used,int previous){
        int available=0;
        for(int i=0;i<used.length;i++)if(!used[i]&&i!=previous)available++;
        if(available==0){
            // The current 48-item catalog exceeds any supported roster. A singleton
            // catalog could at worst repeat an NPC's own last-round choice.
            previous=-1;
            for(boolean taken:used)if(!taken)available++;
        }
        if(available<=0)throw new IllegalStateException("NPC catalog exhausted");
        int nth=random.nextInt(available);
        for(int i=0;i<used.length;i++)if(!used[i]&&i!=previous&&nth--==0){
            used[i]=true;
            return new NpcLoadout(i,random.nextInt(Arsenal.ALL[i].skins.length));
        }
        throw new AssertionError("NPC draft");
    }
    void tick(float dt){
        if(refill<=0)return;
        refill=Math.max(0,refill-dt);
        if(refill<=.00001f){refill=0;rounds=item.mag;}
    }
    boolean ready(){return rounds>0;}
    void expend(){
        // Fresh magazines are available to NPCs in this arcade match so that a
        // no-time-limit round can't strand two empty-handed surviving bots.
        if(--rounds==0)refill=item.reload;
    }

    static final float HOLD_X=.262f,HOLD_Z=.235f,TIP_Y=1.30f;
    static float carryZ(RosterArt.Figure f,float artX){
        float atGrip=f.lo+(f.hi-f.lo)*(f.compact?.24f:.29f);
        return HOLD_Z+(artX-atGrip)*.00166f;
    }
}
