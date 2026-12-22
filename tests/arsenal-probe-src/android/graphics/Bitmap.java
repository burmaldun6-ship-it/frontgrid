package android.graphics;
import java.awt.image.BufferedImage;
/** Desktop adapter for the Android software-art bitmap. */
public final class Bitmap {
    public enum Config { ARGB_8888 }
    final BufferedImage im;
    public static final int DENSITY_NONE=0;
    private Bitmap(int[] argb,int w,int h){im=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);im.setRGB(0,0,w,h,argb,0,w);}
    public static Bitmap createBitmap(int[] colors,int width,int height,Config config){return new Bitmap(colors,width,height);}
    public int getPixel(int x,int y){return im.getRGB(x,y);}
    public void setDensity(int ignored){}
}
