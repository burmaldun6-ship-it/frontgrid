package com.dotstudio.frontgrid;

/** Stable catalogue pose anchors. Keep the 0.7.4 world endpoints for the visual effects
 * and NPC simulation; none of these numbers defines a weapon's visible silhouette. */
final class RosterArt {
    private static final String[] IDS={
        "quartz7","vortex-m","contour4","thunder2","binom","loom","prism","chime",
        "m24","scout","m16a1-sniper","svd","awp","m249","rpk","pecheneg",
        "m16","ak47","m4a4","hk416","g36c","aug","famas","ak74m",
        "val","ak12","m4a1-m203","ak74-gp30","double-barrel","winchester","spas12","m4super90",
        "tmp","mp5","mp7a1","p90","ump45","bizon","duo-mac10","pm",
        "p228","glock","p99","deserteagle","usp","anaconda","duo-infinity","duo-deserteagle"
    };
    private static final int[] REACH_ANCHORS={270,336,452,416,348,358,378,403,501,448,510,518,527,510,513,529,486,442,486,451,392,449,483,484,458,510,489,484,416,486,451,477,228,372,310,379,393,387,243,201,241,254,257,287,295,296,234,294};
    static final class Figure {
        final String id; final int slot; final float lo=0,hi;
        final boolean twin,compact;
        Figure(int i){slot=i;id=IDS[i];hi=REACH_ANCHORS[i];compact=i==0||i==38||i>=39;twin=i==38||i==46||i==47;}
    }
    private static final Figure[] POSES=new Figure[48];
    static{for(int i=0;i<POSES.length;i++)POSES[i]=new Figure(i);}
    static Figure figure(int id){return POSES[id];}
    private RosterArt(){}
}
