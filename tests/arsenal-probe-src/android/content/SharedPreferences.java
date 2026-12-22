package android.content;
import java.util.HashMap;
import java.util.Map;
public class SharedPreferences {
    private final Map<String,Object> values=new HashMap<>();
    public int getInt(String k,int d){Object v=values.get(k);return v instanceof Integer?(Integer)v:d;}
    public float getFloat(String k,float d){Object v=values.get(k);return v instanceof Float?(Float)v:d;}
    public boolean getBoolean(String k,boolean d){Object v=values.get(k);return v instanceof Boolean?(Boolean)v:d;}
    public Editor edit(){return new Editor();}
    public final class Editor {
        private final Map<String,Object> pending=new HashMap<>();
        public Editor putInt(String k,int v){pending.put(k,v);return this;}
        public Editor putFloat(String k,float v){pending.put(k,v);return this;}
        public Editor putBoolean(String k,boolean v){pending.put(k,v);return this;}
        public void apply(){values.putAll(pending);}
    }
}
