package com.dotstudio.frontgrid;

/** A total bot count, excluding the human player. Shared by previews, match and HUD. */
final class MatchRoster {
    static final int MIN_BOTS=1, MAX_BOTS=11, DEFAULT_BOTS=7;
    final int botCount, mint, amber;
    final boolean solo;

    // Retain the old implicit roster for repeatable historical simulation fixtures.
    MatchRoster(int requestedBots){this(requestedBots,false,false);}
    MatchRoster(int requestedBots,boolean solo){this(requestedBots,solo,true);}
    private MatchRoster(int requestedBots,boolean solo,boolean evenBots){
        this.solo=solo;
        botCount=clampBots(requestedBots);
        mint=solo?1:evenBots?1+botCount/2:(botCount+1)/2;
        amber=botCount+1-mint;
    }
    static int clampBots(int botCount){
        return Math.max(MIN_BOTS,Math.min(MAX_BOTS,botCount));
    }
    int allies(){return mint-1;}
    String sizeLabel(){return mint+"×"+amber;}
    String formatLabel(){return solo?"Один против всех":"Поровну";}
    String explanation(){
        if(solo)return "У вас нет союзников. Все выбранные боты играют за синих.";
        if(botCount==1)return "Один бот за синих: матч один на один.";
        if((botCount&1)==0)return "Боты 50/50. Вы — дополнительный участник красных.";
        return "Лишний бот у синих: с учётом игрока команды равны.";
    }
    static String botLabel(int count){
        int last=count%10, lastTwo=count%100;
        return count+" "+(lastTwo>=11&&lastTwo<=14?"ботов":last==1?"бот":last>=2&&last<=4?"бота":"ботов");
    }
}

