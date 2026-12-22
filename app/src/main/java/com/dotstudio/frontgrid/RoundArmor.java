package com.dotstudio.frontgrid;

/** Temporary match-balance item. Points and zones are abstractions from this game only. */
final class RoundArmor {
    static final int NONE=0, VEST=1, VEST_HELMET=2;
    static final int LOW=0, TORSO=1, HEAD=2;
    static final int TORSO_CAP=60, HELMET_CAP=32;

    private int tier, torso, helmet;
    int tier(){return tier;}
    int torso(){return torso;}
    int helmet(){return helmet;}

    static boolean sold(int choice){return choice==VEST||choice==VEST_HELMET;}
    static int price(int choice){
        return choice==VEST?650:choice==VEST_HELMET?1000:choice==NONE?0:-1;
    }
    static String name(int choice){
        return choice==VEST?"Броня":choice==VEST_HELMET?"Броня + шлем":"Без брони";
    }
    static String description(int choice){
        if(choice==VEST)return "Смягчает попадания в корпус до износа.";
        if(choice==VEST_HELMET)return "Два отдельных запаса защиты: корпус и голова.";
        return "Только на текущий раунд.";
    }
    int upgradePrice(int choice){
        if(!sold(choice))return -1;
        return choice>tier?price(choice)-price(tier):0;
    }
    void equip(int choice){
        if(!sold(choice)||choice<=tier)return;
        if(tier==NONE)torso=TORSO_CAP;
        if(choice==VEST_HELMET)helmet=HELMET_CAP;
        tier=choice;
    }

    /** Removes absorbed points from only the struck panel. An otherwise damaging hit never becomes free. */
    int mitigate(int raw,int zone){
        if(raw<=1)return raw;
        if(zone==TORSO&&torso>0){
            int saved=absorb(raw,torso,42);
            torso-=saved;
            return raw-saved;
        }
        if(zone==HEAD&&helmet>0){
            int saved=absorb(raw,helmet,55);
            helmet-=saved;
            return raw-saved;
        }
        return raw;
    }
    private static int absorb(int raw,int points,int percent){
        return Math.min(points,Math.min(raw-1,(int)((raw*(long)percent+50L)/100L)));
    }

    /** Partition the same successful NPC roll; unprotected combat consumes no extra random draw. */
    static int npcZone(float hitRoll,float accuracy,int difficulty){
        float headShare=difficulty>=2?.16f:difficulty==1?.13f:.10f;
        return hitRoll<accuracy*headShare?HEAD:hitRoll>=accuracy*.87f?LOW:TORSO;
    }
}
