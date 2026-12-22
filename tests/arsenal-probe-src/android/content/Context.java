package android.content;
import java.util.HashMap;
public class Context {
    public static final int MODE_PRIVATE=0;
    private final HashMap<String,SharedPreferences> namespaces=new HashMap<>();
    public SharedPreferences getSharedPreferences(String name,int flags){
        SharedPreferences p=namespaces.get(name);
        if(p==null){p=new SharedPreferences();namespaces.put(name,p);}
        return p;
    }
}
