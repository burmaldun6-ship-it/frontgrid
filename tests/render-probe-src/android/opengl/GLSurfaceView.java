package android.opengl;
import javax.microedition.khronos.opengles.GL10; import javax.microedition.khronos.egl.EGLConfig;
public final class GLSurfaceView {public interface Renderer{void onSurfaceCreated(GL10 a,EGLConfig b);void onSurfaceChanged(GL10 a,int b,int c);void onDrawFrame(GL10 a);}}