package com.dotstudio.frontgrid;
final class Game {
 final Settings settings=new Settings(new android.content.Context());
 final Frame f=new Frame();
 Frame frame(){return f;}
 static final class Frame {
  MapData map; ActorView[] actors={}; EffectView[] effects={}; BotFlashView[] botFlashes={};
  float zoom=1f,y=1.56f,watchedX,watchedZ;UtilityGuide utilityGuide;
  boolean spectating,lan;
  int mode,flagSide=-1,deviceAttackers;
  float flagHeight,arenaTime,deviceRemaining,deviceProgress;
  boolean deviceLit;
  boolean aim,hit; float x,z,yaw,pitch,shotX,shotY,shotZ,shotEndX,shotEndY,shotEndZ,shotLife,relayProgressA,relayProgressB;
 }
 static final class BotFlashView {float x,z,endX,endY=1.30f,endZ,life,ownerX=Float.NaN,ownerZ=Float.NaN; int team;}
 static final class ActorView {boolean alive=true,watched;int team,weapon,weaponSkin;float x,yaw,z,hurt,stride,feet,heightScale=1;}
 static final class EffectView {int kind,team;float x,y,z,radius,life,maxLife,contactTime,contactX,contactY,contactZ;float[] trail;}
}