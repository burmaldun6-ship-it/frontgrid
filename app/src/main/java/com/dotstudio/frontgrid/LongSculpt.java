package com.dotstudio.frontgrid;

import static com.dotstudio.frontgrid.PropSculpt.*;

/**
 * Long pieces in the Frontgrid toy-prop collection. Positive relief, separate
 * masses, open windows and split finishes are authored in the round. The art
 * coordinates are an illustration grid, not measurements, and all ends are solid.
 */
final class LongSculpt {
    private LongSculpt() {}

    static void build(int slot, PropSculpt.Builder b) {
        switch (slot) {
        case 8: m24(b); break;
        case 9: scout(b); break;
        case 10: a1Long(b); break;
        case 11: svd(b); break;
        case 12: awp(b); break;
        case 13: m249(b); break;
        case 14: rpk(b); break;
        case 15: pecheneg(b); break;
        case 16: m16(b); break;
        case 17: ak47(b); break;
        case 18: m4a4(b); break;
        case 19: hk416(b); break;
        case 20: g36(b); break;
        case 21: aug(b); break;
        case 22: famas(b); break;
        case 23: ak74m(b); break;
        case 24: val(b); break;
        case 25: ak12(b); break;
        case 26: m4pod(b); break;
        case 27: akPod(b); break;
        default: throw new IllegalArgumentException("Not a long gallery piece: " + slot);
        }
    }

    private static void p(Builder b,int mat,float depth,float... xy) {
        b.block(mat,0,depth,xy);
    }
    /** An inlaid mark mirrored on both cheeks, rather than detail on the card side only. */
    private static void inlay(Builder b,int mat,float z,float... xy) {
        b.panel(mat,z,.14f,xy);
        b.panel(mat,-z,.14f,xy);
    }
    private static void medallion(Builder b,int mat,float x,float y,float z,float rx,float ry) {
        b.disc(mat,x,y,z,rx,ry,.22f);
        b.disc(mat,x,y,-z,rx,ry,.22f);
    }
    private static void band(Builder b,int mat,float a,float e,float y,float h,float z) {
        b.loft(mat,ROUND,a,y,h,z,e,y,h,z);
    }
    private static void endBead(Builder b,int mat,float a,float end,float radius) {
        b.loft(mat,BEVEL,a,0,radius*.78f,radius*.85f,
                a+(end-a)*.22f,0,radius,radius,end-.5f,0,radius,radius,
                end,0,radius*.82f,radius*.84f);
    }
    /** Side groove motifs on a flat cheek. Larger motifs deliberately survive card-size rendering. */
    private static void grooves(Builder b,int mat,float z,float x,float y,int n,float step,float slant,float height) {
        for(int i=0;i<n;i++) {
            float q=x+step*i;
            inlay(b,mat,z,q,y,q+1.15f,y,q+1.15f+slant,y-height,q+slant,y-height);
        }
    }
    // A small external wrapped palm shape. The top and toe both change size with the piece.
    private static void palm(Builder b,float x,float y,float w,float h,float lean,int main) {
        float a=x-lean, v=y-h;
        p(b,main,2.9f,x+.6f,y+.6f,x+w,y+.6f,x+w+.5f,y-2.5f,a+w,v+1,a+w-1.6f,v,a+.8f,v,a-.5f,v+1.6f,x+.9f,y-2);
        // Two shallow bands, not an inset dark outline which reads as a hole in the wood.
        for(int i=0;i<2;i++) {
            float t=.43f+.19f*i,g=y-h*t,l=x-lean*t+1.05f,r=l+w-2.1f;
            inlay(b,main==WOOD?GRIP:RUBBER,2.91f,l,g,r,g+.52f,r-.17f,g+.03f,l-.17f,g-.48f);
        }
        p(b,RUBBER,3.05f,a+.2f,v+1.7f,a+w,v+1.7f,a+w-.7f,v-.5f,a+.5f,v-.6f);
    }
    private static void keeper(Builder b,float a,float e,float base,float drop) {
        float floor=base-drop;
        b.rod(IRON,a,base,a-.5f,floor+.8f,.65f,1.18f);
        b.rod(IRON,a-.5f,floor+.8f,e-1.6f,floor,.65f,1.18f);
        b.rod(IRON,e-1.6f,floor,e,base,.65f,1.18f);
    }
    private static void tinyArch(Builder b,float x,float bottom,float top) {
        b.rod(IRON,x-3,bottom,x-.4f,top-1,.72f,.92f);
        b.rod(IRON,x+2.6f,bottom,x+.4f,top-1,.72f,.92f);
        p(b,GUNMETAL,1.05f,x-1.35f,top-1.6f,x+1.45f,top-1.6f,x+1.4f,top,x-1,top+.25f);
    }
    /**
     * Solid decorative telescope. The wide bell has its own colored face and edge
     * so glass remains visible when looking down the length, not only in profile.
     */
    private static void glassTube(Builder b,float a,float e,float cy,float radius,float base,int casing) {
        float len=e-a, mid=a+len*.49f, r=radius;
        for(float t:new float[]{.29f,.62f}) {
            float x=a+t*len;
            p(b,IRON,1.55f,x-1.35f,base,x+1.55f,base,x+1.05f,cy-r*.32f,x-.9f,cy-r*.32f);
        }
        b.loft(casing,ROUND,a,cy,r*.82f,r*.86f,a+len*.04f,cy,r*.94f,r*.96f,
                a+len*.16f,cy,r*.94f,r*.96f,a+len*.23f,cy,r*.6f,r*.64f,
                a+len*.64f,cy,r*.6f,r*.64f,a+len*.82f,cy,r*1.14f,r*1.18f,
                e-.48f,cy,r*1.14f,r*1.18f,e,cy,r*1.04f,r*1.08f);
        band(b,RUBBER,a-.3f,a+len*.085f,cy,r*.94f,r*.98f);
        band(b,IRON,e-len*.095f,e-.18f,cy,r*1.17f,r*1.20f);
        band(b,GUNMETAL,e-.62f,e-.15f,cy,r*1.19f,r*1.22f);
        for(float t:new float[]{.29f,.62f}) {
            float x=a+t*len;
            band(b,IRON,x-1.0f,x+1.0f,cy,r*.76f,r*.8f);
        }
        band(b,GLASS,a-.53f,a-.29f,cy,r*.71f,r*.75f);
        band(b,GLASS,e-.08f,e+.21f,cy,r*.90f,r*.93f);
        b.box(GUNMETAL,mid-1.0f,cy+.3f,mid+1.0f,cy+r*.89f,1.35f);
        b.box(STEEL,mid-1.65f,cy+r*.77f,mid+1.65f,cy+r*1.13f,1.65f);
        medallion(b,GUNMETAL,mid,cy,r*.72f,1.3f,1.3f);
    }
    /** Short one-piece display prism, a different silhouette from the tubular glass. */
    private static void prism(Builder b,float x,float y,float w,float h) {
        p(b,IRON,1.7f,x+.5f,y,x+w-.6f,y,x+w-1.6f,y+1.55f,x+1.3f,y+1.55f);
        b.loft(GUNMETAL,BEVEL,x,y+h*.61f,h*.24f,1.7f,x+w*.24f,y+h*.57f,h*.43f,2.4f,
                x+w*.78f,y+h*.60f,h*.40f,2.35f,x+w,y+h*.62f,h*.34f,2.15f);
        b.loft(GLASS,BEVEL,x-.16f,y+h*.61f,h*.17f,1.30f,x+.06f,y+h*.61f,h*.17f,1.30f);
        b.loft(GLASS,BEVEL,x+w-.02f,y+h*.62f,h*.25f,1.55f,x+w+.20f,y+h*.62f,h*.25f,1.55f);
    }

    private static void m24(Builder b) {
        // Long, calm uninterrupted comb; almost none of the silhouette hangs below its belly.
        b.loft(PAINT_DARK,BEVEL,1,-7.2f,7.6f,3.3f,6,-6.8f,7.7f,4.0f,17,-4.8f,6.6f,3.8f,
                24,-3.7f,4.5f,3.0f,30,-5.0f,2.4f,2.2f,35,-4.0f,3.05f,2.9f,42,-3.9f,3.5f,3.4f);
        b.loft(RUBBER,BEVEL,0,-7.3f,7.3f,3.3f,1.2f,-7.2f,8.0f,3.8f,3.0f,-7.0f,7.75f,3.75f);
        b.loft(GRIP,BEVEL,5,-.5f,1.3f,3.65f,10,1.1f,1.65f,3.7f,20,1.2f,1.40f,3.2f,24,.0f,1.0f,2.6f);
        b.loft(PAINT,BEVEL,32,-3.5f,2.8f,2.6f,39,-4.0f,3.4f,3.6f,55,-3.40f,2.9f,3.6f,
                65,-2.5f,2.15f,3.0f,73,-1.85f,1.4f,2.0f,75,-1.5f,.9f,1.65f);
        b.loft(IRON,ROUND,35,.25f,2.1f,2.15f,43,.4f,2.55f,2.65f,57,.15f,2.5f,2.6f,
                63,0,1.85f,2.0f,81,0,1.5f,1.65f,99,0,1.35f,1.45f);
        band(b,RUBBER,96.7f,100,0,1.55f,1.55f);
        band(b,GUNMETAL,74.9f,75.9f,0,1.735f,1.90f);
        b.loft(IRON,ROUND,35,.1f,2.25f,2.3f,37,.25f,2.6f,2.53f,42,.35f,2.65f,2.65f);
        p(b,GUNMETAL,2.52f,40,-.1f,54,-.1f,55.6f,2,41,2.45f);
        keeper(b,34.8f,45,-6.0f,4.4f);
        inlay(b,PAINT,3.8f,4.7f,-6.1f,10.6f,-4.15f,18.3f,-4.3f,13.4f,-8.8f,5.3f,-11.8f);
        inlay(b,STRIPE,3.62f,48,-4.0f,62,-3.5f,60.9f,-4.75f,49.5f,-5.45f);
        glassTube(b,28,58,8.7f,3.15f,1.4f,GUNMETAL);
        medallion(b,IRON,40,-2,3.2f,1.45f,1.25f);
    }

