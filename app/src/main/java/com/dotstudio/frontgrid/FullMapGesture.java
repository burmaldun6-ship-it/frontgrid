package com.dotstudio.frontgrid;

/** The map owns a single physical pointer, keyboard hold, or accessibility toggle.
 * It never captures the whole Android touch stream or reassigns fingers after release. */
final class FullMapGesture {
    private static final int NONE=-1, KEYBOARD=-2, ACCESSIBLE=-3;
    private int owner=NONE;
    boolean open(){return owner!=NONE;}
    boolean touchHeld(){return owner>=0;}
    int heldPointer(){return touchHeld()?owner:-1;}
    boolean holdTouch(int id){if(id<0||open())return false;owner=id;return true;}
    boolean holdKey(){if(open())return false;owner=KEYBOARD;return true;}
    boolean openAccessible(){if(open())return false;owner=ACCESSIBLE;return true;}
    boolean releaseKey(){return owner==KEYBOARD&&dismiss();}
    boolean newTouchStream(){return touchHeld()&&dismiss();}
    boolean releaseTouch(int id,boolean terminal){return touchHeld()&&(terminal||owner==id)&&dismiss();}
    boolean cancelTouch(){return touchHeld()&&dismiss();}
    boolean dismiss(){if(!open())return false;owner=NONE;return true;}
}
