package com.dotstudio.frontgrid;

import static com.dotstudio.frontgrid.PropSculpt.*;

/**
 * Frontgrid workshop: twelve separately drawn exterior props. Each silhouette is composed
 * in normalized illustration space. The tiny inlays pass through their carrier so the
 * left and right finishes have the same silhouette and there is no one-sided floating decal.
 */
final class HouseSculpt {
    private HouseSculpt() {}
    static void build(int slot, PropSculpt.Builder b) {
        switch(slot) {
            case 0: quartz(b); break;
            case 1: vortex(b); break;
            case 2: contour(b); break;
            case 3: thunder(b); break;
            case 4: binom(b); break;
            case 5: loom(b); break;
            case 6: prism(b); break;
            case 7: chime(b); break;
            case 28: doubleBarrel(b); break;
            case 29: winchester(b); break;
            case 30: spas(b); break;
            case 31: super90(b); break;
            default: throw new IllegalArgumentException("Unassigned house prop slot "+slot);
        }
    }

    private static void p(Builder b,int material,float depth,float... xy) {
        b.block(material,0,depth,xy);
    }

    // The Quartz has a stepped, half-length silver shoulder rising from the graphite tail.
    // Its compact vertical palm ends in a forward-swept heel rather than a parallel base.
    private static void quartz(Builder b) {
        p(b,GRIP,6.45f, 15,-6.8f, 41,-8.2f, 39,-14.5f, 35,-18.8f, 31.7f,-24.6f,
            30.5f,-33.5f, 33.65f,-37.4f, 37.4f,-39.4f, 34.1f,-43.1f,
            20.8f,-44.5f, 9.6f,-41.55f, 7.6f,-37.3f, 7.5f,-29.3f,
            9.35f,-22.3f, 13.2f,-16.2f, 13.6f,-11.2f);
        p(b,RUBBER,7.03f, 7.2f,-35.8f, 12.35f,-38.9f, 25.8f,-39.3f,
            35.6f,-37.9f, 43.6f,-36.95f, 43.8f,-39.6f, 38.3f,-44.35f,
            29.3f,-46.8f, 16.8f,-46.5f, 8.2f,-44.25f, 5.25f,-40.1f);
        p(b,PAINT,6.64f, 17.45f,-12.1f, 32.7f,-12.4f, 33.8f,-15.0f,
            28.1f,-22.9f, 26.6f,-31.6f, 28.65f,-35.9f, 24.9f,-38.15f,
            14.1f,-37.9f, 10.1f,-34.9f, 10.4f,-29.3f, 12.8f,-21.65f);
        p(b,PAINT_DARK,6.78f, 12.6f,-29.25f, 19.8f,-30.6f, 25.15f,-34.1f,
            20.8f,-33.15f, 11.6f,-31.5f);
        p(b,STRIPE,6.79f, 16.9f,-17.65f, 23.8f,-15.45f, 26.15f,-16.15f,
            20.85f,-18.45f, 16.4f,-19.1f);
        // Shallow rounded bow narrows into a swept nose; the opening isn't a rectangular cutout.
        b.rod(GUNMETAL,35.9f,-18.8f,42.1f,-22.2f,1.3f,3.55f);
        b.rod(GUNMETAL,41.9f,-22.2f,52.7f,-23.25f,1.36f,3.55f);
        b.rod(GUNMETAL,52.55f,-23.25f,61.35f,-20.4f,1.32f,3.55f);
        b.rod(GUNMETAL,61.2f,-20.5f,70.15f,-10.65f,1.38f,3.55f);
        p(b,IRON,2.1f, 44.25f,-10.25f, 48.6f,-10.25f, 47.15f,-14.1f,
            47.7f,-16.55f, 45.9f,-17.1f, 43.65f,-14.5f);
        p(b,PAINT_DARK,6.55f, .8f,-3.15f, 8.35f,-2.0f, 16.3f,-.5f, 26.15f,2.1f,
            69.25f,2.2f, 81.6f,.2f, 87.6f,-3.1f, 83.3f,-6.35f,
            75.1f,-7.55f, 69.65f,-11.8f, 62.55f,-14.25f, 47.05f,-14.45f,
            39,-12.8f, 27.5f,-10.75f, 15.1f,-9.6f, 4.65f,-7.45f, 0,-5.7f);
        // An exposed dark step precedes the pale slide. The clipped silver forward face
        // ends before the separate blunt graphite nose, so the step reads in flat silhouette.
        b.loft(GUNMETAL,BEVEL, 2.4f,-2.15f,1.9f,4.35f, 9.6f,-.35f,3.0f,5.08f,
            18.5f,2.85f,4.35f,5.5f, 30.45f,3.8f,4.75f,5.9f);
        b.loft(STEEL,BEVEL, 18.6f,1.8f,2.5f,5.13f, 24.1f,4.35f,5.15f,5.85f,
            30.1f,6.7f,6.65f,6.3f, 35.7f,6.85f,6.8f,6.45f,
            57.8f,6.25f,6.4f,6.48f, 72.5f,5.45f,6.1f,6.35f,
            79.85f,3.85f,4.5f,5.9f, 84.2f,1.65f,2.75f,5.35f);
        p(b,IRON,6.55f, 36.1f,8.35f, 39.9f,9.7f, 45.3f,8.2f, 41.25f,5.8f);
        p(b,STRIPE,6.67f, 38.7f,8.15f, 40.1f,8.7f, 42.8f,8.05f, 40.8f,6.95f);
        p(b,PAINT,6.6f, 48.95f,6.45f, 66.8f,7.2f, 75.8f,4.65f,
            73.6f,3.15f, 54.25f,3.4f, 46.25f,4.55f);
        b.loft(GUNMETAL,BEVEL, 77.0f,.65f,3.7f,5.0f, 83.3f,.6f,3.2f,5.15f,
            93.35f,.2f,2.75f,4.8f, 99.1f,0,2.65f,4.55f);
        b.loft(IRON,BEVEL, 93.4f,.12f,3.12f,5.0f, 97,.05f,3.12f,4.9f, 100,0,2.42f,4.12f);
        p(b,GUNMETAL,1.9f, 28.7f,11.8f, 37.1f,12.3f, 36.1f,14.55f, 32.2f,14.8f);
        p(b,IRON,1.35f, 85.6f,3.15f, 90.2f,2.95f, 89.2f,5.55f, 87.1f,5.9f);
    }

