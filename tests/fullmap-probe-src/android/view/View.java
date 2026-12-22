package android.view;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
public class View {
 public static final int LAYER_TYPE_HARDWARE=2;
 private CharSequence description="";
 public final int[] invalidates={0};
 public static final int SYSTEM_UI_FLAG_HIDE_NAVIGATION=2,SYSTEM_UI_FLAG_FULLSCREEN=4;
 private int flags;
 public View getRootView(){return this;}
 public int getSystemUiVisibility(){return flags;}
 public int getWindowSystemUiVisibility(){return flags;}
 public void setSystemUiVisibility(int f){flags=f;}
 public View(Context c){}
 public Resources getResources(){return new Resources();}
 public WindowInsets onApplyWindowInsets(WindowInsets wi){return wi;}
 public void invalidate(){invalidates[0]++;}
 public void setFocusable(boolean b){}
 public void setFocusableInTouchMode(boolean b){}
 public void setKeepScreenOn(boolean b){}
 public void setContentDescription(CharSequence t){description=t;}
 public CharSequence getContentDescription(){return description;}
 public void setLayerType(int type,Object paint){}
 public void onWindowFocusChanged(boolean focus){}
 protected void onDetachedFromWindow(){}
 protected void onSizeChanged(int x,int y,int ox,int oy){}
 protected void onDraw(Canvas c){}
 public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){}
 public boolean performAccessibilityAction(int action,Bundle args){return false;}
 public boolean onTouchEvent(MotionEvent event){return false;}
 public boolean onKeyDown(int key,KeyEvent e){return false;}
 public boolean onKeyUp(int key,KeyEvent e){return false;}
 public boolean performClick(){return false;}
}
