package android.graphics;
import java.awt.Font;
public final class Typeface {
 public static final int NORMAL=0,BOLD=1;
 public static final Typeface DEFAULT=create("sans-serif",NORMAL);
 final String family; final int style;
 private Typeface(String family,int style){this.family=family;this.style=style;}
 public static Typeface create(String family,int style){return new Typeface(family.equals("monospace")?"Monospaced":"SansSerif",style);}
 Font at(float size){return new Font(family,style,1).deriveFont(size);}
}
