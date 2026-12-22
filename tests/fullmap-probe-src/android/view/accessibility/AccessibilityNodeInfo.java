package android.view.accessibility;
public final class AccessibilityNodeInfo {
 public static final class AccessibilityAction {
  public final int id;
  public final String label;
  public AccessibilityAction(int id,String label){this.id=id;this.label=label;}
 }
 public final java.util.List<AccessibilityAction> actions=new java.util.ArrayList<>();
 public void addAction(AccessibilityAction a){actions.add(a);}
}
