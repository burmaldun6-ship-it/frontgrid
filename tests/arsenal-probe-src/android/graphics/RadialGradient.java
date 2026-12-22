package android.graphics;

import java.awt.Color;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

public class RadialGradient extends Shader {
    private final float x,y,r;
    private final float[] fractions;
    private final Color[] stops;
    public RadialGradient(float x,float y,float r,int[] colors,float[] at,TileMode tile){
        this.x=x;this.y=y;this.r=r;this.fractions=at;
        stops=new Color[colors.length];for(int i=0;i<colors.length;i++)stops[i]=new Color(colors[i],true);
    }
    @Override java.awt.Paint asPaint(){
        Point2D center=new Point2D.Float(x,y);
        return new RadialGradientPaint(center,r,center,fractions,stops,
            MultipleGradientPaint.CycleMethod.NO_CYCLE,MultipleGradientPaint.ColorSpaceType.SRGB,
            new AffineTransform(sx,0,0,sy,tx,ty));
    }
}
