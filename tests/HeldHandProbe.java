package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Raster and transform audit for the actual held art. Independent of a device. */
public final class HeldHandProbe {
    private static void must(boolean pass,String s){if(!pass)throw new AssertionError(s);}
    private static void near(float v,float w,float e,String s){must(Math.abs(v-w)<e,s+": "+v+" vs "+w);}
    private static final class Trace extends Canvas{
        final List<Float> turns=new ArrayList<>(),scales=new ArrayList<>(),positions=new ArrayList<>();
        boolean drawn;
        Trace(BufferedImage im){super(im);}
        @Override public void rotate(float angle){turns.add(angle);super.rotate(angle);}
        @Override public void scale(float x,float y){if(!drawn)scales.add(x);super.scale(x,y);}
        @Override public void drawPath(android.graphics.Path path,Paint paint){drawn=true;super.drawPath(path,paint);}
        @Override public void translate(float x,float y){positions.add(x);super.translate(x,y);}
    }
    private static final class Sample{
        final BufferedImage im;final Trace c;
        Sample(BufferedImage im,Trace c){this.im=im;this.c=c;}
    }
    private static Sample draw(String id,int skin,boolean left,float focus,float kick,float reload,int module,boolean detail,int w,int h){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Trace c=new Trace(im);Paint p=new Paint();
        float k=Math.max(.42f,Math.min(w/954f,h/502f)),gw=w/k,gh=h/k;
        c.save();c.scale(k,k);
        Arsenal.drawHeld(c,p,Arsenal.indexOf(id),skin,gw*.5f+(left?-110:110)*(1-focus),gh+45+33*focus,
            Math.min(gw/1040f,gh/620f)*(1+.12f*focus),kick,reload,detail,false,module==QuietModuleState.REMOVE,
            module,.47f,focus,left);
        c.restore();must(c.depth()==0,"no mirror escapes held model stage");c.dispose();
        return new Sample(im,c);
    }
    private static double mirror(BufferedImage l,BufferedImage r){
        int all=0,diff=0,w=l.getWidth(),h=l.getHeight();
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int a=l.getRGB(x,y),b=r.getRGB(w-1-x,y);
            boolean ma=(a>>>24)>130,mb=(b>>>24)>130;
            if(ma||mb){all++;if(ma!=mb)diff++;}
        }
        must(all>200,"weapon/hand art not blank");return diff/(double)all;
    }
    private static void verify(int w,int h,boolean detail){
        for(String id:new String[]{"contour4","m4a4","m24","p90","quartz7","duo-deserteagle"})
            for(int skin=0;skin<2;skin++)for(int mode=0;mode<5;mode++){
                float focus=mode==1?1f:mode==2?.62f:0;
                float reload=mode==2?.52f:0;
                int module=mode==3?QuietModuleState.ADD:mode==4?QuietModuleState.REMOVE:0;
                Sample l=draw(id,skin,true,focus,0,reload,module,detail,w,h),r=draw(id,skin,false,focus,0,reload,module,detail,w,h);
                must(mirror(l.im,r.im)<.11,"mirror silhouette across center "+id+" mode "+mode);
                near(l.c.positions.get(0)+r.c.positions.get(0),w/Math.max(.42f,Math.min(w/954f,h/502f)),.002f,"opposite anchors");
                must(l.c.scales.contains(-1f)&&!r.c.scales.contains(-1f),"prop-only mirror");
            }
        Sample l=draw("m4a4",0,true,1,.71f,0,0,detail,w,h),r=draw("m4a4",0,false,1,.71f,0,0,detail,w,h);
        near(l.c.turns.get(0),r.c.turns.get(0),.00001f,"same recoil rotation direction before mirror");
        near(l.c.positions.get(1),r.c.positions.get(1),.00001f,"same screen recoil translation");
        must(Math.abs(l.c.turns.get(0))>.5f,"not just zero recoil");
    }
    private static void sheet(String path)throws Exception{
        BufferedImage im=new BufferedImage(1266,490,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(0x10212a));g.fillRect(0,0,1266,490);
        g.setColor(new Color(0xe4f6ed));g.setFont(new Font("Monospaced",Font.BOLD,18));
        g.drawString("FRONTGRID 0.7.0 / BOTH HANDS / PRODUCTION HELD CANVAS VECTORS",15,26);
        for(int j=0;j<2;j++)for(int i=0;i<4;i++){
            int x=i*315,y=44+j*220;
            g.setColor(new Color(0x1e3341));g.fillRect(x+4,y,309,194);
            Sample s=draw("m4a4",i%2,j!=0,i==1?1f:0,0,i==2?.50f:0,i==3?QuietModuleState.ADD:0,true,1024,462);
            g.drawImage(s.im,x+7,y,x+308,y+192,170,28,854,462,null);
            g.setColor(new Color(0x9bd6c9));g.setFont(new Font("Monospaced",Font.BOLD,13));
            g.drawString((j==1?"LEFT":"RIGHT")+" / "+new String[]{"HIP","AIM","RELOAD","QUIET MODULE"}[i],x+13,y+212);
        }
        g.dispose();ImageIO.write(im,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        Context c=new Context();Settings first=new Settings(c);must(!first.leftWeaponHand,"default right");
        first.leftWeaponHand=true;first.save();Settings reopened=new Settings(c);
        must(reopened.leftWeaponHand,"left restored from actual settings API");reopened.leftWeaponHand=false;reopened.save();
        must(!new Settings(c).leftWeaponHand,"right restored again");
        verify(640,360,false);verify(1024,462,true);
        if(args.length>0)sheet(args[0]);
        System.out.println("PASS HeldHandProbe: persisted both ways, mirrored two skins in idle/ADS/reload/add/remove, same screen recoil, and balanced Canvas state.");
    }
}
