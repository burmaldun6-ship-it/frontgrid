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
    private final int width,height;
    public Canvas(Bitmap bitmap){this(bitmap.image);}
    public void drawColor(int color){
        Graphics2D layer=(Graphics2D)g.create();
        layer.setTransform(new java.awt.geom.AffineTransform());
        layer.setComposite(AlphaComposite.SrcOver);layer.setColor(new Color(color,true));
        layer.fillRect(0,0,width,height);layer.dispose();
    }
    public void drawBitmap(Bitmap b,float x,float y,Paint p){
        state(p);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,p.isFilterBitmap()?RenderingHints.VALUE_INTERPOLATION_BILINEAR:RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(b.image,java.awt.geom.AffineTransform.getTranslateInstance(x,y),null);
    }
    public void drawRoundRect(float l,float t,float r,float b,float rx,float ry,Paint p){
        shape(new java.awt.geom.RoundRectangle2D.Float(l,t,r-l,b-t,2*rx,2*ry),p);
    }
    public void drawRoundRect(RectF r,float rx,float ry,Paint p){drawRoundRect(r.l,r.t,r.r,r.b,rx,ry,p);}
    public void drawArc(float l,float t,float r,float b,float start,float sweep,boolean useCenter,Paint p) {
        shape(new java.awt.geom.Arc2D.Float(l,t,r-l,b-t,-start,-sweep,useCenter?java.awt.geom.Arc2D.PIE:java.awt.geom.Arc2D.OPEN),p);
    }
    public void drawText(String value,float x,float y,Paint p){
        state(p);g.setFont(p.font());
        float width=p.measureText(value);
        x-=p.getTextAlign()==Paint.Align.CENTER?width/2:p.getTextAlign()==Paint.Align.RIGHT?width:0;
        g.drawString(value,x,y);
    }
    public Canvas(BufferedImage image){g=image.createGraphics();width=image.getWidth();height=image.getHeight();}
    public int depth(){return parents.size();}
    public int save(){parents.push(g);g=(Graphics2D)g.create();return parents.size();}
    private static class Layer {final BufferedImage im;final int alpha;Layer(BufferedImage im,int alpha){this.im=im;this.alpha=alpha;}}
    private final java.util.IdentityHashMap<Graphics2D,Layer> layers=new java.util.IdentityHashMap<>();
    public int saveLayerAlpha(float l,float t,float r,float b,int alpha){
        int n=save();Graphics2D old=g;BufferedImage im=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        g=im.createGraphics();g.setTransform(old.getTransform());g.setClip(old.getClip());old.dispose();
        clipRect(l,t,r,b);layers.put(g,new Layer(im,alpha));return n;
    }
    public boolean clipRect(float l,float t,float r,float b){g.clip(new Rectangle2D.Float(l,t,r-l,b-t));return true;}
    public void restore(){
        Layer layer=layers.remove(g);g.dispose();g=parents.pop();
        if(layer!=null){Graphics2D d=(Graphics2D)g.create();d.setTransform(new java.awt.geom.AffineTransform());
            d.setComposite(AlphaComposite.SrcOver.derive(layer.alpha/255f));d.drawImage(layer.im,0,0,null);d.dispose();}
    }
    public void restoreToCount(int count){while(parents.size()>=count)restore();}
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
    public void drawRect(float l,float t,float r,float b,Paint paint){shape(new Rectangle2D.Float(l,t,r-l,b-t),paint);}
    public void drawOval(float l,float t,float r,float b,Paint paint){shape(new Ellipse2D.Float(l,t,r-l,b-t),paint);}
    public void dispose(){if(!parents.isEmpty())throw new AssertionError("unbalanced canvas state");g.dispose();}
}
