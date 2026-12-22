package com.dotstudio.frontgrid;

import android.opengl.GLES20;

/** Exact throwable state -> exact production renderer -> native GLES pixels, independent of Android UI. */
public final class UtilityGlesPreview {
 private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
 private static final float DT=.0125f;
 private static int[] lane(MapData m){
  for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-11;x++){
   boolean longEnough=true;
   for(int i=0;i<10;i++)for(int dz=-1;dz<=1;dz++)if(m.solid(x+i,z+dz))longEnough=false;
   if(longEnough)return new int[]{x,z};
  }
  throw new IllegalStateException("No controlled visible long lane on "+m.name);
 }
 private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
 private static Game.EffectView[] pack(Simulation s){
  Game.EffectView[] all=new Game.EffectView[s.arena.effects.size()];
  for(int i=0;i<all.length;i++){
   ArenaSystems.Effect e=s.arena.effects.get(i);Game.EffectView v=new Game.EffectView();
   v.kind=e.kind;v.team=e.team;v.x=e.x;v.y=e.y;v.z=e.z;v.radius=e.radius;v.life=e.life;v.maxLife=e.maxLife;
   v.contactTime=e.contactTime;v.contactX=e.contactX;v.contactY=e.contactY;v.contactZ=e.contactZ;
   v.trail=e.snapshotTrail();all[i]=v;
  }
  return all;
 }
 private static void snap(Game g,WorldRenderer r,Simulation s,String name,int w,int h,boolean ready){
  g.f.effects=ready?pack(s):new Game.EffectView[0];
  r.onDrawFrame(null);GLES20.frame(name,w,h);
 }
 public static void main(String[] args) throws Exception {
  GLES20.start(args[0]);Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
  MapData m=MapData.ALL[1];int[] cell=lane(m);
  for(int p:new int[]{0,4}){
   g.settings.applyPreset(p);
   int w=Math.round(800*g.settings.renderScale),h=Math.round(450*g.settings.renderScale);
   r.onSurfaceChanged(null,w,h);
   for(int type:new int[]{0,1}){
    Simulation s=new Simulation(m,KIT,472,1,0);s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-2;
    Simulation.Actor a=s.actors[0];a.x=cell[0]+.5f;a.z=cell[1]+.5f;a.yaw=90;a.pitch=0;
    g.f.map=m;g.f.x=a.x;g.f.z=a.z;g.f.yaw=90;g.f.pitch=0;
    String key="utility-"+type+"-preset-"+p;
    snap(g,r,s,key+"-control",w,h,false);
    UtilityGesture q=new UtilityGesture();
    must(q.press(type,7,0,0,1000L),"begin held gesture");
    g.f.utilityGuide=s.arena.predictPlayer(type,q.power(1660));
    must(g.f.utilityGuide!=null&&g.f.utilityGuide.count>16&&s.arena.effects.isEmpty(),"forecast before any release");
    snap(g,r,s,key+"-forecast",w,h,false);
    g.f.utilityGuide=null;
    must(q.advance(.06f)<0&&q.release(7,1660L),"only releasing commits the throw");
    must(q.advance(.08f)<0&&q.advance(.08f)==type,"wind-up creates exactly one launch");
    must(s.arena.throwPlayer(type,q.committedPower)&&s.arena.stock[type]==0,"live object and stock spent");
    ArenaSystems.Effect launched=s.arena.playerEffect;
    float initiallyY=launched.y, initiallyX=launched.x;
    boolean flight=false, bounce=false, finalFx=false;
    for(int tick=1;tick<=230;tick++){
     s.arena.step(DT);
     ArenaSystems.Effect v=s.arena.playerEffect;
     if(tick==16){
      g.f.utilityGuide=s.arena.predictAfterRelease();
      must(g.f.utilityGuide!=null&&g.f.utilityGuide.alpha<.5f&&v.snapshotTrail().length>4,"forecast and actual trail visible together");
      snap(g,r,s,key+"-handoff",w,h,true);g.f.utilityGuide=null;
     }
     if(!flight&&tick==25){
      must(v==launched&&v.y>initiallyY+.24f&&v.x>initiallyX+1f&&v.snapshotTrail().length>9,"actual rise, forward motion and trail samples");
      snap(g,r,s,key+"-flight",w,h,true);flight=true;
     }
     if(!bounce&&v==launched&&launched.floorBounces>0){
      must(launched.contactTime>0&&launched.vy>0,"contact has positive rebound and visible marker");
      snap(g,r,s,key+"-bounce",w,h,true);bounce=true;
     }
     if(!finalFx&&v!=null&&v.kind==(type==0?ArenaSystems.WAVE:ArenaSystems.CLOUD)
          &&v.maxLife-v.life>(type==0?.21f:.48f)){
      snap(g,r,s,key+"-activated",w,h,true);finalFx=true;
     }
     if(flight&&bounce&&finalFx)break;
    }
    must(flight&&bounce&&finalFx,"observable flight, contact and final effect on preset "+p+" type "+type);
   }
  }
  GLES20.end();
 }
}

