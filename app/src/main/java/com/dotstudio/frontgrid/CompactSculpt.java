package com.dotstudio.frontgrid;

import static com.dotstudio.frontgrid.PropSculpt.*;

/**
 * Sixteen original compact-prop sculptures for the Frontgrid catalog.
 * Coordinates are illustrator's units, not physical measurements. These are solid
 * pieces of screen art: the voids, profiles and deliberately exaggerated bevels
 * are composed for three-quarter, silhouette and handheld views.
 */
final class CompactSculpt {
    private CompactSculpt() {}

    static void build(int slot, PropSculpt.Builder b) {
        switch (slot) {
            case 32: tmp(b); break;
            case 33: mp5(b); break;
            case 34: mp7(b); break;
            case 35: p90(b); break;
            case 36: ump(b); break;
            case 37: bizon(b); break;
            case 38: macPair(b); break;
            case 39: pm(b); break;
            case 40: p228(b); break;
            case 41: glock(b); break;
            case 42: p99(b); break;
            case 43: eagle(b); break;
            case 44: usp(b); break;
            case 45: anaconda(b); break;
            case 46: infinityPair(b); break;
            case 47: eaglePair(b); break;
            default: throw new IllegalArgumentException("Compact art slot " + slot);
        }
    }

    // Outline order does not depend on whether the artist started at the tip or heel.
    private static float[] ccw(float[] xy) {
        float a = 0;
        for (int i=0, j=xy.length-2; i<xy.length; j=i,i+=2)
            a += xy[j]*xy[i+1] - xy[i]*xy[j+1];
        if (a < 0) {
            for (int l=0,r=xy.length-2; l<r; l+=2,r-=2) {
                float x=xy[l], y=xy[l+1];
                xy[l]=xy[r]; xy[l+1]=xy[r+1]; xy[r]=x; xy[r+1]=y;
            }
        }
        return xy;
    }

    private static void slab(Builder b,int mat,float depth,float... xy) {
        b.block(mat,0,depth,ccw(xy));
    }
    private static void cheeks(Builder b,int mat,float side,float half,float... xy) {
        ccw(xy);
        b.panel(mat, side,half,xy);
        b.panel(mat,-side,half,xy);
    }

    // A very low, tapered rib seated into an existing plane. Its material and
    // direction belong to the part underneath it, rather than a floating decal.
    private static void rib(Builder b,int m,float z,float x0,float y0,float x1,float y1,float r) {
        float dx=x1-x0,dy=y1-y0,len=(float)Math.hypot(dx,dy);
        float u=-dy*r/len,v=dx*r/len;
        // Four corners and the builder's bevel give each rib a soft chisel end
        // without the triangle cost of six-sided or round repeated decoration.
        cheeks(b,m,z,.34f,x0+.11f*dx+u,y0+.11f*dy+v,
            x1+.62f*u,y1+.62f*v, x1-.08f*dx-u,y1-.08f*dy-v,
            x0-.64f*u,y0-.64f*v);
    }

    // Rounded short jacket; the two widely separated pendant forms have different
    // widths, angles and ends. The narrow open bridge is not a painted line.
    private static void tmp(Builder b) {
        b.loft(GUNMETAL,BEVEL, 2,1,4,4, 8,2,8,7.6f, 19,2,8.5f,8,
            58,2,7.8f,8.2f, 80,1,6.6f,6.3f, 88,0,4.7f,5);
        slab(b,IRON,6.4f, 2,1, 16,4, 75,2, 87,-2, 80,-9, 57,-12,
            37,-9, 20,-11, 6,-8);
        slab(b,GRIP,6.5f, 13,-5, 37,-6, 32,-15, 26,-36, 22,-40,
            4,-37, 6,-28, 12,-15);
        cheeks(b,PAINT_DARK,6.6f,.7f, 15,-12, 30,-11, 25,-28,
            20,-34, 9,-33, 12,-22);
        slab(b,RUBBER,7, 5,-34, 26,-36, 26,-39, 20,-42, 3,-39);
        slab(b,PAINT,6, 62,-7, 82,-6, 80,-14, 74,-17, 72,-28,
            67,-33, 58,-29, 59,-16);
        cheeks(b,GRIP,6,.8f, 62,-16, 73,-18, 70,-27, 67,-30, 61,-27);
        b.rod(IRON,29,-18,43,-20,1.8f,3.8f);
        b.rod(IRON,43,-20,54,-8,2,3.8f);
        cheeks(b,PAINT,7.7f,.8f, 12,5, 26,8, 61,7, 70,3, 53,-1, 17,-1);
        cheeks(b,STRIPE,8.45f,.45f, 20,5, 40,6, 36,3.8f, 18,3);
        b.loft(STEEL,ROUND, 80,0,4.2f,4.8f, 88,0,4.5f,5, 93,0,4.5f,5, 94,0,3.5f,4);
        b.loft(IRON,BEVEL, 92,0,3.6f,4, 96,0,3.8f,4, 100,0,2.7f,3);
        b.loft(IRON,BEVEL, 12,9,1,3.5f, 15,10,1.8f,4.5f, 26,10,1.6f,4, 29,9,1,3.4f);
        // Fanned compression lines in the rear palm, vertical channels up front.
        rib(b,GRIP,7.16f, 12,-24,25,-20,.64f);
        rib(b,GRIP,7.16f, 11,-28,24,-24,.64f);
        rib(b,GRIP,7.16f, 10,-32,23,-28,.64f);
        rib(b,RUBBER,6.65f, 64,-26,66,-18,.72f);
        rib(b,RUBBER,6.65f, 68,-27,70,-19,.72f);
    }

