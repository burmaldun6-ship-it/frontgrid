package android.opengl;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;

/** Android GLSurface-compatible trace adapter; all calls are replayed in Mesa GLES2 for preview. */
public final class GLES20 {
 public static final int GL_ARRAY_BUFFER=0x8892, GL_BLEND=0x0be2, GL_COMPILE_STATUS=0x8b81,
 GL_CULL_FACE=0x0b44, GL_DEPTH_BUFFER_BIT=0x0100, GL_DEPTH_TEST=0x0b71, GL_DITHER=0x0bd0,
 GL_FLOAT=0x1406, GL_FRAGMENT_SHADER=0x8b30, GL_LEQUAL=0x0203, GL_LINK_STATUS=0x8b82,
 GL_ONE=1, GL_ONE_MINUS_SRC_ALPHA=0x0303, GL_POLYGON_OFFSET_FILL=0x8037, GL_SRC_ALPHA=0x0302,
 GL_STATIC_DRAW=0x88e4, GL_TRIANGLES=4, GL_VERTEX_SHADER=0x8b31;
 private static final Base64.Encoder B=Base64.getEncoder();
 private static PrintWriter out;
 private static int next=1;
 public static void start(String path) throws IOException {
  out=new PrintWriter(new OutputStreamWriter(new GZIPOutputStream(new FileOutputStream(path)),StandardCharsets.US_ASCII));
 }
 public static void end(){out.close();if(out.checkError())throw new UncheckedIOException(new IOException("Trace write failed"));}
 public static void frame(String name,int w,int h){emit("frame",name,w,h);}
 private static void emit(String method,Object... args){out.print(method);for(Object a:args){out.print(' ');out.print(a);}out.println();}
 private static String text(String s){return B.encodeToString(s.getBytes(StandardCharsets.UTF_8));}
 private static String floats(FloatBuffer f,int offset,int size){
  ByteBuffer bytes=ByteBuffer.allocate(4*size).order(ByteOrder.nativeOrder());
  for(int n=0;n<size;n++)bytes.putFloat(f.get(n+offset));
  return B.encodeToString(bytes.array());
 }
 private static String floats(float[] a,int i,int n){return floats(FloatBuffer.wrap(a),i,n);}
 public static void glAttachShader(int p,int sh){emit("attach",p,sh);}
 public static void glBindBuffer(int target,int id){emit("bind",target,id);}
 public static void glBlendFunc(int a,int b){emit("blend",a,b);}
 public static void glBufferData(int target,int sz,FloatBuffer f,int usage){emit("data",target,sz,usage,floats(f,f.position(),sz/4));}
 public static void glClear(int mask){emit("clear",mask);}
 public static void glClearDepthf(float d){emit("cleard",d);}
 public static void glCompileShader(int s){emit("compile",s);}
 public static int glCreateProgram(){int o=next++;emit("program",o);return o;}
 public static int glCreateShader(int type){int o=next++;emit("shader",o,type);return o;}
 public static void glDeleteBuffers(int n,int[] ids,int start){for(int i=0;i<n;i++)emit("delbuf",ids[start+i]);}
 public static void glDeleteProgram(int p){emit("delprogram",p);}
 public static void glDeleteShader(int sh){emit("delshader",sh);}
 public static void glDepthFunc(int f){emit("depthfunc",f);}
 public static void glDepthMask(boolean a){emit("depthmask",a?1:0);}
 public static void glDisable(int a){emit("disable",a);}
 public static void glDisableVertexAttribArray(int a){emit("attriboff",a);}
 public static void glDrawArrays(int kind,int start,int vertices){emit("draw",kind,start,vertices);}
 public static void glEnable(int a){emit("enable",a);}
 public static void glEnableVertexAttribArray(int a){emit("attribon",a);}
 public static void glGenBuffers(int n,int[] ids,int start){for(int i=0;i<n;i++){ids[start+i]=next++;emit("genbuf",ids[start+i]);}}
 public static int glGetAttribLocation(int p,String name){int k=next++;emit("attrib",p,k,text(name));return k;}
 public static String glGetProgramInfoLog(int p){return "";}
 public static void glGetProgramiv(int p,int mode,int[] arr,int off){arr[off]=1;}
 public static String glGetShaderInfoLog(int v){return "";}
 public static void glGetShaderiv(int p,int mode,int[] arr,int off){arr[off]=1;}
 public static int glGetUniformLocation(int p,String name){int k=next++;emit("uniform",p,k,text(name));return k;}
 public static void glLinkProgram(int p){emit("link",p);}
 public static void glPolygonOffset(float a,float b){emit("offset",a,b);}
 public static void glShaderSource(int id,String source){emit("source",id,text(source));}
 public static void glUniform1f(int id,float a){emit("u1",id,a);}
 public static void glUniform3f(int id,float a,float b,float c){emit("u3",id,a,b,c);}
 public static void glUniform3fv(int id,int count,float[] v,int pos){emit("u3v",id,count,floats(v,pos,count*3));}
 public static void glUniformMatrix4fv(int id,int count,boolean trans,float[] v,int pos){emit("um4",id,count,trans?1:0,floats(v,pos,count*16));}
 public static void glUseProgram(int p){emit("use",p);}
 public static void glVertexAttribPointer(int id,int n,int typ,boolean norm,int stride,int offset){emit("point",id,n,typ,norm?1:0,stride,offset);}
 public static void glVertexAttribPointer(int id,int n,int typ,boolean norm,int stride,FloatBuffer data){
  emit("pointbuf",id,n,typ,norm?1:0,stride,floats(data,data.position(),data.limit()-data.position()));
 }
 public static void glViewport(int left,int bottom,int width,int h){emit("viewport",left,bottom,width,h);}
}

