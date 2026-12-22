package android.view;
public final class MotionEvent {
 public static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3,ACTION_OUTSIDE=4,ACTION_POINTER_DOWN=5,ACTION_POINTER_UP=6;
 private final int action,index;private final float[] pointers;
 public MotionEvent(int action,int index,float... pointers){this.action=action;this.index=index;this.pointers=pointers;}
 public int getActionMasked(){return action;}
 public int getActionIndex(){return index;}
 public int getPointerId(int p){return (int)pointers[p*3];}
 public int getPointerCount(){return pointers.length/3;}
 public int findPointerIndex(int id){for(int i=0;i<getPointerCount();i++)if(getPointerId(i)==id)return i;return -1;}
 public float getX(int p){return pointers[p*3+1];}
 public float getY(int p){return pointers[p*3+2];}
 public long getEventTime(){return 100;}
}