    // Long solid rear wedge, round narrow upper ridge, and one sweeping crescent.
    private static void mp5(Builder b) {
        slab(b,GRIP,5.9f, 1,3, 5,6, 16,6, 34,4, 41,0, 40,-6,
            26,-8, 10,-17, 3,-18, 0,-16);
        cheeks(b,PAINT_DARK,5.9f,.65f, 4,2, 10,4, 31,2, 33,0, 14,-4, 5,-8);
        slab(b,RUBBER,6.7f, 0,4, 4,5, 5,-16, 2,-20, 0,-19);
        b.loft(IRON,ROUND, 26,2,3.2f,3.6f, 34,3,5.2f,5.9f,
            60,3,5.2f,5.7f, 84,2,3.3f,4, 94,1,2.7f,3.2f);
        slab(b,GUNMETAL,5.6f, 32,2, 66,2, 68,-5, 60,-10, 52,-8, 46,-8, 35,-7);
        slab(b,GRIP,5.1f, 38,-5, 51,-7, 49,-14, 42,-28, 38,-30, 29,-27, 33,-18);
        b.rod(IRON,43,-17,53,-18,1.5f,3);
        b.rod(IRON,53,-18,59,-9,1.5f,3);
        slab(b,IRON,4.6f, 57,-6, 66,-7, 65,-14, 66,-20, 71,-26,
            78,-31, 75,-36, 66,-33, 60,-27, 56,-18);
        cheeks(b,PAINT_DARK,4.64f,.43f, 59,-11, 64,-11, 64,-17, 66,-22, 70,-27,
            75,-31, 74,-33, 69,-30, 63,-25, 60,-19);
        rib(b,GUNMETAL,4.97f, 61,-12,62,-19,.70f);
        rib(b,GUNMETAL,4.97f, 62,-19,66,-25,.67f);
        rib(b,GUNMETAL,4.97f, 66,-25,73,-31,.65f);
        slab(b,RUBBER,4.95f, 71,-30, 76,-32, 78,-31, 77,-35, 75,-37, 69,-34);
        b.loft(PAINT,BEVEL, 61,-2,4.2f,5, 67,-3,6.5f,7.3f,
            75,-2.5f,6,7, 85,-.8f,3.5f,4.4f, 87,0,2.6f,3.3f);
        cheeks(b,STRIPE,6.65f,.55f, 69,0, 77,1, 75,-1.7f, 67,-3.3f);
        cheeks(b,IRON,5.75f,.49f, 32,1, 39,1.7f, 56,1, 60,-1, 51,-3.3f, 35,-3);
        b.loft(GUNMETAL,ROUND, 33,3,4.75f,5.5f, 34,3,5.48f,6.15f,
            36,3,5.48f,6.15f, 37,3,5.23f,5.9f);
        // A mould line along the hollow of the cheek, with a different soft
        // material on the end. Three shallow grip flutes run with the palm.
        rib(b,GRIP,6.42f, 7,.5f,23,1,.62f);
        rib(b,GRIP,6.42f, 7,-3,19,-1.7f,.63f);
        cheeks(b,RUBBER,5.12f,.58f, 38,-12, 46,-12, 44,-20, 39,-27, 33,-25);
        rib(b,GRIP,5.61f, 35,-23,41,-21,.64f);
        rib(b,GRIP,5.61f, 37,-19,43,-17,.64f);
        rib(b,GRIP,5.61f, 38,-15,44,-14,.60f);
        rib(b,IRON,7.03f, 69,-5.7f,71,.5f,.69f);
        rib(b,IRON,6.77f, 73,-5.4f,75,.3f,.63f);
        rib(b,IRON,6.13f, 77,-4.5f,79,0,.62f);
        // Twin shoulders leave an actual opening across the top in end-on views.
        cheeks(b,IRON,3.4f,1.2f, 81,2, 85,1, 89,9, 87,11, 84,9);
        b.loft(STEEL,BEVEL, 84,10,1,3.8f, 85,10.5f,1.5f,4.3f, 88,10,1,3.8f);
        b.loft(GUNMETAL,ROUND, 90,.5f,2.6f,3, 92,.5f,3.8f,4, 95,.5f,3.8f,4, 96,0,2.6f,3, 100,0,2.5f,3);
    }

    // Split horizontal tail, upright centre pendant and swept front foot. Long
    // shadow lines appear between the two rails even with all pigments disabled.
    private static void mp7(Builder b) {
        slab(b,RUBBER,5.3f, 1,6, 4,8, 8,6, 7,-12, 4,-15, 0,-14);
        b.loft(STEEL,BEVEL, 5,3.5f,1.8f,3.6f, 12,3.5f,1.7f,3.6f, 37,3.5f,1.6f,3.5f);
        b.loft(GUNMETAL,BEVEL, 5,-4,1.4f,3.3f, 12,-4,1.5f,3.4f, 35,-4,1.5f,3.4f);
        b.loft(PAINT_DARK,BEVEL, 27,1,4.5f,4.9f, 33,1.5f,8.4f,7,
            42,1.5f,8.6f,7, 77,1.5f,8.2f,7.1f, 87,1,7,6.3f, 91,0,4.8f,5);
        slab(b,IRON,6.1f, 30,-2, 86,-2, 88,-7, 80,-11, 59,-9, 52,-10, 32,-8);
        slab(b,GRIP,5.9f, 43,-6, 58,-6, 57,-14, 58,-32, 54,-37,
            42,-38, 40,-34, 43,-19);
        slab(b,GUNMETAL,6.4f, 40,-33, 57,-33, 58,-37, 56,-40, 40,-40);
        cheeks(b,PAINT,5.95f,.6f, 46,-14, 53,-14, 54,-29, 50,-33, 44,-31);
        b.rod(IRON,56,-19,65,-19,1.65f,3.3f);
        b.rod(IRON,65,-19,70,-8,1.65f,3.3f);
        slab(b,PAINT,4.4f, 73,-7, 86,-8, 84,-13, 88,-24, 86,-28,
            79,-30, 75,-22, 72,-13);
        cheeks(b,RUBBER,4.4f,.55f, 76,-14, 81,-14, 85,-25, 81,-27);
        cheeks(b,PAINT,6.95f,.7f, 35,3, 46,7, 79,6, 85,2, 78,-2, 43,-3);
        cheeks(b,STRIPE,7.6f,.45f, 48,5, 67,5, 63,2, 46,2);
        b.loft(IRON,BEVEL, 34,9,1,3.4f, 38,10,1.8f,4.5f, 65,10,1.8f,4.3f, 68,9,1,3.5f);
        b.loft(STEEL,BEVEL, 71,9,1,3.4f, 73,10,1.7f,4.3f, 83,10,1.5f,4.1f, 85,9,1,3.4f);
        b.loft(IRON,ROUND, 88,0,4.3f,4.3f, 92,0,4.4f,4.4f, 94,0,3.2f,3.4f, 100,0,3.1f,3.4f);
        rib(b,GRIP,6.46f, 45,-21,53,-23,.63f);
        rib(b,GRIP,6.46f, 45,-25,53,-27,.63f);
        rib(b,IRON,7.86f, 64,3.8f,74,3.8f,.59f);
        rib(b,IRON,6.37f, 77,-17.5f,80,-24,.64f);
    }

