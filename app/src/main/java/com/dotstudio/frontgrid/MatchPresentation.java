package com.dotstudio.frontgrid;

/** Short native menu copy, independent of the run-time round state. */
final class MatchPresentation {
    static final String[] NAMES={MatchMode.title(MatchMode.FLAG),MatchMode.title(MatchMode.DEATHMATCH),MatchMode.title(MatchMode.DEVICE)};
    private MatchPresentation(){}
    static String name(int type){return MatchMode.title(type);}
    static String objective(int type,int flagSeconds){
        switch(Settings.clampMode(type)){
            case 1:return "Выведите из игры всю команду соперника. До конца раунда никто не возрождается.";
            case 2:return "Установите игровой маяк в отмеченной зоне или остановите его после установки.";
            default:return "Удерживайте флаг "+Settings.clampFlagSeconds(flagSeconds)+" с без соперников в зоне. Выбытие всей команды также завершает раунд.";
        }
    }
    static String homeObjective(int type,int flagSeconds){
        switch(Settings.clampMode(type)){
            case 1:return "Без возрождения до конца раунда";
            case 2:return "40 с отсчёта · 5,7 с на отключение";
            default:return "Удерживайте флаг "+Settings.clampFlagSeconds(flagSeconds)+" с";
        }
    }
    static String mapTag(int type){return type==1?"БАЗЫ":type==2?"ТОЧКА МАЯКА":"ФЛАГ";}
}
