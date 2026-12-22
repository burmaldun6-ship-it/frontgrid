package com.dotstudio.frontgrid;

/** Surface-only artwork in illustration coordinates. No external textures. */
final class SculptFinish {
    static float u(PropSculpt.Model m,PropSculpt.Pt p){return (p.x-m.xmin)*100/(m.xmax-m.xmin);}
    static float v(PropSculpt.Model m,PropSculpt.Face f,PropSculpt.Pt p){
        if(Math.abs(f.ny)>Math.abs(f.nz)*1.12f&&Math.abs(f.ny)>Math.abs(f.nx))
            return 50+(p.z-m.zmin)*100/(m.xmax-m.xmin);
        return (p.y-m.ymin)*100/(m.xmax-m.xmin);
    }
    static int hash(int x,int y,int seed){int h=x*0x45d9f3b+y*0x27d4eb2d+seed;h=(h^(h>>>16))*0x45d9f3b;return h^(h>>>16);}
    static float mod(float value,float period){return value-(float)Math.floor(value/period)*period;}
    static final float[] SIN=new float[256];
    static{for(int j=0;j<256;j++)SIN[j]=(float)Math.sin(j*Math.PI/128);}
    static float wave(float p){return SIN[((int)Math.floor(p))&255];}
    static int shade(int rgb,int mat,float u,float v,int pattern,int accent){
        int r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
        float gain=1f,mask=0,tone=0;int x=(int)Math.floor(u*2.7),y=(int)Math.floor(v*2.7);int h=hash(x,y,pattern)&31;
        switch(mat){
            case PropSculpt.WOOD:{
                float fiber=v*.85f+.85f*wave(u*3.1f)+.28f*wave(u*7.7f+v*1.1f);
                float growth=mod(fiber,3.8f); gain=.96f+.055f*wave(fiber*49f);
                if(growth<.34f)gain*=.77f; else if(growth<.62f)gain*=1.08f;
                tone=(h-14)*.23f;break;
            }
            case PropSculpt.RUBBER:case PropSculpt.GRIP:{
                float a=mod(u*.86f+v,2.4f),d=mod(u*.86f-v,2.4f);
                gain=a<.40f||d<.4f?.88f:a<.69f||d<.69f?1.09f:1;
                tone=(h-15)*.15f;break;
            }
            case PropSculpt.PAINT:case PropSculpt.PAINT_DARK:{
                float scale=1+(pattern%4)*.13f, n,xp=u*scale+pattern*3.71f,yp=v*scale+pattern*1.8f;
                switch(pattern%6){
                    case 0:n=mod(xp+.63f*yp,26);mask=n<2.8f?.52f:n>4&&n<4.64f?.8f:0;break;
                    case 1:n=mod(xp*.30f+yp+3*wave(xp*5.7f),15);mask=n<.60f?.86f:n<2f?.26f:0;break;
                    case 2:n=mod(xp-yp*.50f,20);mask=n<1.6f&&mod(yp,11)<8?.74f:0;break;
                    case 3:n=mod(xp*.65f+Math.abs(mod(yp+xp*.11f,14)-7)*.9f,24);mask=n<1.5f?.72f:0;break;
                    case 4:n=mod(xp+yp*.88f,35);mask=(n>2&&n<5.4f)||(n>7&&n<7.7f)?.65f:0;break;
                    default:n=mod(yp+.24f*xp+3.3f*wave(xp*4.5f),12);mask=n<.75f?.8f:n<1.65f?.31f:0;break;
                }
                if(mat==PropSculpt.PAINT_DARK)mask*=.53f;
                tone=(h-15)*.19f;break;
            }
            case PropSculpt.GLASS:gain=1+.09f*wave(u*6.2f+v*5);break;
            case PropSculpt.IRON:case PropSculpt.GUNMETAL:case PropSculpt.STEEL:
                tone=(hash((int)(u*.4f),(int)(v*3.8f),0)&7)-3.4f+(h-16)*.11f;break;
            default:tone=(h-15)*.08f;
        }
        if(mask>0){r=(int)(r+( (accent>>16&255)-r)*mask);g=(int)(g+((accent>>8&255)-g)*mask);b=(int)(b+((accent&255)-b)*mask);}
        return 0xff000000|PropSculpt.channel((int)(r*gain+tone+.5f))<<16
            |PropSculpt.channel((int)(g*gain+tone+.5f))<<8|PropSculpt.channel((int)(b*gain+tone+.5f));
    }
    private SculptFinish(){}
}
