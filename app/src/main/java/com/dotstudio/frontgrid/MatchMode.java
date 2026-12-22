package com.dotstudio.frontgrid;

/** Stable settings IDs for the arena's three rule sets. */
final class MatchMode {
    static final int FLAG=0, DEATHMATCH=1, DEVICE=2;
    static final int DEFAULT_FLAG_SECONDS=18, MIN_FLAG_SECONDS=8, MAX_FLAG_SECONDS=45;
    private static final String[] TITLES={"Захват флага","Командный бой","Закладка"};
    private MatchMode(){}
    static int clamp(int value){return value>=FLAG&&value<=DEVICE?value:FLAG;}
    static int clampFlagSeconds(int sec){return Math.max(MIN_FLAG_SECONDS,Math.min(MAX_FLAG_SECONDS,sec));}
    static String title(int value){return TITLES[clamp(value)];}
}
