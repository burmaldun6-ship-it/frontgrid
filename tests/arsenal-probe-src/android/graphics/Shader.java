package android.graphics;
public abstract class Shader {
    public enum TileMode {CLAMP}
    float sx=1,sy=1,tx,ty;
    public void setLocalMatrix(Matrix m){sx=m.sx;sy=m.sy;tx=m.tx;ty=m.ty;}
    abstract java.awt.Paint asPaint();
}
