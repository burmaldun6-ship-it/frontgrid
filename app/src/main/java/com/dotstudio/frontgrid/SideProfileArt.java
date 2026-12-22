package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Entry point for the diagnostic monochrome and painted side profiles. */
final class SideProfileArt {
    private SideProfileArt(){}
    static void draw(Canvas c,Paint p,int slot,int skin,float left,float top,float width,float height,
                     boolean detail,boolean quiet,boolean silhouette){
        SculptView.card(c,p,slot,skin,left,top,width,height,detail,quiet,silhouette);
    }
}
