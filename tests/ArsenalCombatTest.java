package com.dotstudio.frontgrid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Drives the real Simulation.step input and purchaseGun, not just catalog values. */
public final class ArsenalCombatTest {
    private static final float DT=.01f;
    private static void must(boolean v,String msg){if(!v)throw new AssertionError(msg);}
    private static Simulation.Spec kit(int slot){
        Arsenal.Weapon w=Arsenal.ALL[slot];
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
                w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode);
    }
    private static Simulation active(int slot){
        MapData map=MapData.ALL[0];Simulation s=new Simulation(map,kit(slot),417,1,0);
        // Keep bots alive but harmless, beside a clear short patch rather than depending on spawn facing.
        outer: for(int z=2;z<map.height-2;z++)for(int x=2;x<map.width-4;x++)
            if(!map.solid(x,z)&&!map.solid(x+1,z)&&!map.solid(x+2,z)){
                s.actors[0].x=x+.50f;s.actors[0].z=z+.50f;break outer;
            }
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        s.actors[1].hp=10000;s.actors[1].wait=999;s.actors[1].canThrow=false;
        return s;
    }
    private static void frame(Simulation s,boolean held,boolean tap,boolean reload,boolean aim){
        // Re-seating the target removes NPC steering from this input/score fixture. Camera kick
        // is not cleared here: sustained-fire tests use the same camera as the real match.
        Simulation.Actor me=s.actors[0],npc=s.actors[1];
        npc.x=me.x+.88f;npc.z=me.z;npc.wait=999;me.yaw=90;me.pitch=0;
        s.step(DT,0,0,0,0,held,tap,reload,aim);
        must(s.phase==Simulation.ACTIVE,"round stayed live");
    }
    private static void rest(Simulation s,int n){for(int i=0;i<n;i++)frame(s,false,false,false,false);}
    private static List<Integer> heldTimes(Simulation s,int frames){
        List<Integer> times=new ArrayList<>();int before=s.shotSeq;
        for(int i=0;i<frames;i++){frame(s,true,false,false,false);if(s.shotSeq!=before){times.add(i);before=s.shotSeq;}}
        return times;
    }
    private static void pair(){
        Simulation s=active(4);int mag=s.ammo;
        frame(s,true,true,false,false);must(s.shotSeq==1,"first pair note immediately");
        rest(s,7);must(s.shotSeq==1,"pair notes not simultaneous");
        rest(s,8);must(s.shotSeq==2&&s.ammo==mag-2,"released tap still emits a second real pulse");
        rest(s,70);must(s.shotSeq==2,"no third note / no repeat");
        frame(s,false,true,false,false);frame(s,false,false,true,false);rest(s,28);
        must(s.shotSeq==3&&s.magTime>0,"manual reload cancels pending echo");
        rest(s,160);must(s.ammo==mag,"reload recovers capacity");
        s.ammo=1;frame(s,false,true,false,false);rest(s,65);
        must(s.ammo==0&&s.shotSeq==4,"odd last charge never schedules a phantom note");
        Simulation swap=active(4);frame(swap,false,true,false,false);
        swap.changeGun(kit(0));rest(swap,55);must(swap.shotSeq==1&&swap.ammo==Arsenal.ALL[0].mag,"swap clears queued echo");
    }
    private static void loom(){
        Simulation s=active(5);List<Integer> run=heldTimes(s,180);
        must(run.size()>=12,"spool reaches its fast rhythm");
        int first=run.get(1)-run.get(0),last=run.get(run.size()-1)-run.get(run.size()-2);
        must(first>=23&&last<=9&&first>last*2,"actual pulse intervals accelerate");
        frame(s,false,false,false,false);List<Integer> restarted=heldTimes(s,58);
        must(restarted.size()>=2&&restarted.get(1)-restarted.get(0)>=23,"releasing the trigger loses spin");
        System.out.println("Loom: intervals on hold "+first+" -> "+last+" ticks; release restores the slow cadence.");
    }
    private static void prism(){
        Simulation wide=active(6),focus=active(6);int hp=wide.actors[1].hp;
        frame(wide,false,true,false,false);frame(focus,false,true,false,true);
        int fan=hp-wide.actors[1].hp,beam=hp-focus.actors[1].hp;
        must(wide.hitSeq==5&&focus.hitSeq==1&&wide.ammo==focus.ammo,"five resolved fan contacts vs one ray for one stock");
        must(fan==70&&beam==42&&fan>beam,"focusing trades close total score for a tighter ray");
        System.out.println("Prism: "+wide.hitSeq+" contacts / "+fan+" game points (open) vs "+focus.hitSeq+" / "+beam+" (focused).");
    }
    private static void chime(){
        Simulation s=active(7);int before=s.actors[1].hp;
        frame(s,false,true,false,false);int full=before-s.actors[1].hp;float fullBounce=s.kickV;
        rest(s,32);before=s.actors[1].hp;s.kickH=s.kickV=0;
        frame(s,false,true,false,false);int thin=before-s.actors[1].hp;float thinBounce=s.kickV;
        must(!s.rhythm.charged()&&full==72&&thin==24&&fullBounce>thinBounce*1.6f,"unrested chime has weaker score and recoil");
        rest(s,125);before=s.actors[1].hp;must(s.rhythm.charged(),"meter finishes while player waits");
        frame(s,false,true,false,false);must(before-s.actors[1].hp==full,"a complete pause restores the strong pulse");
        System.out.println("Chime: "+full+" / "+thin+" / "+full+" game points across tap, quick tap, rested tap.");
    }
    private static void catalogAndShop(){
        Set<String> toolFeel=new HashSet<>();
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon w=Arsenal.ALL[i];Simulation s=new Simulation(MapData.ALL[0],kit(0),15,1,0);
            Simulation.Spec k=kit(i);
            if(w.price>0){
                s.credits=w.price-1;
                must(s.purchaseGun(k,w.price)==Simulation.NOT_ENOUGH&&s.credits==w.price-1,"reject unaffordable "+w.name);
            }
            s.credits=w.price;
            must(s.purchaseGun(k,w.price)==Simulation.BOUGHT&&s.credits==0&&s.ammo==w.mag&&s.reserve==w.reserve
                    &&s.gun.mode==w.mode,"exact-price loadout appears "+w.name);
            s.phase=Simulation.ACTIVE;
            must(s.purchaseGun(kit(0),0)==Simulation.NO_PREP&&s.gun==k,"can't change on active play");
            Simulation kick=active(i);frame(kick,true,true,false,false);
            must(kick.shotSeq==1&&kick.ammo==w.mag-1&&kick.kickV>0,"actual shot and measured recoil "+w.name);
            must(toolFeel.add(kick.kickV+":"+kick.kickH+":"+kick.cooldown+":"+w.mag+":"+w.pellets),
                "actual runtime response is not a duplicate "+w.name);
            int spare=kick.reserve;
            frame(kick,false,false,true,false);
            rest(kick,(int)(w.reload/DT)+4);
            must(kick.ammo==w.mag&&kick.reserve==spare-1&&kick.magTime==0,"actual stock transfers after a reload "+w.name);
        }
        Simulation starter=new Simulation(MapData.ALL[0],kit(0),6,1,0);
        int starting=starter.credits;must(starting>=650&&starter.purchaseGun(kit(4),Arsenal.ALL[4].price)==Simulation.BOUGHT
                &&starter.credits==starting-650,"compatible old affordable option in an opening shop");
        Simulation a=active(0),b=active(1),c=active(2),d=active(3);
        frame(a,true,true,false,false);frame(d,true,true,false,false);
        must(heldTimes(a,90).isEmpty()&&heldTimes(d,90).isEmpty(),"old tap slots remain manual");
        must(heldTimes(b,90).size()>heldTimes(c,90).size(),"old automatics keep different pace");
    }
    private static void expansionRoles(){
        Simulation awp=active(Arsenal.indexOf("awp")), scout=active(Arsenal.indexOf("scout"));
        frame(awp,false,true,false,true);frame(scout,false,true,false,true);
        must(awp.actors[1].hp<scout.actors[1].hp&&awp.cooldown>scout.cooldown,"heavy precision trade-off");
        Simulation tiny=active(Arsenal.indexOf("tmp")), heavy=active(Arsenal.indexOf("m249"));
        must(tiny.ammo<heavy.ammo&&heldTimes(tiny,65).size()>heldTimes(heavy,65).size(),"light rapid vs prolonged support");
        frame(tiny,false,false,true,false);frame(heavy,false,false,true,false);
        must(tiny.magTime<heavy.magTime,"support pays more for replenishing its bigger stock");
        Simulation compact=active(Arsenal.indexOf("pm")), g=active(Arsenal.indexOf("glock"));
        frame(compact,true,true,false,false);frame(g,true,true,false,false);rest(compact,18);rest(g,18);
        must(compact.shotSeq==1&&g.shotSeq==2,"one tap vs queued pair in separate pistols");
        Simulation spread=active(Arsenal.indexOf("spas12")), point=active(Arsenal.indexOf("spas12"));
        frame(spread,false,true,false,false);frame(point,false,true,false,true);
        must(spread.hitSeq==5&&point.hitSeq==1,"switching aim changes actual ray count");
        Simulation h=active(Arsenal.indexOf("ak12"));
        List<Integer> timings=heldTimes(h,200);
        must(timings.size()>6&&timings.get(1)-timings.get(0)>timings.get(6)-timings.get(5),"automatic variant really ramps");
        Simulation pair=active(Arsenal.indexOf("duo-deserteagle")), single=active(Arsenal.indexOf("deserteagle"));
        frame(pair,true,true,false,false);frame(single,true,true,false,false);
        must(pair.hitSeq==2&&single.hitSeq==1,"duo profile emits two points of contact per resolved volley");
    }
    public static void main(String[] args){
        catalogAndShop();pair();loom();prism();chime();expansionRoles();
        System.out.println("ArsenalCombatTest: all 48 prices, first shots, measured camera states and reserve reloads; contrasting live input across all six groups.");
    }
}
