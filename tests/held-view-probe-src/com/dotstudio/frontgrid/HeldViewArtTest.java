package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

public final class HeldViewArtTest {
    private static final String[] HERO={"awp","scout","m24","m4a4","ak47","p90","m249","pm","double-barrel","duo-deserteagle"};
    private static void must(boolean v,String m){if(!v)throw new AssertionError(m);}
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static BufferedImage render(int w,int h,int slot,int skin,float aim,boolean detail,
         float bump,float reset,float bob,boolean quiet,int mode,float progress,boolean flash, boolean old){
        BufferedImage im=blank(w,h);Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x88754321);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(6.7f);
        float s=Math.max(.42f,Math.min(w/954f,h/502f)),a=w/s,b=h/s;
        float z=Math.min(a/1040f,b/620f)*(1+.12f*aim);
        c.save();c.scale(s,s);
        if(old)Arsenal.draw(c,p,slot,skin,a*.5f+110*(1-aim)+bob,b+45+33*aim+Math.abs(bob)*.75f,z,bump,reset,
            detail,flash,quiet,mode,progress);
        else Arsenal.drawHeld(c,p,slot,skin,a*.5f+110*(1-aim)+bob,b+45+33*aim+Math.abs(bob)*.75f,z,bump,reset,
            detail,flash,quiet,mode,progress,aim);
        c.restore();
        must(c.depth()==0&&!p.isAntiAlias()&&p.getColor()==0x88754321&&p.getStrokeWidth()==6.7f
                &&p.getStyle()==Paint.Style.STROKE&&p.getStrokeCap()==Paint.Cap.ROUND,"preserve caller paint/canvas");
        c.dispose();return im;
    }

    private static BufferedImage preview(int slot,int style,int width,int height,boolean detail,boolean quiet) {
        BufferedImage im=blank(width,height);Canvas c=new Canvas(im);Paint p=new Paint();
        p.setColor(0x88754321);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(6.7f);
        Arsenal.drawHeldPreview(c,p,slot,style,0,0,width,height,detail,quiet);
        must(c.depth()==0&&!p.isAntiAlias()&&p.getColor()==0x88754321&&p.getStrokeWidth()==6.7f
            &&p.getStyle()==Paint.Style.STROKE&&p.getStrokeCap()==Paint.Cap.ROUND,"preserve preview paint/canvas");
        c.dispose();return im;
    }

    private static int pigment(BufferedImage b){
        int total=0;
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if((b.getRGB(x,y)>>>24)>132)total++;
        return total;
    }
    private static long hash(BufferedImage b,boolean onlyAlpha){
        long h=0x5f17da1180L;
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++){
            int p=b.getRGB(x,y);h=h*1000003+(onlyAlpha?p>>>24:p);
        }
        return h;
    }
    private static int differing(BufferedImage a,BufferedImage b){
        int d=0;
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getRGB(x,y)!=b.getRGB(x,y))d++;
        return d;
    }
    private static void safeEdges(BufferedImage b,String label){
        final int w=b.getWidth(),h=b.getHeight();
        for(int y=0;y<h;y++)
            must((b.getRGB(0,y)>>>24)<90&&(b.getRGB(w-1,y)>>>24)<90,"left/right clipping "+label);
        for(int x=0;x<w;x++)must((b.getRGB(x,0)>>>24)<90,"top clipping "+label);
        // Coat cuffs deliberately continue below the bottom crop. The prop itself must stay visible.
        must(pigment(b)>w*h*.0042f,"thin/vanishing model "+label);
    }
    private static void probes(){
        Set<Long> low=new HashSet<>(),ultra=new HashSet<>(),skins=new HashSet<>();
        final int[][] screens={{640,360},{533,300},{1280,536}};
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon gun=Arsenal.ALL[i];String label=gun.name;
            BufferedImage card=preview(i,1,210,100,false,gun.supportsQuietModule);
            safeEdges(card,label+" menu");
            for(int x=0;x<card.getWidth();x++)must((card.getRGB(x,card.getHeight()-1)>>>24)<90,"bottom preview clipped "+label);
            BufferedImage min=render(640,360,i,0,0,false,0,0,0,false,0,0,false,false);
            BufferedImage high=render(640,360,i,0,0,true,0,0,0,false,0,0,false,false);
            BufferedImage alt=render(640,360,i,1,0,true,0,0,0,false,0,0,false,false);
            must(low.add(hash(min,true))&&ultra.add(hash(high,true)),"unique geometry not just colors "+label);
            must(skins.add(hash(high,false))&&skins.add(hash(alt,false)),"both finishes visible "+label);
            must(differing(high,alt)>140&&differing(min,high)>24,"finish and detail change real rendered pixels "+label);
            must(differing(high,render(640,360,i,0,0,true,.72f,0,0,false,0,0,true,false))>250,
                 "recoil and pulse remain visible "+label);
            for(int[] d:screens)for(int mode=0;mode<5;mode++){
                float aim=mode==1?.56f:mode>=2?1:0;
                float bob=mode==0?3.3f:mode==3?-3.3f:0;
                float reset=mode>=3?.5f:0, bump=mode==1||mode==4?1f:0;
                safeEdges(render(d[0],d[1],i,0,aim,mode%2==0,bump,reset,bob,false,0,0,false,false),label+"/"+mode);
            }
            if(gun.supportsQuietModule){
                BufferedImage on=render(640,360,i,0,0,false,0,0,0,true,0,0,false,false);
                BufferedImage mid=render(640,360,i,0,0,false,0,0,0,false,QuietModuleState.ADD,.44f,false,false);
                must(differing(min,on)>60&&differing(on,mid)>180,"projected capsule and animated hand "+label);
                for(float a:new float[]{0,.5f,1})for(float t:new float[]{.12f,.48f,.80f,.99f})
                    safeEdges(render(640,360,i,0,a,a>.2f,0,0,0,a>.2f,
                        a>.2f?QuietModuleState.REMOVE:QuietModuleState.ADD,t,false,false),label+" toggle");
            }else{
                BufferedImage unsupported=render(640,360,i,0,0,false,0,0,0,true,QuietModuleState.ADD,.44f,false,false);
                must(hash(min,false)==hash(unsupported,false),"module remains disabled for "+label);
            }
        }
        System.out.println("HeldViewArtTest: 48 distinct low/ultra alpha masks; 96 finishes; 720 aspect/pose visibility checks; all eight projective, animated module overlays; 48 fully framed 210×100 cards.");
    }

    private static void quad(Graphics2D g,int col,int... n){
        Path2D.Float p=new Path2D.Float();p.moveTo(n[0],n[1]);for(int i=2;i<n.length;i+=2)p.lineTo(n[i],n[i+1]);
        p.closePath();g.setColor(new Color(col));g.fill(p);
    }
    private static BufferedImage scene(){
        int w=640,h=360;BufferedImage im=blank(w,h);Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(0x5f8994),0,241,new Color(0xc3b19c)));
        g.fillRect(0,0,w,h);
        quad(g,0xb47c55, 0,200,167,194,249,178,370,178,640,206,640,360,0,360);
        quad(g,0xc58a5d, 0,218,191,199,251,189,319,197,440,187,640,224,640,360,0,360);
        quad(g,0xba7a53, 0,-12,71,46,87,27,145,38,195,94,199,120,176,154,173,201,138,237,0,256);
        quad(g,0x956043, 0,86,120,90,150,106,177,150,166,200,133,223,0,248);
        quad(g,0xdd9c6e, 61,61,83,36,143,39,165,66,213,83,217,129,196,171,161,182,156,132,110,110);
        quad(g,0xc28961, 190,47,251,4,386,5,442,41,476,87,431,119,397,78,342,59,273,66,232,114,195,131);
        quad(g,0xd3986b, 440,37,556,4,640,24,640,233,464,225,454,181,427,149);
        quad(g,0xa96a49, 448,73,535,42,640,75,640,101,538,78,444,113);
        quad(g,0xb77b5a, 439,131,523,118,640,144,640,168,526,152,441,163);
        quad(g,0xaf805e, 283,188,306,184,330,191,342,215,320,228,275,218);
        quad(g,0xd39b68, 283,188,306,184,330,191,337,199,303,206,275,201);
        quad(g,0xa97755, 30,261,123,246,140,267,48,283);
        g.dispose();return im;
    }
    private static BufferedImage match(int slot,int skin,float aim,boolean high,float bump,float reset,float bob,
         boolean quiet,int mode,float progress,boolean flash,boolean old){
        BufferedImage b=scene();Graphics2D g=b.createGraphics();
        g.drawImage(render(640,360,slot,skin,aim,high,bump,reset,bob,quiet,mode,progress,flash,old),0,0,null);
        // Context only: this is a host viewmodel rendering, not a sampled native gameplay frame.
        g.setColor(new Color(0xf1edc8));g.setStroke(new BasicStroke(1f));
        int cx=320,cy=180;
        g.drawLine(cx,cy-11,cx,cy-4);g.drawLine(cx,cy+4,cx,cy+11);
        g.drawLine(cx-11,cy,cx-4,cy);g.drawLine(cx+4,cy,cx+11,cy);
        g.setColor(new Color(0xd721323b,true));g.fillRoundRect(14,14,242,48,8,8);
        g.setColor(new Color(0x9fe5db));g.setFont(new Font("SansSerif",Font.BOLD,13));g.drawString("HOST CANVAS PROBE  •  640×360",24,33);
        g.setColor(new Color(0xecefe3));g.setFont(new Font("SansSerif",Font.PLAIN,12));
        g.drawString(Arsenal.ALL[slot].name+"  /  "+Arsenal.ALL[slot].skins[skin].name,24,50);
        g.dispose();return b;
    }
    private static void write(File root,String name,BufferedImage b)throws IOException{
        ImageIO.write(b,"png",new File(root,name));
    }
    private static void frames(File root)throws IOException{
        must(root.isDirectory()||root.mkdirs(),"cannot create probe directory");
        int cols=2, tileW=320,tileH=180;
        BufferedImage compare=blank(cols*tileW,HERO.length*(tileH+27));
        Graphics2D g=compare.createGraphics();g.setColor(new Color(0x101c25));g.fillRect(0,0,compare.getWidth(),compare.getHeight());
        g.setFont(new Font("SansSerif",Font.BOLD,12));
        for(int n=0;n<HERO.length;n++){
            int slot=Arsenal.indexOf(HERO[n]),y=n*(tileH+27);
            must(slot>=0,"hero exists "+HERO[n]);
            BufferedImage old=match(slot,0,0,true,0,0,0,false,0,0,false,true);
            BufferedImage neo=match(slot,0,0,true,0,0,0,false,0,0,false,false);
            g.setColor(new Color(0xe4f0e2));g.drawString("0.5.0  •  "+Arsenal.ALL[slot].name,8,y+18);g.drawString("0.6  •  "+Arsenal.ALL[slot].name,tileW+8,y+18);
            g.drawImage(old,0,y+27,tileW,tileH,null);g.drawImage(neo,tileW,y+27,tileW,tileH,null);
            if(n<6)write(root,HERO[n]+"-ultra-hip.png",neo);
        }
        g.dispose();write(root,"held-compare-heroes.png",compare);
        for(int i=0;i<Arsenal.ALL.length;i++){
            if(i%8!=0)continue;
            BufferedImage sheet=blank(1280,720);Graphics2D a=sheet.createGraphics();
            for(int j=0;j<8;j++){
                BufferedImage b=match(i+j,j%2,0,j>3,0,0,0,false,0,0,false,false);
                a.drawImage(b,(j%4)*320,(j/4)*360,320,360,null);
            }
            a.dispose();write(root,String.format("held-all-%02d.png",i+1),sheet);
        }
        BufferedImage link=blank(1280,4*186+28);Graphics2D lg=link.createGraphics();
        lg.setColor(new Color(0x101c25));lg.fillRect(0,0,1280,link.getHeight());
        lg.setColor(new Color(0xd5ece7));lg.setFont(new Font("SansSerif",Font.BOLD,13));
        lg.drawString("HOST CANVAS  /  OWNERS' FOUR  /  MIN AND ULTRA RELAXED + SIGHT + MID-RELOAD",10,18);
        String[] links={"quartz7","vortex-m","contour4","p90"};
        for(int i=0;i<links.length;i++){
            int k=Arsenal.indexOf(links[i]);
            for(int j=0;j<4;j++){
                BufferedImage b=match(k,j&1,j==2?1:j==3?.33f:0,(j&1)==1,
                    j==2?.27f:0,j==3?.52f:0,j==2?2f:0,false,0,0,false,false);
                lg.drawImage(b,j*320,28+i*186,320,180,null);
            }
        }
        lg.dispose();write(root,"owner-held-poses.png",link);
        int id=Arsenal.indexOf("m24");
        write(root,"m24-min-aim.png",match(id,1,1,false,0,0,3.3f,false,0,0,false,false));
        write(root,"m24-ultra-reload.png",match(id,0,0,true,0,.50f,0,false,0,0,false,false));
        write(root,"m24-ultra-quiet-sweep.png",match(id,0,.37f,true,0,0,0,false,QuietModuleState.ADD,.52f,false,false));
        write(root,"m24-ultra-quiet-pulse.png",match(id,1,.21f,true,.45f,0,0,true,0,0,true,false));
        int p=Arsenal.indexOf("p90");write(root,"p90-min-quiet-ready.png",match(p,0,0,false,0,0,0,true,0,0,false,false));
        int d=Arsenal.indexOf("duo-deserteagle");write(root,"dual-min-reload.png",match(d,1,.55f,false,0,.5f,-3,false,0,0,false,false));
        int handgun=Arsenal.indexOf("pm");
        write(root,"pm-ultra-hip.png",match(handgun,0,0,true,0,0,0,false,0,0,false,false));
        BufferedImage previews=blank(630,210);
        Graphics2D pG=previews.createGraphics();pG.setColor(new Color(0x142331));pG.fillRect(0,0,630,210);
        pG.setFont(new Font("SansSerif",Font.BOLD,11));pG.setColor(new Color(0xcdeff0));
        pG.drawString("HOST PROBE / 210×100 card • quiet / quiet / dual",8,15);
        pG.drawImage(preview(id,1,210,100,false,true),0,29,null);
        pG.drawImage(preview(p,0,210,100,true,true),210,29,null);
        pG.drawImage(preview(d,1,210,100,false,false),420,29,null);
        pG.drawString("M24 / MIN",12,142);pG.drawString("P90 / ULTRA",222,142);pG.drawString("2DesertEagle / MIN",432,142);
        pG.dispose();write(root,"held-preview-small.png",previews);
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0)frames(new File(args[0]));
        probes();
    }
}
