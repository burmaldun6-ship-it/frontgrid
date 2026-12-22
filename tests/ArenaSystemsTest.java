package com.dotstudio.frontgrid;

public final class ArenaSystemsTest {
    private static final Simulation.Spec GUN=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static void must(boolean pass,String msg){if(!pass)throw new AssertionError(msg);}
    private static Simulation active(MapData map){
        Simulation s=new Simulation(map,GUN,22,1,1);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS-10f;
        s.actors[1].wait=999;
        return s;
    }
    private static void step(Simulation s,float dt){s.step(dt,0,0,0,0,false,false,false,false);}
    private static void orbChecks(MapData map){
        Simulation s=active(map);
        ArenaSystems sys=s.arena;
        int spawn=map.spawnA[0][0];
        must(spawn>=0&&sys.stock[ArenaSystems.PULSE]==1&&sys.stock[ArenaSystems.MIST]==1,"starting kit");
        must(sys.throwPlayer(ArenaSystems.PULSE)&&!sys.throwPlayer(ArenaSystems.PULSE),"exactly one pulse spent");
        ArenaSystems.Effect moving=sys.effects.get(0);
        float start=moving.y,origX=moving.x,origZ=moving.z;
        for(int i=0;i<5;i++)sys.step(.022f);
        must(moving.y>start&&Math.hypot(moving.x-origX,moving.z-origZ)>.20,"arc rises and moves");
        int x=-1,z=-1;
        outer: for(int zz=1;zz<map.height-1;zz++)for(int xx=1;xx<map.width-1;xx++)
            if(!map.solid(xx,zz)&&map.tile(xx+1,zz)=='#'){x=xx;z=zz;break outer;}
        must(x>=0,map.name+" wall fixture exists");
        ArenaSystems.Effect bounce=new ArenaSystems.Effect(ArenaSystems.PULSE,0,x+.82f,.47f,z+.50f,.11f,.50f);
        bounce.vx=7f;sys.effects.add(bounce);
        for(int i=0;i<7;i++)sys.step(.019f);
        must(bounce.bounces>0&&bounce.vx<0&&bounce.x<x+1,"wall rebound without crossing");
        for(int i=0;i<64;i++)sys.step(.025f);
        must(sys.burstSeq>=2&&sys.effects.stream().noneMatch(o->o.kind==ArenaSystems.PULSE),"timer activates pulse");
        must(sys.throwPlayer(ArenaSystems.MIST),"mist launches independently");
        for(int i=0;i<75;i++)sys.step(.025f);
        ArenaSystems.Effect mist=sys.effects.stream().filter(o->o.kind==ArenaSystems.CLOUD).findFirst().orElseThrow(AssertionError::new);
        for(int i=0;i<24;i++)sys.step(.04f);
        must(sys.masks(mist.x-2,1.3f,mist.z,mist.x+2,1.3f,mist.z),"active smoke masks sight");
        for(int i=0;i<225;i++)sys.step(.04f);
        must(sys.effects.isEmpty()&&!sys.masks(mist.x-2,1.3f,mist.z,mist.x+2,1.3f,mist.z),"smoke expires");
        s.beginRound();
        must(sys.stock[0]==1&&sys.stock[1]==1&&sys.effects.isEmpty(),"new round resets kit and utility");
    }
    private static void relayChecks(MapData map){
        Simulation s=active(map);
        ArenaSystems a=s.arena;
        Simulation.Actor me=s.actors[0],rival=s.actors[1];
        me.x=a.relayX;me.z=a.relayZ;rival.x=a.relayX+.18f;rival.z=a.relayZ+.21f;
        a.step(.25f);
        must(a.contested&&a.captureA==0&&a.captureB==0,"contested pauses the objective");
        rival.x=map.spawnB[0][0]+.5f;rival.z=map.spawnB[0][1]+.5f;
        a.step(.25f);
        must(!a.contested&&a.holder==0&&a.captureA>0,"solo hold progresses");
        a.captureA=.999f;rival.wait=999;
        int money=s.credits;
        step(s,.05f);
        must(s.phase==Simulation.RESULT&&s.winner==0&&s.scoreA==1&&s.scoreB==0,"relay capture ends the round");
        must(s.resultReason.equals("Флаг поднят")&&s.credits==money+Simulation.WIN_AWARD,"capture cause and credits");
        s.beginRound();
        must(a.holder<0&&a.captureA==0&&a.captureB==0&&s.scoreA==1,"capture reset, match score kept");
        must(!a.throwPlayer(ArenaSystems.MIST),"no throw during preparation");
    }
    private static void supplyChecks(MapData map){
        Simulation s=new Simulation(map,GUN,22,1,1);
        Simulation.Spec compact=new Simulation.Spec(10,33,1,20,.14f,.38f,1.3f,.50f,0f,true);
        must(s.credits==5000&&s.purchaseGun(compact,12000)==Simulation.NOT_ENOUGH&&s.credits==5000,"budget holds");
        must(s.purchaseOrb(ArenaSystems.PULSE,240)==Simulation.BOUGHT&&s.credits==4760&&s.arena.stock[0]==2,"purchase changes stock and balance");
        must(s.purchaseOrb(ArenaSystems.PULSE,240)==Simulation.STOCK_FULL&&s.credits==4760,"full stock never charges");
        must(s.purchaseOrb(ArenaSystems.MIST,180)==Simulation.BOUGHT&&s.credits==4580&&s.arena.stock[1]==2,"different kit count");
        must(s.purchaseGun(compact,200)==Simulation.BOUGHT&&s.credits==4380&&s.gun==compact&&s.ammo==10,"purchase replaces loadout");
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        must(s.purchaseGun(GUN,0)==Simulation.NO_PREP&&s.purchaseOrb(ArenaSystems.PULSE,0)==Simulation.NO_PREP
            &&s.credits==4380&&s.gun==compact,"cannot buy in an active round");
    }
    public static void main(String[] args){
        for(MapData map:MapData.ALL){
            orbChecks(map);relayChecks(map);supplyChecks(map);
            System.out.println(map.name+" :: throw / curve / wall bounce / fuse / mist LOS / contested relay / capture / payout / purchase guards");
        }
    }
}

