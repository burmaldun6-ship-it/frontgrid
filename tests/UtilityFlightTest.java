package com.dotstudio.frontgrid;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Runs the real gesture, arena, Game.Frame/EffectView snapshot and pod geometry. Software-only
 * projection is independent of the app projection and cannot certify a phone's Android driver. */
public final class UtilityFlightTest {
    private static final float DT=1f/120;
    private static final MapData MAP=MapData.ALL[0];
    private static final Simulation.Spec KIT=new Simulation.Spec(8,24,1,18,.2f,.4f,1,.4f,0,false);
    private static void must(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void near(float v,float w,float e,String msg){must(Math.abs(v-w)<e,msg+" ("+v+" vs "+w+")");}
    private static Simulation game(float x,float z,float yaw,float pitch){
        Simulation s=new Simulation(MAP,KIT,33,1);s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        s.actors[0].x=x;s.actors[0].z=z;s.actors[0].yaw=yaw;s.actors[0].pitch=pitch;s.actors[1].wait=999;
        return s;
    }
    private static void tick(ArenaSystems a,int n){for(int i=0;i<n;i++)a.step(DT);}
    private static ArenaSystems.Effect released(Simulation s,int kind,long held){
        UtilityGesture g=new UtilityGesture();
        must(g.press(kind,11,330,170,1000),"pointer press");
        for(int i=0;i<4;i++)must(g.advance(.1f)<0,"holding must not auto-throw");
        must(s.arena.stock[kind]==1&&s.arena.effects.isEmpty(),"no expense or object before release");
        must(!g.release(9,1100)&&g.owns(11),"unrelated pointer may not release");
        must(g.release(11,1000+held)&&g.phase==UtilityGesture.SEND,"owner releases");
        int count=0;
        for(int i=0;i<52;i++){
            int launch=g.advance(1f/60);
            if(launch>=0){must(s.arena.throwPlayer(launch,g.committedPower),"actual arena accepts release");count++;}
        }
        must(count==1&&s.arena.stock[kind]==0&&!g.busy(),"one object, one expense, returned hand");
        return s.arena.playerEffect;
    }
    private static void gestures(){
        UtilityGesture g=new UtilityGesture();must(g.press(1,2,12,17,50),"begin");
        must(!g.press(0,7,0,0,60)&&g.owns(2)&&g.kind==1,"second finger cannot steal a held item");
        near(g.power(50),0,.001f,"initial strength");near(g.power(390),.5f,.01f,"half hold");
        g.reset();must(!g.release(2,777)&&g.advance(.08f)<0&&!g.busy(),"cancel prevents late launch");
        g.tap(0,900);int got=0;for(int i=0;i<30;i++)if(g.advance(1f/30)>=0)got++;
        must(got==1,"keyboard fallback yields one short toss");

        Simulation brief=game(7.5f,6.5f,0,0),longer=game(7.5f,6.5f,0,0);
        ArenaSystems.Effect a=released(brief,0,14),b=released(longer,0,900);
        near(a.life,b.life,.001f,"charge duration does not consume flight life");
        tick(brief.arena,60);tick(longer.arena,60);
        must(b.z-a.z>.9f&&b.y>a.y,"long hold really travels farther");
        Simulation turned=game(9.5f,9.5f,90,25),down=game(9.5f,9.5f,180,-35);
        ArenaSystems.Effect rt=released(turned,1,10),bk=released(down,1,10);
        must(rt.vx>3&&Math.abs(rt.vz)<.4&&bk.vz< -3&&Math.abs(bk.vx)<.4,"aim yaw changes travel axis");
        must(rt.vy>bk.vy+3,"aim pitch changes arc");
    }
    private static void contacts(){
        Simulation s=game(12.5f,14.5f,90,0);
        ArenaSystems.Effect a=released(s,0,400);float incident=a.vx;boolean reflected=false;
        for(int i=0;i<115;i++){
            s.arena.step(DT);
            must(a.x<15.001f-ArenaSystems.EDGE,"pod cannot enter the solid wall");
            if(a.wallBounces>0&&!reflected){
                must(a.vx<0&&-a.vx<incident*.65f&&a.contactTime>0,"visible sign reversal and loss at wall");
                reflected=true;
            }
        }
        must(reflected,"aimed throw actually reached wall");
        Simulation close=game(14.78f,14.50f,90,0);
        ArenaSystems.Effect c=released(close,1,0);
        must(c.x+ArenaSystems.EDGE<15.01f,"hand near a wall cannot spawn through it");
        tick(close.arena,13);must(c.wallBounces>0&&c.x<14.77f,"escape from near-wall throw");

        Simulation test=game(4.5f,4.5f,0,0);ArenaSystems ar=test.arena;
        ArenaSystems.Effect side=new ArenaSystems.Effect(0,0,13.50f,.53f,8.5f,ArenaSystems.EDGE,5);
        side.vx=3;ar.effects.add(side);tick(ar,25);
        must(side.wallBounces>0&&side.vx<0&&side.x<14,"low obstacle side rebounds");
        ArenaSystems.Effect top=new ArenaSystems.Effect(0,0,14.50f,2.1f,8.5f,ArenaSystems.EDGE,5);
        ar.effects.add(top);
        int hit=0;for(int i=0;i<84;i++){ar.step(DT);must(top.y>=Simulation.COVER+ArenaSystems.EDGE-.002f,"never sinks into cover");
            if(top.floorBounces>0&&hit==0){near(top.contactY,Simulation.COVER+ArenaSystems.EDGE,.002f,"bounced from cover top");hit++;}}
        must(hit==1&&top.wallBounces==0,"top is not treated as an invisible full wall");
        ArenaSystems.Effect ledge=new ArenaSystems.Effect(1,0,14.97f,Simulation.COVER+ArenaSystems.EDGE,8.5f,ArenaSystems.EDGE,5);
        ledge.grounded=true;ledge.vx=2.8f;ar.effects.add(ledge);tick(ar,70);
        must(ledge.x>15.13f&&ledge.y<Simulation.COVER-.20f,"roll off a ledge, then fall");

        ArenaSystems.Effect floor=new ArenaSystems.Effect(1,0,5.50f,1.15f,17.50f,ArenaSystems.EDGE,8);
        floor.vx=2.8f;ar.effects.add(floor);float lastUp=Float.POSITIVE_INFINITY;int impacts=0;
        for(int i=0;i<420;i++){
            int count=floor.floorBounces;ar.step(DT);
            must(floor.y>=ArenaSystems.EDGE-.002f,"no floor penetration");
            if(floor.floorBounces>count){
                must(floor.vy>0&&floor.vy<lastUp,"each excursion after impact is smaller");
                lastUp=floor.vy;impacts++;
            }
        }
        int bounceCount=floor.bounces;tick(ar,80);
        must(impacts>=2&&impacts<=4&&floor.grounded&&floor.vx==0&&floor.vz==0&&floor.bounces==bounceCount,
            "rest has no fake contact loop or endless slide");
    }
    private static void lifetimes(){
        for(int kind=0;kind<=1;kind++){
            Simulation s=game(7.5f,6.5f,0,0);ArenaSystems ar=s.arena;
            ArenaSystems.Effect e=released(s,kind,30);
            Game.EffectView snap=new Game.EffectView(e);float[] original=snap.trail.clone();
            tick(ar,36);
            must(Arrays.equals(snap.trail,original)&&e.snapshotTrail().length>snap.trail.length,"published trajectory is immutable");
            int until=0;while(ar.playerEffect==e&&until++<240)ar.step(DT);
            ArenaSystems.Effect resolved=ar.playerEffect;
            must(resolved!=null&&ar.burstSeq==1&&resolved.kind==(kind==0?ArenaSystems.WAVE:ArenaSystems.CLOUD)
              &&resolved.x==e.x&&resolved.y==e.y&&resolved.z==e.z,"resolve at final 3D position, not map pin");
            if(kind==ArenaSystems.MIST){
                tick(ar,80);
                must(ar.masks(e.x-2,1.25f,e.z,e.x+2,1.25f,e.z),"mist volume obscures the game view line");
            }
            tick(ar,1100);must(ar.playerEffect==null&&ar.effects.isEmpty()&&ar.burstSeq==1,"one visible end, then cleanup");
        }
        Simulation one=game(7.5f,6.5f,0,0),two=game(7.5f,6.5f,0,0);
        ArenaSystems.Effect a=released(one,0,270),b=released(two,0,270);
        for(int i=0;i<20;i++)one.arena.step(1f/24);tick(two.arena,100);
        near(a.x,b.x,.02f,"24/120 lateral consistency");near(a.z,b.z,.02f,"24/120 arc distance");
        near(a.y,b.y,.025f,"24/120 arc height");
    }

    /** Tiny independent triangle rasterizer at a deliberately coarse landscape resolution. */
    private static final class Raster {
        static final int W=320,H=180;static final float F=(float)(W*.5/Math.tan(Math.toRadians(38)));
        final int[] rgba=new int[W*H];final float[] depth=new float[W*H];
        Raster(){Arrays.fill(depth,Float.POSITIVE_INFINITY);}
        void draw(WorldRenderer.Mesh mesh,Game.Frame f){
            float ya=(float)Math.toRadians(f.yaw),pi=(float)Math.toRadians(f.pitch);
            float sy=(float)Math.sin(ya),cy=(float)Math.cos(ya),sp=(float)Math.sin(pi),cp=(float)Math.cos(pi);
            float[] xx=new float[3],yy=new float[3],dd=new float[3];
            for(int i=0;i<mesh.size;i+=18){
                boolean behind=false;
                for(int v=0;v<3;v++){
                    int k=i+6*v;float dx=mesh.data[k]-f.x,dy=mesh.data[k+1]-Simulation.EYE,dz=mesh.data[k+2]-f.z;
                    float fore=dx*sy+dz*cy;dd[v]=fore*cp+dy*sp;if(dd[v]<.065f){behind=true;break;}
                    xx[v]=W*.5f+(dx*cy-dz*sy)*F/dd[v];yy[v]=H*.5f-(dy*cp-fore*sp)*F/dd[v];
                }
                if(behind)continue;
                int col=0xff000000|(byteCol(mesh.data[i+3])<<16)|(byteCol(mesh.data[i+4])<<8)|byteCol(mesh.data[i+5]);
                float denom=(yy[1]-yy[2])*(xx[0]-xx[2])+(xx[2]-xx[1])*(yy[0]-yy[2]);if(Math.abs(denom)<.00001f)continue;
                int l=Math.max(0,(int)Math.floor(Math.min(xx[0],Math.min(xx[1],xx[2])))),r=Math.min(W-1,(int)Math.ceil(Math.max(xx[0],Math.max(xx[1],xx[2]))));
                int t=Math.max(0,(int)Math.floor(Math.min(yy[0],Math.min(yy[1],yy[2])))),b=Math.min(H-1,(int)Math.ceil(Math.max(yy[0],Math.max(yy[1],yy[2]))));
                for(int y=t;y<=b;y++)for(int x=l;x<=r;x++){
                    float a=((yy[1]-yy[2])*(x+.5f-xx[2])+(xx[2]-xx[1])*(y+.5f-yy[2]))/denom;
                    float q=((yy[2]-yy[0])*(x+.5f-xx[2])+(xx[0]-xx[2])*(y+.5f-yy[2]))/denom;
                    if(a<0||q<0||a+q>1)continue;
                    float d=a*dd[0]+q*dd[1]+(1-a-q)*dd[2];int j=y*W+x;
                    if(d<depth[j]){depth[j]=d;rgba[j]=col;}
                }
            }
        }
        static int byteCol(float v){return Math.max(0,Math.min(255,Math.round(v*255)));}
        int[] stats(){
            int n=0,sx=0,sy=0,l=W,r=-1;
            for(int i=0;i<rgba.length;i++)if(rgba[i]!=0){n++;sx+=i%W;sy+=i/W;l=Math.min(l,i%W);r=Math.max(r,i%W);}
            must(n>0,"no pixels from actual object geometry");return new int[]{n,sx/n,sy/n,r-l+1};
        }
        BufferedImage image(){
            BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);
            im.setRGB(0,0,W,H,rgba,0,W);return im;
        }
    }
    private static Raster image(Simulation s,ArenaSystems.Effect e,boolean bodyOnly){
        Game.Frame f=new Game.Frame(s,false);WorldRenderer.Mesh m=new WorldRenderer.Mesh(2048);
        Game.EffectView snap=f.effects[0];
        if(bodyOnly){
            ArenaSystems.Effect proxy=new ArenaSystems.Effect(e.kind,e.team,e.x,e.y,e.z,e.radius,e.maxLife);
            proxy.life=e.life;snap=new Game.EffectView(proxy);
        }
        if(e.kind<=1)UtilityWorld.pod(m,snap,f);else UtilityWorld.wave(m,snap,f,1-e.life/e.maxLife);
        Raster r=new Raster();r.draw(m,f);return r;
    }
    private static void visuals(String path) throws Exception{
        Simulation s=game(7.5f,6.5f,0,0);ArenaSystems ar=s.arena;
        ArenaSystems.Effect p=released(s,0,0);
        BufferedImage contact=new BufferedImage(4*Raster.W,2*(Raster.H+23),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=contact.createGraphics();
        int[] targets={0,22,44,77,115,153,196,239};
        int elapsed=0,firstY=-1,highY=-1,bounceY=-1,waveWidth=0;
        for(int k=0;k<targets.length;k++){
            while(elapsed<targets[k]){ar.step(DT);elapsed++;}
            ArenaSystems.Effect e=ar.playerEffect;Raster all=image(s,e,false);
            int[] stats=all.stats();int bx=(k%4)*Raster.W,by=(k/4)*(Raster.H+23);
            g.setColor(new Color(28,37,48));g.fillRect(bx,by,Raster.W,Raster.H);
            g.setColor(new Color(65,79,86));g.drawLine(bx,by+Raster.H/2,bx+Raster.W-1,by+Raster.H/2);
            g.drawImage(all.image(),bx,by,null);g.setColor(Color.WHITE);
            g.drawString(String.format(java.util.Locale.ROOT,"%.2f s  /  %s",elapsed*DT,e.kind==2?"wave":e.floorBounces>0?"rebound":"pod"),bx+5,by+Raster.H+16);
            if(e.kind<=1){
                int[] body=image(s,e,true).stats();must(body[0]>=11,"body itself visible at 320 x 180");
                if(k==0){firstY=body[2];must(body[1]>Raster.W*.60&&body[2]>Raster.H*.60,"first body projects at right-hand socket");}
                if(k==1){highY=body[2];must(firstY-highY>45,"the body visibly traverses the screen from hand");}
                if(k==2)must(stats[0]>body[0]+30,"a spatial, rendered history is visible independently of body");
                if(k==4){bounceY=body[2];must(bounceY-highY>55,"fall visibly descends after apex");}
                if(k==5)must(body[2]<bounceY-4&&p.floorBounces>0,"next sampled body rises after floor contact");
            }else{
                must(e.kind==2&&stats[0]>140,"distinct wave rather than leftover tiny pod");
                if(k==6)waveWidth=stats[3];else must(stats[3]>waveWidth*1.35,"wave visibly expands over time");
            }
        }
        g.dispose();if(path!=null)ImageIO.write(contact,"png",new File(path));
    }
    public static void main(String[] args) throws Exception{
        // A temporary test-only board makes collision expectations independent of future map art.
        // Restore the authored strings before exiting; neither source maps nor save data are written.
        String[] before=MAP.rows.clone();
        try{
            for(int z=0;z<MAP.height;z++){
                char[] row=new char[MAP.width];Arrays.fill(row,(z==0||z==MAP.height-1)?'#':'.');row[0]=row[MAP.width-1]='#';
                if(z==14)row[15]='#';if(z==8)row[14]='o';MAP.rows[z]=new String(row);
            }
            gestures();contacts();lifetimes();visuals(args.length>0?args[0]:null);
            System.out.println("PASS UtilityFlightTest: pointer ownership/cancel/one release, hold distance and aim, hand placement, wall/floor/cover/ledge contacts, settling, immutable real Game.Frame trail, timeline, end effects and 320x180 geometry raster.");
        }finally{System.arraycopy(before,0,MAP.rows,0,before.length);}
    }
}
