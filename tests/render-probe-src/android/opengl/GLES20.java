package android.opengl;
import java.nio.FloatBuffer;
import java.util.HashMap;
public final class GLES20 {
 public static int next=1,current=0,calls,triangles;
 static final HashMap<Integer,Integer> buffers=new HashMap<>();
public static final int GL_ARRAY_BUFFER=1;
public static final int GL_BLEND=2;
public static final int GL_COMPILE_STATUS=3;
public static final int GL_CULL_FACE=4;
public static final int GL_DEPTH_BUFFER_BIT=5;
public static final int GL_DEPTH_TEST=6;
public static final int GL_DITHER=7;
public static final int GL_FLOAT=8;
public static final int GL_FRAGMENT_SHADER=9;
public static final int GL_LEQUAL=10;
public static final int GL_LINK_STATUS=11;
public static final int GL_ONE=12;
public static final int GL_ONE_MINUS_SRC_ALPHA=13;
public static final int GL_POLYGON_OFFSET_FILL=14;
public static final int GL_SRC_ALPHA=15;
public static final int GL_STATIC_DRAW=16;
public static final int GL_TRIANGLES=17;
public static final int GL_VERTEX_SHADER=18;
public static void glAttachShader(Object... values){ }
public static void glBindBuffer(int target,int id){current=id;}
public static void glBlendFunc(Object... values){ }
public static void glBufferData(int target,int sz,FloatBuffer f,int usage){ if(current==0||sz<0||sz%72!=0||sz/4>f.capacity()) throw new AssertionError("Invalid vertex buffer"); for(int i=0;i<sz/4;i++)if(!Float.isFinite(f.get(i)))throw new AssertionError("Nonfinite geometry"); buffers.put(current,sz/24); }
public static void glClear(Object... values){ }
public static void glClearDepthf(Object... values){ }
public static void glCompileShader(Object... values){ }
public static int glCreateProgram(Object... values){ return 1; }
public static int glCreateShader(Object... values){ return 1; }
public static void glDeleteBuffers(int n,int[] ids,int start){ for(int i=0;i<n;i++) if(buffers.remove(ids[start+i])==null)throw new AssertionError("Double free"); }
public static void glDeleteProgram(Object... values){ }
public static void glDeleteShader(Object... values){ }
public static void glDepthFunc(Object... values){ }
public static void glDepthMask(Object... values){ }
public static void glDisable(Object... values){ }
public static void glDisableVertexAttribArray(Object... values){ }
public static void glDrawArrays(int kind,int start,int vertices){ if(start!=0||vertices<3||vertices%3!=0||(current!=0&&buffers.getOrDefault(current,0)<vertices)) throw new AssertionError("Invalid draw"); triangles+=vertices/3;calls++; }
public static void glEnable(Object... values){ }
public static void glEnableVertexAttribArray(Object... values){ }
public static void glGenBuffers(int n,int[] ids,int start){ for(int i=0;i<n;i++) ids[start+i]=next++; }
public static int glGetAttribLocation(Object... values){ return 1; }
public static String glGetProgramInfoLog(Object... values){ return ""; }
public static void glGetProgramiv(int p,int mode,int[] arr,int off){arr[off]=1;}
public static String glGetShaderInfoLog(Object... values){ return ""; }
public static void glGetShaderiv(int p,int mode,int[] arr,int off){arr[off]=1;}
public static int glGetUniformLocation(Object... values){ return 1; }
public static void glLinkProgram(Object... values){ }
public static void glPolygonOffset(Object... values){ }
public static void glShaderSource(Object... values){ }
public static void glUniform1f(Object... values){ }
public static void glUniform3f(Object... values){ }
public static void glUniform3fv(Object... values){ }
public static void glUniformMatrix4fv(Object... values){ }
public static void glUseProgram(Object... values){ }
public static void glVertexAttribPointer(Object... values){ }
public static void glViewport(Object... values){ }
}
