package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.SharedPreferences;

public final class Settings {
    public static final String[] PRESETS={"Минимум", "Низкий", "Средний", "Высокий", "Ультра"};
    public static final String[] PRESET_NOTES={
        "50% масштаба рендера · 30 кадр/с", "65% масштаба рендера · 30 кадр/с",
        "82% масштаба рендера · 45 кадр/с", "92% масштаба рендера · 60 кадр/с",
        "100% масштаба рендера · 60 кадр/с"
    };
    public static final int CUSTOM = -1;
    public static final int FLAG_SECONDS_DEFAULT=MatchMode.DEFAULT_FLAG_SECONDS,
        FLAG_SECONDS_MIN=MatchMode.MIN_FLAG_SECONDS, FLAG_SECONDS_MAX=MatchMode.MAX_FLAG_SECONDS;
    public static final String[] DIFFICULTIES={"Лёгкая","Обычная","Сложная","Эксперт","Мастер"};
    public volatile float brightness=1f, renderScale=.82f, sensitivity=1f;
    public volatile int fov=76, distance=20, cap=45, preset=2, sceneDetail=2;
    public volatile boolean detail=true, decor=true, particles=true, shadows=false, sound=true, minimap=true;
    public volatile int mapIndex=0, weaponIndex=2, botCount=MatchRoster.DEFAULT_BOTS, difficulty=1;
    public volatile int mode=MatchMode.FLAG, flagSeconds=FLAG_SECONDS_DEFAULT;
    public volatile boolean leftWeaponHand=false,soloRoster=false;
    private final int[] skins=new int[Arsenal.ALL.length];
    private final SharedPreferences prefs;

    public Settings(Context context) {
        prefs=context.getSharedPreferences("frontgrid_settings_v1", Context.MODE_PRIVATE);
        brightness=clamp(prefs.getFloat("brightness",brightness),.65f,1.45f);
        renderScale=clamp(prefs.getFloat("renderScale",renderScale),.5f,1f);
        sensitivity=clamp(prefs.getFloat("sensitivity",sensitivity),.5f,2f);
        fov=Math.round(clamp(prefs.getInt("fov",fov),60,95));
        distance=Math.round(clamp(prefs.getInt("distance",distance),10,32));
        int requested=prefs.getInt("cap",cap); cap=requested<=30 ? 30 : requested<=45 ? 45 : 60;
        preset=Math.round(clamp(prefs.getInt("preset",preset),CUSTOM,4));
        sceneDetail=Math.round(clamp(prefs.getInt("sceneDetail",preset>=0?preset:sceneDetail),0,4));
        detail=prefs.getBoolean("detail",detail); decor=prefs.getBoolean("decor",decor);
        particles=prefs.getBoolean("particles",particles); shadows=prefs.getBoolean("shadows",shadows);
        sound=prefs.getBoolean("sound",sound); minimap=prefs.getBoolean("minimap",minimap);
        botCount=MatchRoster.clampBots(prefs.getInt("botCount",botCount));
        soloRoster=prefs.getBoolean("soloRoster",false);
        difficulty=clampDifficulty(prefs.getInt("difficulty",difficulty));
        mode=clampMode(prefs.getInt("mode",mode));
        flagSeconds=clampFlagSeconds(prefs.getInt("flagSeconds",flagSeconds));
        leftWeaponHand=prefs.getBoolean("leftWeaponHand",leftWeaponHand);
        mapIndex=ArenaSelection.clamp(prefs.getInt("mapIndex",mapIndex));
        weaponIndex=Math.round(clamp(prefs.getInt("weaponIndex",weaponIndex),0,skins.length-1));
        for(int i=0;i<skins.length;i++) skins[i]=prefs.getInt("skin"+i,0)==1?1:0;
    }

    private static float clamp(float x,float low,float high) {
        return Float.isNaN(x) ? low : Math.max(low,Math.min(high,x));
    }

    static int clampDifficulty(int value) { return Math.min(DIFFICULTIES.length-1,Math.max(0,value)); }
    public String difficultyLabel() { return DIFFICULTIES[clampDifficulty(difficulty)]; }
    MatchRoster roster(){return new MatchRoster(botCount,soloRoster);}
    public static int clampMode(int value){return MatchMode.clamp(value);}
    public static int clampFlagSeconds(int value){return MatchMode.clampFlagSeconds(value);}

    public synchronized int getSkin(int weapon) {
        return weapon>=0&&weapon<skins.length ? skins[weapon] : 0;
    }
    public synchronized void setSkin(int weapon,int skin) {
        if(weapon>=0&&weapon<skins.length) skins[weapon]=skin==1?1:0;
    }
    public boolean quietModule(String weaponId) {
        return prefs.getBoolean("quiet."+weaponId,false);
    }
    public void setQuietModule(String weaponId,boolean installed) {
        String key="quiet."+weaponId;
        if(prefs.getBoolean(key,false)!=installed)prefs.edit().putBoolean(key,installed).apply();
    }
    public void setCustom() { preset=CUSTOM; }

    public void applyPreset(int p) {
        if(p<0||p>=PRESETS.length) return;
        renderScale=new float[]{.50f,.65f,.82f,.92f,1f}[p];
        distance=new int[]{11,15,20,26,32}[p];
        cap=new int[]{30,30,45,60,60}[p];
        detail=p>=2; decor=p>=1; particles=p>=1; shadows=p>=3;
        sceneDetail=p;preset=p;
    }
    public String qualityLabel() { return preset>=0&&preset<PRESETS.length?PRESETS[preset]:"Вручную"; }

    public synchronized void save() {
        SharedPreferences.Editor e=prefs.edit()
            .putFloat("brightness",brightness).putFloat("renderScale",renderScale).putFloat("sensitivity",sensitivity)
            .putInt("fov",fov).putInt("distance",distance).putInt("cap",cap).putInt("preset",preset).putInt("sceneDetail",sceneDetail)
            .putBoolean("detail",detail).putBoolean("decor",decor).putBoolean("particles",particles)
            .putBoolean("shadows",shadows).putBoolean("sound",sound).putBoolean("minimap",minimap)
            .putInt("mapIndex",ArenaSelection.clamp(mapIndex)).putInt("weaponIndex",weaponIndex).putInt("botCount",MatchRoster.clampBots(botCount)).putInt("difficulty",clampDifficulty(difficulty))
            .putBoolean("soloRoster",soloRoster)
            .putInt("mode",clampMode(mode)).putInt("flagSeconds",clampFlagSeconds(flagSeconds)).putBoolean("leftWeaponHand",leftWeaponHand);
        for(int i=0;i<skins.length;i++) e.putInt("skin"+i,skins[i]);
        e.apply();
    }
}