    private static void scout(Builder b) {
        // Air under the little rear cheek, blunt angled nose, long low-slung forward glass.
        p(b,RUBBER,3.25f,0,-2.2f,3.5f,-1.2f,4.1f,-13.7f,1.7f,-15.3f,0,-14.5f);
        b.loft(PAINT,BEVEL,2,-2.1f,2.6f,3.65f,9,-.9f,2.7f,3.9f,18,-1.0f,2.4f,3.25f,
                28,-2.1f,2.15f,2.3f,34,-1.4f,2.0f,2.65f);
        p(b,GRIP,2.1f,2,-11.2f,5,-12,21,-8.5f,29,-5.9f,32,-5.2f,28,-8.1f,7,-15.0f,2,-14);
        p(b,PAINT_DARK,2.85f,20,-1.4f,31,-1.4f,32,-5.5f,27,-11,23,-12.1f,22,-9.6f,26,-5.4f);
        p(b,GUNMETAL,3.3f,28,1.7f,44,2.65f,55,1.5f,54,-3.5f,32,-6.0f,28,-4.1f);
        p(b,PAINT,3.4f,44,-1.6f,53,.9f,70,.7f,78,-.9f,74,-4.2f,57,-6.4f,48,-6.0f,44,-4.5f);
        b.loft(GUNMETAL,ROUND,49,1.05f,1.6f,1.55f,64,.55f,1.8f,1.85f,74,0,1.65f,1.65f,
                90,0,1.25f,1.35f,99.5f,0,1.25f,1.35f);
        endBead(b,IRON,96.6f,100,1.55f);
        inlay(b,PAINT_DARK,3.43f,54,-2.05f,72,-1.5f,69.1f,-3.4f,53,-5.15f);
        inlay(b,STRIPE,3.61f,58,-2.45f,67.1f,-2.15f,64.7f,-3.05f,57.5f,-3.8f);
        p(b,IRON,2.25f,36,-4.3f,44,-4.35f,43.5f,-10.0f,39.6f,-10.6f,37,-9.6f);
        keeper(b,29.3f,36,-4.25f,5.4f);
        b.loft(GRIP,BEVEL,3,-.25f,1.1f,3.4f,8,1.55f,1.4f,3.7f,16,1.65f,1.35f,3.5f,20,.8f,.82f,2.6f);
        glassTube(b,44,66,6.1f,2.15f,1.0f,PAINT_DARK);
        tinyArch(b,86.5f,.0f,3.8f);
    }

    private static void a1Long(Builder b) {
        p(b,GRIP,3.75f,1,1.0f,23,1.0f,30,-1.8f,29,-4.3f,19,-7.1f,3,-13.6f,1,-13.1f);
        p(b,RUBBER,3.92f,0,1.3f,2.4f,1.3f,3.1f,-13.2f,1.2f,-14.4f,0,-13.9f);
        inlay(b,PAINT_DARK,3.74f,4,-.9f,21,-.9f,25,-2.5f,17,-4.3f,4,-9.85f);
        b.loft(IRON,ROUND,23,.5f,2.3f,2.5f,30,.6f,2.45f,2.6f,35,.7f,2.35f,2.5f);
        p(b,GUNMETAL,3.5f,28,2.3f,50,2.3f,55,.7f,53,-3.8f,46,-7.6f,33,-7.3f,28,-4.1f);
        palm(b,32,-5.8f,5.6f,12.4f,3.6f,GRIP);
        keeper(b,35.9f,43,-5.7f,5.0f);
        p(b,GUNMETAL,2.7f,43,-5.9f,50.7f,-5.6f,51.25f,-13.8f,48.6f,-14.9f,43.6f,-14.35f);
        inlay(b,IRON,2.7f,45.2f,-7.5f,46.6f,-7.4f,47.0f,-13.0f,45.8f,-13.1f);
        b.loft(PAINT,BEVEL,51,-.5f,3.5f,3.9f,58,-.2f,3.55f,3.85f,68,-.1f,2.7f,2.9f,77,.05f,1.65f,1.9f);
        b.loft(IRON,ROUND,71,0,1.6f,1.65f,79,0,1.6f,1.65f,80,0,1.25f,1.3f,99,0,1.12f,1.2f);
        endBead(b,IRON,96,100,1.65f);
        b.rod(IRON,34,2,37,5.7f,1,1.55f);
        b.rod(IRON,48.4f,2,46.4f,5.8f,1,1.55f);
        b.box(GUNMETAL,35.8f,5.0f,48.4f,6.5f,1.7f);
        glassTube(b,29,53.8f,9.3f,2.55f,5.8f,IRON);
        tinyArch(b,78,0,6.8f);
        for(int i=0;i<4;i++){float x=57+i*3.65f;float r=3.55f-.18f*i;
            b.loft(PAINT_DARK,BEVEL,x,0,r,r,x+.8f,0,r-.06f,r-.06f);}
        inlay(b,IRON,3.52f,35,-.35f,47,-.3f,45.9f,-1.6f,36.1f,-1.65f);
        inlay(b,STRIPE,3.68f,44.0f,-.55f,46.2f,-.55f,45.6f,-1.12f,43.65f,-1.15f);
    }

    private static void svd(Builder b) {
        // The entire warm rear triangle is empty. The repeating front wood is a different mass.
        p(b,RUBBER,3.13f,0,-.8f,2.5f,-1.0f,3.3f,-14.9f,.9f,-15.5f,0,-14.7f);
        p(b,WOOD,3.05f,1,.6f,7,1.45f,18,.3f,27,-2.3f,28,-5.75f,22,-5.1f,13,-2.8f,3,-2.55f);
        p(b,WOOD,2.65f,1.4f,-11.1f,6,-11.7f,17,-10.6f,21,-8.0f,24,-8.1f,21,-12.35f,12,-14.6f,3.0f,-15.1f);
        p(b,WOOD,2.78f,20,-1.5f,28,-1.7f,30,-4.0f,23.2f,-15.75f,19.5f,-16.1f,17.7f,-13.5f,22.3f,-5.1f);
        b.loft(GRIP,BEVEL,4,.5f,.9f,3.25f,6,2.45f,1.35f,3.4f,16,2.1f,1.40f,3.32f,19,.7f,.9f,2.35f);
        p(b,PAINT_DARK,3.4f,26,1.6f,46,2.3f,53,.4f,53,-3.75f,45,-6.4f,31,-5.7f,26,-3.5f);
        b.loft(PAINT_DARK,ROUND,28,1.4f,1.45f,2.5f,34,1.7f,2.0f,3.0f,46,1.5f,1.85f,2.85f,50,.8f,1.3f,2);
        inlay(b,IRON,3.41f,28.1f,.85f,42.85f,1.18f,49.15f,.62f,46.8f,-.6f,29.55f,-1.0f);
        medallion(b,GUNMETAL,31.0f,-2.75f,3.48f,.65f,.65f);
        keeper(b,26.8f,35,-4.3f,6.1f);
        p(b,GUNMETAL,2.64f,36,-4.5f,44,-4.4f,44.8f,-11.2f,49,-17.4f,46.7f,-19.2f,40,-16.9f,37.4f,-11.6f);
        inlay(b,IRON,2.65f,38.2f,-6.2f,39.6f,-6.3f,40.5f,-11.4f,44.1f,-16.45f,42.6f,-15.9f,39.2f,-11.8f);
        b.loft(WOOD,BEVEL,50,-.5f,2.55f,2.65f,53,-.2f,3.45f,3.7f,67,-.1f,3.25f,3.5f,
                76,.0f,2.3f,2.65f,78,0,1.6f,1.8f);
        band(b,IRON,52.4f,54.2f,0,3.6f,3.8f);
        band(b,IRON,74,76,0,2.85f,3.05f);
        inlay(b,PAINT_DARK,3.5f,56,.85f,63,1.0f,61.8f,-.25f,55.75f,-.45f);
        inlay(b,PAINT_DARK,3.4f,64.3f,.85f,70.3f,.81f,68.85f,-.45f,63.85f,-.42f);
        inlay(b,WOOD,3.50f,56.9f,-1.3f,68.7f,-1.15f,67.5f,-2.1f,57.0f,-2.15f);
        inlay(b,STRIPE,3.52f,70.9f,.35f,72.0f,.3f,71.8f,-1.2f,70.7f,-1.2f);
        b.loft(GUNMETAL,ROUND,73,0,1.5f,1.63f,81,0,1.45f,1.48f,96,0,1.16f,1.25f,100,0,1.2f,1.3f);
        endBead(b,IRON,96.6f,100,1.65f);
        tinyArch(b,91.5f,0,5.3f);
        glassTube(b,24.5f,49.8f,7.2f,2.55f,1.6f,PAINT);
    }

