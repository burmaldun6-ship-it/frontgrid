package com.dotstudio.frontgrid;

/** Step-level checks of the game's trigger input, magazine transaction and weapon rhythms. */
public final class ReloadFireTest {
    private static final float DT=.01f;
    private static final int CAP=9, STOCK=24;
    private static void must(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static Simulation.Spec kit(boolean automatic,int mode){
        return new Simulation.Spec(CAP,STOCK,1,1,.20f,.49f,.12f,.09f,.10f,automatic,mode);
    }
    private static Simulation active(MapData map,boolean automatic,int mode){
        Simulation s=new Simulation(map,kit(automatic,mode),192,1,0,MatchMode.DEATHMATCH,18);
        s.phase=Simulation.ACTIVE;s.clock=0;
        for(int i=1;i<s.actors.length;i++){s.actors[i].wait=999f;s.actors[i].hp=10000;s.actors[i].canThrow=false;}
        return s;
    }
    private static void tick(Simulation s,boolean held,boolean tapped,boolean reload){
        s.step(DT,0,0,0,0,held,tapped,reload,false);
    }
    private static void idle(Simulation s,int steps){while(steps-->0)tick(s,false,false,false);}
    private static void tap(Simulation s){tick(s,false,true,false);}
    private static void request(Simulation s){tick(s,false,false,true);}
    private static void partial(MapData map){
        for(boolean automatic:new boolean[]{false,true}){
            for(int wait:new int[]{0,18,47}){
                Simulation s=active(map,automatic,WeaponRhythm.CLASSIC);
                s.ammo=3;request(s);idle(s,wait);
                must(s.magTime>0&&s.reserve==STOCK&&s.ammo==3,"partial before fire");
                tap(s); // Down and up can both occur before the next simulation frame.
                must(s.magTime==0&&s.reloadCancelSeq==1&&s.reloadSeq==1,"one cancellation, no false refill completion");
                must(s.shotSeq==1&&s.ammo==2&&s.reserve==STOCK,"same tap fires with no refill");
                idle(s,80);
                must(s.shotSeq==1&&s.ammo==2&&s.reserve==STOCK,"no late shot/refill from the old tap");
            }
        }
        Simulation s=active(map,true,WeaponRhythm.CLASSIC);
        s.ammo=5;request(s);
        for(int i=0;i<35;i++)tick(s,true,i==0,false);
        must(s.shotSeq==2&&s.ammo==3&&s.reserve==STOCK&&s.reloadCancelSeq==1,"held automatic returns to the normal cadence");
        int shots=s.shotSeq;idle(s,90);
        must(s.shotSeq==shots,"automatic stops on release");
        s=active(map,false,WeaponRhythm.CLASSIC);
        tap(s);request(s);
        for(int i=0;i<70;i++)tick(s,true,false,false);
        must(s.shotSeq==1&&s.reloadCancelSeq==0&&s.magTime==0&&s.ammo==CAP&&s.reserve==STOCK-1,
            "holding an old semi press is not a new input; its reload completes");
        s=active(map,false,WeaponRhythm.CLASSIC);
        s.ammo=4;request(s);tick(s,false,true,true);
        must(s.reloadCancelSeq==1&&s.magTime==0&&s.shotSeq==1&&s.ammo==3,
            "new simultaneous reload request does not swallow a valid interrupt");
    }
    private static void cooldown(MapData map){
        Simulation s=active(map,false,WeaponRhythm.CLASSIC);
        tap(s);request(s);tap(s);
        must(s.shotSeq==1&&s.magTime==0&&s.cooldown>0&&s.reloadCancelSeq==1,
            "tap cancels during cadence but cannot bypass normal cooldown");
        idle(s,4);must(s.shotSeq==1,"queued tap not executed too early");
        idle(s,30);must(s.shotSeq==2&&s.ammo==CAP-2&&s.reserve==STOCK,"one shot from the same press on next legal tick");
        idle(s,90);must(s.shotSeq==2,"no extra shot");
        for(int fence=0;fence<4;fence++){
            s=active(map,false,WeaponRhythm.CLASSIC);
            tap(s);request(s);tap(s);
            must(s.shotSeq==1&&s.reloadCancelSeq==1,"tap is still pending when input is fenced");
            if(fence==0)s.clearReloadFireRequest(); // e.g. map opens, pause or touch is cancelled
            if(fence==1)s.changeGun(kit(false,WeaponRhythm.CLASSIC));
            if(fence==2)s.actors[0].hp=0;
            if(fence==3){s.beginRound();s.phase=Simulation.ACTIVE;}
            idle(s,70);
            must(s.shotSeq==1,"pending shot cannot survive input reset, kit change, defeat or new round");
        }
        s=active(map,true,WeaponRhythm.CLASSIC);
        tick(s,true,true,false);request(s);tick(s,true,false,false);
        must(s.shotSeq==1&&s.reloadCancelSeq==1&&s.magTime==0,"a continuing automatic hold cancels");
        idle(s,70);
        must(s.shotSeq==1,"released continuing fire with no new tap is not queued");
    }
    private static void empty(MapData map){
        for(boolean automatic:new boolean[]{false,true}){
            Simulation s=active(map,automatic,WeaponRhythm.CLASSIC);
            s.ammo=0;request(s);idle(s,3);
            float before=s.magTime;tap(s);
            must(s.magTime>0&&Math.abs(s.magTime-(before-DT))<.0001f&&s.shotSeq==0&&s.reserve==STOCK,
                "quick tap during empty refill does not pause, restart or supply ammo");
            // Arrive just before refill. A second quick tap in this same update is still an empty tap.
            while(s.magTime>DT)idle(s,1);
            must(s.magTime>0,"same-frame boundary staged");
            tap(s);
            must(s.shotSeq==0&&s.reloadCancelSeq==0&&s.magTime==0&&s.ammo==CAP&&s.reserve==STOCK-CAP&&s.reloadSeq==2,
                "empty tap at finish cannot fire itself");
            tap(s);must(s.shotSeq==1&&s.ammo==CAP-1,"new tap fires after full reload");

            s=active(map,automatic,WeaponRhythm.CLASSIC);
            s.ammo=0;
            tap(s);must(s.magTime>0&&s.shotSeq==0,"trigger on an empty magazine still starts normal refill");
            while(s.magTime>DT){
                tick(s,true,false,false);
                must(s.shotSeq==0&&s.reloadCancelSeq==0&&s.magTime>0,"no premature shot while held");
            }
            tick(s,true,false,false);
            must(s.magTime==0&&s.shotSeq==(automatic?1:0)&&s.ammo==(automatic?CAP-1:CAP),
                "only an automatic held trigger can resume at exact full reload");
        }
    }
    private static void paired(MapData map){
        Simulation s=active(map,false,WeaponRhythm.PAIR);
        s.ammo=5;tap(s);request(s);idle(s,4);
        must(s.magTime>0&&s.shotSeq==1&&s.reloadCancelSeq==0,"old rhythm echo never interrupts reload");
        tap(s);idle(s,55);
        must(s.shotSeq==3&&s.ammo==2&&s.reserve==STOCK&&s.reloadCancelSeq==1,"new tap resolves exactly its own intended pair");
        s=active(map,false,WeaponRhythm.PAIR);
        s.ammo=1;request(s);tap(s);idle(s,65);
        must(s.shotSeq==1&&s.ammo==0&&s.reserve==STOCK,"last shot cannot schedule a phantom echo");
    }
    public static void main(String[] args){
        for(MapData map:MapData.ALL){partial(map);cooldown(map);empty(map);paired(map);}
        System.out.println("PASS ReloadFireTest: three arenas, partial/empty, elapsed refill boundary, fast tap, holds, cadence, input reset and paired rhythm.");
    }
}
