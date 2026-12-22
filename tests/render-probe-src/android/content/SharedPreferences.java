package android.content;
public class SharedPreferences {
public int getInt(String k,int d){return d;} public float getFloat(String k,float d){return d;} public boolean getBoolean(String k,boolean d){return d;}
public Editor edit(){return new Editor();}
public static class Editor{
public Editor putInt(String k,int v){return this;} public Editor putFloat(String k,float v){return this;} public Editor putBoolean(String k,boolean v){return this;} public void apply(){}
}}