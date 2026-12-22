package com.dotstudio.frontgrid;

import android.os.Build;
import android.view.DisplayCutout;
import android.view.WindowInsets;
import android.view.View;

final class TouchSafeInsets {
    private TouchSafeInsets(){}
    static void read(View view,WindowInsets wi,int[] out){
        if(Build.VERSION.SDK_INT>=30){
            // getInsets(systemBars), unlike "ignoringVisibility", excludes a hidden navbar.
            android.graphics.Insets bars=wi.getInsets(WindowInsets.Type.systemBars());
            out[0]=bars.left;out[1]=bars.top;out[2]=bars.right;out[3]=bars.bottom;
        }else{
            // API 24-29 LAYOUT_STABLE may still deliver the navigation bar width while
            // immersive landscape actually draws into that area. Read the window/decor flags,
            // not just this child's flags. Never discard hardware cutouts/gestures below.
            int flags=view.getWindowSystemUiVisibility()|view.getRootView().getSystemUiVisibility();
            boolean navHidden=(flags&View.SYSTEM_UI_FLAG_HIDE_NAVIGATION)!=0;
            boolean statusHidden=(flags&View.SYSTEM_UI_FLAG_FULLSCREEN)!=0;
            out[0]=navHidden?0:wi.getSystemWindowInsetLeft();out[1]=statusHidden?0:wi.getSystemWindowInsetTop();
            out[2]=navHidden?0:wi.getSystemWindowInsetRight();out[3]=navHidden?0:wi.getSystemWindowInsetBottom();
        }
        if(Build.VERSION.SDK_INT>=28){
            DisplayCutout cut=wi.getDisplayCutout();
            if(cut!=null){
                out[0]=Math.max(out[0],cut.getSafeInsetLeft());out[1]=Math.max(out[1],cut.getSafeInsetTop());
                out[2]=Math.max(out[2],cut.getSafeInsetRight());out[3]=Math.max(out[3],cut.getSafeInsetBottom());
            }
        }
        if(Build.VERSION.SDK_INT>=29){
            android.graphics.Insets edges=wi.getMandatorySystemGestureInsets();
            out[0]=Math.max(out[0],edges.left);out[1]=Math.max(out[1],edges.top);
            out[2]=Math.max(out[2],edges.right);out[3]=Math.max(out[3],edges.bottom);
        }
    }
}
