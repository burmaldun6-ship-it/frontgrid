package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** A short, open arcade viewfinder. It never masks, resizes or samples the arena. */
final class RifleOpticArt {
    private static final int CARBON=0xff121c24, DEEP=0xff080f18, BRIDGE=0xff263640,
        FACET=0xff3d545e, EDGE=0xff819a9d, LOWER=0xff50666f,
        GLASS=0x408ae5d8, GLASS_LIP=0x284edbbd, SIGNAL=0xffffc176, SIGNAL_DARK=0xffac7153;
    private static final float[] SHELL={-63,-32,-53,-44,-43,-48,43,-48,53,-44,63,-32,
        70,24,65,41,50,48,31,50,22,61,-22,61,-31,50,-50,48,-65,41,-70,24};
    // The opposite winding cuts a real transparent hole in the viewport-art hull.
    private static final float[] WINDOW={-56,22,-50,31,-39,34,39,34,50,31,56,22,
        51,-25,44,-35,37,-38,-37,-38,-44,-35,-51,-25};
    private static final float[] TOE={-32,40,32,40,33,49,26,61,17,61,13,91,-13,91,-17,61,-26,61,-33,49};
    private static final float[] TOE_TOP={-26,46,26,46,23,56,14,57,9,83,-9,83,-14,57,-23,56};
    private static final float[] TOE_INSET={-14,57,14,57,9,83,-9,83};
    private static final float[] HEEL={-42,37,42,37,50,43,42,47,-42,47,-50,43};
    private static final float[] LEFT_GLASS={-51,-24,-44,-35,-38,-38,-21,-38,-39,-34,-48,-23,-53,8};
    private static final float[] RIGHT_GLASS={47,27,54,20,50,-10,51,-3,56,22,50,31,35,34};
    private static final float[] L_CORNER={-67,24,-61,-19,-58,-19,-63,24,-59,37,-50,43,-51,47,-64,41};
    private static final float[] R_CORNER={62,-25,70,24,65,41,51,47,50,44,61,37,66,23};
    private static final float[] TOP_SHADE={-56,-39,-51,-45,-43,-48,43,-48,53,-44,56,-40,44,-42,-43,-42};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();

    static boolean supports(Arsenal.Weapon w){return w.group==Arsenal.RIFLE||"contour4".equals(w.id);}
    static float amount(boolean rifle,float focus,float reloadPhase){
        if(!rifle)return 0;
        float t=Math.max(0,Math.min(1,(focus-.10f)/.88f));
        float hold=1-.97f*(float)Math.sin(Math.PI*Math.max(0,Math.min(1,reloadPhase)));
        return t*t*(3-2*t)*hold;
    }
    private static int tint(int c,float a){return (Math.round((c>>>24)*a)<<24)|(c&0xffffff);}
    private static float unit(float x){return Math.max(0,Math.min(1,x));}

