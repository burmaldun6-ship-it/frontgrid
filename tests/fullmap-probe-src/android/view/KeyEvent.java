package android.view;
public class KeyEvent {
 public static final int KEYCODE_BACK=4, KEYCODE_DPAD_UP=19,KEYCODE_DPAD_DOWN=20,KEYCODE_DPAD_LEFT=21,KEYCODE_DPAD_RIGHT=22,
 KEYCODE_C=31,KEYCODE_J=38,KEYCODE_A=29,KEYCODE_B=30,KEYCODE_D=32,KEYCODE_E=33,KEYCODE_F=34,KEYCODE_G=35,KEYCODE_H=36,KEYCODE_M=41,KEYCODE_Q=45,KEYCODE_R=46,
 KEYCODE_S=47,KEYCODE_U=49,KEYCODE_W=51,KEYCODE_TAB=61,KEYCODE_SPACE=62,KEYCODE_ENTER=66,KEYCODE_ESCAPE=111;
 private final int repeat;
 public KeyEvent(int repeat){this.repeat=repeat;}
 public int getRepeatCount(){return repeat;}
 public long getEventTime(){return 100;}
}
