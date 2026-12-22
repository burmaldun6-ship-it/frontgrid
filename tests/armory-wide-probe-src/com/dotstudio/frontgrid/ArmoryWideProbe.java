package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Host Canvas replay of the exact armory model call, not a screen mock or a device claim. */
public final class ArmoryWideProbe {
    private static final String[] CASES={"Кварц-7","Вихрь-М","Контур-4","P90"};
    private static final int[][] SIZES={{688,104},{688,154},{1377,208},{1377,310}};
    private static final int MASK_W=112,MASK_H=64;
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static int slot(String name){
        for(int i=0;i<Arsenal.ALL.length;i++)if(Arsenal.ALL[i].name.equals(name))return i;
        throw new AssertionError("Lost user case: "+name);
    }
    private static final class Sample {
        final int l,t,r,b,count;
        final boolean[] neutral;
        Sample(BufferedImage a){
            int xmin=a.getWidth(),ymin=a.getHeight(),xmax=-1,ymax=-1,n=0;
            for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(opaque(a,x,y)){
                xmin=Math.min(xmin,x);xmax=Math.max(xmax,x);
                ymin=Math.min(ymin,y);ymax=Math.max(ymax,y);n++;
            }
            l=xmin;t=ymin;r=xmax;b=ymax;count=n;
            must(xmax>xmin&&ymax>ymin&&count>12,"image has a model, not an empty stage");
            neutral=new boolean[MASK_W*MASK_H];
            for(int y=0;y<MASK_H;y++)for(int x=0;x<MASK_W;x++){
                int xx=l+Math.min(width()-1,(int)((x+.5)*width()/MASK_W));
                int yy=t+Math.min(height()-1,(int)((y+.5)*height()/MASK_H));
                neutral[y*MASK_W+x]=opaque(a,xx,yy);
            }
        }
        int width(){return r-l+1;}
        int height(){return b-t+1;}
    }
    private static boolean opaque(BufferedImage a,int x,int y){return (a.getRGB(x,y)>>>24)>132;}
    private static Sample render(String name,int w,int h,boolean ready){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x88754321);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6.7f);
        Arsenal.drawHeldPreview(c,p,slot(name),0,0,0,w,h,true,ready);
        must(c.depth()==0&&p.getColor()==0x88754321&&p.getStyle()==Paint.Style.STROKE
            &&p.getStrokeWidth()==6.7f&&!p.isAntiAlias(),"caller graphics restored");
        c.dispose();return new Sample(im);
    }
    private static double delta(Sample a,Sample b){
        int all=0,diff=0;
        for(int i=0;i<a.neutral.length;i++){
            if(a.neutral[i]||b.neutral[i])all++;
            if(a.neutral[i]!=b.neutral[i])diff++;
        }
        return diff/(double)Math.max(1,all);
    }
    public static void main(String[] args){
        boolean verify=args.length>0&&args[0].equals("verify");
        System.out.println("case,stage_width,stage_height,visible_width,visible_height,width_fraction,painted_fraction,min_neutral_shape_difference");
        for(int[] d:SIZES){
            int w=d[0],h=d[1];
            List<Sample> samples=new ArrayList<>();
            for(String name:CASES)samples.add(render(name,w,h,false));
            for(int i=0;i<CASES.length;i++){
                Sample s=samples.get(i);double near=1.0;
                for(int j=0;j<CASES.length;j++)if(i!=j)near=Math.min(near,delta(s,samples.get(j)));
                System.out.printf(Locale.ROOT,"%s,%d,%d,%d,%d,%.5f,%.5f,%.5f%n",CASES[i],w,h,s.width(),s.height(),
                    s.width()/(double)w,s.count/(double)(w*h),near);
                if(verify){
                    must(s.l>=3&&s.t>=3&&s.r<w-3&&s.b<h-3,"clipped "+CASES[i]+" in "+w+"×"+h);
                    must(s.width()>s.height()*1.55,"not a readable side profile: "+CASES[i]);
                    must(s.width()/(float)w>(h/(float)w>=.20f?.34f:.24f),"too small at very wide stage: "+CASES[i]);
                    must(near>.10,"too similar even with colour and size removed: "+CASES[i]);
                }
            }
            if(verify){
                must(samples.get(0).width()*1.10<samples.get(2).width(),"compact handpiece must be visibly shorter than carbine");
                Sample p=render("P90",w,h,true);
                must(p.l>=3&&p.t>=3&&p.r<w-3&&p.b<h-3,"P90 cosmetic effect must fit");
                must(delta(samples.get(3),p)>.025,"mounted P90 effect is visibly different");
            }
        }
    }
}
