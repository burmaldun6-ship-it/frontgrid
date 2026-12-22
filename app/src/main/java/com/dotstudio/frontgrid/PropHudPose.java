package com.dotstudio.frontgrid;

/** Pure art framing in logical screen coordinates; shared by the Android HUD and desktop bake. */
final class PropHudPose {
    private PropHudPose(){}
    static float x(float w,boolean left,float focus){return w*.5f+(left?-110:110)*(1-focus);}
    static float y(float h,float focus,float optic,float reflex){return h+45+33*focus+h*.51f*optic+6f*reflex;}
    static float scale(float w,float h,float focus){return Math.min(w/1040f,h/620f)*(1+.12f*focus);}
}