    private static void awp(Builder b) {
        // A broad sculpted chin, an actual void at the wrist and the biggest glass bell.
        b.loft(PAINT,BEVEL,1,-6.6f,7.1f,4,5,-6.0f,7.4f,4.6f,13,-5.2f,6.9f,4.5f,
                18,-4.4f,6.15f,4.0f,22,-3.5f,4.6f,3.55f);
        p(b,RUBBER,4.4f,0,.7f,2.8f,1.1f,3.5f,-13.4f,1.2f,-14.7f,0,-14);
        b.loft(GRIP,BEVEL,4,1.05f,.95f,3.45f,7,3.30f,1.8f,3.95f,19,3.35f,1.65f,3.55f,24,1.0f,.95f,2.7f);
        p(b,PAINT,3.25f,16,1.5f,32,1.5f,37,-1.4f,35,-3.3f,27,-2.4f,17,-2.45f);
        p(b,PAINT,3.05f,17,-8.0f,21,-10.15f,26,-10.5f,30,-8.5f,29,-12.5f,25,-14.1f,18,-13.0f,15,-11.5f);
        p(b,PAINT_DARK,3.12f,28,-2.0f,34,-.6f,38,-3.5f,33,-7.7f,28,-17,24.55f,-17.2f,24,-15.0f);
        b.loft(PAINT,BEVEL,32,-3.6f,3.4f,3.65f,39,-3.25f,4.25f,4.5f,53,-3.4f,4.65f,4.6f,
                65,-3.0f,4.0f,4.25f,71,-2.0f,2.5f,3.75f,73,-1.25f,1.65f,2.6f);
        b.loft(GUNMETAL,ROUND,31,1.65f,2.0f,2.45f,36,2.1f,2.25f,2.8f,54,1.6f,2.1f,2.7f,
                62,.65f,2.05f,2.45f,69,0,2,2.20f,94,0,1.8f,1.95f);
        b.loft(IRON,BEVEL,92,0,1.85f,2.0f,94,0,2.95f,2.95f,99,0,2.95f,3,100,0,2.3f,2.6f);
        inlay(b,STEEL,2.92f,94.6f,1.0f,98.8f,1.0f,98.2f,-.20f,95.3f,-.4f);
        p(b,IRON,3.05f,41,-6.8f,50,-6.8f,49.7f,-14.4f,47.8f,-15.2f,42.2f,-14.8f);
        keeper(b,32.0f,40.7f,-5.35f,5.2f);
        inlay(b,PAINT_DARK,4.53f,40,-3.2f,61.8f,-2.4f,65,-3.2f,61.5f,-4.7f,41.8f,-5.25f);
        inlay(b,STRIPE,4.69f,52.4f,-3.65f,55.15f,-3.53f,54.1f,-4.3f,51.58f,-4.40f);
        glassTube(b,28.2f,60.6f,10.05f,3.85f,2.6f,IRON);
        medallion(b,STEEL,36.3f,-1.95f,3.94f,1.35f,1.35f);
        medallion(b,GUNMETAL,53,-5.7f,4.24f,.75f,.75f);
    }

    private static void m249(Builder b) {
        // Small bent rear wire balances a large canvas-like block, its tab and diagonal seam.
        p(b,RUBBER,3.55f,.2f,1.15f,3.6f,2.1f,4.2f,-11.3f,1.5f,-13.1f,.2f,-12.1f);
        b.loft(GUNMETAL,ROUND,2,1.15f,1.7f,2.35f,6,1.55f,1.8f,2.55f,23,1.2f,1.65f,2.1f,28,1.1f,2.1f,2.65f);
        b.rod(IRON,3.1f,-11,11,-11.4f,1.35f,2.3f);
        b.rod(GUNMETAL,10.7f,-11.4f,24,-3.0f,1.35f,2.1f);
        p(b,GRIP,2.65f,19,1,29,1,30,-4,26,-6.8f,23,-6.4f,21,-4.1f);
        b.loft(IRON,BEVEL,25,-.6f,3.65f,3.85f,29,-1.1f,4.85f,4.55f,49,-1.0f,4.85f,4.75f,60,-.65f,3.8f,4.05f);
        p(b,PAINT,4.25f,28,2.75f,32,5.45f,47,5.9f,57,3.9f,60,2.5f,58,.65f,30,.50f);
        inlay(b,STEEL,4.28f,30.2f,3.3f,51.2f,3.8f,54.1f,2.65f,31.2f,2.05f);
        palm(b,30,-4.85f,6.6f,13.4f,3.9f,GRIP);
        keeper(b,34.3f,40.5f,-5.2f,5);
        p(b,PAINT_DARK,4.8f,39,-5.1f,56,-5.1f,60,-8.25f,58,-20.4f,54,-22.0f,40,-21.6f,37.7f,-18.3f,38.2f,-8.0f);
        p(b,GRIP,4.95f,37.9f,-6.5f,58.0f,-6.4f,60,-8.0f,59.7f,-9.6f,38,-9.65f);
        inlay(b,PAINT,4.82f,40.15f,-10.0f,57.4f,-10.0f,55.55f,-18.4f,53.35f,-20,41.25f,-19.8f);
        inlay(b,PAINT_DARK,4.98f,41.2f,-10.2f,44.2f,-10.2f,53.35f,-19.75f,49.7f,-19.75f);
        inlay(b,STRIPE,5.13f,42.15f,-10.55f,43.45f,-10.55f,49.5f,-16.9f,48.15f,-16.9f);
        b.loft(GUNMETAL,ROUND,55,.1f,2.1f,2.25f,64,.1f,2.4f,2.45f,77,0,2.05f,2.05f,95,0,1.65f,1.74f,100,0,1.6f,1.72f);
        b.loft(GRIP,BEVEL,55,-1.8f,2.55f,3.3f,60,-2.0f,3.45f,4.0f,74.9f,-1.95f,3.25f,3.8f,80,-1.25f,2.45f,3.0f,82,-.6f,1.45f,2.1f);
        for(int i=0;i<4;i++){float x=61+i*4;float r=4.0f-.06f*i;
            b.loft(PAINT_DARK,BEVEL,x,-1.8f,3.60f-.10f*i,r+.20f,x+1.50f,-1.8f,3.55f-.10f*i,r+.13f);}
        b.rod(IRON,50.4f,3.4f,55.5f,10.15f,1.05f,1.6f);
        b.rod(IRON,65.8f,2.0f,62.2f,10.1f,.95f,1.45f);
        p(b,RUBBER,2.2f,54.4f,9.3f,62.4f,9.3f,63.4f,10.55f,62.25f,11.75f,55.7f,11.5f);
        tinyArch(b,86.2f,0,5.7f);
        endBead(b,IRON,94.8f,100,2.15f);
    }

    /** Hanging curved decorative plate. Its two big folded highlights describe the bend
     * from both sides, rather than a dozen noisy lines. */
    private static void crescent(Builder b,float x,float y,float w,float h,float flare,int main,int inset) {
        float d=2.76f, knee=y-h*.56f, foot=y-h;
        p(b,main,d,x,y,x+w,y+.45f,x+w-.15f,knee+2,x+w+flare*.32f,knee-1,
                x+w+flare,foot+1.35f,x+w+flare-.7f,foot-.65f,x+flare-1.45f,foot+.1f,
                x+flare*.23f,knee-.5f,x+.4f,knee+2.25f);
        inlay(b,inset,d+.01f,x+1.25f,y-1.2f,x+2.75f,y-1.15f,x+2.55f,knee+1.35f,
                x+flare*.32f+2.2f,knee-1.65f,x+flare+2.0f,foot+1.55f,x+flare+.65f,foot+1.8f,
                x+flare*.30f+.85f,knee-1.0f,x+1.35f,knee+1.15f);
        inlay(b,inset,d+.01f,x+w-2.8f,y-1.1f,x+w-1.55f,y-1.0f,x+w-1.6f,knee+2.2f,
                x+w+flare-1.5f,foot+1.35f,x+w+flare-3.1f,foot+1.55f,x+w-2.85f,knee+1.55f);
        p(b,IRON,2.86f,x+flare-1.55f,foot+1.4f,x+w+flare-.2f,foot+2.35f,
                x+w+flare+.4f,foot+.5f,x+w+flare-.4f,foot-.75f,x+flare-1.6f,foot-.55f);
    }

    private static void rpk(Builder b) {
        // A dropped broad wooden heel tapers into a thin neck. The long curved sail
        // and a long, bright exposed nose give this a different center of gravity from the AK.
        b.loft(WOOD,BEVEL,1,-9.55f,7.80f,3.8f,7,-8.2f,7.7f,4.38f,13,-5.7f,6.4f,3.80f,
                20,-3.7f,3.0f,2.75f,25,-3.15f,2.0f,2.2f,29,-2.3f,2.1f,2.45f);
        p(b,RUBBER,3.88f,0,-1.7f,2.15f,-1.0f,3,-16.7f,1.2f,-17.85f,0,-17.35f);
        p(b,PAINT_DARK,3.1f,4.5f,-1.8f,10.5f,1.3f,17,.95f,19,-1.15f,13,-1.7f,6,-3.2f);
        b.loft(PAINT_DARK,BEVEL,26,-1.5f,3.0f,3.0f,29,-1.15f,3.7f,3.45f,43,-1.2f,3.7f,3.55f,49,-1.0f,3.0f,3.05f);
        b.loft(PAINT,ROUND,28,1.30f,1.55f,2.65f,31,2.0f,1.95f,2.90f,42,1.9f,1.85f,2.80f,49,.55f,1.15f,2.05f);
        inlay(b,IRON,3.54f,29.3f,.4f,32.85f,1.30f,43.25f,1.05f,46.8f,-.25f,44.95f,-.70f,32.8f,-.70f);
        inlay(b,GUNMETAL,3.69f,33.75f,.39f,40.85f,.61f,42,.13f,40.3f,-.25f,33.85f,-.22f);
        palm(b,30.5f,-4.05f,5.15f,12.0f,3.8f,WOOD);
        keeper(b,34.45f,40.4f,-4.15f,4.45f);
        crescent(b,39.55f,-4.35f,7.7f,17.85f,11.25f,IRON,GUNMETAL);
        b.loft(WOOD,BEVEL,47,-.65f,2.65f,2.95f,51,-.85f,3.55f,3.65f,62,-.85f,3.35f,3.45f,68,-.1f,2.3f,2.65f);
        band(b,IRON,47.5f,49.5f,-.05f,3.0f,3.1f);
        band(b,IRON,66,68,-.1f,2.55f,2.75f);
        b.loft(GUNMETAL,ROUND,51,2,1.15f,1.65f,58,2.25f,1.25f,1.70f,71,2.15f,1.05f,1.36f,74,.65f,.78f,1.05f);
        b.loft(GUNMETAL,ROUND,61,0,1.9f,1.85f,72,0,1.55f,1.65f,83,0,1.45f,1.55f,97,0,1.23f,1.3f,100,0,1.24f,1.35f);
        b.rod(IRON,72.9f,-.85f,77,-4.3f,.73f,1.5f);
        b.rod(GUNMETAL,76.8f,-4.25f,90.3f,-5.9f,.80f,1.6f);
        b.rod(IRON,90,-5.85f,92.4f,-.85f,.85f,1.85f);
        tinyArch(b,87,0,5.2f);
        endBead(b,IRON,97,100,1.7f);
        inlay(b,IRON,3.56f,31.2f,-1.35f,39.7f,-1.35f,38.55f,-2.5f,32.35f,-2.65f);
        medallion(b,BRASS,31.75f,-1.95f,3.73f,.42f,.42f);
    }

