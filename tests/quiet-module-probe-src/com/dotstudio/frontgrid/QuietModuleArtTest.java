package com.dotstudio.frontgrid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

/** Java2D-backed Canvas covers the Android vectors at native game HUD scale. Not Android footage. */
public final class QuietModuleArtTest {
    private static final int LOW_W=400,LOW_H=210,HIGH_W=960,HIGH_H=502;
    private static final int BG=0xff26343c;
    private static final int[] STAGES={0,1,1,1,0,2,2,2,0};
    private static final float[] TIMES={0,.25f,.48f,.73f,0,.24f,.50f,.74f,0};
    private static final String[] LABELS={"OFF", "RISE", "SWEEP", "JOIN", "ON", "REACH", "AWAY", "DOWN", "OFF"};
    private static void must(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    private static BufferedImage draw(int slot,boolean detail,boolean installed,int transition,float u,boolean flash){
        int w=detail?HIGH_W:LOW_W,h=detail?HIGH_H:LOW_H;
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(BG,true));g.fillRect(0,0,w,h);g.dispose();
        float hudScale=Math.min(w/954f,h/502f),aw=w/hudScale,ah=h/hudScale;
        float modelScale=Math.min(aw/1040f,ah/620f);
        Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x73604732);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9f);p.setStrokeCap(Paint.Cap.SQUARE);
        c.save();c.scale(hudScale,hudScale);
        Arsenal.draw(c,p,slot,0,aw*.5f+110,ah+45,modelScale,0,0,detail,flash,installed,transition,u);
        c.restore();
        must(c.depth()==0&&!p.isAntiAlias()&&p.getColor()==0x73604732&&p.getStyle()==Paint.Style.STROKE
            &&p.getStrokeWidth()==9f&&p.getStrokeCap()==Paint.Cap.SQUARE,"draw restores caller's state");
        c.dispose();return im;
    }
    private static int diff(BufferedImage a,BufferedImage b){
        int n=0;for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++){
            int p=a.getRGB(x,y),q=b.getRGB(x,y);
            if(Math.abs((p&255)-(q&255))+Math.abs((p>>8&255)-(q>>8&255))+Math.abs((p>>16&255)-(q>>16&255))>34)n++;
        }
        return n;
    }
    private static boolean capsule(int k){return k==0xff39bda9||k==0xff277d78||k==0xff81eed2;}
    private static int[] capsulePixels(BufferedImage off,BufferedImage now){
        int n=0,sx=0,sy=0;
        for(int y=0;y<now.getHeight();y++)for(int x=0;x<now.getWidth();x++){
            int current=now.getRGB(x,y);
            if(capsule(current)&&current!=off.getRGB(x,y)){n++;sx+=x;sy+=y;}
        }
        return new int[]{n,sx/Math.max(1,n),sy/Math.max(1,n)};
    }
    private static void flagsAndPrefs(){
        Set<String> expected=new HashSet<>(Arrays.asList("usp","p90","ak47","m4a4","aug","ak74m","m24","svd"));
        Set<String> actual=new HashSet<>();Set<String> ids=new HashSet<>();
        for(Arsenal.Weapon w:Arsenal.ALL){
            must(ids.add(w.id),"stable keys are unique");if(w.supportsQuietModule)actual.add(w.id);
        }
        must(actual.equals(expected),"only the eight game-catalog entries may opt in");
        Context c=new Context();Settings first=new Settings(c);
        must(!first.quietModule("usp")&&!first.quietModule("m24"),"fresh default is off");
        first.setQuietModule("usp",true);
        first.setSkin(0,1);first.save();
        Settings reopened=new Settings(c);
        must(reopened.quietModule("usp")&&!reopened.quietModule("m24")&&reopened.getSkin(0)==1,"one independent game entry survives re-open");
        reopened.setQuietModule("p90",true);reopened.setQuietModule("usp",false);
        Settings after=new Settings(c);
        must(!after.quietModule("usp")&&after.quietModule("p90"),"a new toggle cannot consume another game's preference");
    }
    private static void visual(boolean detail){
        int test=Arsenal.indexOf("usp");
        BufferedImage off=draw(test,detail,false,0,0,false),on=draw(test,detail,true,0,0,false);
        int[] installed=capsulePixels(off,on);
        must(installed[0]>(detail?80:10)&&diff(off,on)>(detail?630:95),
            "mounted essential art survives preset and scaled raster: "+Arrays.toString(installed));
        int[] early=capsulePixels(off,draw(test,detail,false,1,.25f,false));
        int[] mid=capsulePixels(off,draw(test,detail,false,1,.47f,false));
        must(early[0]>9&&mid[0]>9,"rising distinct object, not simply a toggle effect: "
            +Arrays.toString(early)+" "+Arrays.toString(mid));
        must(early[2]>mid[2]+6&&mid[2]>installed[2]+5&&mid[1]<installed[1]-9,
            "capsule approaches from the lower left in sequential frames: "
            +Arrays.toString(early)+" "+Arrays.toString(mid)+" "+Arrays.toString(installed));
        BufferedImage readyRemove=draw(test,detail,true,2,.56f,false);
        int[] away=capsulePixels(off,readyRemove);
        must(away[1]<installed[1]-10&&away[2]>installed[2]+7,"removal moves left and down, not a disappearance");
        BufferedImage ordinaryFire=draw(test,detail,false,0,0,true),quietFire=draw(test,detail,true,0,0,true);
        int broad=diff(off,ordinaryFire),small=diff(on,quietFire);
        must(small>9&&broad>small*1.35,"quiet shot has a short distinct flash, not the ordinary flare: "+broad+"/"+small);
        for(String id:new String[]{"usp","p90","ak47","m4a4","aug","ak74m","m24","svd"}){
            int slot=Arsenal.indexOf(id);
            BufferedImage a=draw(slot,detail,false,0,0,false),b=draw(slot,detail,true,0,0,false);
            must(capsulePixels(a,b)[0]>(detail?80:10)&&diff(a,b)>(detail?630:95),
                "mounted silhouette is visible for "+id);
        }
        int other=Arsenal.indexOf("quartz7");
        must(diff(draw(other,detail,false,0,0,false),draw(other,detail,true,1,.46f,false))==0,
            "an unsupported kit must ignore malformed art state");
        System.out.printf("QuietModuleArtTest %s: capsule %d pixels, first/next/mounted centre (%d,%d), (%d,%d), (%d,%d); ordinary/quiet flare %d/%d pixels.%n",
            detail?"Ultra-mode 960x502":"Minimum-mode 400x210",installed[0],early[1],early[2],mid[1],mid[2],installed[1],installed[2],broad,small);
    }
    private static void armoryFits(){
        int seen=0;
        for(int[] size:new int[][]{{210,96},{358,158}}){
            int w=size[0],h=size[1];
            for(int i=0;i<Arsenal.ALL.length;i++)if(Arsenal.ALL[i].supportsQuietModule){
                BufferedImage on=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                BufferedImage off=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
                float scale=Arsenal.previewScale(w,h,true);
                Canvas a=new Canvas(on),b=new Canvas(off);
                Arsenal.draw(a,new Paint(),i,0,w*.5f,h*.96f,scale,0,0,false,false,true,0,0);
                Arsenal.draw(b,new Paint(),i,0,w*.5f,h*.96f,scale,0,0,false,false,false,0,0);
                a.dispose();b.dispose();
                int top=h;
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    if((on.getRGB(x,y)>>>24)>90)top=Math.min(top,y);
                }
                must(top>=3&&top<h/2&&capsulePixels(off,on)[0]>=6,
                    "armory can display all of the mounted capsule, slot "+i+": top="+top);
                seen++;
            }
        }
        must(seen==16,"8 compatible previews at each of two panel sizes");
        System.out.println("QuietModuleArtTest: mounted armory preview fits in all 16 small/default panel samples.");
    }
    private static void sheet(String path)throws Exception{
        int[] tests={Arsenal.indexOf("usp"),Arsenal.indexOf("m24")};
        int w=172,h=154,band=h+21;
        BufferedImage im=new BufferedImage(w*TIMES.length,band*tests.length+34,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();
        g.setColor(new Color(0x101b23));g.fillRect(0,0,im.getWidth(),im.getHeight());
        g.setColor(new Color(0xcde9e4));g.setFont(new Font("Monospaced",Font.BOLD,16));
        g.drawString("FRONTGRID 0.5.0 / QUIET MODULE / HOST VECTOR PROBE, NOT ANDROID CAPTURE",12,23);
        for(int i=0;i<tests.length;i++)for(int j=0;j<TIMES.length;j++){
            boolean detail=i==1;BufferedImage frame=draw(tests[i],detail,j>=4&&j<=7,STAGES[j],TIMES[j],false);
            int y=i*band+34,x=j*w;
            int top=frame.getHeight(),end=frame.getWidth();
            g.drawImage(frame,x+1,y,x+w-2,y+h,Math.round(end*.465f),Math.round(top*.45f),Math.round(end*.742f),top,null);
            g.setColor(new Color(0x95b8b8));g.setFont(new Font("Monospaced",Font.BOLD,11));
            g.drawString((detail?"ULTRA":"MIN")+" / "+LABELS[j],x+4,y+h+15);
        }
        g.dispose();ImageIO.write(im,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0)sheet(args[0]);flagsAndPrefs();visual(false);visual(true);armoryFits();
    }
}
