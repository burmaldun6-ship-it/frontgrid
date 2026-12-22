package com.dotstudio.frontgrid;

import android.opengl.GLES20;

public final class GlesPreview {
 public static void main(String[] args) throws Exception {
  GLES20.start(args[0]);
  Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
  for(int j=0;j<MapData.ALL.length;j++){
   MapData m=MapData.ALL[j];g.f.map=m;
   Game.ActorView a=new Game.ActorView();a.team=0;
   // Same northern point as the phone's snowy sample when map 2 is selected.
   int[] q=m.spawnA[0];g.f.x=q[0]+.5f;g.f.z=q[1]+.5f;g.f.yaw=m.openingYawA;
   a.x=g.f.x+(float)Math.sin(Math.toRadians(g.f.yaw))*2.8f+.2f;
   a.z=g.f.z+(float)Math.cos(Math.toRadians(g.f.yaw))*2.8f+.16f;
   a.yaw=g.f.yaw;g.f.actors=new Game.ActorView[]{a};
   for(int p:new int[]{0,4}){
    g.settings.applyPreset(p);
    int w=Math.round(800*g.settings.renderScale),h=Math.round(450*g.settings.renderScale);
    r.onSurfaceChanged(null,w,h);r.onDrawFrame(null);GLES20.frame("map-"+(j+1)+"-preset-"+p,w,h);
   }
  }
  GLES20.end();
 }
}