    private static void pecheneg(Builder b) {
        // Low back fork, broad lower case, high asymmetric handle and a long corrugated cowl.
        p(b,GRIP,3.65f,0,1.85f,4.4f,2.1f,5.6f,-11.1f,2.0f,-14.15f,0,-13.75f);
        p(b,PAINT_DARK,3.10f,2.4f,1.6f,24,2.7f,28,.75f,27,-2.15f,11,-1.9f,3.35f,-2.8f);
        p(b,IRON,2.75f,2.35f,-11.15f,7.5f,-11.1f,22.0f,-4.25f,25.9f,-3.55f,25.0f,-6.25f,9.25f,-14,2.5f,-14);
        b.loft(IRON,BEVEL,23,-.55f,3.5f,3.6f,29,-1.0f,4.70f,4.8f,48,-1.0f,4.75f,4.95f,
                57,-1.1f,4.55f,4.5f,64,-.25f,3.4f,3.65f);
        p(b,PAINT,4.85f,26,2.3f,30,4.8f,41,5.6f,50,5.4f,57,3.25f,54.5f,1.3f,28,1.15f);
        palm(b,29.3f,-4.7f,6.2f,12.65f,4.15f,GRIP);
        keeper(b,33.6f,39.3f,-5.2f,4.55f);
        p(b,GUNMETAL,4.85f,37.9f,-5,57.65f,-4.25f,61,-7.7f,60,-16.3f,53.1f,-19.6f,42.6f,-19.1f,38.0f,-15.8f);
        p(b,PAINT_DARK,4.98f,41.4f,-7.65f,57.9f,-6.5f,59,-8.6f,58.5f,-14.7f,53.15f,-17.35f,42.35f,-17.25f);
        inlay(b,PAINT,4.99f,44,-8.65f,56.7f,-7.9f,55.5f,-10.1f,45.65f,-11.1f);
        inlay(b,STRIPE,5.15f,47,-8.95f,54.9f,-8.45f,53.5f,-9.45f,47.9f,-9.95f);
        b.loft(GUNMETAL,ROUND,54,.05f,2.65f,3.0f,63,.15f,3.05f,3.25f,75,0,3.15f,3.3f,
                87,0,2.65f,2.85f,93,0,2.30f,2.4f,100,0,1.7f,1.8f);
        b.loft(GRIP,BEVEL,55,-1.5f,2.4f,3.75f,60,-1.7f,3.25f,4.2f,71,-1.35f,2.75f,3.9f,77,-1,2.35f,3.55f,80,-.5f,1.65f,2.8f);
        for(int i=0;i<5;i++){float x=74+i*2.9f, r=3.30f-.12f*i;
            band(b,i%2==0?STEEL:IRON,x,x+.83f,0,r,r+.11f);}
        b.rod(IRON,38.5f,3.0f,44.0f,12.0f,1.35f,1.65f);
        p(b,GUNMETAL,2.1f,42.3f,11.25f,46,13.0f,57.2f,11.6f,62.5f,8.0f,60.9f,6.7f,55.3f,9.35f,44,10.2f);
        b.rod(IRON,61.2f,7.4f,67.1f,2.25f,1.05f,1.6f);
        p(b,RUBBER,2.42f,44.3f,11.4f,46.6f,13.25f,55.45f,12.15f,56.75f,10.4f,54.7f,9.85f,45.2f,10.45f);
        p(b,GUNMETAL,1.35f,87,1.2f,89.6f,1.3f,90.35f,6.0f,89.0f,6.2f,87.6f,4.85f);
        endBead(b,IRON,93,100,2.3f);
    }

    /** An arch that really has sky underneath; used only on the two related pieces. */
    private static void highBridge(Builder b,float a,float e,float bottom,float top,int mat) {
        p(b,mat,1.65f,a,bottom,a+3.1f,bottom,a+4.8f,top-1.5f,a+2.9f,top);
        p(b,mat,1.65f,e-3.7f,bottom,e,bottom,e-1.85f,top,e-4.1f,top-1.3f);
        p(b,mat,1.84f,a+2.2f,top-1.75f,e-1.65f,top-1.7f,e-.95f,top+.65f,
                e-1.7f,top+1.65f,a+2.6f,top+1.65f,a+1.65f,top+.75f);
        inlay(b,STEEL,1.86f,a+4.1f,top+.85f,e-3.35f,top+.85f,e-4.45f,top+.12f,a+4.5f,top+.02f);
    }
    private static void m16(Builder b) {
        p(b,GRIP,3.75f,0,.7f,24,1.3f,30,-1.5f,29,-4.55f,20,-7.3f,2.2f,-13.0f,0,-12.1f);
        p(b,RUBBER,3.87f,0,1.35f,2.3f,1.1f,3.1f,-12.7f,1.25f,-13.85f,0,-13.4f);
        inlay(b,PAINT_DARK,3.77f,4.1f,-.8f,20.0f,.10f,24.4f,-1.45f,15.1f,-4.75f,4.65f,-9.05f);
        b.loft(IRON,ROUND,23,.5f,2.0f,2.2f,31,.6f,2.45f,2.55f,36,.5f,2.4f,2.55f);
        p(b,GUNMETAL,3.50f,29,2.55f,52.3f,2.5f,55,.15f,54,-2.8f,48.1f,-6.6f,34,-6.6f,29.1f,-3.8f);
        b.loft(IRON,ROUND,29,1.25f,1.60f,2.80f,34,1.45f,1.95f,3.05f,51,1.4f,1.9f,3.05f,55,.4f,1.45f,2.30f);
        palm(b,32.7f,-5.3f,5.35f,12.1f,3.85f,GRIP);
        keeper(b,36.8f,44.7f,-5.7f,4.95f);
        crescent(b,44,-5.35f,6.65f,11.7f,3.35f,GUNMETAL,IRON);
        highBridge(b,30.5f,48.6f,2.15f,7.6f,IRON);
        b.loft(PAINT,BEVEL,52,-.30f,3.6f,4.05f,58,-.2f,3.8f,4.0f,66,-.05f,3.1f,3.3f,
                75,.0f,1.95f,2,78,.0f,1.60f,1.75f);
        for(int i=0;i<5;i++){float x=55.8f+i*3.65f, h=3.85f-.24f*i,z=4.1f-.27f*i;
            b.loft(PAINT_DARK,BEVEL,x,-.18f,h,z,x+1,-.14f,h-.06f,z-.06f);}
        b.loft(IRON,ROUND,73,0,1.48f,1.62f,80,0,1.58f,1.65f,82,0,1.17f,1.27f,99,0,1.17f,1.25f);
        tinyArch(b,78.5f,0,6.05f);
        endBead(b,IRON,95.3f,100,1.65f);
        inlay(b,IRON,3.54f,33,-.55f,45.6f,-.45f,44.75f,-1.62f,34.2f,-1.75f);
        inlay(b,STRIPE,3.70f,34.1f,-.72f,36.1f,-.71f,35.85f,-1.25f,34.3f,-1.34f);
    }

