package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.imageio.ImageIO;

/** Independent proof: both finishes through both production drawing entrypoints for every slot.
 * Visual review uses matched, neutral host backgrounds, not Android or live gameplay. */
public final class CatalogVisualMatrix {
    private static final int CARD_W=688,CARD_H=149, W=1024,H=462;
    private static Rectangle heldCrop;
    private static final Color BG=new Color(0x121c25), PANEL=new Color(0x1d2b37),
        TYPE=new Color(0xe4ebe5), ACCENT=new Color(0x9be1cc), MUTED=new Color(0xa6bac4);
    private static final class Pair {
        final int slot;
        final Arsenal.Weapon gun;
        final BufferedImage[] sides=new BufferedImage[2], held=new BufferedImage[2];
        Rectangle sideBound,heldBound;
        Pair(int slot){this.slot=slot;gun=Arsenal.ALL[slot];}
    }
    private static BufferedImage blank(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}
    private static void must(boolean pass,String what){if(!pass)throw new AssertionError(what);}
    private static void write(BufferedImage b,Path p)throws IOException{
        must(ImageIO.write(b,"png",p.toFile()),"PNG writer");
    }
    private static BufferedImage side(int slot,int skin){
        BufferedImage b=blank(CARD_W,CARD_H);
        Canvas c=new Canvas(b);
        Arsenal.drawHeldPreview(c,new Paint(Paint.ANTI_ALIAS_FLAG),slot,skin,0,0,CARD_W,CARD_H,true,false);
        must(c.depth()==0,"Preview left Canvas stack open");
        c.dispose();
        return b;
    }
    private static BufferedImage held(int slot,int skin){
        BufferedImage b=blank(W,H);Canvas c=new Canvas(b);
        float s=Math.max(.42f,Math.min(W/954f,H/502f)),a=W/s,h=H/s;
        c.save();c.scale(s,s);
        Arsenal.drawHeld(c,new Paint(Paint.ANTI_ALIAS_FLAG),slot,skin,a*.5f+110f,h+45f,
            Math.min(a/1040f,h/620f),0,0,true,false,false,0,0,0);
        c.restore();
        must(c.depth()==0,"Held view left Canvas stack open");
        c.dispose();
        return b;
    }
    private static Rectangle bounds(BufferedImage b){
        int l=b.getWidth(),r=-1,t=b.getHeight(),d=-1;
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if((b.getRGB(x,y)>>>24)>132){
            l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);d=Math.max(d,y);
        }
        must(r>=l&&d>=t,"empty view");
        return new Rectangle(l,t,r-l+1,d-t+1);
    }
    private static BitSet mask(BufferedImage b,Rectangle r){
        BitSet bits=new BitSet(96*72);
        for(int y=0;y<72;y++) for(int x=0;x<96;x++){
            int u=r.x+Math.min(r.width-1,((2*x+1)*r.width)/192);
            int v=r.y+Math.min(r.height-1,((2*y+1)*r.height)/144);
            if((b.getRGB(u,v)>>>24)>132)bits.set(y*96+x);
        }
        return bits;
    }
    private static long changed(BufferedImage a,BufferedImage b){
        long n=0;
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)
            if(a.getRGB(x,y)!=b.getRGB(x,y))n++;
        return n;
    }
    private static Graphics2D make(BufferedImage b){
        Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(BG);g.fillRect(0,0,b.getWidth(),b.getHeight());
        return g;
    }
    private static void txt(Graphics2D g,String s,int x,int y,int size,Color color,boolean bold){
        g.setColor(color);g.setFont(new Font("SansSerif",bold?Font.BOLD:Font.PLAIN,size));g.drawString(s,x,y);
    }
    private static void sideTile(Graphics2D g,BufferedImage b,int x,int y,int w,int h){
        g.setColor(PANEL);g.fillRect(x,y,w,h);
        g.drawImage(b,x,y,w,h,null);
    }
    private static void heldTile(Graphics2D g,BufferedImage b,int x,int y,int w,int h){
        // Flat, constant stage behind the transparent foreground, equal for all models.
        g.setPaint(new GradientPaint(x,y,new Color(0x657980),x,y+h,new Color(0x43555e)));
        g.fillRect(x,y,w,h);
        Rectangle r=heldCrop;
        float zoom=Math.min(w/(float)r.width,h/(float)r.height);
        int ww=Math.round(r.width*zoom),hh=Math.round(r.height*zoom);
        int xx=x+(w-ww)/2, yy=y+(h-hh)/2;
        g.drawImage(b,xx,yy,xx+ww,yy+hh,r.x,r.y,r.x+r.width,r.y+r.height,null);
    }
    private static BufferedImage individual(Pair p){
        BufferedImage b=blank(1232,450);
        Graphics2D g=make(b);
        txt(g,String.format(Locale.ROOT,"%02d  ·  %s",p.slot+1,p.gun.name),22,30,27,TYPE,true);
        txt(g,"Frontgrid  •  "+Arsenal.GROUP_LABELS[p.gun.group]+"  /  хостовый рендер, не снимок Android",23,53,14,MUTED,false);
        txt(g,"АРСЕНАЛ · 688×149",22,80,14,ACCENT,true);
        txt(g,"В РУКАХ · КАДР ИЗ 1024×462",718,80,14,ACCENT,true);
        for(int k=0;k<2;k++){
            int y=93+k*173;
            sideTile(g,p.sides[k],22,y,688,149);
            heldTile(g,p.held[k],718,y,488,149);
            txt(g,p.gun.skins[k].name,22,y+166,14,TYPE,true);
        }
        g.dispose();
        return b;
    }
    private static BufferedImage group(List<Pair> all,int group){
        ArrayList<Pair> list=new ArrayList<>();
        for(Pair p:all)if(p.gun.group==group)list.add(p);
        int cols=2, xStep=596, yStep=218;
        BufferedImage b=blank(xStep*cols+32,77+((list.size()+cols-1)/cols)*yStep);
        Graphics2D g=make(b);
        txt(g,Arsenal.GROUP_LABELS[group]+" / "+list.size(),18,38,27,TYPE,true);
        txt(g,"Frontgrid · Арсенал (слева) и форма в руках (справа) · два скина · хостовый рендер",19,62,14,MUTED,false);
        for(int i=0;i<list.size();i++){
            int x=18+i%cols*xStep,y=81+i/cols*yStep;
            Pair p=list.get(i);
            txt(g,String.format(Locale.ROOT,"%02d  %s",p.slot+1,p.gun.name),x,y+21,19,ACCENT,true);
            for(int k=0;k<2;k++){
                int yy=y+32+k*89;
                sideTile(g,p.sides[k],x,yy,333,72);
                heldTile(g,p.held[k],x+340,yy,235,72);
                txt(g,p.gun.skins[k].name,x+8,yy+68,11,TYPE,false);
            }
        }
        g.dispose();
        return b;
    }
    public static void main(String[] args)throws Exception{
        must(args.length==1,"Expected output folder");
        Path root=Files.createDirectories(Paths.get(args[0]));
        Path models=Files.createDirectories(root.resolve("models"));
        ArrayList<Pair> all=new ArrayList<>();
        Set<BitSet> sideGeometry=new HashSet<>(),heldGeometry=new HashSet<>();
        ArrayList<BitSet> sideMasks=new ArrayList<>(),heldMasks=new ArrayList<>();
        ArrayList<String> csv=new ArrayList<>();
        csv.add("slot,id,name,group,side_width,side_height,held_x,held_y,held_width,held_height,side_finish_changes,held_finish_changes");
        Rectangle allHeld=null;
        for(int i=0;i<Arsenal.ALL.length;i++){
            Pair p=new Pair(i);all.add(p);
            for(int k=0;k<2;k++){p.sides[k]=side(i,k);p.held[k]=held(i,k);}
            p.sideBound=bounds(p.sides[0]);p.heldBound=bounds(p.held[0]);
            must(p.sideBound.x>=3&&p.sideBound.x+p.sideBound.width<CARD_W-3&&p.sideBound.y>=2
                &&p.sideBound.y+p.sideBound.height<CARD_H-2,"Arsenal clipping: "+p.gun.name);
            must(p.heldBound.x>10&&p.heldBound.x+p.heldBound.width<W-10&&p.heldBound.y>10,
                "Held view clipping outside lower sleeve: "+p.gun.name);
            Rectangle bothHeld=p.heldBound.union(bounds(p.held[1]));
            allHeld=allHeld==null?bothHeld:allHeld.union(bothHeld);
            long sc=changed(p.sides[0],p.sides[1]),hc=changed(p.held[0],p.held[1]);
            must(sc>200&&hc>140,"Both finishes must visibly change pixels: "+p.gun.name);
            BitSet sideMask=mask(p.sides[0],p.sideBound),heldMask=mask(p.held[0],p.heldBound);
            sideMasks.add(sideMask);heldMasks.add(heldMask);
            must(sideGeometry.add(sideMask),"Duplicate normalized Arsenal silhouette: "+p.gun.name);
            must(heldGeometry.add(heldMask),"Duplicate normalized first-person silhouette: "+p.gun.name);
            csv.add(String.format(Locale.ROOT,"%d,%s,%s,%s,%d,%d,%d,%d,%d,%d,%d,%d",i+1,p.gun.id,p.gun.name,
                Arsenal.GROUP_LABELS[p.gun.group],p.sideBound.width,p.sideBound.height,p.heldBound.x,p.heldBound.y,
                p.heldBound.width,p.heldBound.height,sc,hc));
        }
        must(all.size()==48,"Expected all 48 original game entries");
        allHeld.grow(18,14);
        heldCrop=allHeld.intersection(new Rectangle(0,0,W,H));
        for(Pair p:all){
            String name=String.format(Locale.ROOT,"%02d-%s.png",p.slot+1,p.gun.id);
            write(individual(p),models.resolve(name));
        }
        for(int g=0;g<Arsenal.GROUP_LABELS.length;g++)write(group(all,g),root.resolve("group-"+g+".png"));
        Files.write(root.resolve("catalog-matrix.csv"),csv,StandardCharsets.UTF_8);
        nearest("Arsenal",all,sideMasks);
        nearest("First person",all,heldMasks);
        System.out.println("PASS catalog-visual-matrix: 48 full model cards, 7 group sheets, 192 renders, 48 unique normalized masks in each view, no menu/screen clipping and both skins.");
    }
    private static void nearest(String label,List<Pair> all,List<BitSet> masks){
        int left=-1,right=-1;float min=1;
        for(int a=0;a<masks.size();a++)for(int b=a+1;b<masks.size();b++){
            BitSet inter=(BitSet)masks.get(a).clone(),union=(BitSet)inter.clone();
            inter.and(masks.get(b));union.or(masks.get(b));
            float delta=1-inter.cardinality()/(float)union.cardinality();
            if(delta<min){left=a;right=b;min=delta;}
        }
        System.out.printf(Locale.ROOT,"%s closest normalized pair: %s vs %s differs %.1f%% of joint alpha.%n",
            label,all.get(left).gun.name,all.get(right).gun.name,min*100f);
    }
}
