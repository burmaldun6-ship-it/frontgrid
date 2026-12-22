package android.graphics;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;

/** Rasterizes the exact vectors emitted by Arsenal.draw; it does not simulate an Android screen. */
public class Canvas {
    private final ArrayDeque<Graphics2D> parents=new ArrayDeque<>();
    private Graphics2D g;
    public Canvas(BufferedImage image){g=image.createGraphics();}
    public int depth(){return parents.size();}
    public int save(){parents.push(g);g=(Graphics2D)g.create();return parents.size();}
    public void restore(){g.dispose();g=parents.pop();}
    public void translate(float x,float y){g.translate(x,y);}
    public void rotate(float angle){g.rotate(Math.toRadians(angle));}
    public void scale(float x,float y){g.scale(x,y);}
    private void state(Paint p){
        g.setComposite(AlphaComposite.SrcOver);
        if(p.getShader()==null)g.setColor(new Color(p.getColor(),true));
        else{
            g.setPaint(p.getShader().asPaint());
            g.setComposite(AlphaComposite.SrcOver.derive(p.getAlpha()/255f));
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,p.isAntiAlias()?RenderingHints.VALUE_ANTIALIAS_ON:RenderingHints.VALUE_ANTIALIAS_OFF);
        int cap=p.getStrokeCap()==Paint.Cap.ROUND?BasicStroke.CAP_ROUND:p.getStrokeCap()==Paint.Cap.SQUARE?BasicStroke.CAP_SQUARE:BasicStroke.CAP_BUTT;
        g.setStroke(new BasicStroke(Math.max(.01f,p.getStrokeWidth()),cap,BasicStroke.JOIN_MITER));
    }
    private void shape(Shape s,Paint p){state(p);if(p.getStyle()==Paint.Style.FILL)g.fill(s);else g.draw(s);}
    public boolean clipPath(Path path){g.clip(path.data);return true;}
    public void drawPath(Path path,Paint paint){shape(path.data,paint);}
    public void drawLine(float x,float y,float a,float b,Paint paint){state(paint);g.draw(new Line2D.Float(x,y,a,b));}
    public void drawCircle(float x,float y,float r,Paint paint){shape(new Ellipse2D.Float(x-r,y-r,2*r,2*r),paint);}
    public void drawBitmap(Bitmap b,float x,float y,Paint p){
        state(p);g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,p.isFilterBitmap()?RenderingHints.VALUE_INTERPOLATION_BILINEAR:RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(b.im,java.awt.geom.AffineTransform.getTranslateInstance(x,y),null);
    }
    public void drawRect(float l,float t,float r,float b,Paint paint){shape(new Rectangle2D.Float(l,t,r-l,b-t),paint);}
    public void drawOval(float l,float t,float r,float b,Paint paint){shape(new Ellipse2D.Float(l,t,r-l,b-t),paint);}
    public void dispose(){if(!parents.isEmpty())throw new AssertionError("unbalanced canvas state");g.dispose();}
}
