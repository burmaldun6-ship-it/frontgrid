package com.dotstudio.frontgrid;

import java.util.Arrays;

/**
 * Board-space jobs and navigation. Only own living pieces, the public relay indicator
 * and static board geometry are read here. Opponent coordinates are never an input
 * (a locally observed blocked tile may be supplied by the perception controller).
 */
final class TeamPlanner {
    static final int RUNNER=0,WING1=1,WING2=2,LINK=3,GATE=4,FREE=5;
    private static final int OPEN=0,SECURE=1,RECOVER=2,BUSY=3;
    private final Simulation s;
    private final MapData m;
    private final int level,total,relay;
    private final boolean longBoard;
    // [team][negative / positive side], optional map-authored route stations
    private final int[][] pins;
    private final Frame[] frame=new Frame[2];
    private final boolean[] reachable;
    private final int[] cost,parent,heap,place,occupancy;
    private final int[][] duty;
    private final int[] lastMask={-1,-1};
    private final int[] count=new int[2];
    private final Job[] jobs;
    private int heapSize,salt;

    static final class Job {
        int seat=-1,kind=-1,side,entry=-1,post=-1,guard=-1,reply=-1,extra=-1,cap=-1,support=-1,patrol,sweep;
        float patrolUntil;
        boolean entryDone,helping;
        int goal=-1;
    }
    static final class Frame {
        final float fx,fz,span;
        final float[] along,across;
        Frame(MapData map,int[][] spawn){
            float sx=0,sz=0;
            for(int[] cell:spawn){sx+=cell[0];sz+=cell[1];}
            float dx=map.relayX-sx/spawn.length,dz=map.relayZ-sz/spawn.length;
            span=Math.max(1f,(float)Math.hypot(dx,dz));fx=dx/span;fz=dz/span;
            along=new float[map.width*map.height];across=new float[along.length];
            for(int v=0;v<along.length;v++){
                dx=v%map.width-map.relayX;dz=v/map.width-map.relayZ;
                along[v]=dx*fx+dz*fz;across[v]=-dx*fz+dz*fx;
            }
        }
    }

    TeamPlanner(Simulation s,int level,int[][] routePins){
        this.s=s;m=s.map;this.level=level;pins=routePins;
        total=m.width*m.height;relay=m.relayZ*m.width+m.relayX;
        longBoard=Math.min(m.width,m.height)>=50;
        frame[0]=new Frame(m,m.spawnA);frame[1]=new Frame(m,m.spawnB);
        jobs=new Job[s.actors.length];for(int i=1;i<jobs.length;i++)jobs[i]=new Job();
        duty=new int[][]{new int[s.roster.allies()],new int[s.roster.amber]};
        cost=new int[total];parent=new int[total];heap=new int[total+1];place=new int[total];
        occupancy=new int[total];reachable=new boolean[total];
        int lo=0,hi=0;heap[hi++]=relay;reachable[relay]=true;
        while(lo<hi){
            int v=heap[lo++];
            for(int d=0;d<4;d++){
                int w=neighbour(v,d);
                if(w>=0&&!reachable[w]){reachable[w]=true;heap[hi++]=w;}
            }
        }
    }
    void reset(){
        salt=s.rng.nextInt();
        Arrays.fill(lastMask,-1);
        for(int i=1;i<jobs.length;i++){jobs[i].seat=-1;jobs[i].kind=-1;jobs[i].goal=-1;}
        for(int team=0;team<2;team++)Arrays.fill(duty[team],-1);
        updateRoster();
    }
    Job job(int id){return jobs[id];}

