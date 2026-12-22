package com.dotstudio.frontgrid;

import java.util.HashSet;
import java.util.Set;

/** Exact requested game prices and a shop reachable through regular round transitions. */
public final class CatalogEconomyTest {
    private static final String[] NAMES={
        "M24","Scout","M16A1 Sniper","SVD","AWP","M249","RPK","Pecheneg","M16","AK47","M4A4","HK416",
        "G36c","Aug","Famas","AK74M","VAL","AK12","M4A1-M203","AK74-GP30","Double Barrel","Winchester",
        "Spas12","M4Super90","TMP","MP5","MP7A1","P90","UMP45","Bizon","2Mac10","PM","P228","Glock",
        "P99","DesertEagle","USP","Anaconda","2Infinity","2DesertEagle"
    };
    private static final int[] COSTS={
        1500,3000,5000,5000,5000,5000,8000,12000,2500,2500,3000,3500,4000,4000,4500,5000,6000,8000,12000,12000,
        1000,2500,2500,3500,1000,1500,1700,2100,2100,2100,2100,300,500,700,700,700,700,700,1400,1400
    };
    private static final Set<String> MODULES=new HashSet<>(java.util.Arrays.asList(
        "USP","P90","AK47","M4A4","Aug","AK74M","M24","SVD"));
    private static final String[] ORIGINALS={"Кварц-7","Вихрь-М","Контур-4","Гром-2","Бином","Ткач","Витраж","Камертон"};
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static Simulation.Spec kit(Arsenal.Weapon w){
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
            w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode);
    }
    private static void roundLoss(Simulation s){
        while(s.phase==Simulation.COUNTDOWN)s.step(.05f,0,0,0,0,false,false,false,false);
        for(Simulation.Actor a:s.actors)if(a.team==0)s.hurt(a,1000);
        s.step(.05f,0,0,0,0,false,false,false,false);
        must(s.phase==Simulation.RESULT&&s.winner==1,"loss recognized by normal active step");
        must(!s.matchOver(),"three losses should not yet finish a first-to-four match");
        s.beginRound();
    }
    public static void main(String[] args){
        must(Arsenal.ALL.length==48&&NAMES.length==40,"eight stable and forty additions");
        int[] groups=new int[Arsenal.GROUP_LABELS.length];
        Set<String> names=new HashSet<>(),ids=new HashSet<>(),skinNames=new HashSet<>();
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon w=Arsenal.ALL[i];groups[w.group]++;
            must(names.add(w.name)&&ids.add(w.id)&&!w.id.isEmpty(),"duplicate or empty ID: "+w.name);
            must(w.skins.length==2,"two finishes "+w.name);
            for(Arsenal.Skin s:w.skins)must(skinNames.add(s.name),"distinct finish "+s.name);
            must(w.supportsQuietModule==MODULES.contains(w.name),"module whitelist "+w.name);
            if(i<ORIGINALS.length)must(w.name.equals(ORIGINALS[i])&&w.group==Arsenal.COLLECTION,"legacy selection "+i);
            else must(w.name.equals(NAMES[i-8])&&w.price==COSTS[i-8],"requested name and price at slot "+i+": "+w.name);
            for(MapData map:MapData.ALL){
                Simulation.Spec selected=kit(w);
                Simulation sim=new Simulation(map,kit(Arsenal.ALL[0]),51,7,1);
                must(sim.credits==5000,"real opening budget");
                if(w.price>5000)must(sim.purchaseGun(selected,w.price)==Simulation.NOT_ENOUGH&&sim.credits==5000,"cost gate "+w.name);
                for(int r=0;r<3;r++)roundLoss(sim);
                must(sim.round==4&&sim.scoreB==3&&sim.credits==12500,"actual saving after three losses");
                must(sim.purchaseGun(selected,w.price)==Simulation.BOUGHT&&sim.gun==selected&&sim.ammo==w.mag&&sim.reserve==w.reserve
                    &&sim.credits==12500-w.price,"reachable in regular shop "+w.name);
            }
        }
        // Full-magazine numbers read from the documented gameplay HUD, not the right-column reserve.
        String[] hudIds={"scout","awp","ump45","bizon","m16","g36c","val","winchester","spas12","m4super90","m249","rpk","m16a1-sniper","mp5"};
        int[] hudMagnitudes={10,10,25,64,20,30,30,7,8,7,100,75,10,30};
        for(int i=0;i<hudIds.length;i++){
            int index=Arsenal.indexOf(hudIds[i]);
            must(index>=8&&Arsenal.ALL[index].mag==hudMagnitudes[i],"observed gameplay HUD: "+hudIds[i]);
        }
        must(groups[Arsenal.COLLECTION]==8&&groups[Arsenal.SIDEARM]==9&&groups[Arsenal.SMG]==7&&groups[Arsenal.SHOTGUN]==4
            &&groups[Arsenal.RIFLE]==12&&groups[Arsenal.PRECISION]==5&&groups[Arsenal.SUPPORT]==3,"group partition");
        System.out.println("CatalogEconomyTest: 40 exact names/prices, 48 kits, 96 finishes, 8 compatible modules, 14 observed game HUD values; all 144 kit/map combinations purchased after saving through three ordinary defeats.");
    }
}
