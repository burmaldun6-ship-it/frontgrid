package com.dotstudio.frontgrid;

import android.opengl.GLES20;

/** Fixed in-game scene paired with and without figure/flash, through real GLES command/pixel replay. */
public final class SmokeGlesPreview {
    private static final Game.ActorView[] EMPTY=new Game.ActorView[0];
    private static final Game.BotFlashView[] NO_FX=new Game.BotFlashView[0];
    private static boolean clear(MapData m,float x,float z,float tx,float tz){
        for(int i=0;i<=72;i++){
            float r=i/72f;char c=m.tile((int)(x+(tx-x)*r),(int)(z+(tz-z)*r));
            if(c=='#'||c=='o')return false;
        }
        return true;
    }
    private static final class Scene {
        final float x,z,ux,uz,yaw;
        Scene(float x,float z,int cardinal){
            this.x=x;this.z=z;
            ux=cardinal==1?1:cardinal==3?-1:0;uz=cardinal==0?1:cardinal==2?-1:0;
            yaw=cardinal*90f;
        }
        float x(float d,float side){return x+ux*d+uz*side;}
        float z(float d,float side){return z+uz*d-ux*side;}
        boolean accepted(MapData m){
            return clear(m,x,z,x(10,0),z(10,0))&&clear(m,x,z,x(7.7f,3.8f),z(7.7f,3.8f));
        }
    }
    private static Scene lane(MapData m){
        for(int z=3;z<m.height-3;z++)for(int x=3;x<m.width-3;x++)for(int turn=0;turn<4;turn++){
            Scene s=new Scene(x+.5f,z+.5f,turn);
            if(s.accepted(m))return s;
        }
        throw new AssertionError("Need a controlled view of an open Copper Rift lane");
    }
    private static void render(Game g,WorldRenderer r,Scene cell,int p,int w,int h,String name,boolean cloud,float cx,float side,boolean actor,boolean flash){
        if(cloud){
            Game.EffectView e=new Game.EffectView();e.kind=3;e.x=cell.x(5.12f,0);e.z=cell.z(5.12f,0);
            e.y=.15f;e.maxLife=8.35f;e.life=5.1f;e.radius=2.38f;
            g.f.effects=new Game.EffectView[]{e};
        }else g.f.effects=new Game.EffectView[0];
        if(actor){
            Game.ActorView a=new Game.ActorView();a.x=cell.x(cx,side);a.z=cell.z(cx,side);
            a.yaw=cell.yaw+180;a.team=1;a.stride=.58f;
            g.f.actors=new Game.ActorView[]{a};
        }else g.f.actors=EMPTY;
        if(flash){
            Game.BotFlashView f=new Game.BotFlashView();f.x=cell.x(cx,side);f.z=cell.z(cx,side);
            f.endX=cell.x(cx-1.6f,side);f.endZ=cell.z(cx-1.6f,side);f.team=1;f.life=.145f;
            f.ownerX=cell.x("tip-peeking".equals(name)?3.65f:cx,side);
            f.ownerZ=cell.z("tip-peeking".equals(name)?3.65f:cx,side);
            g.f.botFlashes=new Game.BotFlashView[]{f};
        }else g.f.botFlashes=NO_FX;
        r.onDrawFrame(null);GLES20.frame("smoke-p"+p+"-"+name,w,h);
    }
    public static void main(String[] args)throws Exception{
        GLES20.start(args[0]);
        MapData m=MapData.ALL[0];Scene l=lane(m);
        Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
        g.f.map=m;g.f.x=l.x;g.f.z=l.z;g.f.yaw=l.yaw;g.f.pitch=-1.5f;g.f.mode=MatchMode.DEATHMATCH;
        for(int p=0;p<5;p++){
            g.settings.applyPreset(p);
            int w=Math.round(800*g.settings.renderScale),h=Math.round(450*g.settings.renderScale);
            r.onSurfaceChanged(null,w,h);
            render(g,r,l,p,w,h,"control",true,0,0,false,false);
            render(g,r,l,p,w,h,"inside",true,5.9f,0,true,true);
            render(g,r,l,p,w,h,"behind",true,8.1f,0,true,true);
            render(g,r,l,p,w,h,"body-only",true,8.1f,0,true,false);
            render(g,r,l,p,w,h,"flash-only",true,8.1f,0,false,true);
            render(g,r,l,p,w,h,"tip-peeking",true,2.82f,0,false,true);
            render(g,r,l,p,w,h,"front",true,2.2f,0,true,true);
            render(g,r,l,p,w,h,"side",true,7.7f,3.8f,true,true);
            render(g,r,l,p,w,h,"clear-body",false,8.1f,0,true,true);
        }
        GLES20.end();
    }
}
