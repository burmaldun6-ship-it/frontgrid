package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.SharedPreferences;

public final class ArsenalPrefsTest {
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args){
        // Seed exact 0.3.1 file/key names. Construct and save the real Settings object.
        Context c=new Context();SharedPreferences old=c.getSharedPreferences("frontgrid_settings_v1",Context.MODE_PRIVATE);
        old.edit().putInt("weaponIndex",3).putInt("skin0",1).putInt("skin1",0).putInt("skin2",1)
                .putInt("skin3",1).putInt("difficulty",2).putBoolean("minimap",false).apply();
        Settings s=new Settings(c);must(s.weaponIndex==3&&s.difficulty==2&&!s.minimap,"old kit and other settings survive");
        must(s.mode==0&&s.flagSeconds==18&&!s.leftWeaponHand,"legacy settings add sensible mode, capture and hand defaults");
        for(int i=0;i<4;i++)must(s.getSkin(i)==(i==1?0:1),"old skin "+i);
        for(int i=4;i<Arsenal.ALL.length;i++)must(s.getSkin(i)==0,"new unselected slot defaults to its first finish");
        int last=Arsenal.ALL.length-1;
        s.weaponIndex=last;s.setSkin(last,1);s.setSkin(4,1);s.save();
        int m24=Arsenal.indexOf("m24"),usp=Arsenal.indexOf("usp");
        must(m24>=8&&usp>=8&&!s.quietModule(Arsenal.ALL[m24].id),"compatible items are initially off");
        s.setQuietModule(Arsenal.ALL[m24].id,true);
        Settings again=new Settings(c);must(again.weaponIndex==last&&again.getSkin(last)==1&&again.getSkin(4)==1,"last new slot persists");
        must(again.getSkin(3)==1&&again.getSkin(0)==1,"saving a new slot did not overwrite old choices");
        must(again.quietModule(Arsenal.ALL[m24].id)&&!again.quietModule(Arsenal.ALL[usp].id),"module is stored per id, not global");
        again.setQuietModule(Arsenal.ALL[m24].id,false);
        must(!new Settings(c).quietModule(Arsenal.ALL[m24].id),"removal persists after reopening");
        again.mode=2;again.flagSeconds=27;again.leftWeaponHand=true;again.save();
        Settings match=new Settings(c);
        must(match.mode==2&&match.flagSeconds==27&&match.leftWeaponHand,"match and weapon hand persist after cold reopen");
        match.mode=1;match.applyPreset(4);match.save();
        Settings second=new Settings(c);
        must(second.mode==1&&second.flagSeconds==27&&second.leftWeaponHand&&second.preset==4,
                "mode and graph presets do not erase capture time or weapon hand");
        second.mode=0;second.leftWeaponHand=false;second.save();
        Settings restored=new Settings(c);
        must(restored.mode==0&&restored.flagSeconds==27&&!restored.leftWeaponHand,"switch back to flag and to the right hand");
        old.edit().putInt("weaponIndex",999).putInt("skin5",99).putInt("mode",100).putInt("flagSeconds",-1).apply();
        Settings recovered=new Settings(c);
        must(recovered.weaponIndex>=0&&recovered.weaponIndex<Arsenal.ALL.length&&recovered.getSkin(5)==0,
                "invalid persisted catalog and finish are bounded safely");
        must(recovered.mode==0&&recovered.flagSeconds==8,"invalid persisted mode and low flag time recover");
        old.edit().putInt("flagSeconds",900).apply();
        must(new Settings(c).flagSeconds==45,"high stored flag time bound");
        System.out.println("ArsenalPrefsTest: legacy slots and keys, mode/flag/left-right round trip, presets, module IDs and corruption clamps.");
    }
}
