package com.dotstudio.frontgrid;

/** Deliberately awkward game states in addition to the complete, untouched engine rounds. */
public final class BotPressureTest {
    private static final float DT=.04f,EYE=BotDirector.SIGHT_HEIGHT;
    private static final Simulation.Spec KIT=BotFieldTest.ITEM;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static void step(Simulation s){s.step(DT,0,0,0,0,false,false,false,false);}
    private static Simulation active(MapData m,int bots){
        Simulation s=new Simulation(m,KIT,4051,bots,2);
        // Keep the genuine preparation transition and ordinary starting HP.
        while(s.phase==Simulation.COUNTDOWN){step(s);must(s.botSeq==0,"no bot action in preparation");}
        return s;
    }
    private static void put(Simulation.Actor a,int cell,MapData m){
        a.x=cell%m.width+.5f;a.z=cell/m.width+.5f;
    }
    private static void face(Simulation.Actor a,Simulation.Actor o){
        a.yaw=Simulation.angle(o.x-a.x,o.z-a.z);
    }
    private static boolean newFlash(Simulation s,Simulation.Actor a){
        BotDirector.Flash f=s.director.flash(a.id);
        return f!=null&&f.life==BotDirector.FLASH_SECONDS;
    }
    private static void openingGrace(MapData m){
        Simulation s=active(m,1);
        Simulation.Actor me=s.actors[0],npc=s.actors[1];
        int goal=s.director.planner.target(npc,false),place=-1;
        outer: for(int z=2;z<m.height-2;z++)for(int x=2;x<m.width-2;x++){
            float xx=x+.5f,zz=z+.5f,d=(float)Math.hypot(me.x-xx,me.z-zz);
            if(d<3.6f||d>6.8f||m.solid(x,z))continue;
            int[] path=s.route(z*m.width+x,goal);
            for(int i=0;i<Math.min(5,path.length);i++){
                float px=path[i]%m.width+.5f,pz=path[i]/m.width+.5f;
                if(!s.canSee(px,EYE,pz,me.x,EYE,me.z))continue outer;
            }
            if(path.length>0){place=z*m.width+x;break outer;}
        }
        must(place>=0,m.name+" nearby valid LOS at an otherwise protected spawn");
        put(npc,place,m);face(npc,me);
        int shot=-1;
        for(int i=1;i<=38;i++){
            step(s);
            if(newFlash(s,npc)){shot=i;break;}
        }
        must(shot>0&&shot*DT>=1.15f&&shot*DT<=1.51f,
            m.name+" visible NPC must respect only the brief opening guard, got "+shot+" ticks");
    }
    private static void synchronizedContact(MapData m){
        Simulation s=active(m,2);
        Simulation.Actor me=s.actors[0],a=s.actors[1],b=s.actors[2];
        int relay=m.relayZ*m.width+m.relayX;put(me,relay,m);
        int[] positions={-1,-1};
        for(int cell=0;cell<m.width*m.height;cell++){
            float x=cell%m.width+.5f,z=cell/m.width+.5f,d=(float)Math.hypot(x-me.x,z-me.z);
            if(d<4.2f||d>6.25f||m.solid(cell%m.width,cell/m.width)||
               !s.canSee(x,EYE,z,me.x,EYE,me.z))continue;
            if(positions[0]<0){positions[0]=cell;continue;}
            if(Math.hypot(cell%m.width-positions[0]%m.width,cell/m.width-positions[0]/m.width)<1.9f)continue;
            positions[1]=cell;break;
        }
        must(positions[1]>=0,m.name+" two clear board positions");
        put(a,positions[0],m);put(b,positions[1],m);face(a,me);face(b,me);
        a.wait=b.wait=0; // same ready tick intentionally tests the most crowded oscillator phase
        int previous=-20,aCount=0,bCount=0;
        for(int i=1;i<=31;i++){
            float ya=a.yaw,yb=b.yaw;
            step(s);
            boolean af=newFlash(s,a),bf=newFlash(s,b);
            must(!af||!bf,m.name+" two NPCs fired at one figure in the same tick");
            if(af||bf){
                must(i-previous>=3,m.name+" inter-action fairness gap disappeared");
                previous=i;
                if(af)aCount++;else bCount++;
            }
            float turnA=Math.abs((a.yaw-ya+540f)%360f-180f);
            float turnB=Math.abs((b.yaw-yb+540f)%360f-180f);
            must(turnA<=308f*DT+.015f&&turnB<=308f*DT+.015f,m.name+" instantaneous model turn");
        }
        must(aCount>=1&&bCount>=1,m.name+" spacing didn't give each valid contact a chance");
    }
    public static void main(String[] args){
        for(MapData m:MapData.ALL){
            openingGrace(m);synchronizedContact(m);
            System.out.println(m.name+" :: no active countdown/spawn shots; visible contacts after guard; bounded motion and staggered two-on-one game events");
        }
    }
}
