package android.view;
public class WindowInsets {
 private final int[] insets;
 private DisplayCutout cut;
 public static class Type {public static int systemBars(){return 7;}}
 public android.graphics.Insets getInsets(int type){
    android.graphics.Insets i=new android.graphics.Insets();i.left=insets[0];i.top=insets[1];i.right=insets[2];i.bottom=insets[3];return i;
 }
 public WindowInsets withCutout(int l,int t,int r,int b){cut=new DisplayCutout(l,t,r,b);return this;}
 public WindowInsets(int l,int t,int r,int b){insets=new int[]{l,t,r,b};}
 public int getSystemWindowInsetLeft(){return insets[0];}public int getSystemWindowInsetTop(){return insets[1];}
 public int getSystemWindowInsetRight(){return insets[2];}public int getSystemWindowInsetBottom(){return insets[3];}
 public DisplayCutout getDisplayCutout(){return cut;}
 public android.graphics.Insets getMandatorySystemGestureInsets(){return new android.graphics.Insets();}
}
