package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Java2D-backed vectors, live gameplay aim and production held-model drawing; not an Android recording. */
public final class RifleOpticProbe {
    private static final float FOV=76;
    private static void must(boolean pass,String label){if(!pass)throw new AssertionError(label);}
    private static final class State{
        final String label,id;
        final float amount,focus,zoom,tx,ty,rel;
        final boolean precision,aperture;
        State(String label,String id,Simulation s,boolean aim){
            this.label=label;this.id=id;precision=s.gun.precision;focus=s.aimBlend();
            rel=s.magTime>0?Simulation.clamp(1f-s.magTime/s.gun.reload,.003f,.997f):0;
            aperture=RifleOpticArt.supports(Arsenal.ALL[Arsenal.indexOf(id)]);
            amount=RifleOpticArt.amount(aperture,focus,rel);zoom=AimTuning.zoom(focus);
            ty=s.aimCone(aim);tx=ty+AimTuning.maxFan(s.gun,aim);
        }
    }
    private static State[] samples(){
        String id="contour4";
        Simulation s=AimMovementProbe.fixture(id,117);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        State hip=new State("CONTOUR / HIP",id,s,false);
        for(int i=0;i<3;i++)AimBurstTest.frame(s,0,0,true,false,false);
        State entry=new State("CONTOUR / SMOOTH ENTRY",id,s,true);
        for(int i=0;i<32;i++)AimBurstTest.frame(s,0,0,true,false,false);
        State aimed=new State("CONTOUR / AIM",id,s,true);
        for(int i=0;i<10;i++)AimBurstTest.frame(s,0,1,true,false,false);
        State moving=new State("CONTOUR / MOVING IN SIGHT",id,s,true);
        AimBurstTest.frame(s,0,1,true,false,true);
        State fired=new State("CONTOUR / MOVING AND FIRED",id,s,true);
        for(int i=0;i<168;i++)AimBurstTest.frame(s,0,0,true,false,false);
        State recovery=new State("CONTOUR / RECOVERED",id,s,true);
        for(int i=0;i<3;i++)AimBurstTest.frame(s,0,0,false,false,false);
        State exit=new State("CONTOUR / SMOOTH EXIT",id,s,false);
        for(int i=0;i<34;i++)AimBurstTest.frame(s,0,0,false,false,false);
        State back=new State("CONTOUR / HIP AGAIN",id,s,false);
        Simulation m=AimMovementProbe.fixture("m4a4",83);AimBurstTest.settle(m,true);
        State other=new State("M4A4 / AIM", "m4a4",m,true);
        Simulation a=AimMovementProbe.fixture("ak47",19);AimBurstTest.settle(a,true);
        State ak=new State("AK47 / AIM","ak47",a,true);
        Simulation n=AimMovementProbe.fixture("p90",83);AimBurstTest.settle(n,true);
        State smg=new State("P90 / AIM, NO RIFLE OPTIC","p90",n,true);
        Simulation z=AimMovementProbe.fixture("m24",83);AimBurstTest.settle(z,true);
        State sniper=new State("M24 / EXISTING SNIPER SCOPE","m24",z,true);
        return new State[]{hip,entry,aimed,moving,fired,recovery,exit,back,other,ak,smg,sniper};
    }
    private static float scale(int w,int h){return Math.max(.42f,Math.min(w/954f,h/502f));}
    private static BufferedImage draw(State a,int w,int h,int rgb,BufferedImage backdrop,boolean marks,boolean model){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(rgb));g.fillRect(0,0,w,h);
        if(backdrop!=null){
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double m=Math.max(w/(double)backdrop.getWidth(),h/(double)backdrop.getHeight());
            int ww=(int)Math.round(backdrop.getWidth()*m),hh=(int)Math.round(backdrop.getHeight()*m);
            g.drawImage(backdrop,(w-ww)/2,(h-hh)/2,ww,hh,null);
        }
        g.dispose();
        float k=scale(w,h),gw=w/k,gh=h/k;
        Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        c.save();c.scale(k,k);
        float sniper=ScopeArt.amount(a.precision,a.focus);
        if(model&&sniper<.994f){
            Arsenal.drawHeld(c,p,Arsenal.indexOf(a.id),0,gw*.5f+110*(1-a.focus),
                gh+45+33*a.focus+gh*.51f*sniper+6f*a.amount,
                Math.min(gw/1040f,gh/620f)*(1+.12f*a.focus),0,a.rel,
                w>=800,false,false,0,0,a.focus);
        }
        if(sniper>.002f)new ScopeArt().draw(c,gw,gh,FOV,a.zoom,a.focus,a.tx,a.ty,sniper);
        new RifleOpticArt().draw(c,gw,gh,a.amount,a.focus);
        if(marks)ReticleArt.draw(c,p,gw*.5f,gh*.5f,gw,gh,FOV,a.zoom,a.focus,a.precision,a.tx,a.ty,false,a.amount);
        c.restore();must(c.depth()==0,"no clipping or transform leaks into the match HUD");c.dispose();
        return im;
    }
    private static int light(int pixel){return (((pixel>>>16)&255)*3+((pixel>>>8)&255)*6+(pixel&255))/10;}
    private static int gap(BufferedImage im,int x,int y,int expected){
        for(int d=Math.max(2,expected-3);d<=expected+4;d++){
            int max=0,min=255;
            for(int j=-1;j<=1;j++)max=Math.max(max,light(im.getRGB(x+d,y+j)));
            for(int j=-3;j<=3;j++)min=Math.min(min,light(im.getRGB(x+d,y+j)));
            if(max>108&&max>min+37)return d;
        }
        return -1;
    }
    private static void check(State[] s,int w,int h,int rgb){
        int original=0xff000000|rgb,x=w/2,y=h/2;float k=scale(w,h);
        BufferedImage open=draw(s[2],w,h,rgb,null,false,false),
            in=draw(s[1],w,h,rgb,null,false,false),out=draw(s[6],w,h,rgb,null,false,false);
        int changed=0,partial=0,swept=0;
        for(int yy=0;yy<h;yy++)for(int xx=0;xx<w;xx++){
            int p=open.getRGB(xx,yy);
            if(p!=original){
                must(Math.abs(xx-x)<Math.round(75*k)+2&&yy>y-Math.round(50*k)-2&&yy<y+Math.round(93*k)+2,
                    "no changed pixels outside the compact viewport prop");
                changed++;
                if(in.getRGB(xx,yy)!=p)partial++;
                if(out.getRGB(xx,yy)!=p)swept++;
            }
        }
        must(changed>600&&partial>changed*.70&&swept>changed*.70,"compact form and visibly easing intro/outro");
        for(int dy=-14;dy<=14;dy++)for(int dx=-20;dx<=20;dx++)
            must(open.getRGB(x+dx,y+dy)==original,"the underlying arena stays transparent inside the aperture");
        for(State state:new State[]{s[0],s[7],s[10]}){
            BufferedImage im=draw(state,w,h,rgb,null,false,false);
            must(im.getRGB(x,y-Math.round(45*k))==original&&im.getRGB(5,5)==original,
                "no rifle element on hip, restored hip or P90");
        }
        int[] gaps=new int[4];int i=0;
        for(State state:new State[]{s[2],s[3],s[4],s[5]}){
            BufferedImage img=draw(state,w,h,rgb,null,true,false);
            int want=Math.round(ReticleArt.gap(AimTuning.focal(w/k,FOV,state.zoom),state.tx,state.focus,false)*k);
            gaps[i]=gap(img,x,y,want);
            must(gaps[i]>=0&&Math.abs(gaps[i]-want)<=3,"amber live mark matches the current game envelope: "+gaps[i]+", expected "+want+" "+w+" "+state.label);
            i++;
        }
        must(gaps[1]>gaps[0]+5&&gaps[2]>gaps[1]+2&&gaps[3]==gaps[0],"rifle indicators follow movement, real shot and recovery");
        System.out.printf("%dx%d background %#06x: %d optic px, right mark still/move/fired/rest %d/%d/%d/%d px.%n",
            w,h,rgb,changed,gaps[0],gaps[1],gaps[2],gaps[3]);
    }
    private static void sheet(String path,State[] states,BufferedImage light,BufferedImage dark)throws Exception{
        BufferedImage im=new BufferedImage(3*448,4*228+38,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(0x101e28));g.fillRect(0,0,im.getWidth(),im.getHeight());
        g.setColor(new Color(0xeffbf6));g.setFont(new Font("Monospaced",Font.BOLD,16));
        g.drawString("FRONTGRID 0.6.3 / OPEN RIFLE OPTIC / MESA WORLD + NATIVE DRAWING CODE (HOST, NOT ANDROID)",14,25);
        for(int i=0;i<states.length;i++){
            int sx=i%3*448,sy=i/3*228+38;BufferedImage scene=i==9||i==11?dark:light;
            BufferedImage f=draw(states[i],1024,462,i==9||i==11?0x273b42:0xb8bec3,scene,true,true);
            g.drawImage(f,sx+3,sy+1,442,200,null);
            g.setColor(new Color(0xafd6cf));g.setFont(new Font("Monospaced",Font.BOLD,13));
            g.drawString(states[i].label,sx+7,sy+218);
        }
        g.dispose();ImageIO.write(im,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        int supported=0;
        for(Arsenal.Weapon w:Arsenal.ALL){
            boolean match=RifleOpticArt.supports(w);
            if(match)supported++;
            must(match==(w.group==Arsenal.RIFLE||w.id.equals("contour4")),"available for exact rifle group at "+w.id);
        }
        must(supported==13,"twelve rifle entries and the original Contour carbine");
        State[] s=samples();
        must(s[0].amount==0&&s[1].amount>.05f&&s[1].amount<.95f&&s[2].amount==1&&s[7].amount==0&&s[10].amount==0&&s[11].amount==0,
            "original ADS easing, correct compatibility, no sniper scope interference");
        must(s[0].zoom>s[1].zoom&&s[1].zoom>s[2].zoom&&s[2].zoom==s[3].zoom&&s[6].zoom>s[2].zoom,
            "optic sourced from the existing focus, cannot change FOV");
        must(RifleOpticArt.amount(true,1,.5f)<.05f,"viewfinder dips away during existing reload animation");
        if(args.length>0)sheet(args[0],s,args.length>1?ImageIO.read(new File(args[1])):null,args.length>2?ImageIO.read(new File(args[2])):null);
        for(int rgb:new int[]{0xc1ced0,0x354854}){check(s,640,360,rgb);check(s,1024,462,rgb);}
        System.out.println("PASS RifleOpticProbe: 13 eligible entries, no dark periphery, transparent glass, existing ADS and live aim, light/dark and two viewport sizes.");
    }
}