    private static void ak47(Builder b) {
        // Broad amber pear at the rear, curved warm fore-cheek, deep hooked dark lower sail.
        b.loft(WOOD,BEVEL,1,-6.55f,6.15f,3.65f,6,-5.55f,6.95f,4.05f,15,-3.7f,5.15f,3.65f,
                21,-3.1f,2.65f,2.6f,28,-2.6f,2.35f,2.45f,33,-2.0f,2.5f,2.75f);
        p(b,IRON,3.88f,.0f,-.55f,2.1f,-.1f,2.8f,-12.35f,.8f,-13.2f,0,-12.85f);
        p(b,PAINT_DARK,3.68f,29.1f,1.1f,49.7f,1.9f,54,.3f,54,-3.15f,46.2f,-6.1f,33,-5.8f,29,-4.4f);
        b.loft(PAINT,ROUND,29.4f,1.1f,1.15f,2.4f,33,1.9f,2.35f,3.33f,46.25f,1.9f,2.15f,3.15f,53.5f,.75f,1.25f,2.25f);
        inlay(b,IRON,3.70f,30.1f,.20f,32.4f,1.05f,44.2f,1.20f,49.05f,.34f,48.15f,-.65f,33.6f,-.65f);
        inlay(b,GUNMETAL,3.86f,32.5f,.57f,43.05f,.76f,44.4f,.15f,41.55f,-.12f,32.0f,-.08f);
        palm(b,34.1f,-4.6f,5.65f,11.6f,3.25f,WOOD);
        keeper(b,38.1f,45,-5.1f,4.8f);
        crescent(b,44.5f,-4.9f,7.5f,15.85f,8.7f,IRON,GRIP);
        b.loft(WOOD,BEVEL,51,-1,2.55f,2.95f,55,-1.60f,3.40f,3.7f,64,-1.9f,3.5f,3.82f,
                72,-.9f,2.65f,2.94f,75,-.10f,1.95f,2.22f);
        b.loft(WOOD,ROUND,55,2.25f,1.10f,1.95f,59,2.55f,1.55f,2.4f,69,2.40f,1.5f,2.30f,74,1.98f,.94f,1.5f);
        band(b,IRON,52.1f,53.5f,-.1f,2.9f,3.15f);
        band(b,IRON,73,75,.05f,2.35f,2.5f);
        inlay(b,WOOD,3.74f,58.4f,-1.25f,64.7f,-1.18f,68.5f,-2.65f,63.4f,-3.30f,58.0f,-2.65f);
        b.loft(IRON,ROUND,70,0,1.55f,1.6f,79,0,1.6f,1.65f,87,0,1.20f,1.35f,99.8f,0,1.20f,1.32f);
        b.loft(GUNMETAL,ROUND,70,2.30f,1.15f,1.35f,78,2.0f,.95f,1.25f,82,.6f,.75f,1);
        tinyArch(b,89.4f,0,5.4f);
        endBead(b,IRON,96.0f,100,1.62f);
        inlay(b,GUNMETAL,3.69f,32.6f,-1.15f,48,-.9f,46.5f,-2.65f,34,-2.7f);
        inlay(b,IRON,3.85f,34.6f,-1.55f,41.45f,-1.45f,40.5f,-2.15f,35.5f,-2.28f);
        medallion(b,BRASS,47.0f,-2.4f,3.74f,.56f,.56f);
        inlay(b,STRIPE,3.70f,30.70f,-2.1f,31.45f,-2.0f,31.35f,-3.9f,30.65f,-4.0f);
    }

    // The pair of rear bars is material and shadow, not a cutout painted on a flat side.
    private static void slideBack(Builder b,float heel,float neck,int pad,int shell) {
        b.loft(GUNMETAL,ROUND,2,.75f,1.45f,1.7f,7,.75f,1.65f,1.97f,neck-2,.75f,1.72f,2.1f,neck+2,.65f,2.1f,2.45f);
        p(b,shell,3.52f,1,1.85f,heel-2,2.15f,heel+1.9f,1.0f,heel+1.6f,-2.1f,6,-3.35f,2.0f,-5);
        p(b,shell,2.95f,1.5f,-11.35f,5,-12,heel+1,-4.75f,heel+1.5f,-2,heel-1,-1.9f,5.6f,-8.25f,2.8f,-7.2f);
        p(b,pad,3.66f,0,1.5f,2.6f,2.10f,4.2f,-11.4f,2.0f,-13.7f,0,-13.05f);
    }
    private static void m4a4(Builder b) {
        slideBack(b,18,29,RUBBER,PAINT_DARK);
        b.loft(IRON,ROUND,23,.7f,1.75f,2.2f,25.1f,.7f,2.25f,2.45f,29.3f,.65f,2.25f,2.5f);
        p(b,GUNMETAL,3.55f,27.7f,2.75f,48.5f,2.8f,53,1.2f,54,-2.6f,49.5f,-6.7f,34.2f,-6.5f,28,-3.8f);
        b.loft(IRON,ROUND,28,1.35f,1.75f,2.75f,31,1.9f,2.0f,3.0f,48,1.85f,1.9f,3.05f,52,.9f,1.6f,2.65f);
        inlay(b,IRON,3.56f,29.8f,1.56f,45.7f,1.82f,49.2f,.65f,47.15f,-.45f,35,-.65f,31.25f,-1.05f);
        inlay(b,GUNMETAL,3.72f,37.2f,.65f,43.2f,.9f,45.55f,.53f,44.1f,-.28f,36.5f,-.22f);
        medallion(b,IRON,31.5f,-2.85f,3.63f,.8f,.8f);
        palm(b,32.4f,-5.35f,5.7f,12.85f,3.9f,GRIP);
        keeper(b,36.4f,44.5f,-5.75f,5.3f);
        crescent(b,43.8f,-5.45f,7.25f,13.3f,4.15f,GUNMETAL,IRON);
        p(b,PAINT,3.85f,50,2.15f,55,3.85f,72.4f,3.25f,78.5f,.9f,77.2f,-2.5f,73.85f,-4.40f,53,-3.8f,50,-2.4f);
        for(int i=0;i<5;i++){float x=55+i*3.65f, r=3.75f-.07f*i;
            b.loft(GRIP,BEVEL,x,-.1f,r,r+.38f,x+1.3f,-.08f,r-.04f,r+.32f);}
        inlay(b,PAINT_DARK,3.87f,55,-1.8f,72,-1.8f,71,-2.75f,55.55f,-2.9f);
        b.loft(GUNMETAL,ROUND,74,0,1.65f,1.8f,81,0,1.7f,1.7f,82,0,1.28f,1.40f,97,0,1.32f,1.41f);
        tinyArch(b,79.8f,0,6.35f);
        endBead(b,IRON,94.5f,100,1.85f);
        prism(b,34.3f,3.65f,7.65f,4.8f);
        b.box(IRON,45.2f,2.75f,50.75f,3.65f,1.5f);
        inlay(b,IRON,3.56f,31.0f,-.8f,43.35f,-.65f,41.8f,-1.85f,32.85f,-2.35f);
        inlay(b,STRIPE,3.72f,32.6f,-1.10f,34.3f,-1.06f,34.0f,-1.80f,33.15f,-1.92f);
    }

    private static void hk416(Builder b) {
        // This one reads as a single long square machine, wider through the front, not the
        // rounded, ribbed front and tall front arch of the preceding piece.
        b.loft(GUNMETAL,ROUND,8,1.35f,1.75f,2.15f,19,1.45f,2,2.4f,29,1.40f,1.85f,2.15f);
        p(b,GRIP,4.1f,.4f,2.3f,6.7f,4.3f,18.55f,4.1f,23.5f,1.9f,22.0f,-.65f,14.4f,-2.6f,
                8.25f,-6.0f,4.1f,-13.1f,.8f,-14.5f);
        p(b,RUBBER,4.23f,0,2.25f,2.55f,3.05f,3.65f,-12.75f,1.25f,-15.0f,0,-14.5f);
        inlay(b,PAINT,4.12f,3.8f,1.1f,7.4f,2.9f,18.45f,2.7f,19.5f,1.6f,14,-.2f,7.0f,-1.9f);
        p(b,PAINT_DARK,3.0f,7.5f,-6.7f,15.55f,-3.4f,20.8f,-3.0f,20.4f,-5.1f,12.2f,-8.55f,6.25f,-10.65f);
        p(b,IRON,3.85f,25.9f,2.35f,50,3.45f,57.5f,1.85f,56.15f,-3.2f,48.75f,-7.4f,31.7f,-6.7f,26.2f,-4.55f);
        b.loft(GUNMETAL,BEVEL,25.2f,1.7f,1.95f,3.25f,30,1.80f,2.45f,3.70f,54,1.90f,2.55f,3.85f,58,1.60f,2.1f,3.65f);
        inlay(b,GRIP,3.86f,27.15f,1.7f,49.9f,2.1f,52.4f,.96f,50.65f,-.35f,35,-.74f,29,-1.45f);
        inlay(b,GUNMETAL,4.02f,36.9f,.95f,48.4f,1.24f,49.15f,.50f,47.10f,-.04f,36.85f,.02f);
        medallion(b,GUNMETAL,29.1f,-3.15f,3.9f,.68f,.68f);
        palm(b,31.2f,-5.55f,6.0f,13.25f,3.5f,GRIP);
        keeper(b,35.6f,44.7f,-5.8f,5.05f);
        crescent(b,43.75f,-5.65f,7.95f,14.35f,4.55f,IRON,GUNMETAL);
        b.loft(PAINT,BEVEL,51,-.1f,3.7f,4.2f,55,.0f,4.75f,4.7f,76,.05f,4.15f,4.35f,
                83,.0f,3.3f,3.75f,86,-.10f,2.25f,3.05f);
        // Long, pale edge of the side plate coupled to two dark, slanted graphic fields.
        inlay(b,IRON,4.53f,55.2f,1.55f,73.05f,1.7f,71.5f,-.05f,55.35f,-.4f);
        inlay(b,GUNMETAL,4.60f,56.45f,-1.4f,73.6f,-.9f,71.6f,-2.05f,58,-2.85f);
        grooves(b,PAINT_DARK,4.42f,72.5f,1.7f,3,3.1f,-1.2f,2.6f);
        b.box(IRON,29.3f,3.7f,80.8f,4.55f,2.05f);
        for(int i=0;i<6;i++)b.box(STEEL,48+i*5,4.15f,50.5f+i*5,5.15f,2.25f);
        prism(b,37.7f,4.5f,9.25f,6.6f);
        b.loft(IRON,ROUND,81,0,1.9f,2.15f,88,0,1.7f,1.95f,93,0,1.35f,1.47f,99,0,1.4f,1.54f);
        endBead(b,GUNMETAL,94.5f,100,2.10f);
        inlay(b,PAINT_DARK,3.88f,28.9f,-.85f,41.2f,-.65f,39.1f,-2.30f,30.4f,-2.6f);
        inlay(b,STRIPE,4.04f,30.2f,-1.10f,32.45f,-1.05f,31.95f,-1.85f,30.73f,-1.95f);
    }