    // Horizontal pod: a thick shoulder body and a blunt forward cradle surround
    // two different-sized apertures. The bottom is a short flat sill, not a loop.
    private static void p90(Builder b) {
        b.loft(GUNMETAL,BEVEL, 1,-1.4f,4.7f,5.2f, 5,-.4f,7.2f,8.2f,
            14,1.1f,7.1f,9.3f, 30,1.4f,6.3f,9, 47,2,4.9f,8.2f,
            64,1.7f,4.7f,7.9f, 79,.8f,5.6f,7.8f, 92,0,4,5.4f);
        // Persistent rear mass: wide across the depth too, with a separate dark back pad.
        slab(b,PAINT_DARK,8.4f, 1,2, 6,5, 16,6, 31,4, 35,0, 34,-4,
            29,-7, 26,-9, 25,-13, 27,-16, 29,-17, 25,-20, 15,-21,
            6,-19, 2,-15, 0,-10);
        slab(b,RUBBER,8.75f, 1,3, 5,4, 7,1, 6,-9, 8,-15, 11,-18,
            7,-20, 3,-17, 0,-12, 0,-3);
        cheeks(b,GRIP,8.42f,.67f, 6,-.3f, 12,2, 27,1, 30,-1.4f,
            25,-4, 21,-7, 19,-13, 16,-15.8f, 10,-14, 8,-9);
        rib(b,RUBBER,8.97f, 9,-7.2f,19,-5,.74f);
        rib(b,RUBBER,8.97f, 10,-10.7f,18,-8.7f,.69f);
        // Flat base, thin by the larger window and thicker at the nose end.
        slab(b,PAINT_DARK,7.3f, 9,-16, 20,-16.5f, 28,-16, 35,-17,
            43,-17, 49,-15.3f, 59,-16.5f, 67,-15.5f, 74,-11.8f,
            81,-10, 87,-9, 88,-12, 83,-16, 72,-20, 60,-22.3f,
            28,-22.8f, 17,-22, 10,-20);
        slab(b,GRIP,7.5f, 40,-3.7f, 46,-2.2f, 54,-3, 55,-5.5f,
            49,-10.4f, 46,-15, 50,-17, 44,-19, 36,-19, 34,-16.8f,
            38,-12, 41,-8.5f);
        cheeks(b,RUBBER,7.5f,.56f, 44,-7, 49,-6.8f, 48,-9.6f, 44,-15,
            43,-17, 39,-17.3f, 39,-15.6f);
        slab(b,PAINT,7.45f, 64,-2.6f, 72,-2, 88,-1.6f, 92,-4,
            91,-8.7f, 84,-14.5f, 75,-17, 69,-16, 68,-13.1f, 70,-9.5f,
            69,-6.7f, 64,-6);
        cheeks(b,IRON,7.46f,.66f, 75,-4.6f, 85,-4.4f, 89,-6.6f, 83,-11.7f,
            76,-13.6f, 72,-12, 73,-9);
        rib(b,GRIP,8.03f, 74,-10.5f,84,-7,.69f);
        cheeks(b,PAINT,7.27f,.67f, 16,-18.2f, 29,-19, 48,-18.5f, 62,-18,
            67,-17.8f, 62,-20, 44,-21.5f, 25,-21.6f, 17,-20.4f);
        cheeks(b,STRIPE,7.84f,.38f, 29,-20, 42,-20, 47,-19.5f, 44,-20.8f, 30,-21);
        b.loft(IRON,BEVEL, 6,5.2f,1.3f,4.1f, 12,6.9f,2,6.9f, 24,7.4f,2.1f,7,
            61,7.4f,1.9f,6.8f, 70,6,1.2f,4.7f);
        b.loft(GLASS,BEVEL, 18,7.7f,.7f,5.7f, 23,8.6f,1.05f,6.2f,
            54,8.6f,1.05f,6.2f, 62,7.9f,.72f,5);
        // The narrow dark rail band separates the glossier cap from the polymer.
        cheeks(b,PAINT,8.5f,.61f, 21,3.8f, 31,5.1f, 49,4.9f, 54,3.3f, 48,1.8f, 27,2);
        slab(b,IRON,3.7f, 45,6, 50,7, 52,11.3f, 49,12.4f, 46,11);
        slab(b,IRON,3.7f, 70,6.4f, 76,4.6f, 77,10.6f, 74,12, 71,11);
        b.loft(GUNMETAL,BEVEL, 45.5f,11.2f,1,3.8f, 49,12.3f,1.5f,4.5f,
            72,12.2f,1.45f,4.4f, 77.5f,10.8f,1,3.7f);
        b.loft(IRON,ROUND, 88,0,4.2f,4.5f, 94,0,4.1f,4.5f, 96,0,2.9f,3.3f, 100,0,2.9f,3.3f);
    }

    // An open triangular tail and an emphatically straight pendant, unlike the
    // MP5's long solid wedge and curved pendant.
    private static void ump(Builder b) {
        slab(b,GRIP,5, 0,6, 5,8, 11,7, 33,5, 39,1, 34,-2, 7,2, 5,-2, 0,-2);
        slab(b,GRIP,4, 1,-11, 5,-14, 35,-3, 38,1, 34,2, 8,-6, 5,-2, 1,-2);
        slab(b,RUBBER,5.8f, 0,5, 4,6, 6,-12, 3,-16, 0,-15);
        b.loft(GUNMETAL,BEVEL, 30,1,4.8f,5, 35,2,7.8f,7, 43,2,8,7.7f,
            69,2,7.5f,7.6f, 83,2,6.5f,6.5f, 91,0,4.5f,5);
        slab(b,PAINT_DARK,6.2f, 33,-1, 85,-2, 86,-7, 79,-9, 64,-9,
            62,-12, 51,-10, 39,-8, 32,-5);
        slab(b,GRIP,5.7f, 39,-6, 51,-8, 50,-14, 44,-28, 39,-32, 30,-29, 34,-19);
        b.rod(IRON,46,-19,54,-20,1.6f,3.2f);
        b.rod(IRON,54,-20,60,-10,1.6f,3.2f);
        slab(b,IRON,5.1f, 59,-8, 72,-8, 73,-37, 69,-39, 60,-37);
        cheeks(b,PAINT_DARK,5.1f,.55f, 62,-13, 69,-13, 70,-32, 63,-33);
        slab(b,RUBBER,5.8f, 59,-34, 73,-34, 74,-38, 70,-41, 58,-39);
        cheeks(b,PAINT,7.25f,1.05f, 42,5, 49,8, 76,7, 84,3, 79,-2, 49,-2, 41,0);
        cheeks(b,IRON,8.15f,.45f, 63,5, 69,5, 67,1, 61,1);
        cheeks(b,STRIPE,8.18f,.49f, 72,5, 77,5, 75,1, 70,1);
        b.loft(IRON,BEVEL, 40,9,1,3.4f, 43,10.5f,1.5f,4.7f,
            60,10.5f,1.5f,4.7f, 64,9,1,4);
        cheeks(b,RUBBER,5.69f,.62f, 40,-12, 47,-13, 46,-17, 41,-27, 35,-26);
        rib(b,GRIP,6.2f, 36,-23,43,-21,.64f);
        rib(b,GRIP,6.2f, 38,-19,45,-17,.64f);
        rib(b,IRON,5.54f, 64.5f,-17,65,-29,.61f);
        rib(b,IRON,5.54f, 68,-16,68.5f,-29,.61f);
        b.loft(STEEL,ROUND, 87,0,3.2f,4, 91,0,3.2f,3.9f, 93,0,2.6f,3.1f,
            97,0,2.6f,3.1f, 98,0,3.1f,3.7f, 100,0,3.1f,3.7f);
    }

