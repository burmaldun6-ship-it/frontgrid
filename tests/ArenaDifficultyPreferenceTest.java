package com.dotstudio.frontgrid;

import android.content.Context;

public final class ArenaDifficultyPreferenceTest {
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        Context c=new Context();
        c.getSharedPreferences("frontgrid_settings_v1",Context.MODE_PRIVATE).edit()
            .putInt("mapIndex",2).putInt("difficulty",2).putInt("botCount",9).apply();
        Settings first=new Settings(c);
        must(first.mapIndex==2&&first.difficulty==2&&first.botCount==9&&first.difficultyLabel().equals("Сложная"),
            "old map, hard tier and roster must keep their saved IDs");
        must(Settings.DIFFICULTIES.length==5&&MapData.ALL.length==5,"five settings and maps");
        String[] maps={"Медный разлом","Док отлива","Меридиан","Тепличная дуга","Белая ветка"};
        String[] labels={"Лёгкая","Обычная","Сложная","Эксперт","Мастер"};
        int checks=0;
        for(int map=0;map<maps.length;map++)for(int level=0;level<labels.length;level++){
            first.mapIndex=map;first.difficulty=level;
            first.soloRoster=(map&1)==1;first.botCount=first.soloRoster?11:7;
            first.mode=MatchMode.DEVICE;first.flagSeconds=24;first.save();
            Settings later=new Settings(c);
            must(later.mapIndex==map&&ArenaSelection.at(later.mapIndex).name.equals(maps[map]),
                "new map persists with correct entry shared by menu and match");
            must(later.difficulty==level&&later.difficultyLabel().equals(labels[level]),
                "difficulty preference lost or shifted");
            must(first.soloRoster==later.soloRoster&&later.botCount==first.botCount&&later.mode==MatchMode.DEVICE&&later.flagSeconds==24,
                "changing a map or difficulty must not alter roster or other selections");
            checks++;
        }
        first.mapIndex=Integer.MAX_VALUE;first.difficulty=Integer.MAX_VALUE;first.save();
        Settings safe=new Settings(c);
        must(safe.mapIndex==4&&safe.difficulty==4,"upper bounds");
        first.mapIndex=Integer.MIN_VALUE;first.difficulty=Integer.MIN_VALUE;first.save();
        safe=new Settings(c);must(safe.mapIndex==0&&safe.difficulty==0,"lower bounds");
        System.out.printf("PASS: %d real Settings map/tier save+reload combinations, both rosters, old IDs and corrupt bounds.%n",checks);
    }
}
