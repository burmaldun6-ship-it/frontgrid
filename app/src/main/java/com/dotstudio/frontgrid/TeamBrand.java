package com.dotstudio.frontgrid;

/** Stable display names/colors; team ids remain 0 (local) and 1 (opposing). */
final class TeamBrand {
    static final int RED=0xffff8586, BLUE=0xff87c5ff;
    private TeamBrand(){}
    static String name(int team){return team==0?"Красные":team==1?"Синие":"Без команды";}
    static int color(int team){return team==0?RED:team==1?BLUE:0xffaec2c3;}
}