    // Under-slung spindle is fully round in depth and cast apart from the upper
    // spine. Broad collars catch the light; there is no painted-on drum.
    private static void bizon(Builder b) {
        slab(b,IRON,4.5f, 0,3, 4,5, 31,4, 37,1, 32,-2, 7,1, 4,-4, 0,-3);
        b.rod(GUNMETAL,5,-12,30,-2,2.1f,3.4f);
        slab(b,RUBBER,5.3f, 0,3, 4,4, 7,-11, 4,-15, 0,-14);
        b.loft(GUNMETAL,BEVEL, 26,1,3.8f,5, 32,2.4f,6.5f,6.4f,
            48,3,6.7f,7, 58,2,5.3f,6.1f, 85,1.5f,3.4f,4.2f, 96,0,2.4f,3.2f);
        slab(b,IRON,5.65f, 28,0, 57,0, 58,-6, 51,-10, 38,-8, 30,-7);
        slab(b,GRIP,5.4f, 31,-5, 43,-7, 42,-15, 36,-28, 33,-32, 23,-27, 27,-16);
        cheeks(b,WOOD,5.4f,.55f, 32,-11, 39,-11, 36,-21, 32,-27, 27,-25);
        b.rod(IRON,38,-17,47,-18,1.45f,2.9f);
        b.rod(IRON,47,-18,52,-9,1.45f,2.9f);
        slab(b,IRON,3.9f, 52,-3, 58,-4, 56,-10, 49,-11);
        slab(b,IRON,3.7f, 83,-1, 87,-1, 88,-11, 83,-12);
        b.loft(PAINT,ROUND, 45,-13,3.5f,4, 49,-13.5f,6.8f,7,
            54,-13.5f,8,8.5f, 82,-13.5f,8,8.7f, 88,-12.5f,6.6f,7.1f, 91,-11,4.1f,4.6f);
        b.loft(GUNMETAL,ROUND, 51,-13.5f,7.6f,8, 52,-13.5f,8.4f,8.9f, 55,-13.5f,8.4f,8.9f, 56,-13.5f,8,8.5f);
        b.loft(STEEL,ROUND, 81,-13.5f,8,8.7f, 82,-13.5f,8.4f,9.1f, 84,-13.2f,8.1f,8.8f, 85,-13.2f,7.6f,8.1f);
        cheeks(b,PAINT_DARK,6.5f,.75f, 34,4, 39,7, 48,7, 55,3, 48,0, 34,0);
        cheeks(b,STRIPE,8.1f,.65f, 59,-12, 75,-12, 71,-14.5f, 57,-14.5f);
        b.loft(IRON,ROUND, 92,0,3,3.5f, 95,0,3.4f,3.7f, 98,0,3.4f,3.7f, 100,0,2.9f,3.1f);
        rib(b,GRIP,5.83f, 29,-23,35,-20,.59f);
        rib(b,GRIP,5.83f, 31,-19,37,-16,.59f);
        // A broad half-shadow under the coloured spindle makes its circular
        // section legible; the superficial rib follows it longitudinally.
        rib(b,PAINT_DARK,8.09f, 57,-16,78,-16.2f,.74f);
    }

    // One instance of the pair. A square tin-shaped volume and a little
    // dangling open tab make it read differently from either paired sidearm.
    private static void macPair(Builder b) {
        b.loft(IRON,BEVEL, 3,1,7.4f,7.6f, 8,2,11,9.4f, 16,2,11.5f,10.2f,
            65,2,11.5f,10.2f, 72,1,10.5f,9, 77,0,8,7);
        slab(b,PAINT_DARK,7.9f, 5,0, 73,0, 76,-5, 70,-10, 57,-13,
            29,-13, 9,-10, 4,-7);
        slab(b,GRIP,6.5f, 25,-8, 50,-8, 48,-19, 44,-34, 41,-41, 23,-39, 24,-25);
        cheeks(b,PAINT,6.55f,.65f, 29,-14, 44,-14, 42,-29, 39,-35, 26,-34);
        slab(b,GUNMETAL,7.3f, 23,-36, 43,-37, 43,-42, 40,-44, 21,-41);
        b.rod(IRON,46,-22,57,-22,1.8f,3.9f);
        b.rod(IRON,57,-22,62,-10,1.8f,3.9f);
        b.rod(GRIP,67,-9,70,-24,1.6f,2.4f);
        b.rod(GRIP,70,-24,75,-25,1.5f,2.3f);
        b.rod(GRIP,75,-25,80,-7,1.5f,2.2f);
        cheeks(b,PAINT,9.8f,1, 13,7, 17,10, 61,10, 68,6, 65,-1, 14,-1);
        cheeks(b,STRIPE,10.75f,.5f, 22,6, 38,6, 34,3, 22,3);
        b.loft(GUNMETAL,BEVEL, 27,12,1,3.7f, 29,14,2.6f,4.2f, 37,14,2.5f,4.2f, 40,12,1,3.6f);
        b.loft(STEEL,ROUND, 72,0,5.1f,5.3f, 78,0,5.7f,5.8f, 81,0,4.5f,4.8f, 94,0,4.3f,4.7f);
        b.loft(IRON,ROUND, 92,0,4.1f,4.6f, 95,0,4.8f,5, 100,0,4.7f,5);
        rib(b,IRON,10.66f, 43,7,62,7,.55f);
        rib(b,GRIP,7.08f, 27,-21,43,-21.5f,.73f);
        rib(b,GRIP,7.08f, 27,-25,42,-25.5f,.73f);
        rib(b,GRIP,7.08f, 26,-29,41,-29.5f,.73f);
    }

