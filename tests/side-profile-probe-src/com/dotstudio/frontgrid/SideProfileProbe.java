package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

/** Java2D-backed production Canvas calls. Replays real card bounds without an Android VM. */
public final class SideProfileProbe {
    private static final String[] OWNER_IDS={"quartz7","vortex-m","contour4","p90"};
    private static final int[][] SIZES={{1377,208},{1377,300},{688,150},{426,124},{210,100}};
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static BufferedImage card(int w,int h,int slot,int style,boolean detail,boolean quiet,boolean monochrome) {
        BufferedImage im=blank(w,h);Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x88754321);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(6.7f);
        if(monochrome)SideProfileArt.draw(c,p,slot,style,0,0,w,h,detail,false,true);
        else Arsenal.drawHeldPreview(c,p,slot,style,0,0,w,h,detail,quiet);
        must(c.depth()==0&&!p.isAntiAlias()&&p.getColor()==0x88754321&&p.getStrokeWidth()==6.7f&&p.getStyle()==Paint.Style.STROKE
             &&p.getStrokeCap()==Paint.Cap.ROUND,"preserve preview paint/canvas");
        c.dispose();return im;
    }

    private static final class Bound {
        int l,t,r=-1,b=-1,count,w,h;
        Bound(BufferedImage im){
            w=im.getWidth();h=im.getHeight();l=w;t=h;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                if((im.getRGB(x,y)>>>24)>132){l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);count++;}
            }
        }
        float width(){return (r-l+1)/(float)w;}
        float height(){return (b-t+1)/(float)h;}
        float aspect(){return (r-l+1)/(float)(b-t+1);}
        void clear(String s){
            must(l>=w*.064f&&w-r>=w*.064f&&t>=h*.064f&&h-b>=h*.064f,"edge "+s+" "+l+":"+t+":"+r+":"+b);
            must(count>w*h*.035f,"thin "+s+" "+count);
        }
    }

    private static long normalized(BufferedImage im,Bound b){
        long h=0x5d0ca81L;
        for(int y=0;y<53;y++)for(int x=0;x<115;x++){
            int u=b.l+x*(b.r-b.l)/114,v=b.t+y*(b.b-b.t)/52;
            h=h*100003+(im.getRGB(u,v)>>>24>132?1:0);
        }
        return h;
    }
    private static int diff(BufferedImage a,BufferedImage b){
        int n=0;for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getRGB(x,y)!=b.getRGB(x,y))n++;
        return n;
    }
    private static double maskDistance(BufferedImage a,BufferedImage b){
        Bound p=new Bound(a),q=new Bound(b);
        int union=0,diff=0;
        for(int y=0;y<64;y++)for(int x=0;x<196;x++){
            boolean l=a.getRGB(p.l+x*(p.r-p.l)/195,p.t+y*(p.b-p.t)/63)>>>24>132;
            boolean r=b.getRGB(q.l+x*(q.r-q.l)/195,q.t+y*(q.b-q.t)/63)>>>24>132;
            if(l||r)union++;if(l!=r)diff++;
        }
        return diff/(double)union;
    }

    private static void probes(){
        Set<Long> masks=new HashSet<>();
        for(int i=0;i<Arsenal.ALL.length;i++){
            String label=Arsenal.ALL[i].name;
            BufferedImage ink=card(688,150,i,0,false,false,true);
            Bound bb=new Bound(ink);must(masks.add(normalized(ink,bb)),"48 unique color-free silhouettes: "+label);
            for(int[] d:SIZES){
                BufferedImage min=card(d[0],d[1],i,0,false,false,false);
                BufferedImage alt=card(d[0],d[1],i,1,true,Arsenal.ALL[i].supportsQuietModule,false);
                Bound m=new Bound(min),b=new Bound(alt);m.clear(label);b.clear(label+" skin+module");
                // Preserve the real proportions of the authored prop instead of stretching
                // short sidearms to satisfy a long-body aspect ratio. At least one
                // axis must fill the fit rectangle; clipping checks remain above.
                float floor=RosterArt.figure(i).compact?1.22f:1.55f;
                must(m.aspect()>floor&&b.aspect()>floor,"side, not a tilted sliver "+label);
                must(m.width()>.73f||m.height()>.75f,"model fills the card "+label);
                must(diff(min,alt)>d[0]*d[1]*.015f,"finish pixels change "+label);
            }
            if(Arsenal.ALL[i].supportsQuietModule){
                BufferedImage open=card(688,150,i,0,true,false,false),closed=card(688,150,i,0,true,true,false);
                must(diff(open,closed)>80,"quiet graphic retained "+label);
            }
        }
        BufferedImage[] samples=new BufferedImage[4];
        int prevW=0;
        for(int i=0;i<4;i++){
            int slot=Arsenal.indexOf(OWNER_IDS[i]);must(slot>=0,"missing "+OWNER_IDS[i]);
            samples[i]=card(1377,300,slot,0,false,false,true);
            Bound a=new Bound(card(1377,208,slot,0,false,false,false)),b=new Bound(samples[i]);
            System.out.printf(java.util.Locale.ROOT,"%s: %.1f%% width at 1377×208; %.1f%% at 1377×300; %.2f:1 silhouette.%n",
                Arsenal.ALL[slot].name,a.width()*100,b.width()*100,b.aspect());
            float[] classRoom={.28f,.43f,.52f,.47f};
            must(b.width()>classRoom[i]&&b.width()<.84f&&a.width()>(i==0?.19f:.27f)&&(i!=0||(a.height()>.81f&&b.height()>.81f)),"prominent owner sample");
            if(i<3){must(b.r-b.l>prevW+34,"sidearm, compact and rifle do not look all the same length");prevW=b.r-b.l;}
        }
        for(int a=0;a<samples.length;a++)for(int b=a+1;b<samples.length;b++)
            must(maskDistance(samples[a],samples[b])>.14,"owner examples are different even when bounding boxes and colors are normalized");
        System.out.println("SideProfileProbe: 48 level side masks; 480 viewport/finish renders; 8 quiet states; all four owner examples remain distinct in pure monochrome.");
    }

    private static void base(Graphics2D g,int width,int height,int x,int y){
        g.setColor(new Color(0x102935));g.fillRect(x,y,width,height);
        g.setColor(new Color(0x1c3e4b));int step=Math.max(15,width/60);
        for(int u=x;u<x+width;u+=step)g.drawLine(u,y,u,y+height);
        for(int v=y;v<y+height;v+=step)g.drawLine(x,v,x+width,v);
        g.setColor(new Color(0x315860));g.drawLine(x+9,y+height/2,x+width-8,y+height/2);
    }
    private static void frames(File root)throws IOException{
        must(root.isDirectory()||root.mkdirs(),"cannot create evidence");
        BufferedImage shots=blank(1377,4*325+37),mono=blank(1100,4*221),
            detail=blank(1377,4*233+37);
        Graphics2D g=shots.createGraphics(),m=mono.createGraphics(),q=detail.createGraphics();
        for(Graphics2D c:new Graphics2D[]{g,m,q}){
            c.setColor(new Color(0x0b161f));c.fillRect(0,0,1900,1600);
            c.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.setFont(new Font("SansSerif",Font.BOLD,17));
        }
        g.setColor(new Color(0xd5ece7));g.drawString("HOST CANVAS  /  1377×300  /  PRODUCTION SIDE ART",12,24);
        q.setColor(new Color(0xd5ece7));q.drawString("HOST CANVAS  /  1377×208  /  LEGACY SIZE FALLBACK",12,24);
        for(int i=0;i<OWNER_IDS.length;i++){
            int k=Arsenal.indexOf(OWNER_IDS[i]),y=37+i*325,y2=37+i*233;
            String name=Arsenal.ALL[k].name;
            base(g,1377,300,0,y+22);g.drawImage(card(1377,300,k,0,true,false,false),0,y+22,null);
            base(q,1377,208,0,y2+22);q.drawImage(card(1377,208,k,0,true,false,false),0,y2+22,null);
            g.setColor(new Color(0x9fe5da));q.setColor(new Color(0x9fe5da));g.drawString(name,14,y+16);q.drawString(name,14,y2+16);
            m.drawImage(card(1100,209,k,0,false,false,true),0,6+i*221,null);
        }
        g.dispose();m.dispose();q.dispose();
        ImageIO.write(shots,"png",new File(root,"owner-side-wide.png"));
        ImageIO.write(detail,"png",new File(root,"owner-side-original-height.png"));
        ImageIO.write(mono,"png",new File(root,"owner-blind-silhouettes.png"));
        for(int start=0;start<48;start+=12){
            BufferedImage sheet=blank(1492,4*155+38);Graphics2D c=sheet.createGraphics();
            c.setColor(new Color(0x0b161f));c.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
            c.setFont(new Font("SansSerif",Font.BOLD,14));c.setColor(new Color(0xd5ece7));
            c.drawString("FRONTGRID 0.6.3  /  SIDE ART  /  HOST CANVAS",12,22);
            for(int j=0;j<12;j++){
                int k=start+j,x=(j%3)*498,y=38+(j/3)*155;
                c.setColor(new Color(0x9fe5da));c.drawString(Arsenal.ALL[k].name,x+8,y+14);
                base(c,488,128,x+3,y+18);c.drawImage(card(488,128,k,j&1,(j&1)==0,false,false),x+3,y+18,null);
            }
            c.dispose();ImageIO.write(sheet,"png",new File(root,String.format("side-catalog-%02d.png",start+1)));
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0)frames(new File(args[0]));
        probes();
    }
}
