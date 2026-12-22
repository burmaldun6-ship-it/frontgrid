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

/** Contact proof using the app's actual art entry points. Not an Android screenshot. */
public final class RosterArtProof {
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static BufferedImage side(int slot,int skin,boolean neutral){
        BufferedImage im=blank(688,150);Canvas c=new Canvas(im);Paint p=new Paint();
        if(neutral)SideProfileArt.draw(c,p,slot,skin,0,0,688,150,false,false,true);
        else Arsenal.drawHeldPreview(c,p,slot,skin,0,0,688,150,true,false);
        c.dispose();return im;
    }
    private static BufferedImage held(int slot,float aim,int skin,boolean detail){
        int w=640,h=360;BufferedImage im=blank(w,h);Canvas c=new Canvas(im);
        float s=Math.max(.42f,Math.min(w/954f,h/502f)),a=w/s,b=h/s;
        c.save();c.scale(s,s);
        Arsenal.drawHeld(c,new Paint(),slot,skin,a*.5f+110*(1-aim),b+45+33*aim,
            Math.min(a/1040f,b/620f)*(1+.12f*aim),0,0,detail,false,false,0,0,aim);
        c.restore();c.dispose();return im;
    }
    private static void box(Graphics2D g,int x,int y,int w,int h,int color){
        g.setColor(new Color(color));g.fillRect(x,y,w,h);
    }
    private static void txt(Graphics2D g,String s,int x,int y,int size,int color){
        g.setFont(new Font("SansSerif",Font.BOLD,size));g.setColor(new Color(color));g.drawString(s,x,y);
    }
    private static Graphics2D paper(BufferedImage b,String label){
        Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        box(g,0,0,b.getWidth(),b.getHeight(),0x11202b);txt(g,label,14,23,16,0xcdeeed);
        return g;
    }
    private static void file(File directory,String name,BufferedImage im)throws Exception{
        if(!ImageIO.write(im,"png",new File(directory,name)))throw new IllegalStateException("PNG");
    }
    public static void main(String[] args)throws Exception{
        File output=new File(args[0]);File files=new File(output,"model-views");
        if(!files.isDirectory()&&!files.mkdirs())throw new IllegalStateException("folder");
        for(int start=0;start<48;start+=12){
            BufferedImage sideSheet=blank(1512,6*159+42),heldSheet=blank(1440,6*186+42);
            Graphics2D s=paper(sideSheet,"FRONTGRID 0.6.3 / ARSENAL / SKIN A AND B + MONO / HOST");
            Graphics2D h=paper(heldSheet,"FRONTGRID 0.6.3 / HELD ART ONLY, NO SCOPE HUD / HIP A, AIM B / HOST 640×360 CROPS");
            for(int j=0;j<12;j++){
                int i=start+j;Arsenal.Weapon w=Arsenal.ALL[i];String label=String.format("%02d  %s",i+1,w.name);
                String stem=String.format("%02d-%s",i+1,w.id);int x=j%2*756,y=42+j/2*159;
                int hx=j%2*720,hy=42+j/2*186;
                txt(s,label,x+9,y+15,14,0xbce8e7);txt(h,label,hx+9,hy+15,14,0xbce8e7);
                BufferedImage mono=side(i,0,true),skA=side(i,0,false),skB=side(i,1,false);
                BufferedImage hip=held(i,0,0,false),aim=held(i,1,1,true);
                file(files,stem+"-mono.png",mono);file(files,stem+"-skin-a.png",skA);file(files,stem+"-skin-b.png",skB);
                file(files,stem+"-hip.png",hip);file(files,stem+"-ads.png",aim);
                for(int k=0;k<3;k++){
                    int xx=x+7+k*248;
                    box(s,xx,y+23,240,126,0x20343f);
                    s.drawImage(k==0?mono:k==1?skA:skB,xx,y+50,240,53,null);
                }
                for(int k=0;k<2;k++){
                    int xx=hx+8+k*356;
                    box(h,xx,hy+22,346,156,0x627981);
                    // Fixed 1:1 region, selected to retain the lower held model rather than rescaling each item.
                    h.drawImage(k==0?hip:aim,xx,hy+22,xx+346,hy+178,190,204,536,360,null);
                }
            }
            s.dispose();h.dispose();
            file(output,String.format("arsenal-%02d-%02d.png",start+1,start+12),sideSheet);
            file(output,String.format("held-%02d-%02d.png",start+1,start+12),heldSheet);
        }
        System.out.println("RosterArtProof: four indexed Arsenal sheets, four indexed hip and ADS sheets, 240 individual PNG views.");
    }
}
