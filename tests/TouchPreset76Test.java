package com.dotstudio.frontgrid;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import static com.dotstudio.frontgrid.TouchLayout.*;

/** Geometry/preferences and real vector rendering (host adapters). Match/Activity touch
 * integration is separately exercised by fullmap-tests.sh and native Android smoke. */
public final class TouchPreset76Test {
    static int checks,frames;
    static float smallest=Float.MAX_VALUE,minGap=Float.MAX_VALUE;
    static void yes(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
    static void near(float v,float w,String m){yes(Math.abs(v-w)<.02f,m+" "+v+" vs "+w);}
    static float radius(TouchLayout u,int i,boolean x){return (x?u.halfX[i]:u.halfY[i])*u.actual[i];}
    static void geometry(int width,int height,float dpiScale,int[] inset,float mapHeight){
        TouchLayout u=new TouchLayout(new Context());float scale=hudScale(width,height),wh=width/scale,hh=height/scale;
        float dp=48*dpiScale/scale;
        u.frame(wh,hh,inset[0]/scale,inset[1]/scale,inset[2]/scale,inset[3]/scale,mapHeight,Math.max(100,dp),Math.max(66,dp),dp);
        int mask=((1<<COUNT)-1)&~(1<<LOOK);
        String at=" @"+width+"x"+height+" "+Arrays.toString(inset)+" map="+mapHeight;
        for(int i=0;i<COUNT;i++){if(i==LOOK)continue;
            float rx=radius(u,i,true),ry=radius(u,i,false),target=2*Math.min(rx,ry)*scale/dpiScale;
            yes(target>=47.99f,"undersized "+NAMES[i]+at+" "+target);smallest=Math.min(smallest,target);
            yes(u.pick(mask,u.x[i],u.y[i])==i,"centre wrongly routed "+NAMES[i]+at);
            yes(u.x[i]-rx>=u.left-.02f&&u.x[i]+rx<=u.right+.02f&&u.y[i]-ry>=u.top-.02f&&u.y[i]+ry<=u.bottom+.02f,"inset "+NAMES[i]+at);
            for(int j=0;j<i;j++){if(j==LOOK)continue;
                float gx=Math.abs(u.x[i]-u.x[j])-rx-radius(u,j,true),gy=Math.abs(u.y[i]-u.y[j])-ry-radius(u,j,false);
                // Disjoint bounding boxes, even for controls that don't coexist in matches.
                float g=Math.max(gx,gy)*scale/dpiScale;
                yes(g>=.98f,"bounds touch "+NAMES[i]+" / "+NAMES[j]+at+" gap(dp)="+g);
                minGap=Math.min(minGap,g);
            }
        }
        // Every common combat action leaves a clear central drag region. Contextual buy card
        // is deliberately in the pre-round modal, not on the active-match crosshair.
        int common=mask&~((1<<BUY)|(1<<PREV)|(1<<NEXT));
        for(float dx:new float[]{-.07f,0,.07f})for(float dy:new float[]{-.05f,0,.05f}){
            float x=wh*(.5f+dx),y=hh*(.5f+dy);
            yes(u.hit(LOOK,x,y)&&u.pick(common,x,y)==-1,"central look blocked"+at);
        }
        frames++;
    }
    static void migration(){
        Context c=new Context();SharedPreferences p=c.getSharedPreferences("frontgrid_settings_v1",Context.MODE_PRIVATE);
        // Historical 0.7.5: explicit saved default, custom long-press/drag location, and a
        // size/alpha edit applied without moving the default control.
        p.edit().putFloat("touch2.jump.x",-1).putFloat("touch2.jump.y",-1)
          .putFloat("touch2.hand.x",.45f).putFloat("touch2.hand.y",.72f).putFloat("touch2.hand.size",1.24f).putFloat("touch2.hand.alpha",.43f)
          .putFloat("touch2.reload.x",-1).putFloat("touch2.reload.y",-1).putFloat("touch2.reload.size",.84f)
          .putFloat("touch2.reload.alpha",.65f).apply();
        TouchLayout v=new TouchLayout(c);v.frame(1106,502,31,9,22,6,129,100,66,69);
        near(v.x[HAND],v.left+.45f*(v.right-v.left),"legacy hand x");near(v.y[HAND],v.top+.72f*(v.bottom-v.top),"legacy hand y");
        near(v.factor[HAND],1.24f,"legacy scale");near(v.alpha[HAND],.43f,"legacy opacity");
        near(v.factor[RELOAD],.84f,"stationary custom size");near(v.alpha[RELOAD],.65f,"stationary opacity");
        yes(!v.moved(JUMP)&&!v.moved(RELOAD)&&v.moved(HAND),"incorrect migration of sentinel");
        TouchLayout fresh=new TouchLayout(new Context());fresh.frame(1106,502,31,9,22,6,129,100,66,69);
        near(v.x[JUMP],fresh.x[JUMP],"default upgrade x");near(v.y[JUMP],fresh.y[JUMP],"default upgrade y");
        float x=v.x[HAND];v.move(HAND,640,320);v.opacity(HAND,27);v.size(HAND,153);
        TouchLayout abandoned=new TouchLayout(c);abandoned.frame(1106,502,31,9,22,6,129,100,66,69);
        near(abandoned.x[HAND],x,"Cancel draft mutated pref");
        v.store();abandoned.load();near(abandoned.x[HAND],640,"Save x");near(abandoned.y[HAND],320,"Save y");
        near(abandoned.alpha[HAND],.27f,"Save alpha");near(abandoned.factor[HAND],1.53f,"Save size");
        v.reset(JUMP);near(v.alpha[HAND],.27f,"reset one affected another");v.resetAll();v.store();abandoned.load();
        yes(!abandoned.moved(HAND),"reset saved coordinates");near(abandoned.alpha[HAND],1,"reset alpha");near(abandoned.factor[HAND],1,"reset size");
    }
    static void iconPixels(){
        HudGlyph ink=new HudGlyph();HashSet<Integer> fingerprints=new HashSet<>();
        for(int i=0;i<COUNT;i++){
            BufferedImage im=new BufferedImage(56,56,BufferedImage.TYPE_INT_ARGB);Canvas c=new Canvas(im);
            ink.draw(c,i,28,28,40,0xffeeeeee);c.dispose();int[] pix=im.getRGB(0,0,56,56,null,0,56);int visible=0;
            for(int y=0;y<56;y++)for(int x=0;x<56;x++)if((pix[y*56+x]>>>24)>70){
                visible++;yes(x>=5&&x<51&&y>=5&&y<51,"glyph cropped "+NAMES[i]);
            }
            yes(visible>=65,"empty icon "+NAMES[i]);yes(fingerprints.add(Arrays.hashCode(pix)),"duplicate symbols "+NAMES[i]);
        }
    }
    public static void main(String[] args){
        for(float[] d:new float[][]{{2048,922,2.75f},{1280,720,2},{1024,768,1.5f},{1024,462,1},{640,360,1},{1600,720,2.5f}}){
            int w=(int)d[0],h=(int)d[1];float den=d[2];
            for(int[] edge:new int[][]{{0,0,0,0},{(int)(22*den),0,0,0},{0,0,(int)(32*den),0},{(int)(14*den),(int)(5*den),(int)(12*den),(int)(14*den)}})
                for(float mini:new float[]{48*den/hudScale(w,h),103,137})geometry(w,h,den,edge,mini);
        }
        migration();iconPixels();
        System.out.printf(java.util.Locale.ROOT,"PASS %d layouts, %d assertions, all 17 distinct icons. Smallest target %.2fdp; minimum disjoint bounding-box gap %.2fdp. Legacy layout, save, cancel and reset preserved.%n",frames,checks,smallest,minGap);
    }
}