    // Narrow wire-like rear triangle against a weighty short receiver; the blunt hooked
    // nose and the forward-swept box below it distinguish this compact prop from a rifle.
    private static void vortex(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-6,5.7f,2.8f, 2.2f,-6.8f,7,3.15f, 5.2f,-7,6.5f,2.2f);
        b.rod(STEEL,4,-2,32,1,1.12f,1.55f);
        b.rod(GUNMETAL,4,-12,28,-5,1.38f,1.6f);
        p(b,IRON,2.6f, 26,-5.7f, 33,2, 39,1, 38,-5, 30,-8);
        p(b,GRIP,3.35f, 34,-2.8f, 44,-4, 42,-10, 36,-21, 28,-20,
            29,-17, 33,-10, 31,-7);
        p(b,PAINT_DARK,3.55f, 35,-8, 41,-9, 36,-18.5f, 30.5f,-18);
        p(b,RUBBER,3.55f, 28.5f,-17.5f, 37,-19, 35.8f,-22, 27.1f,-20.4f);
        b.rod(IRON,39,-12.4f,48,-13,1.05f,1.65f);
        b.rod(IRON,48,-13,53,-5.4f,1.0f,1.65f);
        p(b,GUNMETAL,3.65f, 55,-4, 66,-3.3f, 65.8f,-9, 69,-18.8f,
            72,-23.7f, 63,-26, 59,-19.5f, 56,-11);
        p(b,PAINT_DARK,3.85f, 57.8f,-10.6f, 64.8f,-9.6f, 67.5f,-18, 61.2f,-20);
        p(b,RUBBER,3.9f, 62,-22.3f, 71,-20.2f, 73,-24.4f, 63,-27.1f);
        b.loft(PAINT,BEVEL, 29,-.5f,2.8f,2.9f, 34,.25f,5.2f,4,
            48,.3f,5.6f,4.7f, 65,.6f,5.3f,4.7f, 73,.4f,4.35f,3.75f);
        p(b,IRON,4.1f, 34,4.2f, 38,6.5f, 62,6.3f, 69,4.7f, 64,3.4f, 40,3.4f);
        p(b,IRON,4.83f, 45,1.6f, 57.5f,2.1f, 63,.5f, 59,-1.8f, 46.5f,-1.4f);
        p(b,STRIPE,4.94f, 50,.9f, 54.4f,-.5f, 58.2f,1.2f, 54.7f,-1.65f);
        b.loft(GUNMETAL,BEVEL, 67,0,3.7f,3.3f, 76,0,4.55f,4.05f,
            85,0,3.7f,4.0f, 91,.1f,2.45f,2.75f);
        p(b,PAINT_DARK,3.4f, 72,-2.4f, 76,-2.5f, 77,-9.6f, 81,-12.1f,
            85,-11.2f, 88,-7.2f, 87.6f,-13, 82,-15.4f, 76,-14.5f, 72,-10);
        b.loft(IRON,ROUND, 86,.2f,2.3f,2.5f, 93,.2f,2.35f,2.5f, 98,0,2.15f,2.35f);
        b.loft(STEEL,BEVEL, 94,.1f,2.7f,2.85f, 97,.1f,2.7f,2.85f, 100,0,1.95f,2.3f);
        p(b,PAINT,2.25f, 78,3, 83,7.2f, 89,6.6f, 88,3.3f, 85.3f,4.8f, 82,3);
        p(b,STRIPE,4.14f, 75.5f,1.2f, 80.8f,1.3f, 78.9f,-1.4f, 75,-1.4f);
    }

    // The light front has a real, uninterrupted sliver of air under a straight upper spine.
    private static void contour(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-4,5.6f,2.75f, 2,-4.25f,6.6f,3.2f, 4.5f,-4.2f,6.0f,2.9f);
        p(b,GRIP,3.25f, 3,1, 18,2, 26,.5f, 29,-1.6f, 26,-4.1f,
            15,-4.9f, 7,-8.7f, 3,-9.2f);
        p(b,PAINT,3.43f, 4,.2f, 17.5f,1.2f, 24.5f,.2f, 20,-1.8f, 5,-2.1f);
        b.rod(STEEL,5,-9.1f,25,-5.5f,.83f,1.65f);
        b.loft(GUNMETAL,BEVEL, 20,-1.4f,1.8f,1.8f, 30,-1.2f,2,2.0f, 36,-.5f,2.4f,2.2f);
        p(b,GRIP,2.85f, 31,-3.5f, 40,-4.7f, 36.5f,-9, 31,-17.7f,
            26,-16.3f, 27.2f,-13.7f, 30.2f,-8.8f, 28.6f,-7);
        b.rod(IRON,36,-9.9f,43,-11,.68f,1.45f);
        b.rod(IRON,42.7f,-11,47,-5.5f,.7f,1.45f);
        p(b,GUNMETAL,3.15f, 47,-3.8f, 55.8f,-3.8f, 57,-12.2f,
            60.3f,-17, 55.8f,-19.9f, 51.4f,-15, 49.4f,-9.1f);
        p(b,PAINT_DARK,3.28f, 50.7f,-8, 55.5f,-8, 56.9f,-13, 53.1f,-14.4f);
        b.loft(PAINT,BEVEL, 28,-.35f,2.2f,2.25f, 33,.5f,3.95f,3.35f,
            43,.45f,4.6f,3.95f, 56,.25f,4.7f,3.95f,
            64,0,3.85f,3.2f, 70,0,2.25f,2.35f);
        p(b,PAINT_DARK,3.4f, 32,-2.7f, 62,-2.2f, 59,-5.8f, 45,-6.2f, 40,-4.8f, 33,-4.8f);
        p(b,STEEL,4.05f, 42,2.4f, 54.9f,2.4f, 57.6f,.9f, 47,.35f);
        p(b,STRIPE,4.08f, 44,-.7f, 48,-.8f, 45.7f,-2.3f, 41.5f,-2.3f);
        b.loft(IRON,ROUND, 62,.8f,1.05f,1.3f, 85,.85f,.95f,1.25f,
            94,.25f,1.05f,1.2f, 99,0,1.1f,1.15f);
        b.loft(GUNMETAL,BEVEL, 60,3.1f,.88f,2.65f, 67,3.4f,.9f,2.9f,
            77,3.2f,.78f,2.65f, 82,2.3f,.65f,2.15f);
        p(b,PAINT,2.66f, 58,-4, 62,-4.9f, 70,-4.4f, 82,-1.1f,
            83,2, 80.7f,2.8f, 78,-.2f, 68,-2.4f, 61,-2.5f);
        p(b,IRON,2.0f, 66.5f,-3.5f, 68.5f,-3.4f, 73.2f,3, 71.2f,3);
        b.loft(STEEL,BEVEL, 91,.25f,1.32f,1.5f, 93,.25f,1.32f,1.5f);
        b.loft(IRON,BEVEL, 95,.12f,1.65f,1.6f, 98.2f,.12f,1.65f,1.6f, 100,0,1.22f,1.3f);
        // Low sculpted sight hood, separate from the game's optical overlay.
        p(b,IRON,2.0f, 44,4, 46.5f,7.9f, 49.1f,8.1f, 47.8f,4.1f);
        p(b,IRON,2.0f, 50.9f,4.3f, 52.3f,7.8f, 54.2f,7.2f, 53.2f,4.2f);
        b.loft(PAINT_DARK,BEVEL, 46.5f,7.9f,.62f,2.05f, 49,8.45f,.68f,2.3f, 54,7.7f,.63f,2.05f);
    }

    // Heavy, tall, two-tone pump body. The broad scalloped fore-end is below a satin spine.
    private static void thunder(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-5,5.7f,3.2f, 2,-5.5f,7.0f,3.7f, 4.5f,-5.3f,6.6f,3.6f);
        p(b,GRIP,3.7f, 3,.9f, 14,2.4f, 24,1.8f, 31,-1, 36,-2.6f,
            35,-5.7f, 29,-7, 23,-6.5f, 13,-9.4f, 4,-12);
        p(b,PAINT,3.82f, 4.8f,.3f, 15,1.6f, 24,.8f, 28.4f,-1.3f, 21.3f,-3, 6,-3.5f);
        p(b,GRIP,3.15f, 27,-4, 39,-4.2f, 38,-8, 35,-10.2f, 32.2f,-17.7f,
            24.8f,-16.3f, 26,-13.5f, 27.7f,-10.7f);
        b.rod(IRON,36.1f,-10,44,-10.6f,.92f,1.95f);
        b.rod(IRON,44,-10.6f,47.5f,-5.6f,.9f,1.95f);
        b.loft(PAINT,BEVEL, 26,0,2.45f,2.7f, 33,0,5.4f,4.25f,
            40,.3f,6.25f,4.8f, 55,.3f,6.25f,4.8f, 64,-.25f,5.1f,4.25f);
        p(b,PAINT_DARK,4.94f, 38,2.4f, 53.6f,3.25f, 59,1.5f,
            55,-1.3f, 43,-2.8f, 38,-1.8f);
        p(b,STRIPE,5.07f, 43,1.85f, 47.8f,2.6f, 46.2f,.6f, 49.3f,1.1f,
            43.5f,-2, 44.6f,-.2f, 41.9f,-.4f);
        b.loft(GUNMETAL,BEVEL, 32,4.2f,1.25f,3.1f, 41,5.7f,1.5f,3.65f,
            55,5.6f,1.55f,3.75f, 62,3.3f,1.65f,3.35f, 66,2.4f,1.4f,3);
        b.loft(IRON,ROUND, 61,1.4f,2.65f,2.85f, 74,1.15f,2.65f,2.82f,
            88,1.0f,2.5f,2.62f, 98,.1f,2.3f,2.5f);
        b.loft(GUNMETAL,ROUND, 60,-3.4f,1.85f,2.15f, 77,-3.1f,1.9f,2.2f, 90,-2.7f,1.62f,1.95f);
        b.loft(PAINT_DARK,BEVEL, 58,-4.35f,2.0f,3.1f, 63,-4.9f,3.85f,4.15f,
            69,-4.8f,4.55f,4.65f, 78,-3.95f,3.8f,4.5f,
            83,-3.2f,2.6f,3.65f, 85,-2.8f,1.65f,2.9f);
        for(int i=0;i<3;i++){float x=66+i*4;
            p(b,GRIP,4.74f, x,-6.6f, x+1.55f,-6.6f, x+3.45f,-3.1f, x+1.85f,-3.1f);
        }
        b.loft(STEEL,BEVEL, 87,.1f,2.7f,2.9f, 89,.1f,2.85f,3.05f, 90.5f,.1f,2.65f,2.9f);
        b.loft(GUNMETAL,BEVEL, 94,.25f,2.75f,2.95f, 96,.25f,2.98f,3.22f, 100,0,2.72f,3.05f);
        p(b,IRON,1.45f, 85.2f,2.5f, 89.2f,2.3f, 88.8f,5.1f, 87.1f,5.3f);
    }

    // Deliberately stockless. The two slim cheeks sweep apart only past the central body;
    // a large ordinary grip and negative knuckle space anchor the silhouette.
    private static void binom(Builder b) {
        p(b,GRIP,4.0f, 18,-3, 35,-3, 36,-10, 30,-16.3f, 23.8f,-28,
            11.6f,-25.5f, 12,-22, 16.9f,-13.6f, 16,-8);
        p(b,RUBBER,4.18f, 12.5f,-22.3f, 25.8f,-24.4f, 24.7f,-28.7f, 12,-26.5f, 10.9f,-24);
        p(b,PAINT,4.14f, 19.2f,-10.4f, 30.2f,-10.2f, 27,-15,
            22,-23.2f, 14.3f,-22.2f, 17.4f,-17);
        b.rod(IRON,29.3f,-16.1f,38.5f,-17.5f,1.15f,2.1f);
        b.rod(IRON,38.3f,-17.5f,45.4f,-14.5f,1.08f,2.1f);
        b.rod(IRON,45.2f,-14.6f,49.5f,-6.5f,1.12f,2.1f);
        p(b,IRON,4.45f, 0,1.4f, 5,4.2f, 13,4, 17,.1f, 15,-6.7f,
            7.3f,-8.6f, 3.2f,-7, .8f,-3.3f);
        b.loft(PAINT,BEVEL, 4,-.9f,3.8f,3.8f, 12,.2f,5.75f,5.2f,
            22,.5f,6.45f,5.75f, 42,.25f,6.25f,5.75f,
            51,-.15f,5.8f,5.25f, 61,-.3f,4.75f,4.45f);
        p(b,PAINT_DARK,5.4f, 15,-3, 48,-2.8f, 56,-4.75f,
            54,-7.2f, 46,-8.65f, 27,-7, 18,-7.2f);
        p(b,GUNMETAL,4.9f, 12,3.7f, 19,7.3f, 38,7.6f, 47,4.7f, 44,3.3f, 21,3.1f);
        p(b,IRON,5.87f, 22,1.1f, 26,3.1f, 44,3, 48,.9f, 44,-1.7f, 26,-2.0f);
        b.disc(BRASS,30.5f,.5f,0,1.8f,1.8f,5.98f);
        b.disc(STRIPE,37.3f,.5f,0,1.8f,1.8f,5.98f);
        // Parallel in the hand, opening into two independent, blunt-ended silhouettes.
        b.loftAt(GUNMETAL,BEVEL,-1.5f, 46,1.5f,2.7f,2.35f, 57,2.5f,3.05f,2.65f,
            71,3.8f,2.45f,2.25f, 83,4.8f,1.8f,1.9f, 97,4.9f,1.9f,1.9f);
        b.loftAt(PAINT_DARK,BEVEL,-1.5f, 63,3.35f,2.95f,2.8f, 71,3.9f,2.75f,2.6f,
            78,4.45f,2.15f,2.2f);
        b.loftAt(STEEL,BEVEL,-1.5f, 92,4.9f,2.12f,2.15f, 96.2f,4.85f,2.25f,2.15f,
            100,4.5f,1.65f,1.75f);
        b.loftAt(IRON,BEVEL,1.55f, 47,-1.65f,2.9f,2.4f, 57,-2.25f,3.15f,2.65f,
            70,-3.15f,2.5f,2.25f, 82,-4.2f,1.9f,1.95f, 92.4f,-4.75f,1.9f,1.95f);
        b.loftAt(PAINT,BEVEL,1.55f, 58,-2.5f,3.2f,2.8f, 65,-3.05f,3.1f,2.85f,
            72,-3.35f,2.6f,2.4f);
        b.loftAt(STEEL,BEVEL,1.55f, 89,-4.65f,2.18f,2.15f, 92.3f,-4.85f,2.2f,2.15f,
            95,-5.0f,1.65f,1.75f);
    }

    // Top carry eye, separate square textile box, and an exposed narrow forward reach.
    private static void loom(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-4.6f,4.5f,2.95f, 2,-5.0f,5.8f,3.4f, 4.4f,-4.8f,5.5f,3.25f);
        p(b,PAINT_DARK,3.25f, 3,.3f, 12,1, 21,-.1f, 28,-2.5f, 27,-5.3f,
            18,-5.7f, 10,-9, 3.3f,-10.4f);
        p(b,GRIP,3.43f, 4.7f,-4.3f, 16,-3.9f, 20.5f,-4.7f, 12,-6.1f, 6,-8.4f);
        b.loft(GUNMETAL,BEVEL, 21,-2.2f,1.9f,2.2f, 30,-1.15f,2.4f,2.6f, 40,-.4f,2.8f,2.9f);
        p(b,GRIP,2.95f, 29,-2.4f, 38.3f,-3.9f, 37.2f,-8,
            30,-18.7f, 24.5f,-16.5f, 28,-9.6f, 27,-6.7f);
        b.rod(IRON,35,-11.2f,41,-12.1f,.85f,1.65f);
        b.rod(IRON,40.5f,-12.1f,45.9f,-5.1f,.85f,1.65f);
        // Box is wider below the receiver; the band crosses the cloth, not the metal housing.
        p(b,PAINT_DARK,5.0f, 43,-6.6f, 46,-5.1f, 59.6f,-5.1f, 62,-8,
            61.5f,-18.7f, 59,-21.5f, 46,-21, 43.8f,-18.5f);
        p(b,PAINT,5.15f, 44.9f,-9, 60.6f,-8.8f, 60,-17.85f, 58.2f,-19.75f,
            47,-19.4f, 45.4f,-17.7f);
        p(b,GRIP,5.31f, 48,-9.25f, 51.3f,-9.2f, 57.4f,-19.4f, 54,-19.6f);
        p(b,STRIPE,5.45f, 46.5f,-15, 54.5f,-11.3f, 59.9f,-10.75f,
            59.6f,-12.3f, 54.8f,-13.1f, 46.7f,-16.5f);
        b.loft(IRON,BEVEL, 27,-.55f,2.8f,2.9f, 32,.15f,4.45f,3.65f,
            47,.35f,5.45f,4.55f, 59,.35f,5.45f,4.55f, 68,-.1f,4.15f,3.85f);
        p(b,PAINT,4.68f, 37,2.5f, 47,3.2f, 59.5f,3.2f, 64.5f,1,
            59,-2.45f, 43,-2.6f, 38,-1.1f);
        p(b,GUNMETAL,4.8f, 40,1.4f, 49.5f,1.45f, 46.7f,-.5f, 40.5f,-.55f);
        p(b,IRON,3.7f, 42,-3.75f, 64,-3.9f, 62,-7.5f, 44,-7.5f);
        // Four pieces leave an actual window through the arched carry eye.
        p(b,PAINT_DARK,2.35f, 36.2f,3.6f, 40,3.5f, 44.2f,9.5f, 43,12.2f, 40.3f,11.4f);
        p(b,PAINT,2.5f, 40.6f,10.7f, 44.3f,13.8f, 48.4f,15.2f, 52.3f,14.4f,
            53,12.4f, 48.5f,12.25f, 45.1f,11.2f, 43.1f,9.7f);
        p(b,GUNMETAL,2.5f, 51.9f,14.4f, 55.8f,12.2f, 60.3f,4.55f,
            56,3.75f, 53.1f,9.9f, 50.8f,12.6f);
        b.loft(GUNMETAL,BEVEL, 59,1.9f,2.4f,3.25f, 68,1.85f,2.8f,3.45f,
            75,1.1f,2.65f,3.25f, 80,.7f,2.1f,2.65f);
        b.loft(PAINT_DARK,BEVEL, 63,-2.35f,1.9f,3.0f, 70,-3.05f,2.95f,3.95f,
            77,-2.75f,2.6f,3.75f, 80.4f,-1.6f,1.65f,2.8f);
        b.loft(IRON,ROUND, 76,.9f,1.6f,1.65f, 88,.55f,1.25f,1.4f, 97,.05f,1.3f,1.4f);
        b.rod(STEEL,75,-3.7f,88.3f,-1.8f,.55f,1.25f);
        b.loft(STEEL,BEVEL, 90,.45f,1.48f,1.55f, 91.25f,.42f,1.48f,1.55f);
        b.loft(GUNMETAL,BEVEL, 95,.1f,1.52f,1.7f, 97,.1f,1.8f,1.85f, 100,0,1.45f,1.55f);
    }

    // Warm faceted viewing prism on separate short feet, over an airy thumbhole stock.
    // The amber is deliberately BRASS rather than skin-tinted GLASS.
    private static void prism(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-5.3f,4.45f,2.2f, 2,-5.5f,6.15f,2.95f, 4.2f,-5.3f,5.8f,2.8f);
        p(b,PAINT,3.0f, 2.4f,.3f, 6.3f,2.4f, 17.7f,3.7f, 24.5f,3.05f,
            35,.45f, 34.4f,-3, 26.4f,-3.1f, 19,-1.35f, 7.3f,-2.6f, 3.3f,-4.7f);
        p(b,GRIP,3.16f, 5,1.45f, 11.3f,3.9f, 20.6f,4.5f, 24.3f,3.3f,
            20.1f,2.1f, 9.2f,1.3f);
        p(b,PAINT_DARK,2.35f, 2.6f,-7.7f, 5.2f,-7.7f, 10.6f,-10.4f,
            18.5f,-12.6f, 26.8f,-12.3f, 30.3f,-10.6f, 31.7f,-12.5f,
            27.1f,-15.3f, 18,-15.25f, 10,-13, 3,-10.6f);
        p(b,GRIP,2.95f, 27.8f,-1.4f, 36.9f,-2.2f, 36.2f,-6,
            32.6f,-9.5f, 29.8f,-14.0f, 24.2f,-13.4f, 24.8f,-10.8f, 28,-5.6f);
        b.rod(IRON,33.2f,-8.8f,40.4f,-10,.7f,1.4f);
        b.rod(IRON,40.2f,-10.1f,43.8f,-4.7f,.7f,1.4f);
        b.loft(GUNMETAL,BEVEL, 28,-.45f,2.05f,2.2f, 33,.5f,3.7f,3.1f,
            43,.45f,3.95f,3.5f, 54,.35f,3.65f,3.4f, 64,0,2.55f,2.65f);
        p(b,PAINT,3.63f, 34,-.9f, 44,.5f, 54.8f,.35f, 62.4f,-1.5f,
            64.4f,-3.4f, 58,-4.4f, 45.4f,-6.55f, 39,-5.8f, 37,-3.6f);
        p(b,STRIPE,3.76f, 41,-3.7f, 48.3f,-1.45f, 45.4f,-4.15f);
        p(b,PAINT_DARK,3.75f, 47.15f,-4.7f, 51.5f,-1.45f, 57.5f,-2.4f);
        b.loft(IRON,ROUND, 56,1.2f,1.63f,1.7f, 70,.95f,1.45f,1.55f,
            80,.8f,1.25f,1.4f, 96,.1f,1.07f,1.22f);
        // Forward stock sweeps back into the body; no generic box attached to the front.
        p(b,PAINT_DARK,2.85f, 55,-2.35f, 62,-2.05f, 73.8f,-.9f,
            76.6f,-.15f, 74.4f,-2.45f, 68,-3.9f, 58.4f,-4.5f);
        b.loft(STEEL,BEVEL, 88,.45f,1.3f,1.43f, 90,.4f,1.27f,1.42f);
        b.loft(GUNMETAL,BEVEL, 94,.2f,1.52f,1.6f, 96,.12f,1.87f,1.95f, 100,0,1.6f,1.7f);
        p(b,IRON,2.1f, 36,3.3f, 39.9f,3.5f, 41.5f,7.5f, 37.6f,7.6f);
        p(b,IRON,2.1f, 51.5f,3.5f, 55.4f,3, 55.15f,7.3f, 52.4f,7.5f);
        b.loft(GUNMETAL,BEVEL, 31,8.35f,2.12f,2.5f, 33.2f,8.4f,2.95f,3.05f,
            38.2f,8.6f,2.75f,3.0f, 41,8.7f,1.85f,2.2f,
            49,8.7f,1.9f,2.25f, 55.3f,8.85f,3.6f,3.9f, 64.3f,9.05f,3.95f,4.1f);
        b.loft(BRASS,BEVEL, 53.7f,8.8f,2.75f,3.06f, 57,9.0f,3.72f,4.13f,
            62.4f,9.08f,4.0f,4.22f);
        b.loft(IRON,BEVEL, 62.1f,9.08f,4.12f,4.34f, 64.45f,9.06f,4.12f,4.35f,
            65.2f,9.05f,3.7f,3.95f);
        b.loft(BRASS,BEVEL, 64.8f,9.05f,3.5f,3.66f, 65.43f,9.05f,3.5f,3.66f);
        p(b,BRASS,3.13f, 33.25f,7.25f, 36,7.3f, 35.8f,9.65f, 33.25f,9.8f);
        p(b,LIGHT,4.28f, 57.5f,10.55f, 61.25f,10.8f, 59,9.55f);
    }

    // A broad single front and a short raised tuning fork above it. Unlike Binom the fork
    // is open across the width, the tines stop early, and the main silhouette carries on.
    private static void chime(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-5.65f,5.1f,3.25f, 2.25f,-5.5f,6.75f,3.85f, 5,-5.3f,6.5f,3.6f);
        p(b,PAINT_DARK,3.8f, 3,.5f, 11,2.4f, 20,2.3f, 29,.6f, 30,-3.0f,
            24.8f,-5.35f, 16,-5.9f, 9.2f,-10.7f, 4.1f,-11.25f);
        p(b,GRIP,3.97f, 4.7f,.75f, 10.1f,3.05f, 20,2.85f, 24.4f,1.5f,
            18.4f,.4f, 6,.2f);
        b.loft(GUNMETAL,BEVEL, 22,-1.5f,1.8f,2.45f, 29,-1.3f,2.35f,2.75f, 36,-.45f,3,3.1f);
        p(b,GRIP,3.45f, 30,-3.6f, 40,-3.8f, 39.6f,-8.3f, 35.8f,-13.2f,
            33.8f,-19.2f, 26.4f,-17.9f, 26.8f,-15.4f, 30,-10.8f, 28.7f,-7.1f);
        b.rod(IRON,37,-12,44.2f,-13,.92f,1.85f);
        b.rod(IRON,44.2f,-13,48,-7.4f,.9f,1.85f);
        p(b,RUBBER,3.6f, 49,-5.5f, 62,-4.65f, 64.2f,-10.8f, 59.25f,-14.0f,
            50.6f,-12.4f, 48.4f,-9.2f);
        b.loft(PAINT,BEVEL, 27,-.3f,2.55f,2.85f, 33,.6f,4.95f,4,
            47,.85f,6.5f,5.05f, 60,.55f,6.35f,5.05f, 69,.05f,5.0f,4.45f, 74,-.45f,3.65f,3.85f);
        p(b,PAINT_DARK,4.8f, 35,-2.85f, 43,-3.35f, 64,-2.85f, 72,-4.7f,
            66,-7.4f, 50,-8.1f, 39.1f,-6.0f);
        b.disc(IRON,52.4f,.1f,0,5.05f,4.7f,5.15f);
        b.disc(BRASS,52.4f,.1f,0,3.45f,3.17f,5.31f);
        b.disc(PAINT_DARK,52.4f,.1f,0,2.26f,2.07f,5.47f);
        p(b,STRIPE,5.64f, 51.15f,.1f, 52.35f,1.3f, 54.1f,.1f, 52.45f,-1.15f);
        b.loft(IRON,BEVEL, 64,-1.3f,3.1f,3.65f, 72,-1.65f,3.35f,3.65f,
            82,-1.2f,2.65f,3.0f, 94,-.35f,2.15f,2.55f, 99,0,1.9f,2.1f);
        b.loft(GUNMETAL,BEVEL, 88,-.65f,2.65f,2.96f, 94,-.35f,3.05f,3.25f,
            98.8f,0,2.73f,2.9f, 100,0,2.25f,2.46f);
        p(b,PAINT_DARK,3.2f, 37,4.35f, 43.3f,5.45f, 48,10.45f,
            52.3f,12.3f, 56.9f,11.5f, 56.8f,8.7f, 51.9f,8.8f,
            49.4f,7.3f, 47.4f,5.55f, 41.6f,4.2f);
        // Both tines are thick bevelled ribbons rather than printed stripes.
        b.loftAt(STEEL,BEVEL,-2.45f, 50.7f,10.0f,1.5f,1.08f, 55.8f,10.7f,1.55f,1.03f,
            65,10.9f,1.02f,.95f, 76,10.15f,.92f,.9f, 83.3f,9.5f,1.0f,.97f,
            85.1f,9.25f,.78f,.8f);
        b.loftAt(GUNMETAL,BEVEL,2.45f, 50.5f,9.55f,1.5f,1.09f, 55.9f,9.65f,1.5f,1.05f,
            65,9.4f,1.05f,.98f, 75.5f,8.35f,1.03f,.95f, 84.9f,7.35f,1.1f,1.05f,
            87.6f,7.0f,.84f,.85f);
        b.loftAt(STRIPE,BEVEL,2.45f, 82.4f,7.65f,1.12f,1.09f, 84.2f,7.43f,1.16f,1.11f);
        b.loft(PAINT,BEVEL, 67,-3.5f,1.9f,3.45f, 74,-4.1f,2.25f,3.65f,
            78,-3.65f,1.85f,3.4f, 82,-2.9f,1.3f,2.75f);
    }

    // A slim sporting silhouette. The paired rounded lengths are separate across Z (not a
    // stripe on a wide block); walnut, a little engraved-looking metal, and coloured inlays.
    private static void doubleBarrel(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-7.3f,5.25f,2.1f, 1.4f,-7.65f,6.65f,2.85f, 3.5f,-7.65f,6.6f,3.05f);
        b.loft(WOOD,BEVEL, 1.9f,-7.55f,6.45f,2.85f, 6,-7.25f,6.55f,3.45f,
            12,-7.0f,5.95f,3.65f, 18,-6.45f,4.75f,3.45f,
            25,-5.70f,3.38f,2.85f, 30,-5.05f,2.4f,2.40f,
            34,-3.75f,2.65f,2.45f, 38.3f,-2.05f,2.6f,2.6f);
        // A saddle of coloured leather, not paint across the whole wooden stock.
        p(b,PAINT_DARK,3.71f, 5,-4.25f, 10.1f,-3.15f, 16.9f,-3.7f, 22.35f,-5.15f,
            18.5f,-7.3f, 12.25f,-9.6f, 6.05f,-10.65f, 4.65f,-9.1f);
        p(b,PAINT,3.83f, 6,-4.75f, 10.3f,-3.85f, 16.6f,-4.3f,
            20.25f,-5.15f, 16.9f,-5.85f, 10.0f,-6.5f, 5.85f,-7.45f);
        p(b,STRIPE,3.95f, 7.25f,-7.1f, 14.0f,-5.95f, 13.4f,-6.75f, 7.55f,-7.95f);
        b.loft(STEEL,BEVEL, 33,-2.9f,2.5f,2.55f, 36.3f,-1.7f,3.45f,3.18f,
            40.3f,-1.55f,3.7f,3.45f, 46.5f,-1.5f,3.25f,3.45f,
            50,-1.0f,2.35f,3.2f);
        p(b,GUNMETAL,3.53f, 36.6f,-2.3f, 39.5f,-.5f, 45.3f,-.5f,
            46.6f,-2.2f, 44.6f,-3.8f, 39.8f,-4.15f);
        b.disc(BRASS,42.85f,-2.1f,0,1.3f,1.3f,3.65f);
        // A small scroll of negative space under the bright middle, separate from the stock.
        b.rod(IRON,31.2f,-6.35f,34.4f,-9.65f,.67f,1.3f);
        b.rod(IRON,34.2f,-9.65f,39.4f,-10.25f,.75f,1.3f);
        b.rod(IRON,39.25f,-10.25f,43,-8.6f,.68f,1.3f);
        b.rod(IRON,42.8f,-8.7f,44.3f,-4.15f,.67f,1.3f);
        for(int t=-1;t<=1;t+=2) {
            b.loftAt(GUNMETAL,ROUND,t*1.72f,
                37,.20f,1.92f,1.72f, 44,.22f,2.0f,1.84f, 53,.27f,1.85f,1.73f,
                67,.24f,1.54f,1.57f, 88,.1f,1.43f,1.44f, 98.35f,0,1.41f,1.43f);
            b.loftAt(IRON,ROUND,t*1.72f, 96.1f,.02f,1.51f,1.51f, 99.3f,0,1.53f,1.53f,
                100,0,1.37f,1.39f);
        }
        b.loft(IRON,BEVEL, 40,1.66f,.44f,.67f, 48,1.82f,.42f,.66f,
            69,1.53f,.31f,.54f, 96,1.25f,.28f,.47f);
        b.loft(PAINT_DARK,BEVEL, 46,-2.15f,1.5f,2.8f, 50.8f,-2.65f,2.35f,3.7f,
            57,-2.75f,2.6f,3.9f, 63,-2.33f,2.12f,3.75f,
            69,-1.75f,1.55f,3.25f, 72,-1.25f,1.05f,2.78f);
        p(b,PAINT,3.99f, 51.4f,-2.7f, 54,-1.75f, 61.2f,-1.8f,
            65.2f,-2.7f, 61.2f,-3.75f, 54.45f,-3.9f);
        p(b,PAINT_DARK,4.10f, 54,-2.6f, 60.2f,-2.25f, 58.2f,-3.1f, 53.8f,-3.25f);
        b.loft(BRASS,BEVEL, 92.15f,1.39f,.39f,.44f, 92.8f,1.58f,.52f,.49f, 93.5f,1.38f,.34f,.39f);
    }

    // Crescent heel, bright central sideplate and the large, free-standing oval below it.
    // The under-line ends before the thin upper line, giving the long front a second step.
    private static void winchester(Builder b) {
        p(b,GUNMETAL,2.85f, .4f,-1.5f, 3.1f,-1.4f, 4,-6, 3.5f,-9.1f,
            2.45f,-13.6f, 3.4f,-15, 1.5f,-15, .55f,-13, 1.5f,-8.55f, 1.4f,-5.2f);
        p(b,WOOD,3.13f, 2.2f,-1.65f, 8.3f,-1.7f, 14.5f,-1.25f, 20.5f,-1.1f,
            25.8f,-2.7f, 30.25f,-3.0f, 35.8f,-2.65f, 37.25f,-4.2f,
            32.6f,-6.85f, 26.65f,-7.05f, 22.25f,-7.3f,
            14.25f,-10.75f, 3,-14.25f, 3.8f,-8.4f);
        p(b,PAINT_DARK,3.26f, 4.4f,-3.7f, 16.15f,-2.65f, 20.5f,-2.95f,
            24.5f,-4.35f, 20.05f,-5.05f, 12.0f,-5.3f, 5.05f,-7.1f);
        p(b,PAINT,3.41f, 5.65f,-4.15f, 14.8f,-3.23f, 18.6f,-3.3f,
            17.1f,-3.95f, 10.6f,-4.55f, 5.85f,-5.3f);
        b.loft(BRASS,BEVEL, 32,-2.5f,1.75f,2.22f, 35,-1.6f,3.05f,2.98f,
            41,-1.5f,3.7f,3.2f, 47.15f,-.9f,3.05f,3.15f, 51,-.55f,2.2f,2.65f);
        p(b,PAINT,3.29f, 36.4f,-1.2f, 39.8f,.3f, 45.65f,.35f, 47.2f,-.9f,
            44.9f,-2.8f, 38.6f,-3.65f, 36.6f,-2.8f);
        p(b,STRIPE,3.43f, 39.3f,-1.45f, 42.2f,-.72f, 42.9f,-1.32f, 39.6f,-2.0f);
        p(b,GUNMETAL,2.9f, 34.0f,.45f, 37,2.25f, 48.1f,2.45f, 51,1.2f, 47.25f,.4f);
        p(b,IRON,1.25f, 33,-.55f, 31.7f,2.0f, 29.5f,3.53f, 30.25f,4.6f,
            33.25f,3.85f, 35.4f,1.55f, 36.2f,-.5f);
        // One drawn open loop; the silhouette is oval, not the angular guard of a carbine.
        b.rod(GUNMETAL,26.8f,-6.55f,23.2f,-9.7f,.76f,1.32f);
        b.rod(GUNMETAL,23.2f,-9.7f,23.75f,-12.15f,.82f,1.32f);
        b.rod(GUNMETAL,23.75f,-12.15f,27.05f,-13.6f,.85f,1.32f);
        b.rod(GUNMETAL,27.05f,-13.6f,32.75f,-13.55f,.89f,1.32f);
        b.rod(GUNMETAL,32.75f,-13.55f,38.85f,-11.8f,.88f,1.32f);
        b.rod(GUNMETAL,38.85f,-11.8f,42.15f,-9.15f,.8f,1.32f);
        b.rod(GUNMETAL,42.15f,-9.15f,43.25f,-4.4f,.78f,1.32f);
        b.rod(IRON,33.4f,-6.5f,39.65f,-7.2f,.57f,1.4f);
        b.loft(GUNMETAL,BEVEL, 47,.35f,1.65f,1.76f, 52,.35f,1.6f,1.67f,
            74,.25f,1.25f,1.42f, 93,.12f,1.1f,1.24f, 100,0,1.07f,1.2f);
        b.loft(IRON,ROUND, 49,-2.6f,1.17f,1.3f, 70,-2.45f,1.17f,1.28f,
            85,-2.22f,1.06f,1.18f, 94.2f,-2.09f,.97f,1.13f);
        b.loft(PAINT,BEVEL, 49,-2.25f,1.45f,2.45f, 54,-2.32f,2.21f,2.96f,
            62,-2.28f,2.39f,3.13f, 70,-2.10f,2.03f,2.86f,
            75.5f,-1.83f,1.58f,2.35f, 77,-1.70f,1.3f,2.18f);
        p(b,PAINT_DARK,3.26f, 57.1f,-2.1f, 60.3f,-1.38f, 68,-1.44f,
            71.4f,-2.15f, 66.3f,-3.15f, 60.6f,-3.18f);
        b.loft(GUNMETAL,BEVEL, 73.75f,-1.30f,2.37f,2.85f, 75.4f,-1.3f,2.25f,2.7f);
        b.loft(GUNMETAL,BEVEL, 90.75f,-.86f,2.16f,1.52f, 92.2f,-.86f,2.15f,1.5f);
        p(b,IRON,.78f, 86,.93f, 88.15f,1.2f, 87.6f,3.25f, 86.9f,3.51f);
    }

    // Retro folding profile. The dark core is visible through the gaps between the side
    // ribs. Both the high folded bar and its hook cast a silhouette independently of paint.
    private static void spas(Builder b) {
        p(b,GRIP,3.8f, 9.2f,-2.8f, 23.1f,-4.1f, 22,-8.45f, 19.55f,-11.85f,
            16.2f,-21.5f, 14.6f,-24.3f, 6.1f,-22.95f, 5.6f,-20.3f,
            7.75f,-15.0f, 10.35f,-9.4f, 8,-7.1f);
        p(b,RUBBER,4.04f, 7.4f,-18.95f, 17.7f,-19.2f, 16.2f,-23.85f,
            14.45f,-24.8f, 5.85f,-23.15f, 5.5f,-21.3f);
        p(b,PAINT_DARK,3.95f, 11.6f,-10.35f, 18.35f,-10.9f,
            16.05f,-17.85f, 8.9f,-17.1f);
        b.rod(IRON,19,-13.2f,27.1f,-13.55f,1.08f,2.0f);
        b.rod(IRON,27.1f,-13.55f,32,-10.8f,1.04f,2.0f);
        b.rod(IRON,32,-10.8f,34,-5.1f,.98f,2.0f);
        b.loft(GUNMETAL,BEVEL, 0,.05f,2.6f,2.95f, 4,.2f,4.25f,3.85f,
            13,.4f,5.7f,4.35f, 32,.55f,5.75f,4.35f,
            39,.25f,4.55f,3.95f, 48,.1f,3.35f,3.35f);
        p(b,PAINT,4.5f, 10.9f,1.3f, 15,2.7f, 31,2.9f, 36,1.0f,
            33.5f,-2.95f, 18.1f,-3.85f, 11,-2.5f);
        p(b,IRON,4.65f, 19.4f,1.6f, 31,1.8f, 33,.5f, 30.7f,-.6f, 20.3f,-.75f);
        p(b,STRIPE,4.8f, 14.0f,-1.55f, 18.4f,-1.1f, 17.5f,-2.55f, 13.45f,-2.65f);
        // Upright heel and a see-through folded-over plate (no full-length rear stock).
        b.disc(IRON,6.2f,2.7f,0,3.6f,3.45f,4.50f);
        b.disc(STEEL,6.2f,2.7f,0,1.55f,1.5f,4.64f);
        p(b,GUNMETAL,2.65f, 2.6f,3.2f, 6.6f,2.2f, 11.5f,8.8f,
            17.2f,10.6f, 16.3f,13.2f, 10.1f,12.25f, 6.3f,9.3f);
        p(b,PAINT_DARK,2.68f, 12.2f,10.4f, 18,9.75f, 53,8.4f, 64.7f,8.55f,
            69.2f,10.35f, 67,11.9f, 54.3f,11.05f, 18.4f,12.5f, 14.3f,12.3f);
        p(b,GUNMETAL,1.72f, 14.8f,6.1f, 28.5f,5.7f, 54.8f,5.6f,
            59.3f,6.6f, 60.9f,8.7f, 57.35f,8.8f, 54.8f,7.45f,
            29,7.4f, 15.6f,7.8f);
        b.rod(IRON,22,6.6f,25.9f,10.45f,.85f,1.7f);
        b.rod(IRON,43.5f,6.45f,47.5f,9.93f,.79f,1.7f);
        p(b,GUNMETAL,2.65f, 66.7f,9.65f, 69.3f,10.55f, 71.1f,9.3f,
            71.3f,6.45f, 69.2f,4.8f, 67.7f,5.75f, 68.7f,7.2f, 68.6f,8.3f);
        b.loft(IRON,ROUND, 38,.5f,2.4f,2.15f, 55,.55f,2.15f,2.2f,
            81,.35f,1.8f,1.92f, 98,0,1.75f,1.85f);
        b.loft(GUNMETAL,ROUND, 44,-3.25f,1.35f,1.68f, 74,-3.35f,1.48f,1.62f,
            89,-3.25f,1.33f,1.51f);
        for(int sign=-1;sign<=1;sign+=2) {
            float z=sign*3.1f;
            b.panel(GUNMETAL,z,.48f, 36,2.8f, 42,4.25f, 69.5f,4.05f, 79.9f,2.7f,
                79,1.5f, 68,2.35f, 42,2.55f, 37,1.45f);
            b.panel(PAINT_DARK,z,.48f, 38,-2.9f, 42,-2.05f, 70,-1.6f, 78.9f,-1.25f,
                79,-2.7f, 70,-3.3f, 43,-3.8f, 38.5f,-4.1f);
            for(int i=0;i<5;i++){float x=43+i*7;
                b.panel(GUNMETAL,z,.42f, x,-3, x+2.55f,-3, x+5.25f,3.20f, x+2.75f,3.25f);
            }
        }
        b.loft(PAINT,BEVEL, 40.5f,-4.7f,1.75f,3.1f, 45.5f,-5.58f,3.25f,4.2f,
            55,-5.75f,3.5f,4.55f, 65,-5.35f,3.1f,4.45f,
            70,-4.5f,2.4f,3.8f, 73,-4.2f,1.8f,3.2f);
        for(int i=0;i<4;i++){float x=49+i*4.5f;
            p(b,GRIP,4.61f, x,-7.5f, x+1.5f,-7.5f, x+2.7f,-4.6f, x+1.25f,-4.6f);
        }
        b.loft(GUNMETAL,BEVEL, 76.8f,-.4f,3.1f,2.6f, 79.8f,-.35f,3.0f,2.55f);
        b.loft(IRON,BEVEL, 93.4f,.05f,2.0f,2.08f, 97,.05f,2.15f,2.18f, 100,0,1.86f,1.97f);
        p(b,IRON,1.06f, 84.9f,1.8f, 90.15f,1.8f, 88.55f,4.95f, 87.15f,5.45f);
    }

    // Full black rear wedge with a separate downward grip, then a long, smooth fore-end.
    // Unlike the folded and lever silhouettes there is no high bar or elongated lower loop.
    private static void super90(Builder b) {
        b.loft(RUBBER,BEVEL, 0,-5,4.55f,2.6f, 1.75f,-5.1f,6.75f,3.25f, 4.4f,-5.1f,6.65f,3.45f);
        p(b,GRIP,3.55f, 3,1.15f, 8.0f,2.95f, 17.2f,3.4f, 24.2f,2.25f,
            29.1f,.25f, 34,-.6f, 34.9f,-3.65f, 29.35f,-4.1f,
            25.5f,-4.35f, 20.6f,-4.55f, 12.7f,-8.0f, 5.3f,-11.1f, 3.6f,-11.3f);
        p(b,PAINT_DARK,3.71f, 3.9f,-.5f, 7.7f,2.15f, 17.65f,2.55f,
            24.2f,1.2f, 27.1f,-.15f, 21.3f,-.75f, 10.85f,-1.0f, 4.2f,-2.4f);
        p(b,PAINT,3.85f, 6,-.4f, 12.5f,1.2f, 18,1.5f, 21.4f,.9f,
            16.8f,.6f, 8.3f,-.45f);
        p(b,GRIP,3.10f, 28.5f,-2.7f, 38.65f,-3.65f, 38.15f,-7.55f,
            35.1f,-10.1f, 31.5f,-18.25f, 30.1f,-19.3f, 24.3f,-17.75f,
            24.5f,-15.85f, 27.65f,-11.0f, 29.1f,-6.55f);
        p(b,RUBBER,3.24f, 25.45f,-14.6f, 32.9f,-15.2f,
            31.45f,-18.9f, 30.15f,-19.5f, 24.15f,-17.85f);
        b.rod(IRON,35.6f,-10.15f,41.65f,-10.25f,.8f,1.55f);
        b.rod(IRON,41.65f,-10.25f,44.8f,-8.8f,.8f,1.55f);
        b.rod(IRON,44.6f,-8.9f,46.6f,-4.5f,.8f,1.55f);
        b.loft(GUNMETAL,BEVEL, 29,-.45f,2.3f,2.5f, 33,.25f,3.65f,3.1f,
            41,.2f,4.1f,3.45f, 52,.1f,4.15f,3.45f, 58,-.2f,3.5f,3.15f,
            63,-.25f,2.74f,2.8f);
        p(b,PAINT,3.58f, 36.0f,1.55f, 41.3f,2.45f, 51.6f,2.45f, 56.9f,1.0f,
            54.5f,-1.85f, 47.5f,-2.55f, 38.4f,-2.25f, 35.85f,-1.15f);
        p(b,IRON,3.70f, 41.6f,1.23f, 52.15f,1.23f, 53.75f,.15f,
            50.95f,-.65f, 42.15f,-.65f);
        p(b,STRIPE,3.73f, 37.6f,-1.05f, 40.7f,-1.05f, 40,-1.85f, 37.3f,-1.8f);
        b.loft(IRON,BEVEL, 34,3.45f,.77f,2.35f, 37.2f,4.05f,.82f,2.5f, 53.7f,4.0f,.72f,2.45f);
        p(b,GUNMETAL,1.6f, 34.3f,4.0f, 35.6f,6.35f, 37.7f,6.5f,
            39.6f,5.35f, 39.15f,4.15f);
        b.loft(IRON,ROUND, 56,.8f,1.69f,1.8f, 66,.7f,1.65f,1.73f,
            83,.45f,1.44f,1.55f, 98,.05f,1.37f,1.47f);
        b.loft(GUNMETAL,ROUND, 58,-2.72f,1.38f,1.55f, 77,-2.65f,1.38f,1.49f,
            91,-2.59f,1.30f,1.46f, 94.1f,-2.45f,1.18f,1.33f);
        b.loft(PAINT_DARK,BEVEL, 56,-2.5f,1.65f,2.7f, 60,-2.8f,2.75f,3.5f,
            66,-3.22f,3.21f,3.95f, 71,-3.18f,3.32f,4.05f,
            77,-2.65f,2.86f,3.78f, 81,-2.0f,1.96f,3.1f);
        p(b,PAINT,4.16f, 61.8f,-3.5f, 65.0f,-2.0f, 72.3f,-1.85f,
            77.15f,-2.65f, 75.7f,-3.8f, 72.5f,-4.45f, 64.65f,-4.85f);
        p(b,GRIP,4.28f, 65.7f,-3.48f, 68,-2.8f, 74.4f,-2.55f, 72,-3.36f);
        b.loft(GUNMETAL,BEVEL, 85.65f,-.82f,2.86f,1.92f, 88.25f,-.78f,2.8f,1.91f);
        p(b,IRON,1.12f, 84.4f,1.65f, 87.5f,5.55f, 88.7f,5.9f,
            89.4f,5.2f, 90.35f,1.7f, 88.55f,1.72f, 88.1f,4.05f, 86.3f,1.7f);
        b.loft(STEEL,BEVEL, 94.45f,.15f,1.54f,1.67f, 95.75f,.13f,1.51f,1.64f);
        b.loft(GUNMETAL,ROUND, 97,.09f,1.53f,1.63f, 99,.04f,1.55f,1.63f, 100,0,1.42f,1.52f);
    }
}
