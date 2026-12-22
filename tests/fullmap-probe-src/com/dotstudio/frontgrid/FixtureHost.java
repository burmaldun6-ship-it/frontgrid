package com.dotstudio.frontgrid;

import android.content.Context;
final class MainActivity {int pauses,shops;void requestPause(){pauses++;}void requestShop(){shops++;}}
/** Non-native bridge only: the production HUD and actual simulation run in this fixture. */
final class Game {
 final MainActivity activity=new MainActivity();
 final Simulation sim;
 final Context context=new Context();
 final Settings settings=new Settings(context);
 final int weapon=2,skin=0;
 final Arsenal.Weapon gun=Arsenal.ALL[weapon];
 final SpectatorCamera camera;
 int modules,watchSwitches;
 Game(MapData map,int mode){
  sim=new Simulation(map,new Simulation.Spec(gun.mag,gun.reserve,gun.pellets,gun.damage,gun.interval,gun.reload,
    gun.kickPitch,gun.kickYaw,gun.spread,gun.automatic,gun.mode,gun.group==Arsenal.PRECISION),24,7,1,mode,18);
  camera=new SpectatorCamera(sim);sim.phase=Simulation.ACTIVE;sim.clock=80;camera.update(0);
 }
 int armorTier(){return number("armorTier");}
 int armorTorso(){return number("armorTorso");}
 int armorHelmet(){return number("armorHelmet");}
 private int number(String getter){
  try{return (Integer)Simulation.class.getDeclaredMethod(getter).invoke(sim);}
  catch(NoSuchMethodException absent){return 0;}
  catch(ReflectiveOperationException error){throw new AssertionError(error);}
 }
 boolean inBuyPhase(){return sim.phase==Simulation.COUNTDOWN;}
 boolean requestQuietModule(){modules++;return true;}
 boolean watchBy(int dir){watchSwitches++;return camera.switchBy(dir);}
 Frame frame(){camera.update(0);return new Frame(sim,camera);}
 static final class Frame {
  final Object utilityGuide=null;
  boolean spectating,precision;
  int watchedId,watchedHp,watchNumber,watchCount,watchedWeapon;
  float watchedX,watchedZ,watchedYaw,aimBlend,zoom=1,reticleX=1,reticleY=1;
  Frame(Simulation s,SpectatorCamera camera){
   spectating=camera.on();
   Simulation.Actor a=camera.target();
   watchedId=a==null?-1:a.id;watchedHp=a==null?0:a.hp;watchedWeapon=weaponOf(a);
   watchNumber=camera.ordinal();watchCount=camera.count();
   watchedX=a==null?camera.x():a.x;watchedZ=a==null?camera.z():a.z;watchedYaw=a==null?camera.yaw():a.yaw;
   aimBlend=s.aimBlend();
  }
  private static int weaponOf(Simulation.Actor a){
   if(a==null)return -1;
   try{
    Object kit=Simulation.Actor.class.getDeclaredField("kit").get(a);
    return kit.getClass().getDeclaredField("slot").getInt(kit);
   }catch(NoSuchFieldException older){return 0;}
   catch(ReflectiveOperationException error){throw new AssertionError(error);}
  }
 }
}
