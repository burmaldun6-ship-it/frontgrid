package com.dotstudio.frontgrid;

import android.opengl.GLES20;

/** Fixed candid views of the real actor world meshes from both sides of the roster. */
public final class NpcGlesPreview {
    private static boolean line(MapData m,float x,float z,float tx,float tz){
        for(int i=0;i<=30;i++){
            float u=i/30f;
            if(m.solid((int)(x+(tx-x)*u),(int)(z+(tz-z)*u)))return false;
        }
        return true;
    }
    private static float[] lookout(MapData m){
        float baseX=m.relayX+.5f,baseZ=m.relayZ+.5f;
        for(int d=0;d<12;d++){
            double angle=d*Math.PI/6;
            float dx=(float)Math.sin(angle),dz=(float)Math.cos(angle);
            for(float depth:new float[]{3.5f,3.8f,4.2f,3.0f}){
                float x=baseX-dx*depth,z=baseZ-dz*depth;
                boolean pass=true;
                for(int i=-1;i<=1;i++){
                    float ax=baseX+dz*i*1.35f,az=baseZ-dx*i*1.35f;
                    pass&=line(m,x,z,ax,az)&&line(m,ax,az,ax+dz*.84f,az-dx*.84f);
                }
                if(pass)return new float[]{x,z,d*30f,dx,dz,baseX,baseZ};
            }
        }
        throw new AssertionError(m.name+" no authored sightline for the art fixture");
    }
    private static Game.ActorView[] row(float[] view,int team,String[] items){
        Game.ActorView[] actors=new Game.ActorView[3];
        for(int i=0;i<3;i++){
            Game.ActorView a=new Game.ActorView();a.team=team;
            a.x=view[5]+view[4]*(i-1)*1.35f;a.z=view[6]-view[3]*(i-1)*1.35f;
            a.yaw=(view[2]+(team==0?83:111))%360;
            a.weapon=Arsenal.indexOf(items[i]);
            if(a.weapon<0)throw new AssertionError(items[i]);
            a.weaponSkin=i%2;actors[i]=a;
        }
        return actors;
    }
    public static void main(String[] args) throws Exception {
        GLES20.start(args[0]);
        Game g=new Game();WorldRenderer r=new WorldRenderer(g);r.onSurfaceCreated(null,null);
        String[][] items={{"quartz7","p90","awp"},{"duo-deserteagle","ak47","m249"}};
        for(int m=0;m<MapData.ALL.length;m++){
            MapData map=MapData.ALL[m];g.f.map=map;g.f.mode=MatchMode.DEATHMATCH;
            float[] view=lookout(map);
            g.f.x=view[0];g.f.y=1.46f;g.f.z=view[1];g.f.yaw=view[2];g.f.pitch=-4;
            for(int team=0;team<2;team++){
                g.f.actors=row(view,team,items[team]);
                for(int p:new int[]{0,4}){
                    g.settings.applyPreset(p);
                    int w=Math.round(800*g.settings.renderScale),h=Math.round(450*g.settings.renderScale);
                    r.onSurfaceChanged(null,w,h);r.onDrawFrame(null);
                    GLES20.frame("npc-arena-"+m+"-team-"+team+"-preset-"+p,w,h);
                }
            }
        }
        GLES20.end();
    }
}
