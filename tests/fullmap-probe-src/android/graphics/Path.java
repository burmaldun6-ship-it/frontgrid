package android.graphics;
public class Path {
    public enum FillType { WINDING, EVEN_ODD }
    public void setFillType(FillType t){data.setWindingRule(t==FillType.EVEN_ODD
         ?java.awt.geom.Path2D.WIND_EVEN_ODD:java.awt.geom.Path2D.WIND_NON_ZERO);}
    final java.awt.geom.Path2D.Float data=new java.awt.geom.Path2D.Float();
    public void rewind(){data.reset();}
    public void reset(){data.reset();}
    public void moveTo(float x,float y){data.moveTo(x,y);}
    public void lineTo(float x,float y){data.lineTo(x,y);}
    public void close(){data.closePath();}
}
