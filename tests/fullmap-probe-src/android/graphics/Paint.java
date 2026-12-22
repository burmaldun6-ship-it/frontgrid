package android.graphics;

/** Minimal stateful adapter for production canvas calls, used only in the headless art probe. */
public class Paint {
    public enum Style{FILL,STROKE}
    public enum Cap{BUTT,ROUND,SQUARE}
    public static final int ANTI_ALIAS_FLAG=1;
    public enum Align { LEFT,CENTER,RIGHT }
    private Align align=Align.LEFT;
    private Typeface typeface=Typeface.DEFAULT;
    private float textSize=12;
    public void setTextAlign(Align a){align=a;}
    public Align getTextAlign(){return align;}
    public void setTextSize(float size){textSize=size;}
    public void setTypeface(Typeface face){typeface=face;}
    java.awt.Font font(){return typeface.at(textSize);}
    public float measureText(String value){
        return (float)font().getStringBounds(value,new java.awt.font.FontRenderContext(null,true,true)).getWidth();
    }
    private Style style=Style.FILL;
    private Cap cap=Cap.BUTT;
    private boolean aa,filter;
    public void setFilterBitmap(boolean v){filter=v;}
    public boolean isFilterBitmap(){return filter;}
    private int color=0xff000000;
    private float stroke=1;
    private Shader shader;
    public Paint(){}
    public Paint(int flags){aa=(flags&ANTI_ALIAS_FLAG)!=0;}
    public boolean isAntiAlias(){return aa;}
    public void setAntiAlias(boolean on){aa=on;}
    public int getColor(){return color;}
    public void setColor(int argb){color=argb;}
    public void setAlpha(int alpha){color=(alpha<<24)|(color&0xffffff);}
    public int getAlpha(){return color>>>24;}
    public Shader setShader(Shader next){shader=next;return shader;}
    public Shader getShader(){return shader;}
    public float getStrokeWidth(){return stroke;}
    public void setStrokeWidth(float w){stroke=w;}
    public void setStyle(Style next){style=next;}
    public Style getStyle(){return style;}
    public Cap getStrokeCap(){return cap;}
    public void setStrokeCap(Cap v){cap=v;}
}