    // On friendly loss preserve surviving jobs, then fill missing high-priority slots.
    // Small rosters never reserve jobs for nonexistent bots or assume the human will cap.
    void updateRoster(){
        for(int team=0;team<2;team++){
            int mask=0;
            for(int i=1;i<s.actors.length;i++){
                Simulation.Actor a=s.actors[i];if(a.team==team&&a.alive())mask|=1<<i;
            }
            if(mask==lastMask[team])continue;
            lastMask[team]=mask;int n=Integer.bitCount(mask);count[team]=n;
            int[] seats=duty[team];Arrays.fill(seats,-1);int used=0;
            for(int i=1;i<jobs.length;i++)if((mask&(1<<i))!=0){
                int k=jobs[i].seat;
                if(k>=0&&k<n&&seats[k]<0){seats[k]=i;used|=1<<i;}
            }
            for(int k=0;k<n;k++)if(seats[k]<0){
                int best=-1;float min=Float.POSITIVE_INFINITY;
                int side=side(team,k);
                for(int i=1;i<jobs.length;i++)if((mask&(1<<i))!=0&&(used&(1<<i))==0){
                    Simulation.Actor a=s.actors[i];int v=s.cell(a.x,a.z);Frame f=frame[team];
                    float score=k==RUNNER?(float)Math.hypot(a.x-m.relayX-.5f,a.z-m.relayZ-.5f)
                        :(-side*f.across[v]-.08f*f.along[v]);
                    score+=.14f*(mix(i*73+team*19+salt)&7);
                    if(score<min){min=score;best=i;}
                }
                if(best<0)continue;
                seats[k]=best;used|=1<<best;assign(s.actors[best],jobs[best],k,side);
            }
        }
    }
    private static int mix(int v){v^=v>>>16;v*=0x7feb352d;v^=v>>>15;return v;}
    private int side(int team,int k){
        int flip=((salt^s.round^(team*3))&1)==0?1:-1;
        return k<6?(k==WING2||k==GATE?-flip:flip):((k&1)==0?-flip:flip);
    }
    private void assign(Simulation.Actor a,Job j,int seat,int side){
        Frame f=frame[a.team];
        int kind=seat<=FREE?seat:FREE;
        j.seat=seat;j.kind=kind;j.side=side;j.goal=-1;j.entryDone=false;j.helping=false;j.patrol=j.sweep=0;j.patrolUntil=0;
        float jitter=(mix(salt^a.id*101)&3)*.35f;
        boolean wing=kind==WING1||kind==WING2;
        float boardWidth=Math.min(m.width,m.height);
        float width=wing?Math.max(6.7f,Math.min(11.5f,boardWidth*(level>=BotDirector.HARD?.27f:level==1?.22f:.18f)))+jitter:
            kind==FREE?4.7f+jitter:kind==LINK?6.6f+jitter:7.8f+jitter;
        // A genuine early fork, not a detour that ends at the relay. The station after
        // the fork is outside even when an enemy gains the relay or a contact is shared.
        float entryDepth=wing?-.64f*f.span:-.47f*f.span;
        j.entry=station(f,entryDepth,side*(wing?width:Math.max(4.5f,width*.8f)),-1);
        float depth=wing?(level>=BotDirector.HARD?1.8f:0f):kind==LINK?-1.5f:kind==GATE?-4.3f:3.3f;
        if(seat>FREE){
            // Extra NPCs occupy both outside lanes, never additional objective-worker seats.
            float lane=(seat-6)/2;
            width+=2.1f+lane*1.65f;
            depth=-5f+lane*4.55f;
            j.entry=station(f,entryDepth-lane*2.35f,side*width,j.entry);
        }
        j.post=station(f,depth,side*width,-1);
        int pin=pin(a.team,side);
        if(wing&&pin>=0&&Math.abs(f.across[pin])>=5f&&f.across[pin]*side>0){
            // Authored stations may be in the middle or the first third of a route.
            if(f.along[pin]<-.25f*f.span)j.entry=pin;else j.post=pin;
        }
        j.guard=station(f,wing?3.8f:kind==GATE?-1.6f:-2.7f,side*Math.max(4.4f,width-.5f),j.post);
        j.reply=station(f,wing?1.4f:kind==GATE?-2f:1f,side*Math.max(4.6f,width*(wing?.84f:.76f)),j.guard);
        j.extra=station(f,wing?-.8f:depth+2.3f,side*(width+2.3f),j.post);
        j.cap=claimCell(a,kind==LINK?1:-1);
        j.support=s.mode==MatchMode.DEVICE?station(f,-2.5f,side*3.4f,j.cap):-1;
    }
    private int pin(int team,int side){
        if(pins==null||team>=pins.length||pins[team]==null||pins[team].length!=2)return -1;
        int v=pins[team][side>0?1:0];return v>=0&&v<total&&reachable[v]?v:-1;
    }
    private int claimCell(Simulation.Actor a,int offset){
        Frame f=frame[a.team];
        int found=relay;float best=Float.POSITIVE_INFINITY;
        for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
            int v=relay+dz*m.width+dx;
            if(v<0||v>=total||!reachable[v]||!s.arena.inRelay(v%m.width+.5f,v/m.width+.5f))continue;
            float width=f.across[v]-offset*.74f,depth=f.along[v]+.64f;
            float score=depth*depth+width*width;
            if(score<best){best=score;found=v;}
        }
        return found;
    }
    private int station(Frame f,float depth,float width,int without){
        int best=relay;float min=Float.POSITIVE_INFINITY;
        for(int v=0;v<total;v++)if(reachable[v]&&v!=without){
            float ad=f.along[v]-depth,ac=f.across[v]-width;
            float score=ad*ad+ac*ac*1.35f;
            // Do not deliberately park in a dead end or in the scoring circle.
            if(Math.abs(f.across[v])<3f)score+=42f;
            if(score>=min)continue;
            int deg=0;for(int dir=0;dir<4;dir++)if(neighbour(v,dir)>=0)deg++;
            if(deg<2)score+=12f;
            if(score<min){min=score;best=v;}
        }
        return best;
    }
    private int mode(int team){
        if(!s.arena.armed())return OPEN;
        if(s.arena.contested)return BUSY;
        if(s.arena.holder==team)return SECURE;
        if(s.arena.holder==1-team)return RECOVER;
        return OPEN;
    }
    int target(Simulation.Actor a,boolean alternate){
        Job j=jobs[a.id];
        if(s.mode==MatchMode.DEATHMATCH)return eliminationPost(a,j,alternate);
        if(s.mode==MatchMode.DEVICE)return devicePost(a,j,alternate);
        int mode=mode(a.team);
        float rally=level==BotDirector.MASTER?.205f:level==BotDirector.EXPERT?.265f:.32f;
        float hold=level==BotDirector.MASTER?.135f:level==BotDirector.EXPERT?.17f:.20f;
        boolean urgent=level>0&&count[a.team]>=4&&j.kind==LINK&&
            (mode==BUSY||mode==RECOVER)&&(a.team==0?s.arena.captureB:s.arena.captureA)>rally;
        if(j.helping&&!urgent&&(mode==OPEN||mode==BUSY)){
            urgent=(a.team==0?s.arena.captureB:s.arena.captureA)>hold;
        }
        j.helping=urgent;
        if(j.kind==RUNNER||urgent){
            Simulation.Actor human=s.actors[0];
            boolean teammateScores=a.team==human.team&&human.alive()&&s.arena.inRelay(human.x,human.z);
            if(teammateScores&&mode!=BUSY&&!urgent)j.goal=j.reply; // extra occupants do not speed the meter
            else j.goal=j.cap;
        }else{
            float distance=(float)Math.hypot(a.x-(j.entry%m.width+.5f),a.z-(j.entry/m.width+.5f));
            if(distance<.65f||mode==SECURE||urgent)j.entryDone=true;
            if(!j.entryDone)j.goal=j.entry;
            else if(alternate)j.goal=j.extra;
            else if(mode==SECURE)j.goal=j.guard;
            else if(mode==BUSY||mode==RECOVER)j.goal=j.reply;
            else j.goal=j.post;
        }
        return j.goal;
    }
    private int eliminationPost(Simulation.Actor a,Job j,boolean alternate){
        j.helping=false;
        if(j.kind==RUNNER&&lateLargeElimination()){
            // A common board landmark ends disjoint patrol loops when both sides
            // still have NPCs. If only the human remains, keep touring public
            // start cells, not that player's position. Other roles retain their lanes.
            if(count[0]>0&&count[1]>0){j.goal=relay;return j.goal;}
            int[][] bases=a.team==0?m.spawnB:m.spawnA;
            int[] p=bases[(a.id+s.round+j.sweep)%bases.length];
            int cell=p[1]*m.width+p[0];
            if(distanceTo(a,cell)<.55f){
                p=bases[(a.id+s.round+(++j.sweep))%bases.length];cell=p[1]*m.width+p[0];
            }
            j.goal=cell;return j.goal;
        }
        if(j.kind!=RUNNER&&!j.entryDone){
            if(distanceTo(a,j.entry)>.65f){j.goal=j.entry;return j.goal;}
            j.entryDone=true;
        }
        // No objective or opponent coordinates. After the opening, rotate between
        // readable board stations on the assigned approach instead of sitting on a flag.
        int station=eliminationStation(a,j);
        if(distanceTo(a,station)<.55f){
            if(j.kind==RUNNER&&j.patrol==0&&s.clock>32f){
                // Off-phase visits to a shared public crossing avoid two remaining
                // pieces repeatedly walking by one another in different galleries.
                if(j.patrolUntil==0)j.patrolUntil=s.clock+(a.team==0?5.4f:2.2f);
                if(s.clock<j.patrolUntil){j.goal=station;return station;}
                j.patrolUntil=0;
            }
            if(j.patrol==2)j.sweep++;
            j.patrol=(j.patrol+1)%3;station=eliminationStation(a,j);
        }
        j.goal=alternate&&j.kind!=RUNNER?j.extra:station;
        return j.goal;
    }
    boolean lateLargeElimination(){
        return longBoard&&s.mode==MatchMode.DEATHMATCH&&s.clock>48f&&
            (count[0]+(s.actors[0].alive()?1:0)<=2||count[1]<=2);
    }
    void skipBlockedEliminationLeg(Simulation.Actor a){
        Job j=jobs[a.id];
        j.entryDone=true;j.patrolUntil=0;
        if(j.patrol==2)j.sweep++;
        j.patrol=(j.patrol+1)%3;
    }
    private int eliminationStation(Simulation.Actor a,Job j){
        if(j.kind==RUNNER){
            if(j.patrol==0)return j.cap;
            int cell;
            if(j.patrol==1)cell=m.routePin(1-a.team,0);
            else{
                int[][] bases=a.team==0?m.spawnB:m.spawnA;
                int[] post=bases[(a.id+s.round+j.sweep)%bases.length];
                cell=post[1]*m.width+post[0]; // public destination, never a search for a hidden figure
            }
            return cell>=0&&cell<total&&reachable[cell]?cell:j.post;
        }
        boolean publicTour=level>=BotDirector.EXPERT&&(j.kind==WING1||j.kind==WING2)&&
            s.clock>(level==BotDirector.MASTER?19f:27f);
        if(j.patrol==2&&(s.clock>38f&&count[a.team]<=3||publicTour)){
            int forward=m.routePin(1-a.team,-j.side);
            if(forward>=0&&forward<total&&reachable[forward])return forward;
        }
        return j.patrol==0?j.post:j.patrol==1?j.guard:j.extra;
    }
    private int devicePost(Simulation.Actor a,Job j,boolean alternate){
        j.helping=false;
        if(j.kind==RUNNER){
            // One operator per side; when the human holds the button, the bot keeps a
            // nearby post instead of crowding the station. No assumed human intent.
            boolean playerWorks=a.team==s.actors[0].team&&s.device.requestedByPlayer();
            j.goal=s.device.operatingTeam()==a.team&&!playerWorks?j.cap:j.support;
        }else{
            if(!j.entryDone&&distanceTo(a,j.entry)<.65f)j.entryDone=true;
            boolean lastWindow=level>=BotDirector.EXPERT&&j.kind==LINK&&s.device.isRunning()&&
                a.team==s.device.defender()&&s.device.remaining()<(level==BotDirector.MASTER?16.0:11.0);
            j.goal=!j.entryDone&&!lastWindow?j.entry:alternate&&!lastWindow?j.extra:s.device.isRunning()?
                (a.team==s.device.attacker()?j.guard:j.reply):j.post;
        }
        return j.goal;
    }
    private float distanceTo(Simulation.Actor a,int cell){
        return (float)Math.hypot(a.x-(cell%m.width+.5f),a.z-(cell/m.width+.5f));
    }
    boolean lone(int team){return count[team]==1;}
    boolean isRunner(int id){Job j=jobs[id];return j.kind==RUNNER||j.helping;}
    boolean localPing(Simulation.Actor a,int cell){
        if(cell<0||cell>=total)return false;
        Job j=jobs[a.id];Frame f=frame[a.team];
        return !isRunner(a.id)&&f.across[cell]*j.side>2.5f&&
            (float)Math.hypot(a.x-(cell%m.width+.5f),a.z-(cell/m.width+.5f))<10f;
    }
    int[] path(Simulation.Actor a,int from,int to,int blocked){
        if(from<0||to<0||from>=total||to>=total||!reachable[from]||!reachable[to])return new int[0];
        if(from==to)return new int[]{to};
        Arrays.fill(occupancy,0);
        for(int i=0;i<s.actors.length;i++){
            Simulation.Actor other=s.actors[i];
            if(other.team==a.team&&other!=a&&other.alive())occupancy[s.cell(other.x,other.z)]+=27;
        }
        Arrays.fill(cost,Integer.MAX_VALUE);Arrays.fill(place,0);heapSize=0;
        cost[from]=0;parent[from]=from;push(from);
        Job j=jobs[a.id];Frame f=frame[a.team];boolean outer=!isRunner(a.id);
        int first=mix(salt+a.id*17)&3;
        while(heapSize>0){
            int v=pop();if(v==to)break;
            for(int n=0;n<4;n++){
                int w=neighbour(v,(first+n)&3);
                if(w<0||place[w]<0)continue;
                int step=10+occupancy[w];
                if(w==blocked&&w!=to)step+=180;
                // Keep the entire route on its external band, rather than taking the
                // centre as a shortcut to a distant-looking endpoint.
                if(outer)step+=(int)Math.max(0,Math.min(32f,(5.8f-j.side*f.across[w])*(level>=BotDirector.HARD?2f:1.3f)));
                int g=cost[v]+step;
                if(g<cost[w]){cost[w]=g;parent[w]=v;push(w);}
            }
        }
        if(cost[to]==Integer.MAX_VALUE)return new int[0];
        int n=1;for(int v=to;v!=from;v=parent[v])n++;
        int[] out=new int[n];for(int i=n-1,v=to;i>=0;i--,v=parent[v])out[i]=v;
        return out;
    }
    private int neighbour(int v,int d){
        int x=v%m.width+(d==0?1:d==1?-1:0),z=v/m.width+(d==2?1:d==3?-1:0);
        return m.solid(x,z)?-1:z*m.width+x;
    }
    private void push(int v){
        int i=place[v];if(i==0)i=++heapSize;
        while(i>1&&cost[heap[i>>1]]>cost[v]){heap[i]=heap[i>>1];place[heap[i]]=i;i>>=1;}
        heap[i]=v;place[v]=i;
    }
    private int pop(){
        int v=heap[1],last=heap[heapSize--],i=1;
        while((i<<1)<=heapSize){
            int j=i<<1;if(j<heapSize&&cost[heap[j+1]]<cost[heap[j]])j++;
            if(cost[last]<=cost[heap[j]])break;
            heap[i]=heap[j];place[heap[i]]=i;i=j;
        }
        if(heapSize>0){heap[i]=last;place[last]=i;}place[v]=-1;return v;
    }
}
