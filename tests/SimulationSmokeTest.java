package com.dotstudio.frontgrid;

public final class SimulationSmokeTest {
    private static void must(boolean v,String s){if(!v)throw new AssertionError(s);}
    private static Simulation.Spec spec(boolean auto){
        return new Simulation.Spec(8,24,1,39,.180f,.42f,2.0f,.65f,0f,auto);
    }
    private static void tick(Simulation s,int n){
        for(int i=0;i<n;i++)s.step(.02f,0,0,0,0,false,false,false,false);
    }
    private static int[] lane(MapData map){
        for(int z=2;z<map.height-2;z++)for(int x=2;x<map.width-4;x++)
            if(!map.solid(x,z)&&!map.solid(x+1,z)&&!map.solid(x+2,z)&&!map.solid(x+3,z))
                return new int[]{x,z};
        throw new AssertionError("no open lane "+map.name);
    }
    private static Simulation prepared(MapData map,boolean automatic){
        Simulation s=new Simulation(map,spec(automatic),42);
        must(s.phase==Simulation.COUNTDOWN,"initial phase");
        must(s.actors.length==8&&s.alive(0)==4&&s.alive(1)==4,"4v4 spawn");
        tick(s,Math.round(Simulation.PREP_SECONDS/.02f)+8);
        must(s.phase==Simulation.ACTIVE,"countdown expires");
        for(int i=1;i<8;i++)if(i!=4)s.actors[i].hp=0;
        int[] l=lane(map);
        Simulation.Actor me=s.actors[0],foe=s.actors[4];
        me.x=l[0]+.5f;me.z=l[1]+.5f;me.yaw=90;me.pitch=0;
        foe.x=me.x+2.7f;foe.z=me.z;foe.wait=3;
        return s;
    }
    public static void main(String[] args) {
        must(MapData.ALL.length==5,"three preserved and two larger original maps");
        for(MapData map:MapData.ALL){
            Simulation start=new Simulation(map,spec(false),7);
            for(int cycle=0;cycle<3;cycle++){
                Simulation.Actor a=start.actors[0];
                must(start.wallDistance(a.x,Simulation.EYE,a.z,Simulation.sin(a.yaw),0,Simulation.cos(a.yaw),8)>5,
                    "opening camera faces an arena approach");
                start.beginRound();
            }
            Simulation s=prepared(map,false);
            int[] ap=map.spawnA[0],bp=map.spawnB[0];
            int aa=s.cell(ap[0]+.5f,ap[1]+.5f),bb=s.cell(bp[0]+.5f,bp[1]+.5f);
            int[] route=s.route(aa,bb);
            must(route.length>8&&route[0]==aa&&route[route.length-1]==bb,"AI navigation");
            s.step(.016f,0,0,0,0,true,true,false,false);
            must(s.ammo==7&&s.actors[4].hp<100&&s.shotHit,"aim edge, shot and ammo");
            must(s.cameraPitch()>1f&&s.viewKick>.3f,"shot changes actual aim and viewmodel");
            tick(s,32);
            must(s.cameraPitch()<.2f,"recoil settles");
            s.step(.02f,0,0,0,0,false,false,true,false);
            must(s.magTime>0,"reload starts");
            tick(s,29);
            must(s.ammo==8&&s.reserve==23&&s.magTime==0,"reload refills from reserve");
            Simulation s2=prepared(map,true);
            for(int i=0;i<35;i++)s2.step(.018f,0,0,0,0,true,false,false,false);
            must(s2.shotSeq>=3,"automatic hold repeats");
            Simulation s3=prepared(map,false);
            for(int i=0;i<35;i++)s3.step(.018f,0,0,0,0,true,i==0,false,false);
            must(s3.shotSeq==1,"semi-automatic needs a fresh tap");
            Simulation s4=prepared(map,false);
            for(int round=1;round<=4;round++){
                if(round>1){s4.beginRound();tick(s4,Math.round(Simulation.PREP_SECONDS/.02f)+8);}
                for(int i=4;i<8;i++)s4.actors[i].hp=0;
                tick(s4,1);
                must(s4.phase==Simulation.RESULT&&s4.scoreA==round&&s4.winner==0,"round score");
            }
            must(s4.matchOver(),"first to four");
            Simulation s5=new Simulation(map,spec(false),7);
            tick(s5,Math.round(Simulation.PREP_SECONDS/.02f)+10);
            int[] l=lane(map);Simulation.Actor me=s5.actors[0];
            me.x=l[0]+.50f;me.z=l[1]+.50f;me.yaw=90;
            float x=me.x;
            for(int i=0;i<8;i++)s5.step(.02f,0,1,0,0,false,false,false,false);
            must(me.x>x+.3f,"joystick forward");
            for(int i=0;i<4000&&s5.phase!=Simulation.RESULT;i++)s5.step(.035f,0,0,0,0,false,false,false,false);
            must(s5.phase==Simulation.RESULT,"bots and timer progress through a full round");
            for(Simulation.Actor a:s5.actors)must(!map.solid((int)a.x,(int)a.z),"actor never ends inside a wall");
            System.out.println(map.name+" :: passed movement, navigation, hit, recoil, reload, automatic fire and round end");
        }
    }
}

