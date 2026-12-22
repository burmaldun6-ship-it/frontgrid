package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Compile-time adapter. Emits only exterior illustration data, not game actions or simulation. */
public final class StudioExport {
    private static String q(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\"";}
    private static String col(int rgb){return String.format(Locale.ROOT,"#%06x",rgb&0xffffff);}
    private static final class Vertices implements NpcHeldMesh.Sink {
        float[] v=new float[1800]; int n;
        public void vert(float x,float y,float z,float r,float g,float b){
            if(n+6>v.length)v=Arrays.copyOf(v,v.length*2);
            v[n++]=x;v[n++]=y;v[n++]=z;v[n++]=r;v[n++]=g;v[n++]=b;
        }
    }
    private static int channel(float x){return Math.max(0,Math.min(255,Math.round(255*x)));}
    /** Two exact append calls, keyed by stable catalogue order: xyz + RGB for both finishes. */
    private static void mesh(Path dir,int slot)throws IOException{
        Vertices a=new Vertices(),b=new Vertices();
        NpcHeldMesh.append(a,slot,0,0,0,0,0);NpcHeldMesh.append(b,slot,1,0,0,0,0);
        if(a.n==0||a.n!=b.n||a.n%18!=0)throw new IOException("unpaired geometry at "+slot);
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(dir.resolve("mesh.bin"))))){
            out.writeInt(a.n/6);out.writeBoolean(NpcHeldMesh.hasSecond(slot));
            for(int i=0;i<a.n;i+=6){
                for(int k=0;k<3;k++){
                    if(!Float.isFinite(a.v[i+k])||a.v[i+k]!=b.v[i+k])throw new IOException("finish changed geometry");
                    out.writeFloat(a.v[i+k]);
                }
                for(int k=3;k<6;k++)out.writeByte(channel(a.v[i+k]));
                for(int k=3;k<6;k++)out.writeByte(channel(b.v[i+k]));
            }
        }
    }
    // Sidecar deliberately leaves mesh.bin byte-for-byte compatible with older
    // studio readers and the world renderer. One copy of the artist coordinates is
    // sufficient for both instances of a paired prop.
    private static void writeColor(DataOutputStream out,int rgb)throws IOException{
        out.writeByte(rgb>>>16);out.writeByte(rgb>>>8);out.writeByte(rgb);
    }
    private static void finish(Path dir,int slot)throws IOException{
        PropSculpt.Model m=PropSculpt.model(slot);
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(dir.resolve("finish.bin"))))){
            out.writeInt(0x46474631); // FGF1
            out.writeInt(m.faces.length);
            for(int i=0;i<m.faces.length;i++){
                PropSculpt.Face f=m.faces[i];out.writeByte(f.material);
                writeColor(out,m.flat[0][i]);writeColor(out,m.flat[1][i]);
                for(PropSculpt.Pt p:new PropSculpt.Pt[]{f.a,f.b,f.c}){
                    float u=SculptFinish.u(m,p),v=SculptFinish.v(m,f,p);
                    if(!Float.isFinite(u)||!Float.isFinite(v))throw new IOException("Invalid illustration coordinate "+slot);
                    out.writeFloat(u);out.writeFloat(v);
                }
            }
        }
    }
    private interface Painter {void draw(Canvas c,Paint p);}
    private static void image(Path out,int w,int h,Painter painter)throws IOException{
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Canvas c=new Canvas(im);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        painter.draw(c,p);
        if(c.depth()!=0)throw new IOException("unbalanced Canvas at "+out);
        c.dispose();
        if(!ImageIO.write(im,"png",out.toFile()))throw new IOException("PNG writer required");
    }
    private static void gameView(Canvas c,Paint p,int slot,int style,int W,int H,float focus,boolean detail){
        float s=TouchLayout.hudScale(W,H),w=W/s,h=H/s;
        Arsenal.Weapon gun=Arsenal.ALL[slot];
        boolean precision=gun.group==Arsenal.PRECISION;
        float optic=ScopeArt.amount(precision,focus),reflex=RifleOpticArt.amount(RifleOpticArt.supports(gun),focus,0);
        float zoom=AimTuning.zoom(focus);
        c.save();c.scale(s,s);
        if(optic<.994f)Arsenal.drawHeld(c,p,slot,style,PropHudPose.x(w,false,focus),PropHudPose.y(h,focus,optic,reflex)-RifleOpticArt.mountLift(w,h,reflex,focus,slot,false),
                PropHudPose.scale(w,h,focus),0,0,detail,false,false,0,0,focus);
        if(optic>.002f)new ScopeArt().draw(c,w,h,76,zoom,focus,.65f,.57f,optic);
        if(reflex>.002f)new RifleOpticArt().drawMounted(c,w,h,reflex,focus,slot,false,0,0,0,false);
        ReticleArt.draw(c,p,w*.5f,h*.5f,w,h,76,zoom,focus,precision,.65f,.57f,false,reflex);
        c.restore();
    }
    private static void paintings(Path d,int slot,int style,boolean detail)throws IOException{
        String tag=(detail?"h":"l")+style;
        image(d.resolve("card"+tag+".png"),800,300,(c,p)->Arsenal.drawHeldPreview(c,p,slot,style,0,0,800,300,detail,false));
        image(d.resolve("hip"+tag+".png"),960,520,(c,p)->gameView(c,p,slot,style,960,520,0,detail));
        image(d.resolve("ads"+tag+".png"),960,520,(c,p)->gameView(c,p,slot,style,960,520,1,detail));
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("Expected output directory");
        Path root=Files.createDirectories(Path.of(args[0]));
        ArrayList<String> scales=new ArrayList<>(),items=new ArrayList<>();
        Settings settings=new Settings(new android.content.Context());
        for(int p=0;p<Settings.PRESETS.length;p++){
            settings.applyPreset(p);
            scales.add("{\"name\":"+q(Settings.PRESETS[p])+",\"scale\":"+settings.renderScale+",\"detail\":"+settings.detail+"}");
        }
        for(int i=0;i<Arsenal.ALL.length;i++){
            Arsenal.Weapon item=Arsenal.ALL[i];Path d=Files.createDirectories(root.resolve(item.id));
            mesh(d,i);finish(d,i);ArrayList<String> skins=new ArrayList<>();
            for(int j=0;j<item.skins.length;j++){
                Arsenal.Skin skin=item.skins[j];
                skins.add("{\"name\":"+q(skin.name)+",\"base\":"+q(col(skin.base))+",\"accent\":"+q(col(skin.accent))+",\"pattern\":"+skin.pattern+"}");
                paintings(d,i,j,false);paintings(d,i,j,true);
            }
            items.add("{\"id\":"+q(item.id)+",\"name\":"+q(item.name)+",\"group\":"+q(Arsenal.GROUP_LABELS[item.group])+
                ",\"skins\":["+String.join(",",skins)+"]}");
        }
        Files.writeString(root.resolve("catalog.json"),"{\"quality\":["+String.join(",",scales)+"],\"items\":["+String.join(",",items)+"]}",StandardCharsets.UTF_8);
        System.out.println("Exported "+items.size()+" production meshes × two finishes; both detail levels, card / hip / ADS game views.");
    }
}