    // PM: a soft, short-looking capsule above a pear-shaped warm palm. The
    // sloped nose and round heel form two echoes rather than a square block.
    private static void pm(Builder b) {
        b.loft(GUNMETAL,ROUND, 7,.5f,4.7f,5.6f, 13,1.3f,7.7f,8.5f,
            23,2,8.7f,9.3f, 38,2.1f,8,8.9f, 65,1.8f,7.1f,7.8f,
            76,1.1f,6.3f,7.1f, 84,.5f,4.9f,5.9f, 90,0,2.9f,4);
        slab(b,IRON,6.65f, 5,-2, 15,0, 29,-2, 70,-3, 75,-6, 70,-9,
            58,-10, 52,-13, 35,-13, 22,-11, 8,-9);
        slab(b,GRIP,7.1f, 13,-8, 34,-8, 41,-13, 37,-22, 32,-32,
            30,-39, 32,-44, 28,-48, 21,-51, 10,-51, 3,-47, 2,-40,
            4,-34, 10,-22);
        cheeks(b,WOOD,7.15f,1.15f, 15,-13, 29,-12, 35,-15, 32,-22,
            27,-32, 26,-41, 28,-44, 23,-47, 15,-48, 8,-46, 7,-39, 9,-31);
        cheeks(b,PAINT,8.13f,.61f, 13,-23, 18,-17, 26,-17, 28,-19,
            23,-22, 17,-31, 12,-37, 10,-36);
        // Three broad graphic arcs leave the opening visible, including at icon scale.
        slab(b,IRON,3.8f, 34,-21, 40,-25, 45,-26, 48,-28, 42,-29, 33,-26, 31,-23);
        slab(b,IRON,3.8f, 44,-26, 50,-23, 55,-17, 56.8f,-9.6f, 62,-8,
            59,-18, 54,-24, 48,-28, 44,-29);
        slab(b,GUNMETAL,4.1f, 2,0, 5,4, 11,6, 15,4, 14,-1, 8,-4, 3,-3);
        cheeks(b,PAINT,8.4f,1.05f, 17,3, 27,7, 40,7, 52,4, 46,1, 22,-.5f);
        cheeks(b,STRIPE,9.25f,.48f, 20,3, 28,5, 37,5, 32,3.2f, 22,2);
        b.loft(STEEL,BEVEL, 69,6.5f,1,2.7f, 75,6.9f,1.1f,2.7f, 80,5.3f,1,2.5f);
        // Long, fine contours follow (not cross) the little wooden palm.
        rib(b,WOOD,8.34f, 13,-41,16.5f,-33,.65f);
        rib(b,WOOD,8.34f, 17,-42.5f,21.5f,-32.5f,.62f);
        rib(b,WOOD,8.34f, 20.5f,-43,25,-33.5f,.58f);
        rib(b,IRON,9.24f, 21,3,23,5.6f,.63f);
        rib(b,IRON,9.24f, 25,3,27,5.8f,.63f);
    }

    // P228: compact stepped shoulder; noticeable upper/lower colour break,
    // a bellied short heel and a rising arch which cuts across the hand opening.
    private static void p228(Builder b) {
        b.loft(GUNMETAL,BEVEL, 8,2,5.3f,6.3f, 13,3,8.9f,8.4f,
            25,3.8f,9.3f,9.1f, 39,3.8f,9.3f,8.8f, 67,3.8f,9.3f,8.2f,
            80,3.8f,9.3f,7.8f, 84,3.8f,9.3f,7.5f, 86,2,7.5f,7.1f);
        slab(b,GUNMETAL,6.9f, 7,-2, 25,-3, 59,-4, 85,-4, 85,-9, 81,-13,
            65,-13, 59,-16, 38,-14, 21,-11, 11,-10, 6,-6);
        slab(b,GRIP,7.25f, 15,-7, 39,-9, 44,-15, 38,-22, 32,-34,
            35,-42, 33,-47, 19,-50, 9,-48, 9,-35, 12,-22);
        cheeks(b,PAINT_DARK,7.35f,.86f, 18,-13, 32,-13, 38,-16,
            32,-23, 31,-36, 30,-42, 21,-46, 13,-43, 12,-31);
        slab(b,RUBBER,7.7f, 9,-43, 18,-47, 32,-44, 36,-47, 32,-51,
            16,-53, 8,-50);
        slab(b,IRON,3.8f, 35,-19, 40,-21, 46,-26, 51,-26, 58,-20,
            62,-12, 66,-12, 64,-19, 55,-28, 49,-30, 42,-28, 34,-23);
        slab(b,GUNMETAL,4.35f, 2,2, 3,7, 7,10, 13,10, 16,6, 11,1, 5,-1);
        b.loft(STEEL,BEVEL, 16,10,1.2f,4.5f, 20,12,1.7f,4.8f, 32,12,1.5f,4.6f, 35,10,1.1f,4);
        cheeks(b,PAINT,8.1f,.96f, 21,6, 34,8, 68,6, 78,3, 74,-1, 36,-1, 20,2);
        cheeks(b,STRIPE,9,.5f, 29,5.7f, 34,6.5f, 30,2, 25,2);
        cheeks(b,IRON,8.98f,.48f, 37,6, 42,6, 37,2, 33,2);
        // Narrow frame lip and a fan of short grooves, not a chrome stripe.
        rib(b,STEEL,6.9f, 64,-9.6f,84,-8.6f,.64f);
        rib(b,GRIP,8.05f, 14,-37,25,-35,.69f);
        rib(b,GRIP,8.05f, 15,-33,27,-31,.69f);
        rib(b,GRIP,8.05f, 15.5f,-29,28,-27,.66f);
        rib(b,GRIP,8.05f, 15.5f,-25.1f,28.2f,-23,.63f);
    }

    // Glock: unapologetically rectangular crown and opening; the long flat
    // front contrasts with a deeply raked straight handle and a flat heel.
    private static void glock(Builder b) {
        b.loft(GUNMETAL,BEVEL, 3,1.8f,7.3f,7.8f, 6,2,8.1f,8.4f,
            89,2,8.1f,8.4f, 96,1.7f,7.7f,8.1f, 99,.7f,6.5f,7.4f);
        slab(b,IRON,7.1f, 5,-4, 97,-4, 97,-10.7f, 67,-10.7f, 59,-13.7f,
            36,-12, 23,-9, 9,-9);
        slab(b,GRIP,7.25f, 17,-7, 39,-8, 41,-14, 34,-27,
            25,-49, 23,-53, 2,-52, 4,-45, 11,-24);
        cheeks(b,PAINT_DARK,7.28f,.61f, 20,-13, 35,-13, 35,-18,
            22,-48, 7,-47, 11,-36);
        cheeks(b,RUBBER,7.82f,.48f, 19.5f,-18, 33,-18, 31.7f,-22,
            22,-45, 10.1f,-44, 13,-35);
        slab(b,RUBBER,7.9f, 2,-49, 24,-50, 27,-53, 26,-56, 0,-55, 0,-52);
        slab(b,IRON,3.7f, 33,-23, 37,-23, 40,-26, 59,-26, 61,-23,
            61,-10, 65,-10, 65,-24, 61,-30, 39,-30, 32,-26);
        // Keep the side quiet: a long bevel on dark material, the finish is
        // seated in its forward section. Rear strokes descend into the same land.
        cheeks(b,IRON,8.3f,.55f, 7,4.7f, 12,6, 88,6, 93,4.6f, 91,1, 8,1);
        cheeks(b,PAINT,8.68f,.44f, 40,4.7f, 47,5.6f, 88,5.6f, 92,4,
            88,2, 41,2);
        cheeks(b,STRIPE,8.96f,.32f, 73,4, 84,4.3f, 82,2.9f, 73,2.9f);
        rib(b,GRIP,8.72f, 11,-2.5f,14,5.5f,.89f);
        rib(b,GRIP,8.72f, 16,-2.5f,19,5.5f,.89f);
        rib(b,GRIP,8.72f, 21,-2.5f,24,5.5f,.89f);
        rib(b,GRIP,8.72f, 26,-2.5f,29,5.5f,.89f);
        // Transverse compressed grip bars stay neutral in both colourways.
        rib(b,GRIP,8.17f, 18,-22.3f,31.2f,-22.6f,.79f);
        rib(b,GRIP,8.17f, 16.8f,-26.5f,29.3f,-26.9f,.79f);
        rib(b,GRIP,8.17f, 15.1f,-30.8f,27.5f,-31.2f,.79f);
        rib(b,GRIP,8.17f, 13.5f,-35.1f,25.9f,-35.5f,.79f);
        rib(b,GRIP,8.17f, 11.9f,-39.4f,24.3f,-39.8f,.79f);
    }

