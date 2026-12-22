package com.dotstudio.frontgrid;

/** Original game-art directions for the 48 existing silhouettes. Values are dimensionless
 * illustrator/camera weights, not construction geometry or gameplay values. */
final class StudioPropProfiles {
    static final int PLATE=0, STRATA=1, CUTS=2, LENS=3, LOOP=4, COWL=5, TWIN=6, FOLD=7;
    static final class Shape {
        final String id;
        final float yaw,rise,relief,back,waist,tip,grip,hand,shoulder,panel;
        final int finish;
        Shape(String id,float yaw,float rise,float relief,float back,float waist,float tip,
              float grip,float hand,float shoulder,float panel,int finish){
            this.id=id;this.yaw=yaw;this.rise=rise;this.relief=relief;
            this.back=back;this.waist=waist;this.tip=tip;this.grip=grip;this.hand=hand;
            this.shoulder=shoulder;this.panel=panel;this.finish=finish;
        }
        float mass(float along){
            float q=clamp(along,0,1);
            // Give each model its own visual weight curve. Explicit breaks are soft rather than shelves.
            if(q<shoulder)return interpolate(back,waist,q/shoulder);
            return interpolate(waist,tip,(q-shoulder)/(1-shoulder));
        }
    }
    private static Shape s(String id,float yaw,float rise,float relief,float back,float waist,float tip,
                           float grip,float hand,float shoulder,float panel,int finish){
        return new Shape(id,yaw,rise,relief,back,waist,tip,grip,hand,shoulder,panel,finish);
    }
    // Same append-only order as Arsenal. All 48 rows encode authored pose, hand contacts and visual mass.
    private static final Shape[] STUDIO={
        s("quartz7",.90f,.57f,1.12f,1.13f,1.26f,.96f,.20f,0,.49f,.65f,CUTS),
        s("vortex-m",1.01f,.47f,1.15f,1.15f,1.12f,1.06f,.23f,.58f,.39f,.49f,LOOP),
        s("contour4",1.09f,.42f,1.09f,.82f,1.06f,.66f,.18f,.61f,.48f,.59f,STRATA),
        s("thunder2",1.16f,.43f,1.19f,1.03f,1.29f,1.12f,.18f,.60f,.53f,.62f,COWL),
        s("binom",1.02f,.50f,1.19f,.89f,1.01f,1.35f,.31f,.58f,.34f,.49f,TWIN),
        s("loom",.99f,.49f,1.28f,.94f,1.34f,.66f,.23f,.55f,.55f,.60f,LOOP),
        s("prism",1.10f,.45f,1.23f,.84f,1.18f,1.25f,.26f,.61f,.38f,.66f,FOLD),
        s("chime",1.05f,.43f,1.22f,1.10f,1.31f,.65f,.29f,.58f,.49f,.61f,LENS),

        s("m24",1.19f,.39f,1.13f,1.10f,1.20f,.57f,.23f,.58f,.56f,.66f,LENS),
        s("scout",1.10f,.44f,1.04f,.81f,.94f,.49f,.23f,.63f,.44f,.56f,STRATA),
        s("m16a1-sniper",1.15f,.46f,1.14f,.98f,1.21f,.54f,.31f,.62f,.57f,.65f,LENS),
        s("svd",1.18f,.40f,1.22f,.95f,1.05f,.48f,.25f,.57f,.54f,.66f,LOOP),
        s("awp",1.20f,.39f,1.22f,1.24f,1.39f,.70f,.25f,.61f,.50f,.60f,LENS),

        s("m249",1.25f,.35f,1.17f,.91f,1.16f,.72f,.30f,.65f,.51f,.68f,COWL),
        s("rpk",1.14f,.43f,1.10f,1.03f,.95f,.50f,.23f,.57f,.42f,.69f,STRATA),
        s("pecheneg",1.20f,.37f,1.28f,1.15f,1.27f,.85f,.28f,.62f,.57f,.63f,PLATE),

        s("m16",1.12f,.43f,1.09f,.93f,.96f,.57f,.25f,.60f,.57f,.64f,STRATA),
        s("ak47",1.13f,.46f,1.16f,1.23f,.91f,.64f,.28f,.56f,.41f,.59f,PLATE),
        s("m4a4",1.09f,.47f,1.15f,.92f,1.08f,.50f,.21f,.63f,.54f,.68f,STRATA),
        s("hk416",1.18f,.39f,1.08f,.83f,1.29f,.56f,.26f,.62f,.61f,.48f,COWL),
        s("g36c",1.02f,.50f,1.22f,.93f,1.28f,.81f,.25f,.61f,.52f,.59f,LOOP),
        s("aug",1.18f,.42f,1.21f,1.34f,1.25f,.58f,.25f,.60f,.35f,.49f,COWL),
        s("famas",1.13f,.41f,1.25f,1.21f,1.16f,.62f,.37f,.63f,.51f,.68f,FOLD),
        s("ak74m",1.05f,.47f,1.13f,.77f,.95f,.54f,.22f,.60f,.54f,.57f,CUTS),
        s("val",1.15f,.45f,1.15f,.89f,1.05f,1.02f,.24f,.59f,.46f,.66f,PLATE),
        s("ak12",1.20f,.43f,1.11f,.86f,1.16f,.63f,.26f,.63f,.59f,.63f,CUTS),
        s("m4a1-m203",1.20f,.40f,1.22f,.91f,1.26f,.75f,.22f,.59f,.63f,.65f,TWIN),
        s("ak74-gp30",1.12f,.45f,1.20f,1.03f,1.14f,.72f,.24f,.59f,.59f,.57f,FOLD),

        s("double-barrel",1.17f,.46f,1.18f,.87f,1.10f,1.22f,.25f,.61f,.47f,.67f,TWIN),
        s("winchester",1.20f,.42f,1.12f,1.27f,.89f,.52f,.28f,.56f,.47f,.61f,LOOP),
        s("spas12",1.07f,.47f,1.27f,.96f,1.22f,.56f,.25f,.57f,.50f,.52f,FOLD),
        s("m4super90",1.19f,.42f,1.15f,1.05f,.98f,.92f,.27f,.62f,.62f,.61f,PLATE),

        s("tmp",.98f,.54f,1.12f,.92f,1.12f,1.03f,.20f,.60f,.40f,.60f,CUTS),
        s("mp5",1.07f,.49f,1.13f,.88f,.95f,.63f,.22f,.59f,.51f,.57f,STRATA),
        s("mp7a1",1.04f,.49f,1.26f,.96f,1.23f,.79f,.25f,.64f,.52f,.61f,FOLD),
        s("p90",1.11f,.45f,1.35f,1.12f,1.41f,.88f,.30f,.62f,.49f,.59f,LOOP),
        s("ump45",1.12f,.45f,1.15f,.88f,1.09f,.73f,.23f,.62f,.56f,.67f,CUTS),
        s("bizon",1.12f,.45f,1.21f,.90f,1.34f,.77f,.21f,.63f,.59f,.58f,COWL),
        s("duo-mac10",.95f,.55f,1.10f,.98f,1.04f,1.01f,.24f,0,.49f,.50f,TWIN),

        s("pm",.91f,.62f,1.17f,1.00f,1.09f,.87f,.21f,0,.40f,.51f,COWL),
        s("p228",1.09f,.43f,1.15f,1.04f,1.07f,.67f,.21f,0,.57f,.64f,FOLD),
        s("glock",1.00f,.53f,1.06f,.95f,.96f,.94f,.19f,0,.48f,.59f,PLATE),
        s("p99",.96f,.58f,1.32f,1.14f,1.15f,.79f,.22f,0,.42f,.68f,CUTS),
        s("deserteagle",.98f,.48f,1.32f,1.17f,1.25f,1.14f,.21f,0,.60f,.64f,STRATA),
        s("usp",1.05f,.54f,1.13f,1.00f,.99f,.80f,.21f,0,.54f,.61f,PLATE),
        s("anaconda",1.09f,.52f,1.26f,.89f,1.44f,.68f,.19f,0,.43f,.58f,LENS),
        s("duo-infinity",.98f,.50f,1.19f,.95f,1.10f,.72f,.22f,0,.42f,.60f,FOLD),
        s("duo-deserteagle",1.07f,.48f,1.27f,1.12f,1.21f,1.10f,.20f,0,.58f,.63f,TWIN)
    };
    static {
        if(STUDIO.length!=48)throw new IllegalStateException("48 sculpted game silhouettes expected");
    }
    static Shape of(int slot,RosterArt.Figure f){
        Shape s=STUDIO[slot];
        if(!s.id.equals(f.id))throw new IllegalStateException("Game art out of order: "+f.id);
        return s;
    }
    static Shape of(RosterArt.Figure f){return of(f.slot,f);}
    static float clamp(float x,float low,float high){return Math.max(low,Math.min(x,high));}
    static float interpolate(float a,float b,float x){
        x=clamp(x,0,1);x=x*x*(3-2*x);return a+(b-a)*x;
    }
    private StudioPropProfiles(){}
}
