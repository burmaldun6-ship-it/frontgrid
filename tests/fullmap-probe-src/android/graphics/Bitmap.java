package android.graphics;
public final class Bitmap {
 public enum Config { ARGB_8888 }
 final java.awt.image.BufferedImage image;
 private Bitmap(int w,int h){image=new java.awt.image.BufferedImage(w,h,java.awt.image.BufferedImage.TYPE_INT_ARGB);}
 public static Bitmap createBitmap(int w,int h,Config config){return new Bitmap(w,h);}
 public static final int DENSITY_NONE=0;
 public static Bitmap createBitmap(int[] pixels,int w,int h,Config config){
   Bitmap b=new Bitmap(w,h);b.image.setRGB(0,0,w,h,pixels,0,w);return b;
 }
 public void setDensity(int ignored){} // the adapter works in raw pixels
 public int getHeight(){return image.getHeight();}
 public void recycle(){image.flush();}
}