    private static void g36(Builder b) {
        // Open triangular heel, window bridge on top, flat contrasting mid insert.
        p(b,RUBBER,3.65f,0,1.55f,3.1f,1.9f,4.0f,-13.7f,1.8f,-15.2f,0,-14.35f);
        p(b,GRIP,3.25f,2.2f,2.15f,21.6f,2.7f,29,1,30,-1.7f,24,-2.0f,5.3f,-1.3f,2,-2.65f);
        p(b,GRIP,2.9f,1.9f,-12.25f,5.5f,-12.15f,23,-4.45f,28.6f,-3.45f,29.2f,-5.95f,8.35f,-14.65f,2.0f,-14.85f);
        p(b,PAINT_DARK,3.50f,23.3f,1.85f,30.4f,2.9f,34,.9f,32.9f,-4.45f,28.5f,-6.25f,24.5f,-4.55f);
        b.loft(PAINT,BEVEL,28,-.45f,3.65f,3.45f,34,-1.0f,4.80f,4.35f,45,-1.2f,5.05f,4.38f,
                62,-.85f,4.85f,4.18f,68,-.25f,3.85f,3.75f);
        palm(b,33.5f,-4.85f,6.0f,12.9f,3.4f,GRIP);
        keeper(b,37.5f,46.8f,-5.1f,5.55f);
        p(b,PAINT_DARK,2.9f,46.6f,-5.25f,55,-4.65f,55.2f,-10.7f,58.4f,-17.35f,56.8f,-19.3f,49.6f,-18.4f,46.9f,-12.4f);
        p(b,GUNMETAL,3.02f,48.7f,-17.0f,57.6f,-17.35f,58.1f,-19.1f,56.8f,-20.1f,49.0f,-19.15f);
        inlay(b,STEEL,2.91f,48.85f,-7.9f,53.35f,-7.55f,53.9f,-10.75f,50.0f,-11.2f);
        inlay(b,GUNMETAL,2.91f,50,-12.65f,54.45f,-12.05f,56.45f,-15.85f,51.25f,-16.2f);
        p(b,GRIP,4.18f,58,2.95f,71.9f,3.5f,78.7f,2.8f,85.6f,.9f,83.95f,-3.3f,79.3f,-4.75f,60,-4.55f,57,-3.35f);
        inlay(b,GUNMETAL,4.20f,61.7f,1.0f,79.4f,1.1f,81.2f,-.25f,77.75f,-1.85f,62.15f,-2.25f);
        for(int i=0;i<3;i++){float x=64.0f+i*4.4f;
            inlay(b,IRON,4.38f,x,.55f,x+2.25f,.55f,x+1.85f,-1.15f,x-.45f,-1.15f);}
        p(b,GRIP,2.45f,32,2.9f,36.7f,2.9f,40.5f,8.95f,38.4f,10.05f,35.5f,8.65f);
        p(b,GRIP,2.35f,62.7f,3.4f,69.5f,3.25f,64.7f,9.6f,62.65f,10.5f,60.9f,8.85f);
        p(b,IRON,2.5f,36.7f,8.35f,62.0f,8.7f,65,8.95f,63.6f,10.95f,38.2f,11.15f,36.8f,10.45f);
        p(b,GUNMETAL,2.01f,40.8f,10.55f,59.6f,10.55f,58.5f,11.7f,42.15f,11.65f);
        b.loft(GUNMETAL,ROUND,80,0,2.1f,2.2f,86,0,2.3f,2.35f,90,0,1.65f,1.75f,98.9f,0,1.7f,1.75f);
        endBead(b,IRON,94.05f,100,2.1f);
        inlay(b,PAINT_DARK,4.38f,34.6f,-.1f,47.5f,.2f,44.95f,-1.4f,36.5f,-1.95f);
        inlay(b,STRIPE,4.54f,41.6f,-.45f,44.9f,-.4f,43.8f,-1.05f,40.85f,-1.15f);
    }

    private static void aug(Builder b) {
        // No separate conventional rear stock: the swept, bulbous lower shell IS the silhouette.
        b.loft(PAINT,BEVEL,1,-5.65f,6.4f,4.0f,5,-5.45f,7.15f,4.55f,14,-4.9f,6.9f,4.6f,
                24,-3.7f,5.9f,4.4f,39,-2.5f,5.1f,4.25f,52,-1.50f,4.2f,3.75f,64,-.85f,3.0f,3.15f);
        p(b,RUBBER,4.31f,0,.65f,2.35f,1.35f,3.45f,-11.95f,1.4f,-13.15f,0,-12.55f);
        p(b,PAINT_DARK,4.0f,3.7f,.35f,10,2.75f,24,3.7f,36.8f,2.2f,42.1f,.85f,37.0f,-.25f,16.0f,.6f,6,-.6f);
        inlay(b,PAINT_DARK,4.38f,11.0f,-4.2f,22,-2.45f,40.15f,-1.65f,35.6f,-3.35f,15.4f,-5.95f);
        inlay(b,STRIPE,4.53f,17,-4.45f,30.5f,-2.9f,28.2f,-3.8f,17.4f,-5.2f);
        p(b,GUNMETAL,2.90f,24,-7.30f,31.9f,-6.45f,33.35f,-9.6f,30.1f,-18.95f,27.7f,-20.05f,21.7f,-18.6f,25.3f,-10.3f);
        inlay(b,GUNMETAL,2.92f,26.25f,-10.6f,30.65f,-9.95f,29.5f,-13.6f,24.65f,-14.2f);
        p(b,GRIP,3.14f,21.5f,-17.4f,30.4f,-18.55f,29.9f,-20.20f,27.85f,-21,20.9f,-19.15f);
        p(b,GRIP,3.1f,52,-1.8f,59,-1.35f,58.0f,-6.5f,56.45f,-15.9f,53.4f,-17.25f,50.0f,-15.3f,52.95f,-5.5f);
        b.rod(PAINT_DARK,55.2f,-15.9f,62.5f,-15.25f,1.0f,1.65f);
        b.rod(PAINT_DARK,62.3f,-15.3f,69.15f,-6.0f,1.15f,1.65f);
        b.rod(PAINT_DARK,69,-6.05f,66,-2.8f,1.0f,1.65f);
        b.loft(IRON,BEVEL,52,.85f,2.6f,3.35f,58,1.1f,3.15f,3.85f,68,.65f,2.6f,3.45f,
                74,0,2.1f,2.5f,79,0,1.75f,2.0f);
        p(b,PAINT_DARK,1.85f,41,2.1f,47,2.5f,55.2f,8.8f,54.4f,10.0f,51.2f,9.30f,45.2f,6.3f);
        p(b,IRON,1.7f,55.3f,2.2f,59.8f,2.3f,58.3f,8.2f,55.5f,8.65f);
        b.loft(GUNMETAL,ROUND,44.9f,8.8f,1.55f,1.75f,47.0f,8.8f,2.1f,2.15f,51.0f,8.8f,1.55f,1.7f,
                59.4f,8.8f,1.55f,1.7f,62,8.8f,2.20f,2.3f,65,8.8f,2.1f,2.15f);
        band(b,RUBBER,44.6f,47.05f,8.8f,1.91f,2.0f);
        band(b,GLASS,44.36f,44.65f,8.8f,1.43f,1.49f);
        band(b,GLASS,64.95f,65.19f,8.8f,1.72f,1.76f);
        p(b,GRIP,2.25f,70,-1.45f,75,-1.25f,73.6f,-4.6f,71.95f,-12.35f,69.5f,-13.25f,67.1f,-11.9f,70.0f,-4.2f);
        b.loft(IRON,ROUND,71,0,1.85f,2.0f,79,0,1.75f,1.85f,85,0,1.46f,1.55f,99,0,1.3f,1.45f);
        endBead(b,IRON,94.8f,100,1.90f);
    }

