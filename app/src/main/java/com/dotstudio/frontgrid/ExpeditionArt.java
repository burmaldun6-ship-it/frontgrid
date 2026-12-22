package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Forty screen-space polygon designs and eighty original decal layouts.
 * These are abstract game icons, not geometry for real mechanisms. */
final class ExpeditionArt {
    private static final int SHADE=0xff0a131b, INNER=0xff1a2734;
    private static final int[][] INKS={
        {0xff335b68,0xffa3e6ee,0xff55446c,0xfff8c5e1}, {0xff435a83,0xffbcf3f2,0xff865847,0xffffd6a0},
        {0xff554f81,0xffc6c1fe,0xff466c6f,0xffd5ffe2}, {0xff6a4c73,0xfff1cafd,0xff665735,0xfff4e3a8},
        {0xff3f566f,0xffe6f4fb,0xff624369,0xfff9bbeb}, {0xff716044,0xffffcf9b,0xff4b536b,0xffc3e3ed},
        {0xff573f4f,0xffffb29f,0xff486053,0xffc7eaad}, {0xff5d3b39,0xffeead84,0xff315c56,0xffb7e9ae},
        {0xff525773,0xffeed9ac,0xff406073,0xff98e8f3}, {0xff664e4c,0xfffbd1ab,0xff536544,0xffb6ef93},
        {0xff335956,0xffb1fbde,0xff62445c,0xffffbbcd}, {0xff475e66,0xffbdeaf4,0xff75434a,0xfffec9ac},
        {0xff795641,0xfffddbb3,0xff485c77,0xffa9e8f4}, {0xff425773,0xffa9d8fc,0xff735479,0xfff9c5e5},
        {0xff604177,0xffffd1f6,0xff4d6054,0xffceeab1}, {0xff566267,0xffe5e3db,0xff54537b,0xffb8cbff},
        {0xff385d56,0xfface8ce,0xff4b6879,0xffbcf6fe}, {0xff405d7a,0xffa6f1f3,0xff784d60,0xffffc3be},
        {0xff435468,0xffd8f8ff,0xff654049,0xffffc5ab}, {0xff454b7d,0xffd3d4ff,0xff815b3a,0xffffd994}
    };
    private static final class Shape {
        final float tx,ty,px,py,width,tilt,sway;
        final float[] hull;
        Shape(float tx,float ty,float px,float py,float width,float tilt,float sway,float[] hull){
            this.tx=tx;this.ty=ty;this.px=px;this.py=py;this.width=width;this.tilt=tilt;this.sway=sway;this.hull=hull;
        }
    }
    private static Shape shape(float tx,float ty,float px,float py,float width,float tilt,float sway,float... hull){
        return new Shape(tx,ty,px,py,width,tilt,sway,hull);
    }
    // tip, badge centre, badge scale, gesture tilt/sway, then face silhouette.
    private static final Shape[] FORMS={
        // Precision: needle window / stair-steps / twin bridges / diagonal cut / broad arrow
        shape(1,-255,-1,-128,1.08f,-4.5f,-4,
            -12,-255,13,-255,17,-216,12,-197,29,-169,39,-168,59,-148,53,-118,37,-94,15,-74,10,-43,-8,-31,-32,-53,-34,-83,-57,-100,-50,-131,-34,-145,-25,-197,-16,-219),
        shape(4,-245,1,-127,1.04f,3.8f,5,
            -5,-247,14,-246,12,-219,31,-212,29,-194,49,-190,53,-172,66,-161,60,-128,36,-96,19,-68,22,-47,0,-34,-25,-64,-31,-90,-63,-116,-65,-128,-48,-152,-30,-155,-34,-181,-15,-190,-18,-211,-1,-216),
        shape(3,-253,-4,-125,1.17f,-2.6f,-6,
            -12,-251,18,-253,21,-232,20,-205,42,-199,45,-219,61,-211,63,-184,46,-167,62,-149,56,-121,37,-103,26,-76,24,-57,2,-44,-13,-62,-20,-79,-60,-82,-70,-104,-61,-131,-45,-145,-50,-163,-68,-182,-60,-207,-45,-209,-32,-178,-21,-196,-21,-219),
        shape(-3,-264,-7,-124,1.10f,6.6f,4,
            -14,-266,9,-264,20,-243,17,-210,41,-196,26,-169,58,-142,47,-128,30,-123,32,-101,14,-81,20,-53,-10,-42,-26,-55,-26,-94,-54,-107,-72,-129,-45,-161,-34,-199,-24,-221),
        shape(0,-267,0,-113,1.29f,-7f,-3,
            -32,-266,28,-268,39,-249,33,-228,54,-208,43,-196,77,-188,81,-170,63,-150,101,-126,72,-104,40,-112,27,-71,5,-45,-16,-52,-31,-73,-50,-85,-79,-103,-72,-125,-50,-143,-67,-166,-62,-183,-38,-192,-22,-221),
        // Support: deck wings / swept S / crown
        shape(0,-229,2,-128,1.39f,5.1f,4,
            -17,-229,22,-228,29,-207,63,-206,68,-169,97,-163,109,-143,101,-113,68,-102,50,-79,19,-83,9,-55,-22,-48,-40,-72,-73,-78,-99,-107,-96,-138,-84,-153,-55,-158,-61,-192,-32,-197),
        shape(-7,-251,-4,-130,1.23f,-6.4f,-7,
            -23,-252,7,-251,12,-225,31,-216,23,-185,37,-177,32,-166,67,-157,87,-139,79,-112,96,-88,87,-67,65,-67,36,-96,13,-87,5,-57,-19,-44,-36,-60,-46,-73,-74,-74,-90,-101,-68,-124,-77,-147,-50,-178,-39,-203,-31,-226),
        shape(4,-240,-1,-130,1.45f,8.1f,9,
            -13,-241,22,-240,26,-219,53,-226,75,-210,67,-188,96,-189,115,-157,101,-129,95,-101,67,-86,43,-66,18,-73,-8,-47,-35,-61,-48,-84,-79,-82,-101,-113,-95,-139,-106,-162,-91,-197,-58,-197,-47,-224,-30,-219),
        // Rifles: distinct shoulder geometry, silhouette inserts and angles.
        shape(0,-241,-6,-125,1.05f,-5.7f,-5,
            -13,-242,12,-242,18,-208,27,-192,25,-167,37,-156,36,-137,58,-123,47,-101,31,-89,28,-61,8,-51,-7,-67,-14,-89,-42,-79,-70,-104,-63,-130,-51,-134,-40,-155,-50,-177,-33,-192,-22,-214),
        shape(6,-236,3,-129,1.22f,8.4f,9,
            -9,-236,19,-236,22,-200,33,-189,31,-172,55,-160,61,-138,52,-115,34,-108,52,-79,41,-61,25,-65,10,-87,-15,-89,-31,-70,-54,-76,-48,-96,-70,-115,-62,-142,-44,-152,-58,-173,-54,-193,-33,-192,-22,-209),
        shape(-2,-238,-3,-124,1.12f,4.7f,4,
            -13,-238,9,-238,8,-219,32,-220,33,-203,30,-187,44,-177,50,-154,61,-144,57,-115,41,-103,42,-76,18,-63,-3,-95,-23,-84,-39,-62,-57,-72,-50,-86,-70,-118,-56,-145,-52,-178,-30,-197,-29,-219,-17,-219),
        shape(1,-246,-3,-121,1.08f,-3.9f,-5,
            -10,-246,13,-246,20,-230,20,-197,17,-177,51,-181,57,-166,40,-149,69,-140,77,-114,59,-94,32,-89,28,-68,4,-56,-11,-62,-22,-85,-49,-88,-72,-107,-64,-132,-45,-141,-55,-163,-43,-177,-28,-187,-19,-220),
        shape(2,-232,2,-129,1.20f,-5.2f,-10,
            -14,-230,18,-232,22,-210,43,-207,46,-194,58,-183,55,-163,70,-153,74,-127,61,-103,38,-96,20,-69,28,-51,-2,-45,-26,-70,-43,-83,-61,-77,-75,-101,-64,-128,-81,-150,-64,-172,-55,-186,-41,-191,-30,-218),
        shape(-1,-241,4,-127,1.10f,4.2f,3,
            -18,-241,13,-241,15,-217,32,-205,24,-180,54,-185,69,-178,76,-153,65,-126,52,-123,46,-103,32,-71,9,-65,-19,-77,-29,-95,-61,-98,-73,-116,-72,-145,-47,-153,-50,-167,-34,-198,-25,-215),
        shape(-10,-234,-1,-117,1.12f,6.2f,-8,
            -24,-234,0,-234,12,-212,23,-211,24,-194,52,-189,57,-163,39,-141,70,-119,57,-98,50,-76,24,-64,21,-81,10,-83,-6,-62,-27,-73,-29,-91,-61,-81,-76,-90,-67,-125,-53,-130,-64,-157,-42,-182,-48,-199,-27,-217),
        shape(1,-248,-1,-126,1.19f,5.1f,6,
            -15,-248,18,-248,24,-231,19,-211,56,-210,68,-195,62,-171,40,-158,65,-153,75,-120,56,-105,24,-98,35,-74,39,-46,15,-46,18,-67,7,-91,-19,-93,-41,-72,-65,-90,-69,-117,-52,-142,-32,-165,-52,-184,-42,-205,-24,-219),
        shape(-3,-230,-4,-125,.97f,-3.1f,5,
            -18,-231,13,-230,21,-211,24,-180,26,-172,48,-164,64,-146,54,-116,39,-100,36,-82,11,-66,-1,-75,-16,-102,-26,-77,-44,-69,-62,-83,-64,-116,-48,-138,-29,-150,-42,-174,-28,-198,-24,-219),
        shape(9,-249,2,-124,1.23f,6.8f,7,
            -7,-249,23,-248,24,-223,51,-220,55,-213,46,-202,48,-187,68,-161,65,-150,80,-137,79,-115,51,-114,32,-89,17,-72,11,-46,-16,-42,-30,-55,-24,-81,-52,-90,-66,-117,-53,-143,-83,-157,-75,-180,-47,-181,-33,-201,-33,-220,-18,-218),
        shape(2,-239,-4,-113,1.32f,-7.2f,-8,
            -12,-238,16,-239,23,-216,40,-213,40,-184,69,-178,66,-163,86,-152,86,-128,71,-105,51,-97,33,-79,14,-92,-4,-75,-6,-53,-26,-52,-31,-77,-57,-76,-85,-101,-78,-114,-89,-143,-67,-157,-47,-153,-38,-179,-27,-200,-25,-223),
        shape(0,-256,0,-119,1.30f,8.3f,7,
            -17,-256,19,-256,23,-228,47,-230,61,-212,50,-191,72,-181,83,-153,61,-142,79,-121,67,-100,43,-88,28,-59,5,-64,-6,-84,-31,-81,-43,-54,-63,-66,-58,-82,-77,-101,-80,-127,-63,-142,-72,-164,-57,-183,-31,-195,-28,-220),
        // Close game profiles: split top / bow / sharp wings / asymmetrical wedge.
        shape(0,-219,1,-112,1.09f,-8.4f,-9,
            -46,-219,-14,-220,-7,-195,8,-195,15,-220,48,-219,55,-185,42,-161,60,-145,70,-113,47,-88,24,-82,15,-53,-10,-49,-24,-65,-28,-90,-53,-91,-71,-119,-68,-146,-52,-154,-58,-184),
        shape(-3,-237,-1,-120,1.15f,7.8f,3,
            -27,-238,20,-237,25,-203,43,-183,38,-163,67,-178,81,-155,70,-134,55,-106,37,-98,34,-71,18,-61,5,-73,-18,-88,-39,-74,-66,-83,-72,-113,-54,-126,-52,-144,-77,-161,-72,-179,-49,-180,-37,-201),
        shape(0,-239,1,-113,1.24f,-7.7f,-6,
            -18,-239,21,-239,37,-214,28,-186,56,-184,54,-198,77,-220,98,-209,98,-192,80,-157,65,-126,56,-106,30,-93,15,-53,-13,-51,-33,-85,-63,-103,-82,-117,-93,-161,-86,-191,-74,-199,-62,-184,-64,-167,-39,-171,-39,-199),
        shape(-8,-229,0,-116,1.29f,7.3f,8,
            -23,-228,8,-229,22,-216,31,-194,33,-178,68,-191,85,-181,92,-155,71,-123,68,-111,48,-89,34,-89,14,-59,-11,-49,-31,-67,-42,-92,-63,-96,-84,-111,-76,-143,-55,-160,-42,-191,-33,-219),
        // SMGs: independent compact contours assembled around a visible decorative plate.
        shape(1,-184,-3,-111,.92f,-2.9f,-5,
            -20,-184,20,-184,27,-167,27,-150,40,-138,46,-115,35,-93,18,-90,26,-66,15,-49,-9,-47,-29,-65,-29,-81,-49,-98,-49,-125,-37,-141,-32,-167),
        shape(0,-206,-1,-115,1.07f,4.9f,4,
            -11,-208,11,-207,19,-183,40,-183,47,-173,39,-161,27,-160,37,-143,68,-150,76,-135,64,-113,37,-106,30,-93,31,-64,12,-52,-12,-56,-23,-80,-49,-77,-64,-89,-55,-107,-73,-121,-67,-147,-48,-156,-56,-179,-43,-192,-32,-181,-21,-181),
        shape(4,-212,3,-112,1.04f,-5.8f,8,
            -12,-211,21,-212,29,-195,15,-176,39,-159,57,-161,71,-151,61,-130,68,-106,47,-94,31,-96,23,-74,9,-57,15,-44,-11,-41,-28,-62,-36,-84,-54,-99,-53,-114,-64,-139,-47,-165,-32,-169,-31,-189),
        shape(-2,-204,-1,-116,1.30f,5.5f,6,
            -19,-204,16,-203,27,-188,52,-191,69,-181,83,-156,81,-124,61,-97,33,-77,14,-81,-3,-59,-25,-58,-30,-74,-56,-79,-72,-100,-79,-131,-63,-154,-64,-171,-50,-185,-30,-186),
        shape(6,-215,-1,-109,1.19f,-6.6f,-5,
            -10,-215,20,-215,31,-191,29,-174,47,-168,42,-155,62,-139,60,-108,44,-101,39,-80,15,-72,-3,-88,-15,-86,-24,-57,-48,-62,-58,-79,-45,-100,-72,-120,-65,-144,-45,-151,-35,-181,-29,-196,-14,-198),
        shape(-4,-209,3,-104,1.18f,6.1f,7,
            -19,-208,12,-209,25,-191,46,-208,67,-202,73,-185,62,-168,70,-159,81,-146,68,-121,63,-100,44,-81,12,-76,-9,-59,-31,-68,-31,-87,-56,-92,-74,-115,-72,-136,-97,-152,-90,-179,-71,-190,-54,-183,-43,-165,-30,-177,-29,-196),
        shape(3,-214,0,-111,1.25f,7.6f,11,
            -80,-189,-48,-206,-23,-184,-25,-155,-14,-140,0,-156,2,-187,30,-216,55,-208,63,-189,60,-169,83,-147,92,-118,70,-93,54,-80,24,-82,9,-67,-9,-84,-35,-76,-64,-84,-77,-102,-90,-114,-85,-143,-93,-167),
        // Sidearms: nine distinct sloped faces and visual negative-space contrasts.
        shape(0,-178,-1,-112,.83f,-3.1f,-4,
            -16,-178,12,-177,14,-160,5,-147,26,-138,32,-125,29,-108,16,-99,9,-86,11,-61,-4,-47,-19,-57,-25,-75,-21,-96,-44,-104,-52,-123,-45,-141,-30,-141,-30,-155,-23,-161),
        shape(-4,-192,-1,-113,.92f,3.7f,4,
            -21,-192,15,-191,20,-174,16,-159,45,-168,51,-157,43,-141,54,-129,37,-113,45,-93,29,-80,9,-88,13,-63,-9,-53,-25,-64,-25,-86,-55,-98,-52,-116,-45,-128,-29,-131,-40,-150,-35,-166,-25,-175),
        shape(6,-194,0,-116,.95f,-4.2f,5,
            -7,-193,21,-194,25,-184,23,-163,34,-153,44,-150,54,-135,45,-117,50,-106,35,-87,22,-81,17,-63,-2,-57,-20,-67,-17,-88,-39,-94,-46,-107,-45,-128,-28,-136,-20,-150,-29,-169,-12,-181),
        shape(0,-198,-2,-113,.95f,3.4f,-6,
            -18,-198,17,-198,27,-182,19,-165,20,-150,41,-143,47,-130,40,-112,18,-100,23,-74,11,-56,-6,-60,-26,-75,-22,-96,-38,-103,-52,-122,-45,-140,-24,-153,-25,-166,-33,-178),
        shape(-2,-216,-3,-108,1.10f,7f,8,
            -23,-216,19,-216,27,-201,24,-177,54,-190,69,-177,65,-160,41,-143,53,-117,42,-102,24,-92,27,-69,11,-52,-10,-52,-23,-71,-29,-91,-51,-101,-63,-121,-49,-133,-70,-158,-70,-173,-54,-182,-31,-171,-30,-193),
        shape(1,-202,-2,-114,.98f,-4.8f,-4,
            -13,-202,16,-202,21,-183,17,-158,33,-144,51,-142,57,-124,44,-105,23,-96,13,-72,0,-57,-19,-59,-29,-75,-24,-93,-42,-100,-55,-118,-45,-135,-31,-139,-30,-158,-21,-175),
        shape(2,-214,-1,-105,1.10f,6.3f,4,
            -17,-214,22,-214,25,-191,31,-181,19,-153,52,-144,66,-125,66,-109,52,-87,30,-87,20,-69,26,-54,-1,-47,-20,-66,-25,-85,-51,-90,-61,-104,-56,-127,-42,-139,-34,-163,-29,-185),
        shape(4,-203,1,-109,1.16f,-6.2f,-10,
            -74,-192,-45,-203,-31,-187,-35,-161,-25,-129,-14,-121,-5,-130,0,-169,12,-199,31,-215,52,-203,61,-185,51,-157,69,-144,82,-119,65,-101,38,-85,20,-91,9,-73,-10,-67,-27,-84,-48,-80,-70,-87,-89,-108,-82,-130,-90,-152),
        shape(5,-228,0,-111,1.36f,8.1f,10,
            -87,-202,-57,-218,-37,-207,-37,-185,-27,-163,-16,-171,-10,-209,7,-228,39,-224,49,-204,46,-173,64,-161,92,-141,99,-115,72,-97,57,-79,31,-77,23,-91,3,-73,-18,-81,-45,-69,-68,-76,-84,-97,-95,-113,-90,-143,-99,-167)
    };
    private static final ThreadLocal<Path> PATH=new ThreadLocal<Path>(){
        @Override protected Path initialValue(){return new Path();}
    };
    private ExpeditionArt(){}
    static Arsenal.Skin skin(int profile,int variant,String name){
        int[] ink=INKS[profile%20];
        int i=((variant^(profile/20))&1)*2;
        int base=ink[i],accent=ink[i+1];
        if(profile>=20){base=blend(base,0xff7c6250,.19f);accent=blend(accent,0xfff9fff3,.15f);}
        return new Arsenal.Skin(name,base,accent,16+2*profile+variant);
    }
    static int effectFamily(int profile){return profile<5?0:profile<8?1:profile<20?2:profile<24?3:profile<31?4:5;}
    static float tipX(int profile){return FORMS[profile].tx;}
    static float tipY(int profile){return FORMS[profile].ty;}
    static float tilt(int profile){return FORMS[profile].tilt;}
    static float sway(int profile){return FORMS[profile].sway;}
    static int blend(int a,int b,float f){
        int r=(a>>>16)&255,g=(a>>>8)&255,l=a&255;
        return 0xff000000|((r+Math.round((((b>>>16)&255)-r)*f))<<16)
            |((g+Math.round((((b>>>8)&255)-g)*f))<<8)|(l+Math.round(((b&255)-l)*f));
    }
    private static Path path(float[] n){
        Path q=PATH.get();q.rewind();q.moveTo(n[0],n[1]);for(int i=2;i<n.length;i+=2)q.lineTo(n[i],n[i+1]);q.close();return q;
    }
    private static void color(Paint p,int ink){p.setColor(ink);p.setStyle(Paint.Style.FILL);}
    private static void outline(Canvas c,Paint p,int colour,float width,float[] points){
        p.setColor(colour);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawPath(path(points),p);
    }
    private static void poly(Canvas c,Paint p,int colour,float... points){color(p,colour);c.drawPath(path(points),p);}
    private static void line(Canvas c,Paint p,int colour,float width,float x,float y,float a,float b){
        color(p,colour);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);
    }
    private static void dot(Canvas c,Paint p,int colour,float x,float y,float r){color(p,colour);c.drawCircle(x,y,r,p);}
    private static void oval(Canvas c,Paint p,int colour,float width,float x,float y,float r,float s){
        p.setColor(colour);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        c.drawOval(x-r,y-s,x+r,y+s,p);p.setStyle(Paint.Style.FILL);
    }
    private static void diamond(Canvas c,Paint p,int colour,float x,float y,float w,float h){
        poly(c,p,colour,x,y-h,x+w,y,x,y+h,x-w,y);
    }
    private static void facets(Canvas c,Paint p,Shape v,int ink,int light,int dark){
        // Three simple light planes, painted inside the silhouette with a small raster-safe inset.
        c.save();c.translate(v.px,v.py);c.scale(.87f,.88f);c.translate(-v.px,-v.py);
        poly(c,p,ink,v.hull);c.restore();
        final float[] xy=v.hull;
        for(int i=0;i<xy.length;i+=2){
            int k=(i+2)%xy.length;
            float x=xy[i],y=xy[i+1],a=xy[k],b=xy[k+1];
            // Narrow facets follow the outside polygon rather than creating a contour-sized badge.
            if(i%6==0||y<v.py-35) {
                float f=(i%8==0?.23f:.115f);
                poly(c,p,(i%8==0||i%8==2)?light:dark,x,y,a,b,a+(v.px-a)*f,b+(v.py-b)*f,
                    x+(v.px-x)*f,y+(v.py-y)*f);
            }
        }
    }

    static void draw(Canvas c,Paint p,int profile,Arsenal.Skin sk,boolean detail){
        Shape v=FORMS[profile];int body=sk.base,acc=sk.accent;
        int light=blend(body,acc,.39f),shade=blend(body,SHADE,.53f);
        poly(c,p,SHADE,-54,-70,-26,-85,18,-83,25,-72,9,-43,-15,-40,-24,-49,-49,-52);
        poly(c,p,blend(body,INNER,.54f),-47,-66,-23,-79,14,-78,18,-71,7,-49,-13,-47,-23,-55,-45,-56);
        outline(c,p,SHADE,7.1f,v.hull);
        poly(c,p,shade,v.hull);
        facets(c,p,v,body,light,shade);
        final int type=effectFamily(profile);
        final float t=v.width, cx=v.px,cy=v.py;
        c.save();c.translate(cx,cy);c.scale(t,t);
        // Distinct graphic families, with enough area for the decal on a mobile preview.
        int panel=blend(body,acc,.19f);
        switch(type){
            case 0:
                poly(c,p,INNER,-39,-6,-25,-17,17,-23,38,-11,34,8,16,19,-28,14);
                poly(c,p,panel,-35,-6,-23,-14,16,-19,34,-10,31,5,15,15,-25,11);break;
            case 1:
                poly(c,p,INNER,-36,-17,36,-17,39,12,24,17,-32,19,-39,8);
                poly(c,p,panel,-32,-13,33,-13,34,8,22,13,-29,15,-34,6);break;
            case 2:
                poly(c,p,INNER,-36,-8,-24,-20,15,-23,34,-13,36,8,22,18,-23,19,-37,7);
                poly(c,p,panel,-32,-7,-22,-17,14,-20,30,-11,32,5,20,14,-23,15,-33,5);break;
            case 3:
                poly(c,p,INNER,-36,-16,-2,-23,34,-14,36,6,16,13,0,20,-29,13,-37,4);
                poly(c,p,panel,-32,-13,-2,-20,30,-12,32,4,14,10,0,16,-27,10,-33,2);break;
            case 4:
                color(p,INNER);c.drawOval(-37,-20,37,18,p);
                color(p,panel);c.drawOval(-33,-17,33,14,p);break;
            default:
                poly(c,p,INNER,-34,-13,7,-18,34,-10,31,11,-12,15,-36,8);
                poly(c,p,panel,-31,-10,7,-15,30,-8,28,8,-12,12,-32,6);break;
        }
        if(detail){
            line(c,p,light,1.9f,-30,-7,-20,-16);line(c,p,light,1.65f,-20,-16,11,-19);
            dot(c,p,acc,27,-7,1.3f);dot(c,p,shade,-28,6,1.8f);dot(c,p,shade,27,6,1.8f);
        }
        surface(c,p,sk,detail,0,-1,.91f);c.restore();
        final float tx=v.tx,ty=v.ty+12;
        switch(type){
            case 0:
                line(c,p,light,4.2f,tx-7,ty,tx+7,ty);
                if(detail){line(c,p,acc,2.4f,tx-5,ty-4,tx+5,ty-4);
                    float k=(profile%2==0?1f:-1f);
                    line(c,p,shade,3.8f,tx+k*5,ty+24,tx+k*6,ty+44);}
                break;
            case 1:
                line(c,p,light,4,tx-12,ty+1,tx+12,ty+1);
                if(detail)for(int j=0;j<4;j++)dot(c,p,acc,tx-9+j*6,ty+12,1.9f);
                break;
            case 2:
                line(c,p,light,3.4f,tx-8,ty,tx+8,ty);
                if(detail){dot(c,p,acc,tx-6,ty+8,1.6f);dot(c,p,acc,tx+6,ty+8,1.6f);}
                break;
            case 3:
                int arms=(profile==20?2:1);
                for(int j=0;j<arms;j++){
                    float a=arms==1?tx:j==0?-28:30;
                    line(c,p,light,4.4f,a-7,ty+2,a+7,ty+2);
                }
                break;
            case 4:
                line(c,p,light,3.8f,tx-6,ty,tx+6,ty);
                break;
            default:
                diamond(c,p,light,tx,ty+3,7,5);break;
        }
        if(profile==18||profile==19){
            // Abstract secondary-effect pictogram: concentric lozenges embossed on the panel cheek.
            diamond(c,p,INNER,cx+37,cy+4,10,12);diamond(c,p,light,cx+37,cy+4,6,7);
            diamond(c,p,shade,cx+37,cy+4,3,3);
        }
        if(detail){
            float tailX=v.px-2,tailY=v.py+45;
            line(c,p,shade,4,tailX-10,tailY,tailX+10,tailY-3);
            line(c,p,light,2,tailX-9,tailY+1,tailX-2,tailY);
        }
    }

    static void surface(Canvas c,Paint p,Arsenal.Skin sk,boolean detail,float x,float y,float zoom){
        int key=sk.pattern-16, n=key/2, rev=key&1, grammar=n%10, edition=n/10;
        int a=sk.accent,b=blend(sk.base,a,.65f),d=blend(sk.base,a,.33f);
        float tilt=(edition-1.5f)*8+(rev==0?-3:5);
        c.save();c.translate(x,y);c.scale(zoom,zoom);c.rotate(tilt);
        if(rev==1)c.scale(-1,1);
        switch(grammar){
            case 0: // lofted terraces
                for(int i=0;i<3;i++){float q=i*(5+edition*.8f),u=-23+i*(8+edition);float t=-10+q;
                    poly(c,p,i==rev?a:b,u,t,u+9,t,u+12,t+4,u+23-i*2,t+4,u+21-i*2,t+7,u+10,t+7,u+7,t+3,u,t+3);}
                break;
            case 1: // interrupted orbit, with a bright satellite
                oval(c,p,b,2.3f,-3,0,18+edition,5+edition*.98f);
                oval(c,p,a,2.2f,5,-2,10-edition,8+edition*.47f);
                diamond(c,p,a,16-edition*2,-6,3+rev,4);
                break;
            case 2: // rhythmic beats from a sequencer
                for(int i=0;i<5;i++){
                    int col=(i+edition+rev)%3;
                    float h=3+col*3+edition*.8f;
                    line(c,p,(i%2==rev)?a:b,2.7f+i*.21f,-22+10*i,-h,-21+10*i,h);
                }
                break;
            case 3: // folded letter
                poly(c,p,b,-23,-10+edition,-13,-10,11,8+edition,-1,8,-9,1);
                poly(c,p,a,-13,-10,4,-10+edition*2,22,-1,16,6,6,4,2,-1);
                poly(c,p,d,-20,7,-9,0,-2,8,-8,12);
                break;
            case 4: // compact constellation
                for(int i=0;i<5;i++){float u=-21+i*10,v=((i*3+edition*2)%7-3)*2.8f;
                    diamond(c,p,i%2==rev?a:b,u,v,3+((i+edition)%3),3+((i+rev)%3));}
                break;
            case 5: // stitches with an offset dark seam
                for(int i=0;i<4;i++){float u=-20+i*11,v=(i&1)==rev?0:4;
                    line(c,p,a,2.45f,u-5+edition,v+6,u+3,v-8);
                    line(c,p,b,2.3f,u,v-5,u+6,v+3+edition);}
                break;
            case 6: // signal flags
                for(int i=0;i<3;i++){float u=-22+i*15,v=((i+rev)%2)*4;
                    poly(c,p,i==1?a:b,u,v+7,u+4,v-8-edition,u+12,v-3,v>2?u+8:u+13,v+6);}
                break;
            case 7: // cellular spiral
                for(int i=0;i<3;i++){float u=-17+i*17,v=i==1?-4+edition:3-edition;
                    diamond(c,p,i==1?a:b,u,v,7,7+i%2);diamond(c,p,sk.base,u,v,4-edition*.32f,3.3f);}
                break;
            case 8: // skyline and course marker
                for(int i=0;i<4;i++){
                    float u=-23+i*11,h=2+((i+edition*3)%4)*3;
                    poly(c,p,(i&1)==rev?a:b,u,8,u+1,-h,u+7,-h,u+9,8);
                }
                line(c,p,d,2,-25,0,24,0);break;
            default: // reed and three pointed leaves
                line(c,p,b,2.7f,-21,6,21,-4+edition);
                for(int i=0;i<3;i++){
                    float u=-13+i*14,v=(i&1)==rev?-6-edition:6+edition;
                    poly(c,p,i==1?a:b,u-6,v,u+4,v-5,u+9,v,u+4,v+4);}
                break;
        }
        // Each print also carries its own three-dot geometry. Shape, spacing and filled/outlined
        // marks survive the low-detail preset; the RGB palette is not the only distinction.
        for(int i=0;i<3;i++){
            int state=(key>>(2*i))&3;float u=-20+20*i,v=9+((key>>(i+3))&1)*4;
            if(state==0)dot(c,p,b,u,v,2);
            else if(state==1)diamond(c,p,a,u,v,2.6f,2.9f);
            else if(state==2)oval(c,p,a,1.25f,u,v,3.35f,2.4f);
            else line(c,p,b,1.7f,u-3,v+1,u+3,v-1);
        }
        if(detail)line(c,p,d,1,-17,-14,9+(edition*4),-14);
        c.restore();
    }

    static void flash(Canvas c,Paint p,int profile,Arsenal.Skin s,boolean detail,boolean alternate){
        Shape v=FORMS[profile];int k=effectFamily(profile),variant=profile%7,accent=s.accent,white=blend(accent,0xffffffff,.50f);
        c.save();c.translate(v.tx,v.ty-6);c.rotate((variant-3)*4);
        if(detail)dot(c,p,0x22000000|(accent&0xffffff),0,-5,18+variant);
        switch(k){
            case 0:
                diamond(c,p,accent,0,-18,8+variant*.6f,18+variant);
                diamond(c,p,white,0,-12,4,10+variant);break;
            case 1:
                for(int i=-1;i<=1;i++)poly(c,p,(i==0)?white:accent,7*i,1,16*i-5,-10,15*i+variant-3,-25-Math.abs(i)*2,16*i+5,-10);
                break;
            case 2:
                oval(c,p,accent,2.4f,0,-4,12+variant,6+variant*.34f);
                diamond(c,p,white,0,-10,5,13+variant);
                if(alternate)oval(c,p,accent,2,0,-17,10+variant,5);
                break;
            case 3:
                for(int i=-2;i<=2;i++){c.save();c.rotate(i*(18+variant));
                    diamond(c,p,(i&1)==0?white:accent,0,-17,4+variant*.4f,10+variant*.3f);c.restore();}
                break;
            case 4:
                line(c,p,white,3.1f,-4,2,1,-17-variant);
                line(c,p,accent,2.4f,4,-2,10+variant,-12+variant);
                line(c,p,accent,2.0f,-9,-3,-14-variant,-17+variant);
                break;
            default:
                poly(c,p,accent,-11-variant,1,-9-variant,-14,1,-23-variant,10+variant,-12,12,1,0,-5);
                diamond(c,p,white,0,-9,5,8+variant);break;
        }
        // A persistent signature in the projected pixels distinguishes voices within each family.
        for(int i=0;i<3;i++){
            int mark=(profile>>(i*2))&3;
            float u=(i-1)*11+mark*2,tickY=-20+i*4-mark*4;
            if((mark&1)==0)diamond(c,p,accent,u,tickY,1.8f+mark,2.7f);
            else line(c,p,white,1.9f,u-1.6f,tickY+2,u+1.6f,tickY-2-mark);
        }
        c.restore();
    }
}
