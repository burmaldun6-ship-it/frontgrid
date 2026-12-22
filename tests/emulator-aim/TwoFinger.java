import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;
public class TwoFinger {
 static Object manager; static Method inject; static long start;
 static MotionEvent.PointerProperties pp(int id) {
  MotionEvent.PointerProperties p=new MotionEvent.PointerProperties(); p.id=id; p.toolType=MotionEvent.TOOL_TYPE_FINGER;return p;
 }
 static MotionEvent.PointerCoords cp(float x,float y) {
  MotionEvent.PointerCoords p=new MotionEvent.PointerCoords(); p.x=x;p.y=y;p.pressure=1;p.size=.1f;return p;
 }
 static void send(int action, MotionEvent.PointerCoords... c) throws Exception {
  MotionEvent.PointerProperties[] a=new MotionEvent.PointerProperties[c.length];
  for(int i=0;i<c.length;i++)a[i]=pp(i);
  MotionEvent e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,c.length,a,c,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
  boolean ok=(Boolean)inject.invoke(manager,e,2);e.recycle();if(!ok)throw new IllegalStateException("motion rejected: "+action);
 }
 public static void main(String[] args) throws Exception {
  Class<?> c=Class.forName("android.hardware.input.InputManager");manager=c.getMethod("getInstance").invoke(null);inject=c.getMethod("injectInputEvent",InputEvent.class,int.class);
  float jx=Float.parseFloat(args[0]), jy=Float.parseFloat(args[1]), travel=Float.parseFloat(args[2]);
  MotionEvent.PointerCoords a=cp(jx,jy),m=cp(jx+travel,jy),f=cp(Float.parseFloat(args[3]),Float.parseFloat(args[4]));
  start=SystemClock.uptimeMillis();
  send(MotionEvent.ACTION_DOWN,a);SystemClock.sleep(120);send(MotionEvent.ACTION_MOVE,m);System.out.println("MOVING");
  SystemClock.sleep(2050);
  send(MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),m,f);System.out.println("FIRE_WITH_MOVEMENT");
  SystemClock.sleep(110);
  send(MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),m,f);
  SystemClock.sleep(850);send(MotionEvent.ACTION_UP,m);System.out.println("STOPPED");
 }
}
