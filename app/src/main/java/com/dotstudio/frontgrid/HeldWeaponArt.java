package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Original first-person arcade props. Coordinates describe screen art only, not real equipment. */
final class HeldWeaponArt {
    private static final int ONE=0, SHORT=1, STANDARD=2, WIDE=3, PAIR=4, ACCORD=5, IRIS=6, BELL=7,
        GLASS=8, ANCHOR=9, SLANT=10, WAVE=11, DECK=12, POD=13, DUO=14;
    private static final int EDGE=0xff121b23,
        CLOTH=0xff415264, CLOTH_DARK=0xff2b3644, GLOVE=0xff2a333c, GLOVE_LIT=0xff4b5964;
    private static final int COLD=0xff78909c;
    private static final class Form {
        final int shape,length,baseSpan,noseSpan,lift,grip,flag;
        Form(int shape,int length,int baseSpan,int noseSpan,int lift,int grip,int flag){
            this.shape=shape;this.length=length;this.baseSpan=baseSpan;this.noseSpan=noseSpan;
            this.lift=lift;this.grip=grip;this.flag=flag;
        }
    }
    private static Form f(int shape,int length,int base,int nose,int y,int grip,int flag){
        return new Form(shape,length,base,nose,y,grip,flag);
    }
    // Same append-only slot order as Arsenal; width and length are arbitrary viewport-art values.
    private static final Form[] FORMS={
        f(ONE,157,30,16,27,0,1), f(SHORT,190,34,13,28,92,3),
        f(STANDARD,234,32,12,33,124,0), f(WIDE,231,36,19,31,124,1),
        f(PAIR,183,25,13,25,90,3), f(ACCORD,216,34,11,36,108,5),
        f(IRIS,200,39,13,32,107,9), f(BELL,229,27,11,40,111,11),
        f(GLASS,265,30,10,35,147,0), f(GLASS,242,24,9,26,129,1),
        f(DECK,259,34,9,35,145,3), f(GLASS,274,27,11,31,153,5),
        f(ANCHOR,284,38,12,39,162,9),
        f(WAVE,254,51,17,31,127,3), f(WAVE,263,43,12,34,143,4),
        f(DECK,277,49,20,41,134,6),
        f(SLANT,253,26,10,27,137,1), f(STANDARD,253,36,13,39,131,2),
        f(STANDARD,242,30,14,29,133,7), f(DECK,244,28,12,28,137,7),
        f(SLANT,233,28,12,33,126,9), f(POD,239,35,11,28,117,6),
        f(POD,227,29,9,34,107,10), f(STANDARD,248,35,10,37,136,4),
        f(SHORT,225,31,15,28,118,6), f(DECK,259,30,14,31,139,8),
        f(WAVE,248,39,14,30,117,10), f(IRIS,241,35,17,34,128,12),
        f(PAIR,219,28,14,21,107,1), f(WIDE,249,29,15,28,137,4),
        f(IRIS,252,32,18,29,135,12), f(WIDE,240,35,17,34,117,6),
        f(SHORT,167,28,14,23,77,1), f(SHORT,196,26,11,30,102,4),
        f(DECK,188,30,12,32,96,7), f(POD,197,47,17,28,95,3),
        f(SLANT,204,34,15,29,102,11), f(WAVE,202,37,18,23,104,8),
        f(DUO,169,22,10,23,0,2),
        f(ONE,150,25,12,25,0,0), f(ONE,155,25,10,26,0,2),
        f(ONE,167,20,9,21,0,4), f(ONE,161,22,13,23,0,6),
        f(ONE,187,27,16,30,0,9), f(ONE,175,21,10,26,0,11),
        f(BELL,178,28,12,28,0,4), f(DUO,156,22,11,30,0,5),
        f(DUO,184,26,15,27,0,8)
    };

