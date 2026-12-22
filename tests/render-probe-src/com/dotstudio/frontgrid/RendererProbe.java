package com.dotstudio.frontgrid;
import android.opengl.GLES20;
public final class RendererProbe {
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
 static void render(WorldRenderer r) {
  GLES20.calls=0;GLES20.triangles=0;r.onDrawFrame(null);
  WorldRenderer.Stats stats=r.stats();check(stats.triangles==GLES20.triangles,"triangle instrumentation");check(stats.drawCalls==GLES20.calls,"draw instrumentation");
 }
 public static void main(String[] args) {
  Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
  for(MapData map:MapData.ALL){
   g.f.map=map;g.f.x=map.relayX+.5f;g.f.z=map.relayZ+.5f;g.f.yaw=map.openingYawA;
   g.f.actors=new Game.ActorView[11];
   for(int i=0;i<11;i++){Game.ActorView a=new Game.ActorView();a.x=g.f.x+(i%3)*1.3f;a.z=g.f.z+(i/3)*1.65f;a.team=i%2;g.f.actors[i]=a;}
   int prior=0;
   for(int p=0;p<5;p++){
    g.settings.applyPreset(p);
    r.onSurfaceChanged(null,Math.round(1000*g.settings.renderScale),Math.round(562*g.settings.renderScale));
    render(r);
    WorldRenderer.Stats stats=r.stats();
    System.out.printf("%s preset %d: %dx%d, %d triangles, %d draw calls, %d/%d chunks, %d detailed actors%n",map.name,p,stats.pixelWidth,stats.pixelHeight,stats.triangles,stats.drawCalls,stats.visibleChunks,stats.totalChunks,stats.detailedActors);
    check(stats.qualityTier==p&&stats.visibleChunks>0,"tier and visibility");
    check(stats.triangles>prior,"submitted triangles monotonically grow in this benchmark");
    prior=stats.triangles;
   }
   Game.EffectView orb=new Game.EffectView(),burst=new Game.EffectView(),fog=new Game.EffectView();
   orb.kind=1; orb.x=g.f.x+2;orb.y=.72f;orb.z=g.f.z+3;orb.life=.9f;orb.maxLife=2;
   burst.kind=2;burst.x=g.f.x+.3f;burst.y=.19f;burst.z=g.f.z+.23f;burst.radius=2;burst.life=.34f;burst.maxLife=.55f;
   fog.kind=3;fog.x=g.f.x+4;fog.z=g.f.z+3;fog.radius=2;fog.life=4;fog.maxLife=7;
   g.settings.applyPreset(0);
   render(r);int bas=r.stats().triangles,baseCalls=r.stats().drawCalls;
   Game.BotFlashView f=new Game.BotFlashView();
   f.x=g.f.x+1.6f;f.z=g.f.z+1.5f;f.endX=g.f.x+.3f;f.endZ=g.f.z+.23f;f.team=1;f.life=.15f;
   g.f.botFlashes=new Game.BotFlashView[]{f,f};render(r);
   check(r.stats().triangles>bas&&r.stats().drawCalls==baseCalls+1,"both NPC flashes batched on no-particles preset");
   g.f.botFlashes=new Game.BotFlashView[]{};
   // Dense game fog intentionally hides scene actors. Their varying mesh
   // triangle count is not evidence that an effect disappeared. Keep the
   // original assertion, but measure effects against an actor-free baseline,
   // then require every effect by itself to submit geometry as well.
   g.f.actors=new Game.ActorView[]{};render(r);int effectBase=r.stats().triangles;
   g.f.effects=new Game.EffectView[]{orb,burst,fog};render(r);
   check(r.stats().triangles>effectBase,"game objects visible with particles off");
   for(Game.EffectView effect:new Game.EffectView[]{orb,burst,fog}){
    g.f.effects=new Game.EffectView[]{effect};render(r);
    check(r.stats().triangles>effectBase,"individual essential effect visible with particles off: "+effect.kind);
   }
   g.f.effects=new Game.EffectView[]{};
  }
  System.out.println("RendererProbe: "+(MapData.ALL.length*Settings.PRESETS.length)+" map/preset geometry and real draw-accounting probes; no-particles gameplay-object/NPC-flash probes.");
 }
}