    private static void famas(Builder b) {
        // A wide, squared rear and a long window in the roof offset the rearward lower plate.
        b.loft(GRIP,BEVEL,1,-3.5f,5.0f,4.2f,5,-4.0f,6.5f,4.7f,14,-3.75f,6.0f,4.5f,
                24,-2.9f,5.55f,4.15f,44,-2.6f,4.65f,3.75f,58,-1.5f,4.0f,3.45f);
        p(b,RUBBER,4.5f,0,1.65f,2.35f,2.15f,3.4f,-10.0f,1.3f,-11.3f,0,-10.95f);
        p(b,PAINT,4.2f,4.8f,.0f,10.55f,3.7f,21.9f,4.9f,31.3f,3.2f,31.25f,.55f,20.15f,-.15f,7.1f,-2.15f);
        p(b,PAINT_DARK,3.94f,25,2.5f,63.2f,2.95f,70,.85f,69.35f,-3.5f,61,-5.0f,38,-5.9f,25.2f,-5.0f);
        p(b,GUNMETAL,2.8f,26.1f,-5.95f,34.25f,-5.45f,34.7f,-8.5f,34.20f,-17.25f,27.70f,-18.35f,25.75f,-16.85f);
        p(b,IRON,2.94f,25.85f,-15.75f,34.3f,-15.95f,34.6f,-17.9f,27.65f,-18.9f,25.8f,-17.7f);
        grooves(b,GUNMETAL,2.80f,28.15f,-7.7f,2,2.65f,-.25f,7.0f);
        palm(b,52.7f,-3.55f,6.6f,14.7f,2.1f,GRIP);
        keeper(b,57.25f,64.90f,-4.30f,7.85f);
        p(b,GRIP,3.62f,55.7f,2.45f,72.85f,2.95f,81,.55f,81,-2.4f,76,-4.6f,61.2f,-4.5f,56,-3.5f);
        b.loft(GUNMETAL,ROUND,75,0,1.85f,2.05f,84,0,1.95f,2.05f,89,0,1.5f,1.65f,97,0,1.37f,1.5f);
        endBead(b,IRON,94.35f,100,1.95f);
        p(b,IRON,2.22f,29.1f,2.75f,34.2f,2.75f,38.5f,11.15f,36.9f,12.65f,33.5f,11.25f);
        p(b,IRON,2.15f,67.3f,2.8f,73.9f,2.4f,71.6f,10.95f,69.15f,12.5f,67.0f,11.3f);
        p(b,GUNMETAL,2.42f,34.65f,10.15f,68.15f,10.55f,71.50f,9.60f,71.05f,12.3f,68.2f,14.05f,38.6f,14.25f,35.75f,13.05f);
        p(b,GRIP,2.68f,41.6f,12.2f,63.5f,12.27f,65.4f,13.4f,64.1f,14.55f,43.05f,14.75f);
        p(b,PAINT,2.30f,60.5f,3.5f,64.6f,3.75f,68.05f,7.30f,67.0f,8.2f,64.7f,7.65f);
        inlay(b,IRON,3.97f,35.7f,.35f,55.85f,.85f,57.5f,-.25f,53.7f,-1.45f,36.7f,-1.75f);
        inlay(b,STRIPE,4.13f,38.65f,-.25f,49.75f,.15f,47.6f,-.72f,39.65f,-1.05f);
    }

    private static void ak74m(Builder b) {
        // Polymer stock with a deep, long side flute; the quieter bend and stepped front
        // collar keep the silhouette separate from the wooden, broad-heeled AK.
        p(b,PAINT_DARK,3.8f,.65f,.95f,17.4f,1.30f,28,-1.7f,30,-3.35f,27.7f,-5.35f,
                20,-5.0f,12.5f,-7.2f,3.05f,-11.75f,.65f,-11.40f);
        p(b,RUBBER,4.0f,0,1.5f,2.50f,1.5f,3.45f,-11.15f,1.1f,-12.5f,0,-12.05f);
        inlay(b,GRIP,3.81f,4.2f,-1.2f,16.0f,-.55f,21.5f,-2.25f,17.3f,-4.0f,10.8f,-4.55f,4.1f,-7.7f);
        inlay(b,GUNMETAL,3.97f,5.25f,-2.05f,15.2f,-1.55f,17.9f,-2.2f,13.95f,-2.95f,6,-3.45f);
        p(b,GUNMETAL,3.50f,28.0f,1.75f,50.4f,2.15f,55,0,54.25f,-3.65f,46.6f,-6.25f,31.0f,-5.4f,27.9f,-3.75f);
        b.loft(IRON,ROUND,28,1.35f,1.4f,2.45f,31.3f,1.95f,2.15f,3.2f,45.1f,1.9f,1.95f,2.95f,53,.75f,1.3f,2.15f);
        palm(b,32.8f,-4.6f,5.7f,12.2f,3.5f,GRIP);
        keeper(b,36.6f,43.7f,-4.9f,5);
        crescent(b,43.25f,-4.85f,7.55f,14.4f,6.1f,PAINT,GRIP);
        b.loft(GRIP,BEVEL,51,-.85f,2.7f,3.05f,55,-1.25f,3.50f,3.8f,66,-1.10f,3.15f,3.45f,
                73,-.60f,2.65f,2.9f,76,-.10f,1.9f,2.25f);
        p(b,PAINT_DARK,3.63f,56.15f,.85f,66.1f,1.0f,70.45f,.15f,67.1f,-1.25f,56.7f,-1.65f);
        inlay(b,STEEL,3.65f,57.55f,.18f,66,.31f,65.1f,-.28f,57.3f,-.55f);
        b.loft(GUNMETAL,ROUND,56,2.10f,1.2f,1.65f,60,2.35f,1.35f,1.95f,74,2.2f,1.05f,1.45f,81,.55f,.72f,1.0f);
        b.loft(GUNMETAL,ROUND,70,0,1.65f,1.67f,80,0,1.62f,1.7f,86,0,1.24f,1.35f,98,0,1.25f,1.4f);
        tinyArch(b,86.6f,0,4.65f);
        b.loft(IRON,BEVEL,92.4f,0,1.4f,1.5f,93.65f,0,2.0f,2.05f,98.8f,0,2.0f,2.05f,100,0,1.63f,1.75f);
        band(b,GUNMETAL,94.0f,95.3f,0,2.06f,2.1f);
        inlay(b,IRON,3.53f,31.3f,-.85f,39.75f,-.7f,38.2f,-1.85f,32.4f,-2.2f);
        medallion(b,GUNMETAL,31.4f,-3.6f,3.55f,.59f,.56f);
        inlay(b,STRIPE,3.67f,59,-.98f,60.9f,-.92f,60.5f,-1.4f,58.8f,-1.48f);
    }

    private static void val(Builder b) {
        // Very slender triangular wire frame behind a short body; no thin exposed nose
        // at all, just one long sealed dark cylinder with a pale graphic cuff.
        p(b,RUBBER,2.85f,.1f,-.75f,2.95f,-.65f,3.45f,-11.35f,1.4f,-12.75f,.1f,-12.25f);
        b.rod(IRON,1.7f,-.9f,7.5f,.9f,1.25f,1.8f);
        b.rod(GUNMETAL,7.15f,.85f,27.35f,.2f,1.1f,1.7f);
        b.rod(IRON,1.9f,-10.65f,6.05f,-11.7f,1.15f,1.65f);
        b.rod(GUNMETAL,5.7f,-11.65f,28,-3.35f,1.20f,1.75f);
        p(b,GRIP,3.0f,24.5f,.8f,30.3f,1.5f,32.5f,-.4f,30.1f,-4.75f,26.8f,-6.1f,24.8f,-4.4f);
        p(b,PAINT_DARK,3.62f,28,2.2f,47.9f,2.70f,54.65f,.85f,55.25f,-2.65f,49,-6.2f,32.45f,-5.5f,27.75f,-3.65f);
        b.loft(PAINT,ROUND,29,1.10f,1.45f,2.55f,33,1.8f,2.1f,3.2f,44,1.85f,2.1f,3.1f,51,1.0f,1.65f,2.55f);
        inlay(b,IRON,3.64f,29.8f,1.3f,45.45f,1.65f,50.7f,.45f,48.5f,-.05f,30.25f,-.2f);
        palm(b,31.8f,-4.65f,6.1f,12.1f,3.6f,WOOD);
        keeper(b,35.9f,43.75f,-4.85f,5.2f);
        crescent(b,43.15f,-4.85f,6.75f,12.35f,4.75f,PAINT_DARK,IRON);
        b.loft(GRIP,BEVEL,49,-.80f,2.9f,3.2f,53,-.90f,3.6f,3.65f,60,-.65f,3.3f,3.55f,64,0,2.8f,3.05f);
        b.loft(IRON,ROUND,56,.15f,2.2f,2.50f,60,.20f,3.0f,3.15f,64,0,3.12f,3.18f,
                91,0,3.10f,3.18f,98.5f,0,2.9f,3.0f,100,0,2.55f,2.75f);
        band(b,GUNMETAL,60.9f,64.4f,.10f,3.30f,3.42f);
        band(b,PAINT_DARK,66.1f,70.5f,0,3.24f,3.31f);
        band(b,STEEL,69.8f,70.55f,0,3.34f,3.41f);
        band(b,GUNMETAL,96.0f,98.65f,0,3.14f,3.23f);
        p(b,IRON,1.40f,90,2.1f,94.15f,2.1f,93.25f,5.95f,92.15f,6.4f,90.85f,5.20f);
        p(b,GRIP,1.7f,40.5f,3.20f,46.75f,3.3f,45.8f,4.6f,41.15f,4.7f);
        inlay(b,IRON,3.63f,31.4f,-.75f,43.95f,-.40f,42.15f,-1.65f,32.7f,-2.05f);
        inlay(b,STRIPE,3.79f,38.9f,-.82f,42,-.75f,41.35f,-1.18f,38.5f,-1.3f);
    }