    // P99: arched high shoulder falling into a pinched snout. The palm has a
    // convex rear swell and a scalloped front rather than a straight stick.
    private static void p99(Builder b) {
        b.loft(PAINT_DARK,BEVEL, 3,1,4.6f,5.1f, 9,3,6.4f,7.6f, 16,4.5f,8.3f,9.5f,
            27,4.7f,9.1f,10, 37,4.4f,8.2f,9.6f, 50,3.5f,7.2f,8.5f,
            70,2.3f,6.6f,8.1f, 87,.8f,5.6f,7, 96,0,3.9f,5.7f);
        slab(b,GUNMETAL,6.9f, 4,-1, 23,2, 49,-2, 93,-3, 96,-6,
            87,-11, 76,-12, 68,-10, 58,-15, 38,-15, 24,-9, 9,-10, 3,-7);
        slab(b,GRIP,7.5f, 16,-6, 35,-8, 41,-15, 37,-19, 33,-20, 33,-24,
            30,-27, 28,-28, 28,-32, 26,-35, 24,-36, 24,-43, 29,-48,
            26,-52, 13,-54, 4,-50, 3,-44, 4,-36, 7,-30, 11,-25, 15,-17);
        cheeks(b,PAINT,7.56f,.95f, 17,-13, 30,-12, 35,-16, 28,-21,
            24,-27, 20,-40, 23,-47, 16,-50, 9,-47, 8,-40, 11,-33, 17,-23);
        cheeks(b,STRIPE,8.45f,.5f, 12,-37, 16,-29, 23,-24, 21,-28, 16,-34, 14,-39);
        slab(b,GUNMETAL,3.8f, 34,-19, 39,-20, 46,-24, 51,-25, 59,-23,
            65,-18, 68,-11, 72,-10, 71,-16, 65,-23, 56,-29, 46,-29,
            37,-25, 32,-22);
        cheeks(b,PAINT,8.95f,1.02f, 12,5, 22,10, 32,10, 44,6,
            54,4, 49,1, 35,3, 23,5, 15,2);
        cheeks(b,STEEL,7.4f,.7f, 56,6, 71,5, 86,2, 82,.1f, 66,2);
        rib(b,GRIP,8.38f, 11,-41,15,-42,.70f);
        rib(b,GRIP,8.38f, 12,-37,17,-38,.69f);
        rib(b,GRIP,8.38f, 14,-33,19,-34,.66f);
        rib(b,GUNMETAL,9.8f, 15,2.8f,18,6.9f,.71f);
        rib(b,GUNMETAL,9.8f, 20,4.3f,23,8.2f,.68f);
    }

    // Long, triangular, nose-heavy version. Its raised central ridge is a
    // separate loft with a narrower back and faceted wedge in front.
    private static void eagle(Builder b) {
        b.loft(GUNMETAL,BEVEL, 7,1,4.6f,5.8f, 13,2.7f,7.6f,8.5f,
            27,3,8,9.2f, 43,2,7.4f,8.2f, 50,1,4.9f,6.8f);
        b.loft(STEEL,BEVEL, 41,.7f,5.9f,7, 48,1.1f,8.4f,8.4f,
            62,1.6f,9.7f,10, 83,.7f,8.7f,9.4f, 95,0,7.6f,8.3f, 100,0,6.6f,7.5f);
        b.loft(GUNMETAL,BEVEL, 43,7,1.1f,2.8f, 51,9,2.9f,4.2f,
            61,10.2f,3.2f,4.4f, 74,9.5f,2,3.6f, 96,6.5f,1.1f,2.5f);
        slab(b,IRON,7.1f, 6,-2, 23,0, 55,-3, 98,-6, 96,-9,
            78,-13, 67,-14, 60,-12, 53,-17, 38,-16, 16,-10, 7,-9);
        slab(b,GRIP,7.8f, 11,-7, 33,-8, 43,-14, 40,-20,
            34,-25, 31,-39, 32,-47, 29,-53, 10,-55, 2,-50, 3,-41, 9,-26, 14,-15);
        cheeks(b,PAINT_DARK,7.9f,1, 16,-13, 31,-13, 37,-17, 30,-25,
            26,-43, 28,-48, 16,-51, 8,-46, 10,-36, 17,-23);
        slab(b,RUBBER,8.3f, 4,-47, 12,-50, 30,-48, 33,-51, 29,-55, 10,-57, 2,-53);
        slab(b,IRON,4, 34,-21, 40,-23, 44,-27, 51,-27,
            57,-22, 60,-12, 64,-12, 62,-23, 54,-31, 43,-32, 33,-25);
        slab(b,GUNMETAL,4.7f, 2,2, 2,7, 6,11, 13,10, 16,6, 11,2, 6,-1);
        cheeks(b,PAINT,9.08f,1, 49,4, 62,7.5f, 77,6.2f, 91,2.5f,
            85,-1.3f, 61,-1, 50,.4f);
        cheeks(b,STRIPE,9.98f,.48f, 61,4.8f, 73,4.8f, 82,2.5f, 70,2.7f);
        cheeks(b,RUBBER,8.68f,.55f, 17,-19, 30,-17, 26,-28, 24,-43,
            19,-47, 12,-45, 12,-38);
        rib(b,GRIP,9.10f, 15,-29,27,-24,.66f);
        rib(b,GRIP,9.10f, 14,-33,26,-28,.66f);
        rib(b,GRIP,9.10f, 13,-37,25,-32,.63f);
        rib(b,IRON,9.07f, 17,-1,20,6,.76f);
        rib(b,IRON,9.07f, 22,-1,25,6,.76f);
    }

