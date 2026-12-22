package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;
import javax.imageio.ImageIO;

// Host replay, not an Android recording. Exact production entrypoints; anchors mirror GameHud.
// The raw focus images omit the separate scope overlay to leave the underlying drawing reviewable.
public final class StudioArtMatrix {
    private static final int[][] SIZES={{640,360},{1024,462},{1280,536}};
    private static final String[] POSE={"hip","focus","aim"};
    private static final float[] FOCUS={0,.58f,1f};
    private static final int ALPHA=132;
    private static int writes;
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static Paint ink(){return new Paint(Paint.ANTI_ALIAS_FLAG);}
    private static void save(BufferedImage b,Path p)throws Exception{
        must(ImageIO.write(b,"png",p.toFile()),"PNG writer");writes++;
    }
    private static BufferedImage card(int i,int skin,int w,int h){
        BufferedImage im=blank(w,h);Canvas c=new Canvas(im);
        Arsenal.drawHeldPreview(c,ink(),i,skin,0,0,w,h,true,false);
        must(c.depth()==0,"card leaked its Canvas");c.dispose();return im;
    }
    private static BufferedImage prop(int i,int skin,int w,int h,float aim,boolean composed){
        BufferedImage im=blank(w,h);
        if(composed){
            Graphics2D g=im.createGraphics();g.setPaint(new GradientPaint(0,h/3,new Color(0x77989c),0,h,new Color(0xa7886e)));
            g.fillRect(0,0,w,h);g.dispose();
        }
        Canvas c=new Canvas(im);
        Paint p=ink();
        float s=Math.max(.42f,Math.min(w/954f,h/502f)),a=w/s,b=h/s;
        Arsenal.Weapon gun=Arsenal.ALL[i];boolean precision=gun.group==Arsenal.PRECISION;
        float optic=composed?ScopeArt.amount(precision,aim):0;
        float reflex=RifleOpticArt.amount(RifleOpticArt.supports(gun),aim,0);
        float zoom=AimTuning.zoom(aim);
        c.save();c.scale(s,s);
        if(optic<.994f)Arsenal.drawHeld(c,p,i,skin,a*.5f+110*(1-aim),PropHudPose.y(b,aim,optic,reflex)-RifleOpticArt.mountLift(a,b,reflex,aim,i,false),
            Math.min(a/1040f,b/620f)*(1+.12f*aim),0,0,true,false,false,0,0,aim);
        if(composed){
            if(optic>.002f)new ScopeArt().draw(c,a,b,76,zoom,aim,.65f,.57f,optic);
            if(reflex>.002f)new RifleOpticArt().drawMounted(c,a,b,reflex,aim,i,false,0,0,0,false);
            ReticleArt.draw(c,ink(),a*.5f,b*.5f,a,b,76,zoom,aim,precision,.65f,.57f,false,reflex);
        }
        c.restore();
        must(c.depth()==0,"prop leaked its Canvas");c.dispose();return im;
    }
    private static String q(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    private static String metrics(BufferedImage im,int i,int skin,String frame,boolean profile){
        int w=im.getWidth(),h=im.getHeight(),l=w,t=h,r=-1,b=-1,count=0,center=0;
        int[] pixels=im.getRGB(0,0,w,h,null,0,w);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((pixels[y*w+x]>>>24)>ALPHA){
            l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x);b=Math.max(b,y);count++;
            if(Math.abs(x-w/2)<=8&&Math.abs(y-h/2)<=8)center++;
        }
        String id=Arsenal.ALL[i].id;
        must(count>=w*h*(profile?.012f:.005f),"nearly blank "+id+" "+frame);
        must(l>1&&t>1&&r<w-2&&(!profile||b<h-2),"unexpected viewport clipping "+id+" "+frame);
        if(!profile)must(center==0,"prop overlaps center "+id+" "+frame+" ("+center+")");
        return String.format(Locale.ROOT,"%d,%s,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d",
            i,id,skin,frame,w,h,l,t,r+1,b+1,count,center);
    }
    public static void main(String[] args)throws Exception{
        must(args.length==1,"Expected output folder");
        Path root=Files.createDirectories(Path.of(args[0]));
        ArrayList<String> csv=new ArrayList<>(),roster=new ArrayList<>();
        csv.add("slot,id,skin,frame,w,h,left,top,right,bottom,solid_pixels,center_pixels");
        roster.add("slot,id,name,group,skin0,skin1");
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon gun=Arsenal.ALL[i];
            roster.add(i+","+q(gun.id)+","+q(gun.name)+","+gun.group+","+q(gun.skins[0].name)+","+q(gun.skins[1].name));
            Path d=Files.createDirectories(root.resolve(String.format(Locale.ROOT,"%02d-%s",i,gun.id)));
            for(int j=0;j<2;j++){
                BufferedImage side=card(i,j,688,149),compact=card(i,j,210,100);
                csv.add(metrics(side,i,j,"profile",true));csv.add(metrics(compact,i,j,"compact",true));
                save(side,d.resolve("profile-"+j+".png"));save(compact,d.resolve("compact-"+j+".png"));
                for(int[] dims:SIZES)for(int pose=0;pose<POSE.length;pose++){
                    String label=POSE[pose]+"-"+dims[0];
                    BufferedImage body=prop(i,j,dims[0],dims[1],FOCUS[pose],false);
                    csv.add(metrics(body,i,j,label,false));save(body,d.resolve(label+"-"+j+".png"));
                }
                save(prop(i,j,1024,462,1,true),d.resolve("composed-aim-1024-"+j+".png"));
            }
            System.out.printf(Locale.ROOT,"PASS %02d %s / both finishes and all canvas ratios%n",i+1,gun.name);
        }
        Files.write(root.resolve("metrics.csv"),csv,StandardCharsets.UTF_8);
        Files.write(root.resolve("roster.csv"),roster,StandardCharsets.UTF_8);
        System.out.printf("PASS: %d files, 48 models, 2 finishes, wide/compact profiles, hip / focus / raw ADS at 640x360, 1024x462, 1280x536 and composed full ADS at 1024x462. Host production Canvas replay.%n",writes);
    }
}
