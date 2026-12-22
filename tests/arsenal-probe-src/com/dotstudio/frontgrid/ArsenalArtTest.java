package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Renders production Arsenal.draw via a Java2D-backed Canvas. All silhouette comparisons discard
 * RGB and normalize size and location; all 16 finish/eight effect samples use identical inks. */
public final class ArsenalArtTest {
    private static final int W=360,H=365,AX=180,AY=332,N=86;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static BufferedImage model(int w,int skin,float kick,boolean detail,boolean flash){
        BufferedImage im=blank(W,H);Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x73604732);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9f);p.setStrokeCap(Paint.Cap.SQUARE);
        Arsenal.draw(c,p,w,skin,AX,AY,1f,kick,0,detail,flash);
        must(c.depth()==0&&!p.isAntiAlias()&&p.getColor()==0x73604732&&p.getStyle()==Paint.Style.STROKE
            &&p.getStrokeWidth()==9f&&p.getStrokeCap()==Paint.Cap.SQUARE,"draw restores caller state");
        c.dispose();return im;
    }
    private static boolean ink(int v){return (v>>>24)>=128;}
    private static boolean[] normalized(BufferedImage im,int end){
        int l=im.getWidth(),r=-1,t=end,b=-1;
        for(int y=0;y<end;y++)for(int x=0;x<im.getWidth();x++)if(ink(im.getRGB(x,y))){
            l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
        must(r-l>5&&b-t>5,"visible shape");
        boolean[] out=new boolean[N*N];
        for(int y=0;y<N;y++)for(int x=0;x<N;x++){
            int u=l+Math.min(r-l,(int)((x+.5)*(r-l+1)/N));
            int v=t+Math.min(b-t,(int)((y+.5)*(b-t+1)/N));out[y*N+x]=ink(im.getRGB(u,v));}
        return out;
    }
    private static double delta(boolean[] a,boolean[] b){
        int changed=0,either=0;for(int i=0;i<a.length;i++){if(a[i]!=b[i])changed++;if(a[i]||b[i])either++;}
        return changed/(double)Math.max(1,either);
    }
    private static double pixelDelta(BufferedImage a,BufferedImage b,boolean mask){
        int diff=0,total=0;
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++){
            int p=a.getRGB(x,y),q=b.getRGB(x,y);boolean l=ink(p),r=ink(q);
            if(l||r){total++;
                if(l!=r||(!mask&&Math.abs((p&255)-(q&255))+Math.abs((p>>8&255)-(q>>8&255))
                        +Math.abs((p>>16&255)-(q>>16&255))>32))diff++;}}
        return diff/(double)Math.max(1,total);
    }
    private static final Constructor<Arsenal.Skin> construct;
    private static final Method surface,flare;
    static{
        try{
            construct=Arsenal.Skin.class.getDeclaredConstructor(String.class,int.class,int.class,int.class);construct.setAccessible(true);
            surface=Arsenal.class.getDeclaredMethod("surface",Canvas.class,Paint.class,Arsenal.Skin.class,boolean.class,float.class,float.class,float.class);surface.setAccessible(true);
            flare=Arsenal.class.getDeclaredMethod("flare",Canvas.class,Paint.class,int.class,Arsenal.Skin.class,boolean.class);flare.setAccessible(true);
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static Arsenal.Skin neutral(int pattern)throws Exception{return construct.newInstance("probe",0xff344354,0xffddedf1,pattern);}
    private static BufferedImage motif(int pattern,boolean detail)throws Exception{
        BufferedImage im=blank(142,92);Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        surface.invoke(null,c,p,neutral(pattern),detail,71f,46f,2f);c.dispose();return im;
    }
    private static BufferedImage flash(int w)throws Exception{
        BufferedImage im=blank(188,152);Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        c.translate(88-Arsenal.tipX(w),85-Arsenal.tipY(w));flare.invoke(null,c,p,w,neutral(0),false);c.dispose();return im;
    }
    private static double minimum(List<boolean[]> inputs){
        double min=1;for(int i=0;i<inputs.size();i++)for(int j=0;j<i;j++)min=Math.min(min,delta(inputs.get(i),inputs.get(j)));return min;
    }
    private static void sheet(String path)throws Exception{
        final int cellW=292,cellH=198,columns=8;
        BufferedImage canvas=blank(cellW*columns,cellH*((Arsenal.ALL.length+columns-1)/columns)+56);Graphics2D g=canvas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x0b161b));g.fillRect(0,0,canvas.getWidth(),canvas.getHeight());
        g.setFont(new Font("SansSerif",Font.BOLD,22));g.setColor(new Color(0xdfeee7));g.drawString("ФРОНТ: СЕКТОР   /   АРСЕНАЛ",16,33);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for(int i=0;i<Arsenal.ALL.length;i++){
            int xx=(i%columns)*cellW,yy=56+(i/columns)*cellH;Arsenal.Weapon w=Arsenal.ALL[i];
            g.setColor(new Color(i%2==0?0x13282d:0x172b32));g.fillRect(xx+2,yy+1,cellW-4,cellH-4);
            g.setColor(new Color(0x29434b));for(int x=xx+8;x<xx+cellW-4;x+=18)g.drawLine(x,yy+30,x,yy+168);
            for(int y=yy+33;y<yy+168;y+=18)g.drawLine(xx+6,y,xx+cellW-8,y);
            g.setFont(new Font("SansSerif",Font.BOLD,17));g.setColor(new Color(0xe6efe5));g.drawString(String.format(Locale.ROOT,"%02d",i+1)+"   "+w.name,xx+11,yy+22);
            g.setFont(new Font("Monospaced",Font.PLAIN,11));g.setColor(new Color(0xffcb82));g.drawString(w.price+" кр.",xx+cellW-76,yy+21);
            for(int k=0;k<2;k++){
                BufferedImage art=model(i,k,0,true,false);int dest=xx+4+k*(cellW/2-2);
                g.drawImage(art,dest,yy+26,dest+(cellW/2-4),yy+171,25,48,335,365,null);
                g.setFont(new Font("SansSerif",Font.PLAIN,12));g.setColor(new Color(w.skins[k].accent,true));g.drawString(w.skins[k].name,dest+6,yy+185);
            }
        }
        g.dispose();ImageIO.write(canvas,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        List<boolean[]> outlines=new ArrayList<>(),flashes=new ArrayList<>();
        List<BufferedImage> fine=new ArrayList<>(),simple=new ArrayList<>();
        for(int i=0;i<Arsenal.ALL.length;i++){
            BufferedImage a=model(i,0,0,true,false),b=model(i,1,0,true,false);
            // Crop the shared gloves entirely. Normalization prevents a resized/recentered clone passing.
            outlines.add(normalized(a,AY-109));flashes.add(normalized(flash(i),152));
            must(pixelDelta(a,b,true)<.06&&pixelDelta(a,b,false)>.09,"skins change finish not silhouette, slot "+i);
            must(pixelDelta(a,model(i,0,.65f,true,false),true)>.036,"visible recoil slot "+i);
            must(pixelDelta(a,model(i,0,0,true,true),false)>.004,"visible fired effect slot "+i);
            for(Arsenal.Skin sk:Arsenal.ALL[i].skins){fine.add(motif(sk.pattern,true));simple.add(motif(sk.pattern,false));}
        }
        double shape=minimum(outlines),fx=minimum(flashes),texture=1,low=1;
        for(int i=0;i<fine.size();i++)for(int j=0;j<i;j++){
            texture=Math.min(texture,pixelDelta(fine.get(i),fine.get(j),false));
            low=Math.min(low,pixelDelta(simple.get(i),simple.get(j),false));
        }
        System.out.printf(Locale.ROOT,"ArsenalArtTest: normalized outlines %.1f%% minimum difference; neutral motifs %.1f%% (low %.1f%%), neutral flashes %.1f%%.%n",100*shape,100*texture,100*low,100*fx);
        if(args.length>0){
            sheet(args[0]);
            for(int i=0;i<outlines.size();i++)for(int j=0;j<i;j++){
                double d=delta(outlines.get(i),outlines.get(j));
                if(d<.12)System.out.printf(Locale.ROOT,"Near mask pair: %s / %s %.1f%%.%n",Arsenal.ALL[i].name,Arsenal.ALL[j].name,100*d);
            }
        }
        must(shape>.074,"48 different bone-white silhouettes even after scaling and alignment");
        must(texture>.10&&low>.085,"96 recognizable patterns even with common inks and detail off");
        must(fx>.035,"48 separate flash profiles even with common inks");
    }
}
