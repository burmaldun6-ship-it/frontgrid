package com.dotstudio.frontgrid;

import java.util.Locale;
import java.util.Random;

/** Exercises ordinary Simulation.step input and the read-only frames the Android HUD/GLES consume. */
public final class StanceSimulationTest {
    private static final float DT=1f/60f;
    private static final float[] TIMESTEPS={1f/120f,1f/60f,1f/45f,1f/30f,.06f};
    private static void must(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    private static void near(float v,float target,float tol,String label){
        must(Math.abs(v-target)<=tol,label+": "+v+" vs "+target);
    }
    private static Simulation.Spec kit(String id){
        int slot=Arsenal.indexOf(id);
        Arsenal.Weapon w=Arsenal.ALL[slot];
        return new Simulation.Spec(w.mag,w.reserve,w.pellets,w.damage,w.interval,w.reload,
            w.kickPitch,w.kickYaw,w.spread,w.automatic,w.mode,w.group==Arsenal.PRECISION,slot);
    }
    private static Simulation active(MapData m,String id,long seed){
        Simulation s=new Simulation(m,kit(id),seed,1,0,MatchMode.DEATHMATCH,20);
        s.phase=Simulation.ACTIVE;s.clock=0;
        s.actors[1].wait=99999;s.actors[1].canThrow=false;
        return s;
    }
    private static void tick(Simulation s,float dt,float sidestep,float forward,boolean aim,boolean held,boolean tap,
                             boolean jump,boolean crouch){
        s.step(dt,sidestep,forward,0,0,held,tap,false,aim,false,jump,crouch);
    }
    private static void rest(Simulation s,boolean aim,int n){
        for(int i=0;i<n;i++)tick(s,DT,0,0,aim,false,false,false,false);
    }
    private static void position(Simulation s,float x,float z,float yaw){
        Simulation.Actor me=s.actors[0];
        me.x=x;me.z=z;me.yaw=yaw;me.pitch=0;
        Simulation.Actor foe=s.actors[1];
        if(Math.hypot(x-foe.x,z-foe.z)<5){
            int[][] sites=s.map.spawnB;
            for(int[] site:sites)if(Math.hypot(x-site[0]-.5,z-site[1]-.5)>7){
                foe.x=site[0]+.5f;foe.z=site[1]+.5f;break;
            }
        }
        must(s.pass(me,x,z),"fixture positions are traversable");
    }
    private static void prepAndSpectating(){
        Simulation s=new Simulation(MapData.ALL[0],kit("p90"),31,3,1);
        for(int ticks=0;s.phase==Simulation.COUNTDOWN&&ticks<150;ticks++)
            tick(s,.05f,0,0,false,false,false,true,true);
        must(s.phase==Simulation.ACTIVE,"ordinary prep finished");
        Simulation.Actor me=s.actors[0];
        tick(s,DT,0,0,false,false,false,true,true);
        must(me.grounded&&!me.crouched&&me.feet==0,"holding an input from supply cannot actuate after prep");
        tick(s,DT,0,0,false,false,false,false,false);
        tick(s,DT,0,0,false,false,false,true,true);
        must(!me.grounded&&me.crouched,"new live edges accepted after releasing");
        s.hurt(me,10000);
        for(int i=0;i<32&&s.phase==Simulation.ACTIVE;i++)tick(s,DT,1,1,false,true,true,true,true);
        Game.Frame dead=new Game.Frame(s,false);
        must(dead.spectating&&s.shotSeq==0,"spectators cannot move, shoot or actuate stance");
        int round=s.round;s.beginRound();
        must(s.round==round+1&&s.actors[0]!=me&&s.actors[0].grounded&&!s.actors[0].crouched&&s.actors[0].feet==0,
            "new round spawns standing");
    }
    private static void clearance(Simulation s){
        Simulation.Actor a=s.actors[0];
        must(a.feet>=-.00001f&&a.topY()<=Simulation.CEILING+.00001f,"height was clamped inside board");
        must(a.eyeY()>a.feet&&a.eyeY()<a.topY(),"camera inside player's actual height");
        float r=PlayerMotion.RADIUS;
        for(float ox:new float[]{-r,r})for(float oz:new float[]{-r,r}){
            char v=s.map.tile((int)Math.floor(a.x+ox),(int)Math.floor(a.z+oz));
            must(!PlayerMotion.crossesCell(v,a.feet),"solid tile at player footprint");
        }
    }
    private static void arcs(){
        float earliest=10,latest=0,minPeak=10,maxPeak=0;
        for(MapData m:MapData.ALL)for(float dt:TIMESTEPS){
            Simulation s=active(m,"p90",441),edge=active(m,"p90",441);
            Simulation.Actor a=s.actors[0],b=edge.actors[0];
            float peak=0;int samples=0;
            do{
                tick(s,dt,0,0,false,false,false,true,false);
                tick(edge,dt,0,0,false,false,false,(samples%2)==0,false);
                clearance(s);clearance(edge);
                near(a.feet,b.feet,.00012f,"extra airborne taps do not restart arc");
                near(new Game.Frame(s,false).y,a.eyeY(),.00001f,"camera frame uses same vertical pose");
                peak=Math.max(peak,a.feet);samples++;
            }while(!a.grounded&&samples<125);
            must(a.grounded&&samples*dt>.64f&&samples*dt<.91f,"bounded free arc returns to floor");
            must(a.feet==0&&a.verticalSpeed==0&&peak>1.02f,"visible height and no landing rebound");
            for(int i=0;i<54;i++)tick(s,dt,0,0,false,false,false,true,false);
            must(a.grounded&&a.feet==0,"continued hold cannot bounce on landing");
            tick(s,dt,0,0,false,false,false,false,false);
            tick(s,dt,0,0,false,false,false,true,false);
            must(a.feet>0&&!a.grounded,"jump may begin after genuine release and re-press");
            earliest=Math.min(earliest,samples*dt);latest=Math.max(latest,samples*dt);
            minPeak=Math.min(minPeak,peak);maxPeak=Math.max(maxPeak,peak);
        }
        System.out.printf(Locale.ROOT,"%d real map/rate arcs: %.3f–%.3f s, peak %.3f–%.3f game tiles; hold/air tap/camera OK.%n",
            MapData.ALL.length*TIMESTEPS.length,earliest,latest,minPeak,maxPeak);
    }
    // Straight approaches from both sides of a single low tile; no mock terrain.
    private static final int[][] DIR={{0,1},{1,0},{0,-1},{-1,0}};
    private static int[] obstacle(MapData map,char type){
        for(int z=3;z<map.height-3;z++)for(int x=3;x<map.width-3;x++)if(map.tile(x,z)==type){
            for(int[] d:DIR)if(!map.solid(x-d[0],z-d[1])&&!map.solid(x-d[0]*2,z-d[1]*2)&&
                (type=='#'||(!map.solid(x+d[0],z+d[1])&&!map.solid(x+d[0]*2,z+d[1]*2))))
                return new int[]{x,z,d[0],d[1]};
        }
        throw new AssertionError("map lacks clearance fixture "+map.name+" / "+type);
    }
    private static float towards(Simulation.Actor a,int[] b){
        return (a.x-b[0]-.5f)*b[2]+(a.z-b[1]-.5f)*b[3];
    }
    private static void obstacles(){
        for(MapData m:MapData.ALL){
            Simulation s=active(m,"p90",721);
            Simulation.Actor a=s.actors[0];
            int[] o=obstacle(m,'o');
            position(s,o[0]+.5f-.77f*o[2],o[1]+.5f-.77f*o[3],Simulation.angle(o[2],o[3]));
            for(int i=0;i<20;i++)tick(s,DT,0,1,false,false,false,false,false);
            must(towards(a,o)<=-.70f&&a.feet==0,"cannot stroll through low cover");
            for(int i=0;i<54&&towards(a,o)<-.14f;i++){
                tick(s,DT,0,1,false,false,false,i==0,false);clearance(s);
            }
            must(towards(a,o)>-.15f&&a.feet>=Simulation.COVER-.0007f,"jump reaches top of low cover");
            rest(s,false,48);
            near(a.feet,Simulation.COVER,.001f,"actual landing on cover");
            must(a.grounded,"cover is a supporting floor");
            float standEye=a.eyeY(),highest=a.feet;
            for(int i=0;i<46;i++){
                tick(s,DT,0,0,false,false,false,i==0,false);clearance(s);
                highest=Math.max(highest,a.feet);
            }
            near(highest,Simulation.CEILING-PlayerMotion.STANDING_TOP,.006f,"low overhead stops rise");
            near(a.eyeY(),standEye,.001f,"standing on cover after ceiling collision without getting stuck");
            tick(s,DT,0,0,false,false,false,false,true);rest(s,false,18);
            must(a.crouched&&a.eyeY()<standEye-.49f,"crouched on the same board surface");
            boolean refused=false;
            for(int i=0;i<59;i++){
                boolean tryStand=!refused&&a.feet+PlayerMotion.STANDING_TOP>Simulation.CEILING+.02f;
                tick(s,DT,0,0,false,false,false,i==0,tryStand);
                if(tryStand){must(a.crouched,"cannot stand through the ceiling");refused=true;}
                clearance(s);
            }
            must(refused&&a.crouched&&a.grounded,"no phantom queued stand after landing");
            tick(s,DT,0,0,false,false,false,false,true);rest(s,false,12);
            must(!a.crouched,"explicit stand on supported cover now succeeds");
            // Start the fall clock only after the rear of the footprint actually clears the edge.
            for(int i=0;i<27&&a.grounded;i++){
                tick(s,DT,0,1,false,false,false,false,false);clearance(s);
            }
            must(!a.grounded&&towards(a,o)>.70f,"walk cleared the edge before falling: "+m.name);
            near(a.feet,Simulation.COVER,.001f,"support loss starts at surface height");
            int fallTicks=0;
            while(!a.grounded&&fallTicks<29){
                tick(s,DT,0,0,false,false,false,false,false);fallTicks++;clearance(s);
            }
            must(a.grounded&&a.feet==0&&fallTicks*DT>=.34f&&fallTicks*DT<=.43f,
                "uniform unsupported drop to adjacent ground: "+m.name+" ticks="+fallTicks);
            for(int i=0;i<5;i++)tick(s,DT,0,1,false,false,false,false,false);
            must(towards(a,o)>.76f,"departure from landed position isn't blocked");

            Simulation wall=active(m,"p90",460);
            int[] w=obstacle(m,'#');
            position(wall,w[0]+.5f-.77f*w[2],w[1]+.5f-.77f*w[3],Simulation.angle(w[2],w[3]));
            for(int i=0;i<123;i++){
                tick(wall,DT,0,1,false,false,false,i==0||i==65,false);clearance(wall);
            }
            must(towards(wall.actors[0],w)<=-.696f&&wall.actors[0].grounded,"full wall not bypassed at any jump y: "+m.name+" y="+wall.actors[0].feet+" along="+towards(wall.actors[0],w));
            float at=towards(wall.actors[0],w);
            for(int i=0;i<14;i++)tick(wall,DT,0,-1,false,false,false,false,false);
            must(towards(wall.actors[0],w)<at-.60f,"can leave wall, no stuck collision");
        }
    }
    private static Simulation aimLane(String id,long seed,boolean crouch,boolean ads){
        Simulation s=active(MapData.ALL[0],id,seed);
        position(s,6.5f,17.5f,90);
        tick(s,DT,0,0,ads,false,false,false,crouch);
        rest(s,ads,49);
        return s;
    }
    private static float firstRay(Simulation s,boolean ads){
        Simulation.Actor me=s.actors[0];
        Game.Frame prior=new Game.Frame(s,ads);
        near(prior.reticleY,s.aimCone(ads),1e-7f,"projected HUD gets exact simulation cone");
        near(prior.y,me.eyeY(),1e-7f,"published eye y");
        tick(s,DT,0,0,ads,false,true,false,false);
        must(s.shotSeq==1&&s.ammo==s.gun.mag-1,"real first tap, spends ammo");
        near(s.shotY,me.eyeY()-.12f,.000001f,"rendered streak starts at stance-relative height");
        float dx=s.shotEndX-me.x,dy=s.shotEndY-me.eyeY(),dz=s.shotEndZ-me.z;
        must(dx>.1f,"shot travelled forwards");
        float ray=(float)Math.hypot(dy,dz)/dx; // camera yaw 90, pitch 0, no preceding kick
        must(ray<=prior.reticleY+.00002f,"resolved direction inside the displayed cone");
        return ray;
    }
    private static void accuracy(){
        for(String id:new String[]{"contour4","p90","awp"})
            for(boolean ads:new boolean[]{false,true}){
                double stand=0,crouch=0;
                for(int seed=1;seed<=64;seed++){
                    long r=0x5168888faL+seed*3789010079L;
                    Simulation a=aimLane(id,r,false,ads),b=aimLane(id,r,true,ads);
                    must(a.actors[0].grounded&&b.actors[0].grounded&&b.actors[0].crouched,"sustained matched stance and ADS");
                    near(b.aimCone(ads)/a.aimCone(ads),.76f,.001f,"cold reticle and actual disk radius shrink");
                    if(!ads&&id.equals("p90")&&seed==1){
                        for(float width:new float[]{640,1024}){
                            float scale=width==640?640f/954f:462f/502f;
                            float focal=AimTuning.focal(width/scale,76,1);
                            float standing=ReticleArt.gap(focal,a.aimCone(false),0,false);
                            float kneeling=ReticleArt.gap(focal,b.aimCone(false),0,false);
                            must((standing-kneeling)*scale>1.8f,"visible smaller gap on a wider-cone item at "+width);
                        }
                    }
                    stand+=firstRay(a,ads);crouch+=firstRay(b,ads);
                }
                must(stand>0&&crouch/stand<.79&&crouch/stand>.73,"actual matched rays are tighter, not just cursor");
                System.out.printf(Locale.ROOT,"%s %s: 64 actual seeded first rays mean %.3f → %.3f game°.%n",
                    id,ads?"ADS":"hip",Math.toDegrees(Math.atan(stand/64)),Math.toDegrees(Math.atan(crouch/64)));
            }

        Simulation a=aimLane("contour4",7211,false,false),b=aimLane("contour4",7211,true,false);
        int shots=0;float ka=0,kb=0;
        for(int i=0;i<240&&shots<10;i++){
            tick(a,DT,0,0,false,true,i==0,false,false);
            tick(b,DT,0,0,false,true,i==0,false,false);
            must(a.shotSeq==b.shotSeq,"posture does not change automatic cadence");
            if(a.shotSeq>shots){
                shots=a.shotSeq;ka=Math.max(ka,a.kickV);kb=Math.max(kb,b.kickV);
                must(b.kickV<a.kickV*.74f&&b.aimCone(false)<a.aimCone(false)*.80f,"matched burst: recoil plus real cone reduced");
            }
        }
        must(shots==10,"sustained held burst reached ten shots");
        Simulation air=aimLane("p90",63,true,false);
        float tight=air.aimCone(false);
        int step=air.stepSeq;
        for(int i=0;i<23;i++){
            tick(air,DT,0,1,false,false,false,i==0,false);
            must(!air.actors[0].grounded&&air.stepSeq==step,"air steering produces no footstep");
        }
        must(air.aimCone(false)>tight*2f&&air.actors[0].crouched,"air never receives the landed crouch accuracy bonus");
        rest(air,false,60);
        must(air.actors[0].grounded&&air.actors[0].crouched&&air.aimCone(false)<tight*1.03f,"landing restores selected crouch");
        System.out.printf(Locale.ROOT,"10-shot contour4, unchanged timing: max camera kick %.3f → %.3f game°.%n",ka,kb);
    }
    private static void shapeAndUtility(){
        Simulation s=aimLane("p90",431,true,false);
        Simulation.Actor a=s.actors[0]; float x=a.x-2.0f,z=a.z;
        must(Simulation.actorHit(x,1.49f,z,1,0,0,a,1.49f,.225f)<0,"old standing head hitbox gone");
        must(Simulation.actorHit(x,a.zoneY(RoundArmor.HEAD),z,1,0,0,a,1.49f,.225f)>0,"crouched head shape hits at actual height");
        UtilityGuide crouched=s.arena.predictPlayer(ArenaSystems.PULSE,.4f);
        must(crouched!=null&&crouched.count>0,"utility prediction available in crouch");
        must(s.arena.throwPlayer(ArenaSystems.PULSE,.4f),"real crouched launch");
        near(s.arena.playerEffect.y,crouched.y(0),1e-6f,"prediction and throw share the crouched anchor");
        tick(s,DT,0,0,false,false,false,true,false);rest(s,false,22);
        must(a.feet>.9f&&!a.grounded&&a.eyeY()>1.9f,"crouched air pose moves real hitboxes up as one");
        must(Simulation.actorHit(x,.9f,z,1,0,0,a,1.10f,.31f)<0,"target not stuck at standing/grounded torso height");
        must(Simulation.actorHit(x,a.zoneY(RoundArmor.TORSO),z,1,0,0,a,1.10f,.31f)>0,"air torso intersects at shifted height");
        UtilityGuide jumping=s.arena.predictPlayer(ArenaSystems.MIST,.4f);
        must(jumping!=null&&jumping.y(0)>crouched.y(0)+.85f,"utility preview follows actual in-air release");
        tick(s,DT,0,0,false,false,true,false,false);
        near(s.shotY,a.eyeY()-.12f,.000001f,"jump shot emitted at in-air height");
    }
    private static void stress(){
        Random r=new Random(35);
        for(MapData m:MapData.ALL){
            Simulation s=active(m,"p90",442);
            for(int i=0;i<2200;i++){
                Simulation.Actor a=s.actors[0];
                a.yaw=Simulation.wrap(a.yaw+(r.nextFloat()-.5f)*46);
                tick(s,TIMESTEPS[i%TIMESTEPS.length],r.nextFloat()*2-1,r.nextFloat()*2-1,
                    i%37<17,false,false,r.nextInt(21)==0,r.nextInt(85)==0);
                clearance(s);
            }
        }
    }
    public static void main(String[] args){
        prepAndSpectating();arcs();obstacles();accuracy();shapeAndUtility();stress();
        System.out.println("PASS: Jump/crouch gates, all "+MapData.ALL.length+" arenas, actual hits/spread/kick/anchors, cover/ceiling/wall, "+(2_200*MapData.ALL.length)+" mixed motion ticks.");
    }
}