    // USP: upright square heel, a large angular lower window, and a distinct
    // projecting stepped apron below a predominantly horizontal two-tier crown.
    private static void usp(Builder b) {
        b.loft(IRON,BEVEL, 7,1.3f,5.5f,6.4f, 11,2.4f,7.6f,8.4f,
            55,2.4f,7.6f,8.4f, 61,1.5f,6.7f,7.6f, 88,1.5f,6.7f,7.4f,
            94,.4f,5.5f,6.3f);
        b.loft(GUNMETAL,BEVEL, 16,9,1,3.7f, 20,10.5f,1.7f,4.6f,
            38,10.5f,1.6f,4.6f, 42,9,1,3.8f);
        slab(b,PAINT_DARK,7.1f, 4,-3, 13,-2, 55,-4, 90,-3, 92,-7,
            87,-11, 82,-11, 80,-14, 71,-14, 68,-12, 61,-14, 53,-16, 31,-12, 10,-10);
        slab(b,GRIP,7.3f, 9,-7, 31,-9, 36,-14, 32,-20,
            28,-38, 29,-46, 27,-51, 6,-51, 4,-47, 5,-37, 8,-24);
        cheeks(b,PAINT,7.35f,.85f, 13,-13, 26,-14, 30,-17,
            25,-41, 21,-45, 9,-44, 10,-30);
        slab(b,RUBBER,8, 5,-46, 28,-47, 31,-50, 30,-54, 5,-54, 2,-51);
        slab(b,IRON,3.9f, 29,-22, 34,-23, 37,-27, 50,-27, 55,-24,
            56,-15, 59,-12, 63,-12, 60,-17, 60,-26, 52,-32, 35,-32, 28,-27);
        slab(b,STEEL,4.4f, 2,3, 4,9, 9,10, 13,7, 10,2, 5,0);
        cheeks(b,PAINT,8.18f,.76f, 14,5, 22,7, 54,7, 57,5, 51,2, 14,2);
        cheeks(b,STRIPE,8.88f,.46f, 21,6, 32,6, 29,3.4f, 20,3.4f);
        b.loft(STEEL,ROUND, 89,0,3.9f,4.3f, 94,0,4.1f,4.6f, 96,0,3.3f,3.9f, 100,0,3.3f,3.9f);
        // Upright grip echoes its square outline; long ribs rather than the
        // lateral bars of the Glock. The apron has only a single short seam.
        rib(b,GRIP,8.08f, 12,-39,15,-21,.64f);
        rib(b,GRIP,8.08f, 16,-40,19,-21,.70f);
        rib(b,GRIP,8.08f, 20,-40.5f,23,-21,.66f);
        rib(b,IRON,7.14f, 65,-9,83,-8.6f,.66f);
    }

    // The centre is a broad, strongly projecting faceted drum, NOT a flat disc
    // on a slab. The skin is mainly on the grip and the long separate top rib.
    private static void anaconda(Builder b) {
        slab(b,GUNMETAL,6.2f, 6,-1, 12,4, 22,8, 33,9, 55,7, 63,2,
            58,-9, 50,-15, 34,-15, 23,-11, 13,-11, 7,-7);
        slab(b,IRON,3.9f, 8,1, 7,5, 5,7, 6,9, 10,11, 14,10,
            18,7, 19,4.8f, 16,3, 12,1);
        slab(b,GRIP,7.1f, 15,-6, 28,-7, 35,-11, 34,-17, 29,-21, 24,-28,
            20,-36, 21,-40, 25,-43, 26,-47, 22,-51, 15,-53, 7,-52, 2,-48,
            1,-44, 2,-38, 7,-25, 12,-17);
        cheeks(b,WOOD,7.2f,1.08f, 16,-12, 27,-12, 30,-15, 23,-23,
            17,-34, 16,-40, 21,-45, 18,-48, 10,-49, 5,-45, 6,-37, 10,-26);
        cheeks(b,PAINT,8.14f,.58f, 11,-31, 18,-21, 24,-17,
            22,-21, 15,-32, 12,-42, 9,-43);
        slab(b,IRON,3.6f, 26,-20, 30,-20, 36,-24, 41,-24, 47,-21,
            51,-15, 55,-12, 56,-16, 51,-23, 44,-28, 36,-29, 28,-25, 25,-23);
        b.loft(GUNMETAL,ROUND, 27,0,7.8f,8.5f, 31,.6f,10.6f,12.4f,
            35,.8f,11.4f,13.2f, 51,.8f,11.4f,13.2f, 55,.3f,10.1f,11.8f, 58,0,7.2f,8.4f);
        b.loft(STEEL,ROUND, 50.8f,.8f,11.35f,13.14f, 52,.75f,11.4f,13.26f,
            53.8f,.5f,10.86f,12.86f, 55,.3f,10.22f,12.06f);
        cheeks(b,IRON,12.27f,.87f, 32,3.9f, 36,5.8f, 48.5f,5.7f, 50.4f,4.3f,
            48.1f,3, 36,2.8f);
        cheeks(b,IRON,12.8f,.61f, 32.8f,-2.1f, 36,-.9f, 48.6f,-.8f,
            50.2f,-2.2f, 47.8f,-4, 35,-4.1f);
        b.loft(GUNMETAL,BEVEL, 24,8,1.2f,4.8f, 30,10.3f,2,5.5f,
            53,10.3f,2,5.5f, 61,7.7f,1.4f,4.7f);
        b.loft(STEEL,ROUND, 55,.4f,5.1f,5.7f, 62,.8f,5.6f,6.1f,
            93,.2f,4.9f,5.5f, 99,0,4.4f,5);
        b.loft(IRON,BEVEL, 58,-3.2f,2.5f,4.8f, 63,-4.4f,3.5f,5.1f,
            88,-4,3.1f,4.9f, 97,-2.5f,2.3f,4.2f);
        b.loft(PAINT,BEVEL, 59,5.7f,1.3f,3.5f, 65,6.9f,1.8f,4.1f,
            82,6.6f,1.8f,4, 95,5.8f,1.5f,3.6f, 99,4.7f,1,3.1f);
        b.loft(STRIPE,BEVEL, 87,7.5f,.8f,2.9f, 90,9,1.2f,3.3f, 94,9,1.2f,3.2f, 96,7.6f,.7f,2.8f);
        rib(b,WOOD,8.24f, 8,-42,11,-35,.66f);
        rib(b,WOOD,8.24f, 10.8f,-45,14.2f,-37,.61f);
        rib(b,IRON,4.65f, 66,6.9f,77,6.9f,.64f);
    }

