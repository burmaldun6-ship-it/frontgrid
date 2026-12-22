package com.dotstudio.frontgrid;

/** Exercises the actual Game.Frame published to the native renderer, plus the follow core. */
public final class SpectatorCameraTest {
    private static final float DT=.04f;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static Simulation active(MapData m,int bots){
        Simulation s=new Simulation(m,BotFieldTest.ITEM,4401,bots,2);
        while(s.phase==Simulation.COUNTDOWN)step(s);
        return s;
    }
    private static void step(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    private static float distance(float x,float z,float tx,float tz){return (float)Math.hypot(tx-x,tz-z);}
    private static void put(Simulation.Actor a,int cell,MapData m){
        a.x=cell%m.width+.5f;a.z=cell/m.width+.5f;
    }
    private static void checkFollowPose(Simulation s,SpectatorCamera cam){
        Simulation.Actor a=cam.target();
        must(a!=null,"no valid viewpoint");
        must(Float.isFinite(cam.x())&&Float.isFinite(cam.y())&&Float.isFinite(cam.z())&&
             Float.isFinite(cam.pitch())&&Float.isFinite(cam.yaw()),"finite camera");
        must(cam.y()>1.89f&&cam.y()<2.78f&&distance(a.x,a.z,cam.x(),cam.z())<3.64f,"camera arm and eye height");
        for(float dx:new float[]{-.145f,.145f})for(float dz:new float[]{-.145f,.145f})
            must(!s.map.solid((int)Math.floor(cam.x()+dx),(int)Math.floor(cam.z()+dz)),s.map.name+" camera clips a tile");
        must(s.line(cam.x(),cam.y(),cam.z(),a.x,1.19f,a.z),s.map.name+" followed figure occluded by board");
        float behind=(cam.x()-a.x)*Simulation.sin(a.yaw)+(cam.z()-a.z)*Simulation.cos(a.yaw);
        must(behind<.18f,s.map.name+" camera has swung ahead of teammate: "+behind);
    }
    private static void checkFrame(Game.Frame f,int id,int number,int count){
        must(f.spectating&&f.watchedId==id&&f.watchNumber==number&&f.watchCount==count,"valid HUD identity/index");
        must(!f.aim&&!f.hit&&!f.precision&&f.zoom==1f&&f.shotLife==0&&f.reticleX==0&&f.reticleY==0,
            "no own last-shot or optics in spectator frame");
        int followed=0;
        for(Game.ActorView a:f.actors)if(a.watched){
            followed++;
            must(id>0&&a.team==0&&a.alive&&a.x==f.watchedX&&a.z==f.watchedZ,"actual observed figure included");
        }
        must(followed==(id>0?1:0),"only selected model marked watched");
    }
    private static void lifecycle(MapData m){
        for(int total:new int[]{1,3,7,11}){
            Simulation s=active(m,total);
            Simulation.Actor me=s.actors[0];
            SpectatorCamera cam=new SpectatorCamera(s);cam.update(0);
            Game.Frame player=new Game.Frame(s,true,cam);
            must(!player.spectating&&player.watchedId==-1&&player.x==me.x&&player.z==me.z&&player.y==Simulation.EYE,
                "live player retains original first-person camera");
            s.shotLife=.10f;s.shotX=12f;s.shotHit=true;
            s.hurt(me,100);cam.update(DT);
            int allies=s.roster.allies();
            if(allies==0){
                checkFrame(new Game.Frame(s,true,cam),-1,0,0);
                must(new Game.Frame(s,true,cam).actors.length==0&&!cam.switchBy(1)&&!cam.switchBy(-1),"no fallback to opponent");
            }else{
                checkFrame(new Game.Frame(s,true,cam),1,1,allies);
                checkFollowPose(s,cam);
                must(cam.switchBy(-1)==(allies>1)&&cam.id()==allies,"previous wraps");
                must(cam.switchBy(1)==(allies>1)&&cam.id()==1,"next wraps");
                s.hurt(s.actors[1],100);cam.update(DT);
                if(allies==1){
                    checkFrame(new Game.Frame(s,false,cam),-1,0,0);
                    must(!cam.switchBy(1),"no living target");
                }else{
                    checkFrame(new Game.Frame(s,false,cam),2,1,allies-1);
                    must(cam.switchBy(-1)==(allies>2)&&cam.id()==allies,"dead ID skipped in either direction");
                }
            }

            // Even fabricated residual touch inputs can't mutate the dead player's kit.
            int ammo=s.ammo,pulse=s.arena.stock[0],mist=s.arena.stock[1],shot=s.shotSeq,reload=s.reloadSeq;
            s.step(DT,1,-1,7,9,true,true,true,true);
            must(s.ammo==ammo&&s.shotSeq==shot&&s.reloadSeq==reload&&s.arena.stock[0]==pulse&&s.arena.stock[1]==mist&&
                    !s.arena.throwPlayer(ArenaSystems.PULSE,.5f)&&!s.requestQuietModule(false,false),
                "spectator cannot fire/reload/change or use a kit");
            s.beginRound();cam.update(0);
            Game.Frame next=new Game.Frame(s,false,cam);
            must(!next.spectating&&next.y==Simulation.EYE&&next.x==s.actors[0].x&&next.watchedId==-1,
                "next round goes from spectator back to local camera");
        }
    }
    private static int allCorners(MapData m){
        Simulation s=active(m,3);
        SpectatorCamera cam=new SpectatorCamera(s);
        Simulation.Actor me=s.actors[0],ally=s.actors[1];
        int n=0,full=0;
        for(int z=1;z<m.height-1;z++)for(int x=1;x<m.width-1;x++){
            if(m.solid(x,z))continue;
            for(int heading=0;heading<360;heading+=45){
                me.hp=100;cam.update(0); // reset a fixture pose rather than interpolate between unrelated cells
                put(ally,z*m.width+x,m);ally.yaw=heading;me.hp=0;
                cam.update(0);checkFollowPose(s,cam);
                n++;if(distance(ally.x,ally.z,cam.x(),cam.z())>=1.55f)full++;
            }
        }
        must(full>n*.91f,"most tested headings should present a clear behind/shoulder view");
        System.out.printf("%s :: %d/%d camera poses at every walkable tile and eight headings, %d long arm%n",m.name,n,n,full);
        return n;
    }
    private static void moving(MapData m){
        int frames=0,switches=0;
        for(int seed=42;seed<48;seed++){
            Simulation s=new Simulation(m,BotFieldTest.ITEM,seed,11,2);
            while(s.phase==Simulation.COUNTDOWN)step(s);
            s.hurt(s.actors[0],100);
            SpectatorCamera cam=new SpectatorCamera(s);
            int old=-1;
            for(int i=0;s.phase==Simulation.ACTIVE&&i<2700;i++){
                cam.update(DT);
                if(cam.target()!=null){checkFollowPose(s,cam);frames++;}
                if(cam.id()>0&&old>0&&cam.id()!=old)switches++;
                old=cam.id();step(s);
            }
            must(s.phase==Simulation.RESULT,"watching didn't interfere with round closure");
        }
        must(frames>100,"simulated actor actually moved under follow camera");
        System.out.printf("%s :: %d frames of ordinary moving matches, %d automatic handoffs%n",m.name,frames,switches);
    }
    private static int countEnemies(Game.Frame f){
        int n=0;for(Game.ActorView a:f.actors)if(a.alive&&a.team==1)n++;return n;
    }
    private static void unknownEnemies(MapData m){
        Simulation s=active(m,3);
        SpectatorCamera cam=new SpectatorCamera(s);s.hurt(s.actors[0],100);
        Simulation.Actor a=s.actors[1],b=s.actors[2],other=s.actors[3];
        int v=m.relayZ*m.width+m.relayX;put(a,v,m);
        int hidden=-1,open=-1;
        for(int cell=0;cell<m.width*m.height;cell++){
            float x=cell%m.width+.5f,z=cell/m.width+.5f,d=distance(x,z,a.x,a.z);
            if(m.solid(cell%m.width,cell/m.width)||d<3.8f||d>12f)continue;
            if(!s.line(a.x,1.30f,a.z,x,1.28f,z))hidden=cell;
            else if(d<5f)open=cell;
        }
        must(hidden>=0&&open>=0,"privacy fixture locations");
        for(Simulation.Actor o:new Simulation.Actor[]{b,other})put(o,hidden,m);
        a.yaw=Simulation.angle(b.x-a.x,b.z-a.z);cam.update(0);
        ArenaSystems.Effect unseen=new ArenaSystems.Effect(ArenaSystems.PULSE,1,b.x,1.24f,b.z,.11f,1.52f);
        s.arena.effects.add(unseen);
        Game.Frame dark=new Game.Frame(s,false,cam);
        must(countEnemies(dark)==0&&dark.effects.length==0,"wall-hidden opponent and airborne item not published");
        s.arena.effects.clear();put(b,open,m);
        a.yaw=Simulation.angle(b.x-a.x,b.z-a.z);cam.update(DT);
        must(cam.shows(b)&&countEnemies(new Game.Frame(s,false,cam))>=1,"opponent in team view can be seen");
        BotDirector.Flash flash=new BotDirector.Flash(1);
        flash.x=b.x;flash.z=b.z;flash.endX=other.x;flash.endZ=other.z;
        if(!cam.showsPoint(flash.endX,1.30f,flash.endZ,true)){
            Game.BotFlashView cue=new Game.BotFlashView(flash,cam);
            must(distance(cue.x,cue.z,cue.endX,cue.endZ)<=.311f,"bolts do not publish hidden endpoint");
        }
        ArenaSystems.Effect cloud=new ArenaSystems.Effect(ArenaSystems.CLOUD,1,(a.x+b.x)*.5f,.115f,(a.z+b.z)*.5f,2.38f,8.35f);
        cloud.life=4f;s.arena.effects.add(cloud);
        must(!cam.shows(b)&&new Game.Frame(s,false,cam).effects.length==1,
            "spectator sees the board's cloud without seeing a figure hidden by it");
        s.arena.effects.clear();a.yaw=Simulation.wrap(a.yaw+180f);cam.update(DT);
        must(!cam.shows(b),"camera offset cannot reveal far rear-sector figure outside ally view");
    }
    public static void main(String[] args){
        int checked=0;
        for(MapData m:MapData.ALL){lifecycle(m);checked+=allCorners(m);moving(m);unknownEnemies(m);}
        System.out.printf("PASS: %d clear camera poses, same-team cycle/wrap/death/reset, and private spectator frames%n",checked);
    }
}
