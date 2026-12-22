package com.dotstudio.frontgrid;

import android.opengl.GLES20;

/** Original game terrain/output, same snapshot with actor/cue toggled for depth verification. */
public final class RangeGlesPreview {
    private static Scene find(MapData m,boolean wall){
        for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-2;x++)if(!m.solid(x,z))
            for(int yaw=0;yaw<4;yaw++){
                Scene s=new Scene(x,z,yaw);
                if(m.solid(s.x(17,0),s.z(17,0)))continue;
                boolean valid=true,block=false;
                for(int d=1;d<17;d++){
                    int tx=s.x(d,0),tz=s.z(d,0);
                    if(m.solid(tx,tz)){
                        boolean full=true;
                        for(int side=-1;side<=1;side++)if(m.tile(s.x(d,side),s.z(d,side))!='#')full=false;
                        if(wall&&d>=12&&d<=14&&full)block=true;
                        else if(!wall||d<5)valid=false;
                    }
                }
                if(valid&&(!wall||block))return s;
            }
        throw new AssertionError(m.name+" requires a centered "+(wall?"walled":"open")+" lane");
    }
    private static final class Scene {
        final int x,z,ux,uz,yaw;
        Scene(int x,int z,int heading){
            this.x=x;this.z=z;ux=heading==1?1:heading==3?-1:0;uz=heading==0?1:heading==2?-1:0;
            yaw=heading*90;
        }
        int x(int d,int s){return x+ux*d+uz*s;}
        int z(int d,int s){return z+uz*d-ux*s;}
    }
    private static void scene(Game g,WorldRenderer r,MapData m,Scene s,int mi,int p,String name,boolean occupied){
        g.f.map=m;g.f.x=s.x+.5f;g.f.z=s.z+.5f;g.f.yaw=s.yaw;g.f.pitch=-1.05f;g.f.mode=MatchMode.DEATHMATCH;
        Game.ActorView bot=new Game.ActorView();
        bot.x=s.x(17,0)+.5f;bot.z=s.z(17,0)+.5f;bot.team=1;bot.yaw=s.yaw+180;bot.weapon=2;
        Game.BotFlashView flash=new Game.BotFlashView();
        flash.x=flash.ownerX=bot.x;flash.z=flash.ownerZ=bot.z;flash.endX=s.x(15,0)+.5f;flash.endZ=s.z(15,0)+.5f;
        flash.life=.145f;flash.team=1;
        g.f.actors=occupied?new Game.ActorView[]{bot}:new Game.ActorView[0];
        g.f.botFlashes=occupied?new Game.BotFlashView[]{flash}:new Game.BotFlashView[0];
        if(name.equals("smoke")){
            Game.EffectView cloud=new Game.EffectView();cloud.kind=3;cloud.x=s.x(13,0)+.5f;cloud.z=s.z(13,0)+.5f;
            cloud.y=.15f;cloud.life=5.1f;cloud.maxLife=8.35f;cloud.radius=2.38f;
            g.f.effects=new Game.EffectView[]{cloud};
        }else g.f.effects=new Game.EffectView[0];
        int w=800,h=450;
        r.onSurfaceChanged(null,w,h);r.onDrawFrame(null);GLES20.frame("range-"+mi+"-p"+p+"-"+name+"-"+(occupied?"actor":"empty"),w,h);
    }
    public static void main(String[] args)throws Exception{
        GLES20.start(args[0]);
        for(int i=0;i<MapData.ALL.length;i++){
            MapData m=MapData.ALL[i];Scene open=find(m,false),wall=find(m,true);
            Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
            g.settings.difficulty=4;
            for(int preset:new int[]{0,4}){
                g.settings.applyPreset(preset);
                for(boolean occupied:new boolean[]{false,true}){
                    scene(g,r,m,open,i,preset,"open",occupied);
                    scene(g,r,m,open,i,preset,"smoke",occupied);
                    scene(g,r,m,wall,i,preset,"wall",occupied);
                }
            }
        }
        GLES20.end();
    }
}
