package com.dotstudio.frontgrid;

import android.content.Context;

/** Real Settings with the host preference adapter; separate from native Android UI smoke. */
public final class SoloRosterPreferenceTest {
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        Context c=new Context();
        Settings first=new Settings(c);
        must(!first.soloRoster&&first.roster().sizeLabel().equals("4×4"),"old profiles stay balanced by default");
        first.soloRoster=true;first.botCount=11;first.mode=MatchMode.DEVICE;first.difficulty=2;first.save();
        Settings later=new Settings(c);
        must(later.soloRoster&&later.roster().sizeLabel().equals("1×11")&&later.mode==MatchMode.DEVICE&&
            later.difficulty==2,"reload restores Solo without losing mode/difficulty");
        later.soloRoster=false;later.botCount=6;later.save();
        Settings back=new Settings(c);
        must(!back.soloRoster&&back.roster().sizeLabel().equals("4×3")&&back.roster().allies()==3&&
            back.roster().amber==3,"balanced persisted: six NPCs actually split 3+3");
        back.botCount=0;back.save();
        must(new Settings(c).roster().sizeLabel().equals("1×1"),"minimum persists safely");
        back.soloRoster=true;back.botCount=200;back.save();
        must(new Settings(c).roster().sizeLabel().equals("1×11"),"maximum persists safely");
        System.out.println("PASS SoloRosterPreferenceTest: remembered selection with real Settings, literal even split, legacy defaults, clamps.");
    }
}
