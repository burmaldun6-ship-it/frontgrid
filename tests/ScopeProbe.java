package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Renders the scope on desktop with the exact production drawing calls and live M24 aim values. */
public final class ScopeProbe {
    private static final float FOV=76;
    private static void must(boolean pass,String label){if(!pass)throw new AssertionError(label);}
    private static final class State{
        final String label;
        final boolean precision,hit;
        final float amount,focus,zoom,tx,ty;
        State(String label,Simulation s,boolean aim){
            this.label=label;precision=s.gun.precision;hit=false;focus=s.aimBlend();
            amount=ScopeArt.amount(precision,focus);zoom=AimTuning.zoom(focus);
            ty=s.aimCone(aim);tx=ty+AimTuning.maxFan(s.gun,aim);
        }
    }
    private static State[] samples(){
        Simulation s=AimMovementProbe.fixture("m24",83);
        s.phase=Simulation.ACTIVE;s.clock=Simulation.ROUND_SECONDS;
        List<State> out=new ArrayList<>();
        out.add(new State("M24 / HIP",s,false));
        for(int i=0;i<3;i++)AimBurstTest.frame(s,0,0,true,false,false);
        out.add(new State("M24 / SMOOTH ENTRY",s,true));
        for(int i=0;i<30;i++)AimBurstTest.frame(s,0,0,true,false,false);
        out.add(new State("M24 / SCOPED",s,true));
        for(int i=0;i<10;i++)AimBurstTest.frame(s,0,1,true,false,false);
        out.add(new State("M24 / MOVING IN SCOPE",s,true));
        AimBurstTest.frame(s,0,1,true,false,true);
        out.add(new State("M24 / FIRED WHILE MOVING",s,true));
        for(int i=0;i<170;i++)AimBurstTest.frame(s,0,0,true,false,false);
        out.add(new State("M24 / SCOPED RECOVERY",s,true));
        for(int i=0;i<3;i++)AimBurstTest.frame(s,0,0,false,false,false);
        out.add(new State("M24 / SMOOTH EXIT",s,false));
        for(int i=0;i<30;i++)AimBurstTest.frame(s,0,0,false,false,false);
        out.add(new State("M24 / HIP AGAIN",s,false));
        Simulation non=AimMovementProbe.fixture("contour4",83);AimBurstTest.settle(non,true);
        out.add(new State("CONTOUR / ADS, NO SCOPE",non,true));
        return out.toArray(new State[0]);
    }
    private static float scale(int w,int h){return Math.max(.42f,Math.min(w/954f,h/502f));}
    private static BufferedImage draw(State a,int w,int h,int rgb,BufferedImage backdrop,boolean marks){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(rgb));g.fillRect(0,0,w,h);
        if(backdrop!=null){
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // Crop to aspect; never stretch the scene. The native camera proves actual FOV.
            double m=Math.max(w/(double)backdrop.getWidth(),h/(double)backdrop.getHeight());
            int ww=(int)Math.round(backdrop.getWidth()*m),hh=(int)Math.round(backdrop.getHeight()*m);
            g.drawImage(backdrop,(w-ww)/2,(h-hh)/2,ww,hh,null);
        }
        g.dispose();
        float k=scale(w,h),gw=w/k,gh=h/k;
        Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        c.save();c.scale(k,k);
        new ScopeArt().draw(c,gw,gh,FOV,a.zoom,a.focus,a.tx,a.ty,a.amount);
        if(marks)ReticleArt.draw(c,p,gw*.5f,gh*.5f,gw,gh,FOV,a.zoom,a.focus,a.precision,a.tx,a.ty,a.hit);
        c.restore();must(c.depth()==0,"scope does not clip or transform later HUD layers"); c.dispose();
        return im;
    }
    private static int light(int pixel){return (((pixel>>>16)&255)*3+((pixel>>>8)&255)*6+(pixel&255))/10;}
    private static int gap(BufferedImage im,int x,int y,int expected){
        int bg=light(im.getRGB(x,y+9));
        for(int d=Math.max(2,expected-3);d<=expected+4;d++){
            int white=0,shadow=255;
            for(int j=-1;j<=1;j++)white=Math.max(white,light(im.getRGB(x+d,y+j)));
            for(int j=-3;j<=3;j++)shadow=Math.min(shadow,light(im.getRGB(x+d,y+j)));
            if(white>Math.max(108,bg-48)&&white>shadow+37)return d;
        }
        return -1;
    }
    private static void check(State[] a,int w,int h,int rgb){
        int original=0xff000000|rgb,background=light(original),x=w/2,y=h/2;
        float k=scale(w,h),r=ScopeArt.radius(w/k,h/k,1)*k;
        BufferedImage cold=draw(a[0],w,h,rgb,null,false),
            in=draw(a[1],w,h,rgb,null,false),open=draw(a[2],w,h,rgb,null,false),
            out=draw(a[6],w,h,rgb,null,false),other=draw(a[8],w,h,rgb,null,false);
        must(cold.getRGB(5,5)==original&&other.getRGB(5,5)==original,"no housing outside sniper scope");
        for(int d=0;d<(int)(r*.70);d+=3)
            must(open.getRGB(x+d,y+d/2)==original,"lens center doesn't dirty, darken, clip or resample the world");
        int rim=light(open.getRGB(x+Math.round(r)+5,y));
        int far=light(open.getRGB(4,4));
        int midIn=light(in.getRGB(4,4)),midOut=light(out.getRGB(4,4));
        must(rim<background*.59&&far<background*.55&&far>0,"visible frame and dark but non-opaque periphery");
        must(midIn>far+4&&midIn<background-3&&midOut>far+4&&midOut<background-3,"smooth intermediate housing visibility in both directions");
        int[] gaps=new int[4];
        int i=0;
        for(int index:new int[]{2,3,4,5}){
            State s=a[index];BufferedImage im=draw(s,w,h,rgb,null,true);
            int want=Math.round(ReticleArt.gap(AimTuning.focal(w/k,FOV,s.zoom),s.tx,s.focus,true)*k);
            gaps[i]=gap(im,x,y,want);
            must(gaps[i]>=0&&Math.abs(gaps[i]-want)<=3,"scope reticle matches live M24 right gap: "+gaps[i]+" wanted "+want+" at "+w+" "+s.label);
            i++;
        }
        must(gaps[1]>gaps[0]+8&&gaps[2]>gaps[1]+4&&gaps[3]==gaps[0],"scope markers follow move, shot and recovery");
        System.out.printf("%dx%d  background %#06x: lens R %.1f px, still/move/fired/rest %d/%d/%d/%d px, edge luma %d/255.%n",
            w,h,rgb,r,gaps[0],gaps[1],gaps[2],gaps[3],far);
    }
    private static void sheet(String path,State[] states,BufferedImage light,BufferedImage dark)throws Exception{
        BufferedImage im=new BufferedImage(3*448,3*235+40,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(0x101e28));g.fillRect(0,0,im.getWidth(),im.getHeight());
        g.setColor(new Color(0xeffbf6));g.setFont(new Font("Monospaced",Font.BOLD,18));
        g.drawString("FRONTGRID 0.6.2 / M24 SCOPE / MESA WORLD + PRODUCTION VECTORS (HOST, NOT ANDROID)",14,27);
        for(int i=0;i<states.length;i++){
            int sx=i%3*448,sy=i/3*235+40;BufferedImage scene=i%3==1?dark:light;
            BufferedImage f=draw(states[i],1024,462,i%3==1?0x273b42:0xb8bec3,scene,true);
            g.drawImage(f,sx+3,sy+1,442,200,null);
            g.setColor(new Color(0xafd6cf));g.setFont(new Font("Monospaced",Font.BOLD,13));
            g.drawString(states[i].label,sx+7,sy+220);
        }
        g.dispose();ImageIO.write(im,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        State[] s=samples();
        must(s[0].amount==0&&s[1].amount>.1f&&s[1].amount<.9f&&s[2].amount==1&&s[7].amount==0&&s[8].amount==0,"scope tied to shared ADS blend and precision category");
        must(s[0].zoom>s[1].zoom&&s[1].zoom>s[2].zoom&&s[2].zoom==s[3].zoom&&s[6].zoom>s[2].zoom,
            "state leaves the existing animated FOV intact");
        if(args.length>0)sheet(args[0],s,args.length>1?ImageIO.read(new File(args[1])):null,args.length>2?ImageIO.read(new File(args[2])):null);
        for(int rgb:new int[]{0xc1ced0,0x354854}){
            check(s,640,360,rgb);check(s,1024,462,rgb);
        }
        System.out.println("PASS ScopeProbe: exact M24 scope vectors, transparent circular aperture, unchanged live reticle, HUD-safe composition and gradual enter/exit.");
    }
}
