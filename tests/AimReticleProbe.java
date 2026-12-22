package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Java2D-backed Canvas probe of production vectors, not Android or a replay of a device. */
public final class AimReticleProbe {
    private static final float FOV=76;
    private static final int CELL_W=166,CELL_H=174;
    private static void must(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    private static final class State {
        final String label;final float zoom,blend,cx,cy;final boolean precision;
        State(String label,Simulation s,boolean aim){
            this.label=label;blend=s.aimBlend();precision=s.gun.precision;zoom=AimTuning.zoom(blend);
            cy=s.aimCone(aim);cx=cy+AimTuning.maxFan(s.gun,aim);
        }
    }
    private static State[] stages(boolean scoped,boolean rifle){
        Simulation s=AimMovementProbe.fixture(rifle?"vortex-m":"awp",84);
        AimBurstTest.settle(s,scoped);
        State rest=new State("STILL",s,scoped);
        for(int i=0;i<10;i++)AimBurstTest.frame(s,0,1,scoped,false,false);
        State moving=new State("MOVING",s,scoped);
        for(int i=0;i<70;i++)AimBurstTest.frame(s,0,0,scoped,false,false);
        State stopped=new State("STOPPED",s,scoped);
        AimBurstTest.frame(s,0,0,scoped,rifle,true);
        State first=new State("FIRST SHOT",s,scoped);
        if(rifle){
            while(s.shotSeq<8)AimBurstTest.frame(s,0,0,false,true,false);
        }else while(s.cooldown>1f/60)AimBurstTest.frame(s,0,0,scoped,false,false);
        State follow=new State(rifle?"BURST":"NEXT TAP READY",s,scoped);
        for(int i=0;i<145;i++)AimBurstTest.frame(s,0,0,scoped,false,false);
        return new State[]{rest,moving,stopped,first,follow,new State("RECOVERED",s,scoped)};
    }
    private static BufferedImage raster(State a,int w,int h,boolean bright){
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(bright?0xc1ced0:0x19242d));g.fillRect(0,0,w,h);g.dispose();
        float k=Math.max(.42f,Math.min(w/954f,h/502f));float gw=w/k,gh=h/k;
        Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x738a2f51);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);p.setStrokeCap(Paint.Cap.SQUARE);
        c.save();c.scale(k,k);
        ReticleArt.draw(c,p,gw*.5f,gh*.5f,gw,gh,FOV,a.zoom,a.blend,a.precision,a.cx,a.cy,false);
        c.restore();must(c.depth()==0&&p.getStrokeWidth()==5&&p.getStrokeCap()==Paint.Cap.SQUARE&&
            p.getColor()==0x738a2f51&&p.getStyle()==Paint.Style.STROKE,"draw leaves caller paint and canvas alone");
        c.dispose();return im;
    }
    private static int first(BufferedImage im,int dx,int dy,float edge){
        int bg=im.getRGB(0,0);
        for(int d=Math.max(2,(int)Math.floor(edge)-3);d<im.getHeight()*.45;d++){
            // A whole logical stroke can straddle two pixels at the small raster size.
            for(int j=-1;j<=0;j++){
                int c=im.getRGB(im.getWidth()/2+dx*d+Math.abs(dy)*j,im.getHeight()/2+dy*d+Math.abs(dx)*j);
                int r=(c>>>16)&255,g=(c>>>8)&255,b=c&255;
                int contrast=Math.abs(r-((bg>>>16)&255))+Math.abs(g-((bg>>>8)&255))+Math.abs(b-(bg&255));
                if(contrast>23&&r>108&&g>125&&b>119)return d;
            }
        }
        return -1;
    }
    private static void check(State[] samples,int w,int h,boolean bright){
        int[] gaps=new int[samples.length];
        for(int i=0;i<samples.length;i++){
            final State a=samples[i];BufferedImage im=raster(a,w,h,bright);
            int dots=0;
            for(int y=-2;y<=1;y++)for(int x=-2;x<=1;x++){
                int c=im.getRGB(w/2+x,h/2+y),r=(c>>>16)&255,g=(c>>>8)&255,b=c&255;
                if(g>=64&&g-r>=23&&b-r>=16){
                    must(x>=-1&&x<=0&&y>=-1&&y<=0||w>700,"subpixel dot stays at the center");
                    dots++;
                }
            }
            must(dots>=1&&dots<14,"center stays small, tinted and fixed in screen space");
            float k=Math.max(.42f,Math.min(w/954f,h/502f));float focal=AimTuning.focal(w/k,FOV,a.zoom);
            float rx=ReticleArt.gap(focal,a.cx,a.blend,a.precision)*k,
                ry=ReticleArt.gap(focal,a.cy,a.blend,a.precision)*k;
            // Do not mistake opposite-direction antialias from the tiny center dot for an arm.
            int dx=first(im,1,0,rx),dy=first(im,0,1,ry),left=first(im,-1,0,rx),up=first(im,0,-1,ry);
            must(Math.abs(dx-left)<=2&&Math.abs(dy-up)<=2,
                "symmetric marks around true camera direction: "+dx+","+dy+" vs "+left+","+up+" at "+w+" "+a.label);
            must(dx>=2&&Math.abs(rx-dx)<=3.1f&&Math.abs(ry-dy)<=3.1f,
                a.label+" inside marks match projected envelope, sample "+dx+","+dy+" expected "+rx+","+ry);
            gaps[i]=dx;
        }
        must(gaps[1]>=2*gaps[0]-1&&gaps[3]>gaps[0]+1,"movement and first actual shot open the arms: "+java.util.Arrays.toString(gaps)+" at "+w+"x"+h);
        must(gaps[0]==gaps[2]&&gaps[0]==gaps[5],"resolved reset position matches cold mark");
    }
    private static void sheet(String path,State[][] rows)throws Exception{
        BufferedImage im=new BufferedImage(rows[0].length*CELL_W,rows.length*CELL_H+34,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();g.setColor(new Color(0x101c24));g.fillRect(0,0,im.getWidth(),im.getHeight());
        g.setColor(new Color(0xdff4ee));g.setFont(new Font("Monospaced",Font.BOLD,15));
        g.drawString("FRONTGRID 0.6 / LIVE SIMULATION CONES / HOST VECTOR PROBE, NOT ANDROID",10,23);
        for(int r=0;r<rows.length;r++)for(int j=0;j<rows[r].length;j++){
            boolean bright=r%2==1;State a=rows[r][j];BufferedImage f=raster(a,960,502,bright);
            int x=j*CELL_W,y=r*CELL_H+35;
            g.drawImage(f,x+8,y,x+158,y+150,405,176,555,326,null);
            g.setColor(new Color(0xb9dada));g.setFont(new Font("Monospaced",Font.BOLD,10));
            g.drawString((r==0?"AWP HIP":r==1?"AWP ADS":"VORTEX")+" / "+a.label,x+4,y+165);
        }
        g.dispose();ImageIO.write(im,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        State[][] states={stages(false,false),stages(true,false),stages(false,true)};
        if(args.length>0)sheet(args[0],states);
        for(State[] row:states){
            check(row,480,250,false);check(row,480,250,true);
            check(row,640,360,false);check(row,640,360,true);
            check(row,960,502,false);check(row,960,502,true);
        }
        System.out.println("PASS AimReticleProbe: actual vector arms track measured angular cones at three sizes and on both bright/dark scenes.");
    }
}
