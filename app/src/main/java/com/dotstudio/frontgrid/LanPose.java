package com.dotstudio.frontgrid;

import java.util.ArrayList;

/** Converts authoritative snapshots to the same GLES scene as offline. Interpolation is bounded
 * by the previous/current host poses; nothing computed here is sent back as actor state. */
final class LanPose {
    float x,y,z,yaw,pitch;
    int watchNumber,watchCount;
    LanArena.Actor watch;
    final Game.ActorView[] actors;
    final Game.BotFlashView[] flashes;
    final Game.EffectView[] effects;
    static float lerp(float a,float b,float t){return a+(b-a)*t;}
    static float angle(float a,float b,float t){return a+wrap(b-a)*t;}
    static float wrap(float a){a%=360;if(a>180)a-=360;if(a< -180)a+=360;return a;}
    static boolean clear(MapData m,float x,float y,float z,float tx,float ty,float tz){
        int steps=Math.max(1,(int)Math.ceil(Math.hypot(tx-x,tz-z)*9));
        for(int i=1;i<steps;i++){
            float t=(float)i/steps;
            char q=m.tile((int)Math.floor(lerp(x,tx,t)),(int)Math.floor(lerp(z,tz,t)));
            if(q=='#'||q=='o'&&lerp(y,ty,t)<Simulation.COVER)return false;
        }
        return true;
    }
    LanPose(LanArena.Snap old,LanArena.Snap s,LanArena.Actor me,float t,float lookYaw,float lookPitch,int preferred){
        MapData map=ArenaSelection.at(s.mapIndex);
        if(old==null||old.round!=s.round)old=s;
        t=Math.max(0,Math.min(1,t));
        if(!me.alive){
            for(LanArena.Actor a:s.actors)if(a.connected&&a.alive&&a.team==me.team){
                watchCount++;
                if(watch==null||a.id==preferred){watch=a;watchNumber=watchCount;}
            }
        }
        LanArena.Actor target=watch!=null?watch:me;
        LanArena.Actor past=old.actor(target.id);if(past==null||!past.alive)past=target;
        float px=lerp(past.x,target.x,t),pz=lerp(past.z,target.z,t);
        float eye=lerp(past.y,target.y,t)+Simulation.EYE*PlayerMotion.heightScale(lerp(past.stance,target.stance,t));
        x=px;z=pz;y=eye;
        yaw=watch!=null?angle(past.yaw,target.yaw,t):lookYaw+me.recoilYaw;
        pitch=watch!=null?-10f:lookPitch+me.recoilPitch;
        if(watch!=null){
            float sy=Simulation.sin(yaw),cy=Simulation.cos(yaw);
            for(int i=1;i<=16;i++){
                float d=i*.105f,nx=px-sy*d+.22f*cy*(d/1.68f),nz=pz-cy*d-.22f*sy*(d/1.68f);
                if(map.tile((int)Math.floor(nx),(int)Math.floor(nz))=='#')break;
                x=nx;z=nz;y=Math.min(2.64f,eye+.30f*d);
            }
        }
        ArrayList<Game.ActorView> aviews=new ArrayList<>(s.actors.length);
        ArrayList<Game.BotFlashView> fviews=new ArrayList<>();
        SmokeOcclusion fog=new SmokeOcclusion();fog.reset(px,eye,pz);
        for(LanArena.Effect e:s.effects)if(e.kind==3)fog.add(e.x,e.y,e.z,e.radius,e.life,e.maxLife);
        for(LanArena.Actor a:s.actors){
            if(!a.alive||!a.connected||a.id==me.id)continue;
            if(!me.alive&&(a.team!=me.team&&(watch==null||fog.hidesActor(a.x,a.z)||
                    !clear(map,px,eye,pz,a.x,a.y+1.12f*PlayerMotion.heightScale(a.stance),a.z))))continue;
            LanArena.Actor before=old.actor(a.id);if(before==null||!before.alive)before=a;
            aviews.add(new Game.ActorView(a,lerp(before.x,a.x,t),lerp(before.y,a.y,t),lerp(before.z,a.z,t),angle(before.yaw,a.yaw,t),a==watch));
            if(a.flash>0&&((me.alive||a.team==me.team)||clear(map,px,eye,pz,a.shotEndX,a.shotEndY,a.shotEndZ)))
                fviews.add(new Game.BotFlashView(a));
        }
        actors=aviews.toArray(new Game.ActorView[aviews.size()]);
        flashes=fviews.toArray(new Game.BotFlashView[fviews.size()]);
        ArrayList<Game.EffectView> eviews=new ArrayList<>(s.effects.length);
        for(LanArena.Effect e:s.effects)
            if(me.alive||e.team==me.team||watch!=null&&clear(map,px,eye,pz,e.x,e.y+.1f,e.z))
                eviews.add(new Game.EffectView(e));
        effects=eviews.toArray(new Game.EffectView[eviews.size()]);
    }
}