    private static final ThreadLocal<Frame> FRAMES=new ThreadLocal<Frame>(){
        @Override protected Frame initialValue(){return new Frame();}
    };
    private HeldWeaponArt(){}
    private static float unit(float x){return Math.max(0,Math.min(1,x));}
    private static float lerp(float one,float two,float a){return one+(two-one)*a;}
    private static int mix(int a,int b,float f){
        int r=a>>16&255,g=a>>8&255,k=a&255;
        return 0xff000000|((r+Math.round(((b>>16&255)-r)*f))<<16)
            |((g+Math.round(((b>>8&255)-g)*f))<<8)|(k+Math.round(((b&255)-k)*f));
    }

    private static final class Frame implements RosterArt.Project {
        Canvas c;Paint p;
        final Path path=new Path();
        Form f;
        RosterArt.Figure figure;
        StudioPropProfiles.Shape studio;
        float aim,length,ox,oy,bias,dx,dy,pitch,roll,spread;
        boolean detail;
        void bind(Canvas c,Paint p,Form f,RosterArt.Figure figure,float aim,boolean detail){
            this.c=c;this.p=p;this.f=f;this.aim=aim;this.detail=detail;
            this.figure=figure;studio=StudioPropProfiles.of(figure);
            length=f.length;bias=0;
            float compact=Math.max(0,218f-length);
            // Three-quarter hip view gives the stylized hull room to read. Smoothly approach the
            // established ADS nose pose instead of swinging the marker or camera with the prop.
            ox=lerp(24,0,aim);oy=lerp(-106f-compact*.27f,-75f-compact*.76f,aim);
            if(figure.compact)oy-=19f;
            dx=lerp(-studio.yaw-compact*.0010f,-.015f,aim);dy=lerp(-studio.rise,-.84f,aim);
            roll=lerp(.30f+(studio.relief-1)*.33f,.025f,aim);
            pitch=lerp(1.13f,.98f,aim);spread=lerp(1.32f,1.12f,aim);
        }
        // Continuous projected depth. The rail spine stays at its established forward endpoint
        // in full ADS; the hip-side pane and width remain genuinely foreshortened.
        float taper(float z){return 1f/(1f+z/(length+62f)*lerp(.31f,.29f,aim));}
        float axis(float z){return lerp(taper(z),1f,.30f+.70f*aim);}
        float artZ(float planeX){
            float q=(planeX-figure.lo)/(figure.hi-figure.lo);
            float seat=figure.compact?.065f:.185f;
            return length*(q-seat)/(1f-seat);
        }
        float artY(float planeY){
            float hip=1f-aim;
            float side=figure.compact?.69f:.59f;
            float relief=side+(.09f+.23f*(studio.relief-1f))*hip;
            return f.lift*.28f-(planeY-figure.tipY)*relief;
        }
        float artWidth(float z,float side){
            float a=unit(z/length);
            float span=lerp(f.baseSpan*.64f,f.noseSpan*.67f,a*a);
            if(figure.compact)span+=4.5f;
            return span*lerp(studio.mass(a),1f,.34f*aim)*side;
        }
        @Override public float imageX(float px,float py,float side){
            float z=artZ(px);return x(artWidth(z,side),artY(py),z);
        }
        @Override public float imageY(float px,float py,float side){
            float z=artZ(px);return y(artWidth(z,side),artY(py),z);
        }
        void drawBody(Arsenal.Skin skin,boolean echo){
            RosterArt.held(c,p,figure,this,skin,detail,echo);
        }
        float x(float x,float y,float z){return ox+bias+dx*z*axis(z)+(x*spread+y*lerp(.135f,0,aim))*taper(z);}
        float y(float x,float y,float z){return oy+dy*z*axis(z)+(x*roll-y*pitch)*taper(z);}
        void ink(int colour){p.setStyle(Paint.Style.FILL);p.setColor(colour);}
        void open(float x,float y){path.rewind();path.moveTo(x,y);}
        void v(float x,float y){path.lineTo(x,y);}
        void close(int color){path.close();ink(color);c.drawPath(path,p);}
        void line(int color,float w,float x,float y,float tx,float ty){
            ink(color);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,tx,ty,p);
        }

    }

    private static void sleeve(Frame v,float cx,float cy,boolean support,boolean duo,boolean mainFront){
        // Illustrated clothing and finger silhouettes are anchored to the projected grip, not a shared sticker.
        float bx=support?(duo?cx-37:Math.min(-113,cx-58)):Math.max(125,cx+61);
        float startY=support?62:54;
        float s=support?-1:1;
        if(!mainFront){
            float foldX=cx+s*(support?23:27),foldY=cy+52;
            v.open(bx-39,startY);v.v(bx+44,startY);
            v.v(foldX+17,foldY);v.v(cx+18,cy+16);v.v(cx+15,cy+5);
            v.v(cx-16,cy+5);v.v(cx-18,cy+19);v.v(foldX-19,foldY+4);v.close(EDGE);
            v.open(bx-34,startY);v.v(bx+38,startY);v.v(foldX+13,foldY+1);
            v.v(cx+13,cy+15);v.v(cx+12,cy+8);v.v(cx-13,cy+7);v.v(cx-14,cy+19);v.v(foldX-15,foldY+3);
            v.close(CLOTH_DARK);
            v.open(bx-24,startY);v.v(bx+16,startY);v.v(foldX+4,foldY+2);v.v(cx+6,cy+18);
            v.v(cx-8,cy+14);v.v(foldX-10,foldY+4);v.close(CLOTH);
            v.line(mix(CLOTH,COLD,.42f),2,foldX-10,foldY,cx-7,cy+17);
            v.open(cx-16,cy+19);v.v(cx-11,cy+9);v.v(cx+12,cy+7);v.v(cx+15,cy+14);v.v(cx+10,cy+22);
            v.v(cx-10,cy+27);v.close(mix(CLOTH_DARK,EDGE,.36f));
            return;
        }
        float gripW=support?16.5f:20.5f;
        v.open(cx-gripW,cy-4);v.v(cx-gripW+2,cy-17);v.v(cx-7,cy-23);v.v(cx+8,cy-22);
        v.v(cx+gripW,cy-13);v.v(cx+gripW+2,cy+7);v.v(cx+9,cy+17);v.v(cx-8,cy+14);v.close(EDGE);
        v.open(cx-gripW+3,cy-3);v.v(cx-gripW+5,cy-14);v.v(cx-6,cy-19);v.v(cx+7,cy-18);
        v.v(cx+gripW-3,cy-12);v.v(cx+gripW-2,cy+6);v.v(cx+8,cy+13);v.v(cx-8,cy+10);
        v.close(GLOVE);
        v.open(cx-13,cy-11);v.v(cx-5,cy-16);v.v(cx+8,cy-15);v.v(cx+13,cy-9);
        v.v(cx+5,cy-4);v.v(cx-9,cy-5);v.close(GLOVE_LIT);
        v.open(cx-12,cy-3);v.v(cx+2,cy-2);v.v(cx+12,cy+4);v.v(cx+7,cy+10);
        v.v(cx-7,cy+10);v.close(mix(GLOVE,EDGE,.32f));
        float thumb=support?1:-1;
        v.open(cx+thumb*4,cy+4);v.v(cx+thumb*11,cy-7);v.v(cx+thumb*18,cy-8);
        v.v(cx+thumb*20,cy-3);v.v(cx+thumb*16,cy+5);v.v(cx+thumb*8,cy+12);
        v.close(mix(GLOVE,GLOVE_LIT,.74f));
        if(v.detail){
            for(int j=0;j<3;j++)
                v.line(mix(GLOVE,GLOVE_LIT,.71f),1.35f,cx-10+j*6.7f,cy-8,cx-7+j*7,cy+2);
            v.line(mix(GLOVE_LIT,COLD,.39f),1.3f,cx+thumb*12,cy-5,cx+thumb*17,cy-5.8f);
        }
    }

    static void draw(Canvas c,Paint p,int slot,int skin,float x,float y,float scale,float kick,
                     float reload,boolean detail,boolean flash,boolean quiet,int transition,
                     float progress,float aim,boolean left){
        final Arsenal.Weapon w=Arsenal.ALL[slot];
        Form f=FORMS[slot];
        Arsenal.Skin s=w.skins[skin];
        Frame v=FRAMES.get();
        aim=unit(aim);
        v.bind(c,p,f,RosterArt.figure(slot),aim,detail);
        boolean duo=f.shape==DUO;
        final boolean aa=p.isAntiAlias();
        final int color=p.getColor();
        final float stroke=p.getStrokeWidth();
        final Paint.Style style=p.getStyle();
        final Paint.Cap cap=p.getStrokeCap();
        c.save();p.setAntiAlias(true);c.translate(x,y);c.scale(scale,scale);
        quiet=w.supportsQuietModule&&quiet;
        if(!w.supportsQuietModule)transition=QuietModuleState.IDLE;
        if((quiet||transition!=QuietModuleState.IDLE)&&aim>.1f)v.oy+=12f*aim;
        float pose=QuietModuleArt.pose(transition,progress);
        float reset=(float)Math.sin(unit(reload)*Math.PI);
        float bump=unit(kick);
        float rear=10+Math.min(16,w.kickPitch*4.4f);
        float twitch=(f.flag%5-2)*1.5f;
        // Reload is a compact dip and roll, leaving room for the visible model at the bottom of the screen.
        float half=left?-1:1;
        c.translate(bump*twitch+half*(reset*12-9*pose),bump*rear+reset*(f.grip==0?29:41)+7*pose);
        c.rotate(bump*(f.flag%3==0?-4.1f:3.1f)+half*(reset*(duo?13:18)-8*pose));
        // Only the prop and hand strokes are reflected; screen-space recoil is above the reflection.
        if(left)c.scale(-1,1);

        if(duo){
            dual(v,s,reset);
        }else{
            RosterArt.Figure shape=v.figure;
            float mX=v.imageX(shape.gripX,shape.gripY,.74f)+2,mY=v.imageY(shape.gripX,shape.gripY,.74f)+13;
            final boolean support=f.grip>0;
            float oX=v.imageX(shape.supportX,shape.supportY,-.58f)-reset*4;
            float oY=v.imageY(shape.supportX,shape.supportY,-.58f)+15+reset*5;
            if(support)sleeve(v,oX,oY,true,false,false);
            sleeve(v,mX,mY,false,false,false);
            v.drawBody(s,false);
            if(support)sleeve(v,oX,oY,true,false,true);
            sleeve(v,mX,mY,false,false,true);
        }

        // Re-anchor the unchanged effects and digital capsule to the rendered nose and axis.
        float top=f.lift*.28f;
        float tipX=v.x(0,top,f.length),tipY=v.y(0,top,f.length);
        float beforeX=v.x(0,top,f.length-10),beforeY=v.y(0,top,f.length-10);
        float angle=(float)Math.toDegrees(Math.atan2(tipX-beforeX,beforeY-tipY));
        c.save();c.translate(tipX,tipY);c.rotate(angle);
        if(quiet||transition!=QuietModuleState.IDLE)
            QuietModuleArt.draw(c,p,0,0,quiet,transition,progress,detail);
        if(flash&&transition==QuietModuleState.IDLE){
            if(quiet)QuietModuleArt.flash(c,p,0,0,detail);
            else Arsenal.paintHeldPulse(c,p,slot,s,detail);
        }
        c.restore();c.restore();
        p.setAntiAlias(aa);p.setColor(color);p.setStrokeWidth(stroke);p.setStyle(style);p.setStrokeCap(cap);
        v.c=null;v.p=null;
    }

    private static void dual(Frame v,Arsenal.Skin s,float reset){
        float ox=v.ox,length=v.length,dx=v.dx;
        float gap=lerp(52,42,v.aim), sway=lerp(.23f,.10f,v.aim);
        for(int i=0;i<2;i++){
            boolean left=i==0;
            float sign=left?-1:1;
            v.ox=ox+sign*gap;
            v.length=left?length*.92f:length;
            v.dx=dx-sign*sway;
            float mX=v.imageX(v.figure.gripX,v.figure.gripY,sign*.59f);
            float mY=v.imageY(v.figure.gripX,v.figure.gripY,sign*.59f)+13+(left?reset*5:0);
            sleeve(v,mX,mY,left,true,false);
            v.drawBody(s,left);
            sleeve(v,mX,mY,left,true,true);
        }
        v.ox=ox;v.length=length;v.dx=dx;
    }
}