    // One vivid, fast-looking ribbon per hand. A long compact crown parts into
    // a bridge and a lower sweep at the nose; the heel is broadly flared.
    private static void infinityPair(Builder b) {
        b.loft(STEEL,BEVEL, 6,2,4.4f,5.8f, 12,2.8f,7.1f,8.2f,
            24,2.6f,7.3f,8.5f, 52,2.3f,6.7f,8.1f, 69,2,5.6f,7.2f, 75,2,3.8f,5.7f);
        b.loft(IRON,BEVEL, 21,8.5f,1,3.2f, 26,10,1.7f,4.4f,
            55,9.6f,1.4f,4.1f, 64,7.6f,.9f,3.4f);
        slab(b,GUNMETAL,6.5f, 5,-1, 21,-1, 57,-3, 74,-2, 78,-6, 72,-12,
            57,-13, 49,-15, 35,-12, 13,-9, 5,-6);
        slab(b,GRIP,6.5f, 13,-7, 34,-8, 38,-13, 35,-20, 28,-35,
            28,-43, 22,-47, 7,-46, 5,-42, 7,-33, 12,-22);
        cheeks(b,PAINT,6.6f,.9f, 17,-13, 29,-12, 33,-16, 26,-31,
            24,-40, 16,-44, 10,-41, 11,-33);
        slab(b,PAINT_DARK,8.6f, 7,-39, 17,-42, 29,-39, 34,-44, 33,-48,
            13,-53, 0,-50, 1,-44);
        cheeks(b,STRIPE,8.6f,.6f, 5,-45, 15,-47, 29,-44, 27,-47, 13,-50, 4,-48);
        slab(b,IRON,3.5f, 30,-20, 35,-21, 40,-25, 46,-25, 52,-21,
            55,-13, 59,-12, 58,-20, 51,-27, 46,-29, 39,-29, 30,-24);
        slab(b,IRON,4.1f, 1,1, 2,5, 6,9, 12,8, 15,5, 10,1, 5,-1);
        // Empty wedge between the two nose bands, not an inset graphic.
        b.loft(PAINT,BEVEL, 66,5.4f,1.8f,5.7f, 74,6.3f,2.1f,5.8f,
            87,5.6f,1.8f,5.5f, 96,3.6f,1.7f,4.9f);
        b.loft(GUNMETAL,BEVEL, 70,-6,2.9f,5.9f, 76,-6.8f,2.5f,6.2f,
            86,-6.2f,2.4f,5.9f, 96,-2.5f,1.9f,4.9f);
        b.loft(STEEL,BEVEL, 91,0,3,4.4f, 95,.2f,4.4f,5.1f, 99,0,3.8f,4.7f);
        cheeks(b,PAINT,8.06f,.72f, 15,5.6f, 26,7.4f, 51,6.8f, 63,4, 51,2.7f, 23,3);
        cheeks(b,STRIPE,8.66f,.43f, 32,6, 47,5.8f, 53,4.3f, 36,4.7f);
        // Swept alternating grip grooves on the narrow ribbon. Each changes
        // length as the palm tapers towards the broad shield at the heel.
        rib(b,GRIP,7.39f, 12,-35,23,-31.6f,.69f);
        rib(b,GRIP,7.39f, 13,-31,26,-26.8f,.69f);
        rib(b,GRIP,7.39f, 15,-26.9f,28,-22.6f,.65f);
        rib(b,IRON,8.52f, 16,-.1f,19,5.7f,.70f);
        rib(b,IRON,8.52f, 21,-.1f,24,5.7f,.70f);
    }

    // A close relative of the single Eagle, not a rescaled copy: blunt shorter
    // wedge, higher rear saddle and thicker lower jaw. The renderer instances it.
    private static void eaglePair(Builder b) {
        b.loft(GUNMETAL,BEVEL, 6,1,4.8f,5.9f, 11,3.6f,7.9f,8.7f,
            26,4.2f,8.5f,9.5f, 42,3.6f,7.8f,8.7f, 52,1,5.2f,7.1f);
        b.loft(PAINT_DARK,BEVEL, 43,1,5.9f,7.3f, 50,2.2f,8.4f,9.2f,
            64,2.8f,9.1f,10.6f, 83,1.8f,8.3f,10, 96,0,6.9f,8.2f, 100,0,5.4f,6.9f);
        b.loft(STEEL,BEVEL, 43,7,1,3.5f, 51,10.6f,2.2f,4.8f,
            69,11,2.2f,5, 83,9,1.7f,4.3f, 96,5.6f,1,3.4f);
        slab(b,GUNMETAL,7.4f, 5,-1, 23,0, 53,-3, 91,-5, 97,-7.5f, 88,-14,
            76,-18.5f, 64,-19, 53,-15, 44,-18, 34,-15, 16,-10, 7,-8);
        slab(b,GRIP,7.65f, 14,-6, 35,-7, 45,-12, 46,-18, 41,-25,
            39,-34, 38,-40, 40,-43, 39,-47, 35,-50, 19,-51, 12,-49,
            10,-44, 10,-37, 13,-26, 16,-16);
        cheeks(b,PAINT,7.7f,1, 19,-13, 33,-12, 40,-15, 40,-19, 36,-25,
            33,-38, 35,-44, 31,-47, 22,-48, 15,-45, 14,-38, 17,-26);
        slab(b,IRON,8.2f, 13,-45, 21,-48, 36,-45, 41,-47, 37,-51,
            20,-53, 13,-51, 10,-48);
        slab(b,IRON,3.95f, 35,-21, 40,-22, 44,-26, 51,-26, 55,-22,
            58,-15, 63,-14, 61,-22, 54,-30, 43,-31, 34,-25);
        slab(b,GUNMETAL,4.5f, 1,2, 2,8, 8,11, 14,10, 15,6, 10,2, 4,-1);
        cheeks(b,PAINT,9.55f,.95f, 52,4, 65,8, 80,6.6f, 92,2.5f, 85,1.2f,
            67,3, 57,1.7f);
        cheeks(b,STRIPE,9.58f,.8f, 58,-1, 69,1.5f, 85,-.5f, 78,-2.8f, 64,-2.8f);
        cheeks(b,RUBBER,8.5f,.55f, 20,-17, 32,-15, 37,-18, 33,-25,
            30,-37, 32,-41, 28,-45, 22,-46, 17,-42, 17,-36);
        rib(b,GRIP,8.92f, 18.5f,-36.8f,30,-33.5f,.72f);
        rib(b,GRIP,8.92f, 19.2f,-32.6f,31.2f,-29,.69f);
        rib(b,GRIP,8.92f, 20.2f,-28.5f,32.4f,-24.8f,.65f);
        rib(b,IRON,9.35f, 16,0,19,7.4f,.7f);
        rib(b,IRON,9.35f, 21.3f,0,24.3f,7.6f,.7f);
    }
}