    /** Bare viewfinder for HUD-isolation tests and previews which do not draw a prop. */
    void draw(Canvas c,float w,float h,float amount,float focus){
        drawFrame(c,w,h,amount,focus,false,0,0,0);
    }
    // Illustration registrations for Contour and the twelve rifle entries, in catalog order.
    // These are the perspective drawing lengths and graphic variants in HeldWeaponArt, not world data.
    private static final int[] LENGTH={234,253,253,242,244,233,239,227,248,225,259,248,241};
    private static final int[] VARIANT={0,1,2,7,7,9,6,10,4,6,8,10,12};
    private static int index(int slot){return slot==2?0:slot>=16&&slot<=27?slot-15:-1;}
    private static float backY(float aim){return -151-11*aim;}
    // When the large ornamental token is shown, use its visible middle, not the invisible
    // centerline behind it. The normalized direction is the same one drawn at the model tip.
    private static float tokenOffset(SculptView.Camera cam,float end,boolean horizontal){
        float vx=cam.x(end,0,0)-cam.x(end-5,0,0), vy=cam.y(end,0,0)-cam.y(end-5,0,0);
        float d=(float)Math.sqrt(vx*vx+vy*vy);return d>.001f?(horizontal?vx:vy)/d:0;
    }
    /** Pure foreground composition, shared by the native view and Studio. A resting contact
     * approaches the short bottom rim while the real bob, kick and reload still play over it.
     * There is no latch, animation reset, projection of the world, or model shift on hip. */
    static float mountLift(float w,float h,float amount,float focus,int slot,boolean quiet){
        int i=index(slot);if(i<0||amount<=.002f)return 0;
        float a=unit(focus),weight=unit(amount),sz=PropHudPose.scale(w,h,a),end=PropSculpt.model(slot).xmax;
        boolean token=quiet&&Arsenal.ALL[slot].supportsQuietModule;
        SculptView.Camera cam=SculptView.hip(slot,a,LENGTH[i],0);
        float by=PropHudPose.y(h,a,0,amount)+sz*(backY(a)+(token&&a>.1f?12*a:0));
        float tipdy=token?tokenOffset(cam,end,false):0;
        float seat=by+sz*(token?cam.y(end,0,0)+29*tipdy:cam.y(end*.65f,0,0));
        float frame=h*.5f+31*(1-a)+(1-weight)*13,k=.91f+.09f*weight;
        float requested=Math.max(0,seat-(frame+k*79));
        // Keep the entire moving marker well above all foreground art. The sampled upper
        // envelope is deliberately conservative, especially for the long ornamental token.
        float top=Math.min(cam.y(end,1.9f,0),cam.y(end*.82f,PropSculpt.model(slot).ymax,0));
        if(token)top=Math.min(top,cam.y(end,0,0)+Math.min(0,tipdy)*68-4);
        float clearance=Math.max(0,by+sz*top-(h*.5f+23));
        return weight*Math.min(requested,clearance);
    }
    /** The caller explicitly identifies the prop and pose from this Canvas draw. No cached
     * endpoint can carry from another hand, round, viewport, or thread. */
    void drawMounted(Canvas c,float w,float h,float amount,float focus,int slot,boolean left,
                     float bob,float kick,float reload,boolean quiet){
        int i=index(slot);if(i<0||amount<=.002f)return;
        float a=unit(focus),reset=(float)Math.sin(unit(reload)*Math.PI),bump=unit(kick),hand=left?-1:1;
        float visualAim=a*(1-.76f*reset);
        float size=PropHudPose.scale(w,h,a),x=PropHudPose.x(w,left,a)+bob;
        float y=PropHudPose.y(h,a,0,amount)+Math.abs(bob)*.75f-mountLift(w,h,amount,a,slot,quiet);
        SculptView.Camera cam=SculptView.hip(slot,visualAim,LENGTH[i],0);
        float end=PropSculpt.model(slot).xmax;boolean token=quiet&&Arsenal.ALL[slot].supportsQuietModule;
        float ax=token?end:end*.65f;
        float posX=cam.x(ax,0,0)+(token?29*tokenOffset(cam,end,true):0);
        float posY=cam.y(ax,0,0)+(token?29*tokenOffset(cam,end,false):0);
        float lx=hand*(55*(1-visualAim)+posX);
        float ly=backY(visualAim)+(token&&a>.1f?12*a:0)+posY;
        int variant=VARIANT[i];double rot=Math.toRadians(hand*18*reset+bump*(variant%3==0?-4.1f:3.1f));
        float co=(float)Math.cos(rot),si=(float)Math.sin(rot);
        float dx=hand*reset*12+bump*(variant%5-2)*1.5f,dy=41*reset+bump*(10+Math.min(16,Arsenal.ALL[slot].kickPitch*4.4f));
        float sx=x+size*(dx+co*lx-si*ly),sy=y+size*(dy+si*lx+co*ly);
        float extent=Math.abs(cam.x(ax,0,1.7f)-cam.x(ax,0,0))*size;
        drawFrame(c,w,h,amount,a,true,sx,sy,Math.min(11,Math.max(3.2f,extent)+1.4f*bump+2*(1-a)));
    }
    private void drawFrame(Canvas c,float w,float h,float amount,float focus,boolean mounted,float sx,float sy,float span){
        if(amount<=.002f)return;
        c.save();
        // Keep the entire periphery untouched. The small prop settles onto the fixed aim center.
        float entry=1-unit(focus);
        float px=w*.5f+19f*entry,py=h*.5f+31f*entry+(1-amount)*13f,k=.91f+.09f*amount;
        c.translate(px,py);c.scale(k,k);
        p.setStyle(Paint.Style.FILL);
        if(mounted)drawSaddle(c,(sx-px)/k,(sy-py)/k,span/k,amount);
        poly(c,TOE,DEEP,amount);poly(c,TOE_TOP,FACET,amount);
        poly(c,TOE_INSET,BRIDGE,amount);
        path.rewind();contour(SHELL);contour(WINDOW);
        p.setColor(tint(CARBON,amount));c.drawPath(path,p);
        poly(c,TOP_SHADE,BRIDGE,amount);
        poly(c,L_CORNER,FACET,amount);poly(c,R_CORNER,BRIDGE,amount);
        poly(c,HEEL,LOWER,amount);

        // A light catching two edges of the glass, not a tint over the world in its center.
        poly(c,LEFT_GLASS,GLASS,amount);poly(c,RIGHT_GLASS,GLASS_LIP,amount);
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(1.65f);p.setColor(tint(EDGE,amount));
        c.drawLine(-42,-45,42,-45,p);
        c.drawLine(-53,-39,-60,-30,p);c.drawLine(53,-39,60,-30,p);
        p.setStrokeWidth(1.45f);p.setColor(tint(LOWER,amount));
        c.drawLine(-38,49,-18,49,p);c.drawLine(38,49,18,49,p);
        p.setStrokeWidth(2.95f);p.setColor(tint(SIGNAL_DARK,amount));
        c.drawLine(-9,44,9,44,p);
        p.setStrokeWidth(1.85f);p.setColor(tint(SIGNAL,amount));
        c.drawLine(-7,43,7,43,p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    /** Three tapering facets join the old toe to the displayed prop's face. The aperture and
     * center are never touched. This is only a piece of foreground illustration. */
    private void drawSaddle(Canvas c,float x,float y,float w,float opacity){
        if(y<75)return;
        float top=76f, tip=y+3.3f, bend=top+(tip-top)*.48f, mid=x*.49f;
        float waist=Math.min(12f,Math.max(w+1.5f,8f));
        path.rewind();path.moveTo(-13.5f,top);path.lineTo(13.5f,top);
        path.lineTo(mid+waist,bend);path.lineTo(x+w+1f,tip);path.lineTo(x-w-1f,tip);path.lineTo(mid-waist,bend);path.close();
        p.setColor(tint(DEEP,opacity));c.drawPath(path,p);
        path.rewind();path.moveTo(-9.4f,top);path.lineTo(7.5f,top);
        path.lineTo(mid+waist*.55f,bend);path.lineTo(x+w*.40f,tip-.8f);path.lineTo(x-w*.77f,tip-.8f);path.lineTo(mid-waist*.72f,bend);path.close();
        p.setColor(tint(BRIDGE,opacity));c.drawPath(path,p);
        path.rewind();path.moveTo(-9.4f,top);path.lineTo(-5.4f,top);
        path.lineTo(mid-waist*.36f,bend);path.lineTo(x-w*.37f,tip-1.6f);path.lineTo(x-w*.75f,tip-1.6f);path.lineTo(mid-waist*.72f,bend);path.close();
        p.setColor(tint(FACET,opacity));c.drawPath(path,p);
    }
    private void poly(Canvas c,float[] points,int color,float opacity){
        path.rewind();contour(points);p.setColor(tint(color,opacity));c.drawPath(path,p);
    }
    private void contour(float[] a){
        path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.close();
    }
}