    private static void ak12(Builder b) {
        // Faceted folding rear with a high sculpted pad, a stepped deck and a long,
        // squared fore-end. Painted cheek, dark rail and bright zig on different planes.
        b.loft(IRON,ROUND,8,1,1.55f,2.1f,20,.9f,1.8f,2.1f,29,.7f,1.68f,2.05f);
        p(b,PAINT_DARK,3.60f,1,1.2f,5.9f,2.85f,17.4f,2.95f,22.0f,1.5f,21.1f,-.8f,
                13.65f,-1.6f,7.9f,-3.4f,4.2f,-5.0f,1.65f,-4.0f);
        p(b,GRIP,3.05f,2,-10.95f,4.95f,-11.8f,18,-7.0f,21.2f,-5.65f,23,-2.65f,19.5f,-3.0f,16.7f,-5.25f,5.55f,-8.6f);
        p(b,RUBBER,3.82f,0,1.55f,2.95f,2.45f,4.55f,-11.25f,2.05f,-13.6f,0,-13.2f);
        inlay(b,PAINT,3.62f,4.1f,1.05f,7.15f,2.12f,16.85f,2.18f,19.03f,1.12f,15.4f,.2f,5.3f,-.65f);
        p(b,IRON,3.65f,26.4f,2.0f,50.55f,2.75f,56.0f,.4f,54.85f,-3.85f,47.3f,-6.55f,
                32.4f,-6.15f,26.35f,-4.35f);
        b.loft(GUNMETAL,BEVEL,26.9f,1.65f,1.8f,2.75f,32,1.95f,2.45f,3.3f,49,1.9f,2.30f,3.15f,55,1.1f,1.55f,2.5f);
        inlay(b,PAINT_DARK,3.66f,28.25f,.78f,32.1f,1.8f,45.4f,1.6f,48.2f,.3f,42.2f,-.25f,30.8f,-.65f);
        inlay(b,GUNMETAL,3.82f,30,.8f,33.2f,1.36f,35.9f,1.3f,34.4f,.58f,30,.22f);
        palm(b,31.9f,-4.85f,5.9f,12.85f,3.8f,GRIP);
        keeper(b,35.7f,44.1f,-5.25f,4.95f);
        crescent(b,43.45f,-5.1f,7.75f,15.1f,6.65f,PAINT_DARK,IRON);
        b.loft(PAINT,BEVEL,51,-.60f,3.0f,3.35f,55,-.55f,3.95f,4.25f,69,-.45f,3.85f,4.0f,
                77,-.15f,3.20f,3.5f,81,0,2.2f,2.8f);
        p(b,IRON,3.92f,56.05f,1.9f,73.75f,2.25f,76.4f,.55f,72.05f,-1.40f,56.4f,-1.7f);
        grooves(b,STEEL,3.94f,58.4f,.65f,3,4.75f,1.55f,1.15f);
        p(b,GUNMETAL,2.2f,29.8f,3.3f,72,3.80f,76.45f,3.4f,74.55f,4.95f,31.15f,5.05f,29.4f,4.55f);
        for(int i=0;i<5;i++)b.box(IRON,34.8f+i*7.9f,4.55f,38.0f+i*7.9f,5.65f,2.44f);
        p(b,GRIP,1.85f,32.05f,4.9f,37.65f,4.9f,36.95f,6.4f,33.2f,6.4f);
        b.loft(IRON,ROUND,74,0,1.85f,1.98f,82,0,1.76f,1.88f,88.6f,0,1.45f,1.55f,99,0,1.35f,1.45f);
        p(b,GUNMETAL,1.4f,79.8f,1.2f,84.8f,1.2f,84.1f,4.65f,82.25f,4.9f,81.7f,3.2f);
        endBead(b,IRON,92.25f,100,2.05f);
        inlay(b,IRON,3.66f,30.8f,-1.45f,43.2f,-1.1f,41.1f,-2.40f,31.8f,-2.70f);
        inlay(b,STRIPE,3.82f,32.2f,-1.70f,34,-1.63f,33.5f,-2.20f,32.0f,-2.28f);
        medallion(b,GUNMETAL,47.8f,-2.45f,3.69f,.67f,.67f);
    }

    private static void m4pod(Builder b) {
        // Long second sealed lobe under the front, broad ribbing and a higher open bridge.
        // This is a sculpted gallery shape only and shares no functional representation.
        slideBack(b,18.3f,29.2f,RUBBER,GRIP);
        inlay(b,PAINT,3.54f,3.1f,.95f,15.65f,1.35f,17.25f,.25f,12.5f,-.9f,4.0f,-1.1f);
        p(b,GUNMETAL,3.66f,27.7f,2.35f,51.25f,2.55f,55.2f,.65f,55,-2.9f,47.95f,-6.85f,
                34.0f,-6.7f,28.0f,-4.0f);
        b.loft(IRON,ROUND,27.9f,1.20f,1.65f,2.75f,31,1.8f,2.0f,3.0f,50,1.85f,1.9f,3.1f,54,.85f,1.45f,2.5f);
        palm(b,32.3f,-5.25f,5.8f,13.25f,3.55f,GRIP);
        keeper(b,36.35f,44.65f,-5.65f,5.1f);
        crescent(b,43.95f,-5.55f,7.2f,12.55f,3.8f,GUNMETAL,IRON);
        highBridge(b,30.45f,49.05f,2.65f,7.3f,IRON);
        b.loft(PAINT,BEVEL,51,.1f,3.1f,3.7f,56,.55f,3.65f,4.15f,72,.25f,3.2f,3.72f,79,0,2.45f,2.8f,81,0,1.75f,2.0f);
        p(b,GRIP,3.7f,53.35f,-2.0f,73.9f,-2.0f,77.4f,-3.45f,76,-5.65f,57.4f,-5.85f,53.4f,-4.5f);
        b.loft(GUNMETAL,ROUND,54.0f,-5.15f,2.05f,2.6f,58.2f,-6.7f,3.3f,3.28f,
                61.2f,-7.1f,3.8f,3.57f,78.0f,-7.1f,3.7f,3.5f,83.5f,-6.8f,3.15f,3.12f,85.0f,-6.4f,2.75f,2.75f);
        for(int i=0;i<5;i++){float x=61.1f+i*3.35f;
            band(b,i==0||i==4?PAINT_DARK:GRIP,x,x+1.50f,-7.03f,4.0f,3.8f);}
        band(b,STEEL,81.25f,83.40f,-6.83f,3.23f,3.33f);
        b.loft(GUNMETAL,ROUND,75,0,1.65f,1.75f,81,0,1.62f,1.70f,86.25f,0,1.24f,1.40f,99,0,1.32f,1.4f);
        tinyArch(b,81.25f,0,5.9f);
        endBead(b,IRON,94.85f,100,1.85f);
        inlay(b,IRON,3.70f,31.45f,-.75f,43,-.60f,41.35f,-1.8f,33.15f,-2.0f);
        inlay(b,STRIPE,3.87f,32.6f,-.95f,35,-.93f,34.4f,-1.63f,33.35f,-1.68f);
    }

    private static void akPod(Builder b) {
        // Counterpart with a solid warm stock, hooked lower sail and short
        // asymmetrical belly pod; there is a long break in its lower skyline before the tip.
        b.loft(WOOD,BEVEL,1,-5.85f,5.70f,3.65f,7,-4.75f,6.2f,3.98f,15,-3.2f,4.35f,3.4f,
                23,-2.65f,2.5f,2.68f,30,-2.05f,2.1f,2.45f);
        p(b,RUBBER,3.85f,0,.15f,2.2f,.5f,2.9f,-11.45f,.95f,-12.4f,0,-11.9f);
        p(b,GUNMETAL,3.64f,28,1.85f,50.4f,2.15f,55.3f,.25f,54.6f,-3.75f,47,-6.28f,31.5f,-5.6f,28,-4.2f);
        b.loft(PAINT_DARK,ROUND,28.45f,1.2f,1.35f,2.45f,32,1.8f,2.18f,3.31f,46.65f,1.8f,2.05f,3.0f,54,.60f,1.18f,2.2f);
        palm(b,32.8f,-4.6f,5.7f,12.3f,3.8f,WOOD);
        keeper(b,36.65f,44.1f,-4.95f,5.0f);
        crescent(b,43.65f,-4.90f,7.55f,15.25f,7.3f,PAINT_DARK,IRON);
        b.loft(WOOD,BEVEL,51,-.65f,2.35f,2.75f,55,-1.08f,3.05f,3.55f,65,-.95f,3.05f,3.44f,
                72.65f,-.65f,2.4f,2.8f,75.2f,-.12f,1.85f,2.18f);
        b.loft(WOOD,ROUND,56,2.0f,1.1f,1.85f,60,2.30f,1.40f,2.1f,69.0f,2.2f,1.3f,1.95f,74.3f,1.8f,.9f,1.45f);
        b.loft(GUNMETAL,ROUND,70.5f,2.15f,1,1.35f,77.1f,1.75f,.92f,1.20f,81.1f,.45f,.72f,.95f);
        b.loft(IRON,ROUND,70,0,1.55f,1.65f,78,0,1.60f,1.7f,86,0,1.27f,1.4f,99.5f,0,1.27f,1.4f);
        p(b,IRON,3.55f,56,-2.9f,72.5f,-2.35f,77,-3.5f,76.7f,-6.15f,65.5f,-6.8f,60,-6.3f,56.8f,-5.3f);
        p(b,GRIP,2.43f,58.6f,-4.5f,62.9f,-4.85f,61.35f,-10.5f,59.15f,-13.2f,56.4f,-12.25f,57.1f,-10.7f);
        b.loft(PAINT,BEVEL,61.35f,-6.00f,1.85f,2.0f,64,-6.75f,2.9f,2.95f,68.6f,-7.05f,3.5f,3.5f,
                73.1f,-7.0f,3.9f,3.91f,77,-6.55f,3.45f,3.48f,78.4f,-6.35f,2.95f,3.10f);
        band(b,IRON,74.9f,77.0f,-6.8f,3.9f,3.83f);
        band(b,STEEL,77.1f,78.65f,-6.4f,3.15f,3.24f);
        p(b,GRIP,3.5f,54.7f,-.75f,60.3f,-.3f,62.25f,-1.15f,60.25f,-2.45f,55.45f,-2.55f);
        tinyArch(b,86.75f,0,5.2f);
        endBead(b,IRON,93.15f,100,2.02f);
        inlay(b,IRON,3.67f,32,-1.2f,42.2f,-.9f,40.7f,-2.05f,33.1f,-2.55f);
        inlay(b,STRIPE,3.83f,33.3f,-1.5f,34.6f,-1.42f,34.45f,-2.0f,33.45f,-2.12f);
    }
}
