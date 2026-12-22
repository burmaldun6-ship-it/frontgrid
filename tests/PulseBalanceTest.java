package com.dotstudio.frontgrid;

/** Controlled ground activations isolate the fictional pulse from unrelated bot actions. */
public final class PulseBalanceTest {
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,39,.180f,.42f,2f,.65f,0f,false);
    private static boolean baseline;

    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static int[] lane(MapData map,int length){
        for(int z=2;z<map.height-length;z++)for(int x=2;x<map.width-2;x++){
            boolean clear=true;
            for(int dz=0;dz<length;dz++)for(int dx=-1;dx<=1;dx++)
                if(map.solid(x+dx,z+dz))clear=false;
            if(clear)return new int[]{x,z};
        }
        throw new AssertionError(map.name+": no open test lane");
    }
    private static Simulation scenario(MapData map){
        Simulation s=new Simulation(map,KIT,2071,3,1,MatchMode.DEATHMATCH,18);
        s.phase=Simulation.ACTIVE;s.clock=0;
        return s;
    }
    private static void place(Simulation.Actor a,float x,float z){a.x=x;a.z=z;a.wait=0;}
    private static Simulation.Actor onTeam(Simulation s,int team,int member){
        return s.actors[(team==0?0:s.roster.mint)+member];
    }
    private static ArenaSystems.Effect activate(Simulation s,int kind,Simulation.Actor from,float x,float z){
        int seq=s.arena.burstSeq;
        ArenaSystems.Effect pod=new ArenaSystems.Effect(kind,from.team,x,ArenaSystems.EDGE,z,ArenaSystems.EDGE,.015f);
        pod.owner=from.id;pod.grounded=true;s.arena.effects.add(pod);
        s.arena.step(.02f);
        ArenaSystems.Effect end=s.arena.effects.get(s.arena.effects.size()-1);
        check(end.kind==(kind==ArenaSystems.PULSE?ArenaSystems.WAVE:ArenaSystems.CLOUD)
            &&end.owner==from.id&&s.arena.burstSeq==seq+1&&end.x==x&&end.z==z,"one real ground activation");
        return end;
    }
    private static void direct(MapData map,int team,int armorTier,float d){
        Simulation s=scenario(map);int[] a=lane(map,5);
        float x=a[0]+.5f,z=a[1]+.5f;
        Simulation.Actor from=onTeam(s,team,0),friend=onTeam(s,team,1),target=onTeam(s,1-team,0);
        place(from,x,z+1f);place(friend,x+.5f,z);place(target,x,z+d);
        if(armorTier!=RoundArmor.NONE)target.armor.equip(armorTier);
        int torso=target.armor.torso(),helmet=target.armor.helmet();
        activate(s,ArenaSystems.PULSE,from,x,z);
        int first=target.hp;
        check(target.alive()&&target.hurt>0&&target.wait>0,"one close pulse hurts but leaves a full-HP opponent standing");
        activate(s,ArenaSystems.PULSE,from,x,z);
        int after=target.hp;
        check(from.hp==100&&friend.hp==100&&from.hurt==0&&friend.wait==0,"neither team hits its own actors");
        check(target.armor.torso()==torso&&target.armor.helmet()==helmet,"existing shot-zone armor rule unchanged for utility");
        int expected=baseline?(d==0?52:64):(d==0?28:50);
        check(first==expected&&after==(baseline?2*expected-100:0),
            map.name+" team "+team+" distance "+d+": 100 -> "+first+" -> "+after);
        if(armorTier==RoundArmor.NONE&&d==0)
            System.out.printf("%s team %d, centered 100 -> %d -> %d HP%n",map.name,team,first,after);
        if(!baseline){
            target.hurt=target.wait=0;
            activate(s,ArenaSystems.PULSE,from,x,z);
            check(!target.alive()&&target.hurt==0&&target.wait==0,"already-out actor is not re-hit");
            target.hp=30;
            activate(s,ArenaSystems.PULSE,from,x,z);
            check(!target.alive(),"a close pulse can finish an opponent already injured");
        }
    }
    private static void edge(MapData map){
        Simulation s=scenario(map);int[] a=lane(map,5);
        float x=a[0]+.5f,z=a[1]+.5f;
        Simulation.Actor from=onTeam(s,0,0),target=onTeam(s,1,0);
        int last=101;
        for(float d:new float[]{0f,.3f,.75f,1.15f,1.7f,2.1f,2.35f,2.44f,2.45f,2.75f}){
            place(target,x,z+d);target.hp=100;target.hurt=0;
            activate(s,ArenaSystems.PULSE,from,x,z);
            int damage=100-target.hp;
            check(!baseline||d>=2.45f||damage>0,"old falloff had a damaging edge");
            check(damage<=last,"nonincreasing open-lane falloff at "+d);
            if(!baseline&&d==2.35f)check(damage>0&&damage<=3,"rim has small damage before fading");
            if(!baseline&&d>=2.44f)check(damage==0&&target.hurt==0,"fade out doesn't flash an undamaged actor");
            if(d>2.45f)check(damage==0&&target.wait==0,"nothing outside the radius");
            last=damage;
        }
    }
    private static void cover(MapData map,char cover,int team){
        Simulation s=scenario(map);
        float sx=0,sz=0,tx=0,tz=0;boolean found=false;
        int[][] sides={{-1,0},{1,0},{0,-1},{0,1}};
        outer: for(int z=1;z<map.height-1;z++)for(int x=1;x<map.width-1;x++){
            if(map.tile(x,z)!=cover)continue;
            for(int i=0;i<sides.length;i++)for(int j=i+1;j<sides.length;j++){
                int[] a=sides[i],b=sides[j];
                if(map.solid(x+a[0],z+a[1])||map.solid(x+b[0],z+b[1]))continue;
                // Two adjacent walkable cells can face across a corner as well as a whole tile.
                sx=x+.5f+.8f*a[0]-.2f*b[0];sz=z+.5f+.8f*a[1]-.2f*b[1];
                tx=x+.5f+.8f*b[0]-.2f*a[0];tz=z+.5f+.8f*b[1]-.2f*a[1];
                if(!s.line(sx,.28f,sz,tx,.90f,tz)){found=true;break outer;}
            }
        }
        check(found,map.name+" has local cover "+cover);
        Simulation.Actor from=onTeam(s,team,0),target=onTeam(s,1-team,0);
        place(target,tx,tz);
        check(!s.line(sx,.28f,sz,target.x,.90f,target.z),"cover actually intersects pulse LOS");
        activate(s,ArenaSystems.PULSE,from,sx,sz);
        activate(s,ArenaSystems.PULSE,from,sx,sz);
        check(target.hp==100&&target.hurt==0&&target.wait==0,"solid map cover shields inside the nominal radius");
    }
    private static void smoke(MapData map){
        Simulation s=scenario(map);int[] a=lane(map,5);
        float x=a[0]+.5f,z=a[1]+.5f;
        Simulation.Actor from=onTeam(s,0,0),target=onTeam(s,1,0);
        place(target,x,z);
        ArenaSystems.Effect cloud=activate(s,ArenaSystems.MIST,from,x,z);
        s.arena.step(.35f);
        check(target.hp==100&&target.hurt==0&&target.wait==0&&cloud.radius==2.38f
            &&s.arena.masks(x-2,1.25f,z,x+2,1.25f,z),"mist masks vision without damaging or stunning");
        activate(s,ArenaSystems.PULSE,from,x,z);
        check(target.hp==(baseline?52:28),"mist isn't solid pulse cover");
    }
    private static void eliminationCredit(MapData map){
        for(int ownerTeam=0;ownerTeam<=1;ownerTeam++)for(int member=0;member<=1;member++){
            Simulation s=scenario(map);int[] a=lane(map,5);
            float x=a[0]+.5f,z=a[1]+.5f;
            Simulation.Actor from=onTeam(s,ownerTeam,member),victim=onTeam(s,1-ownerTeam,0);
            for(Simulation.Actor other:s.actors)if(other!=from&&other!=victim)other.hp=0;
            place(from,x,z+2);place(victim,x,z);victim.hp=12;
            s.credits=Simulation.CREDIT_CAP-50;
            activate(s,ArenaSystems.PULSE,from,x,z);
            check(!victim.alive(),"actual knockout");
            int expected=from.id==0?1:0;
            check(s.roundEliminations==expected&&s.totalEliminations==expected&&
                s.credits==(expected==1?Simulation.CREDIT_CAP:Simulation.CREDIT_CAP-50),
                "only a player-owned pulse credits once, respecting the budget cap");
            activate(s,ArenaSystems.PULSE,from,x,z);
            check(s.roundEliminations==expected&&s.totalEliminations==expected,"no duplicate credit");
        }
    }
    public static void main(String[] args){
        baseline=args.length>0&&args[0].equals("baseline");
        for(MapData map:MapData.ALL){
            for(int team=0;team<2;team++){
                for(int armor=RoundArmor.NONE;armor<=RoundArmor.VEST_HELMET;armor++){
                    direct(map,team,armor,0);
                    direct(map,team,armor,.75f);
                }
                cover(map,'#',team);cover(map,'o',team);
            }
            edge(map);smoke(map);if(!baseline)eliminationCredit(map);
        }
        System.out.println("PASS "+(baseline?"baseline reproduction":"PulseBalanceTest")+
            ": all "+MapData.ALL.length+" arenas, both thrower teams, 3 armor tiers, close knocks, edge, hard/low cover, harmless smoke, and single-owner knockout credit.");
    }
}
