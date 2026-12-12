package ai.nexora.assistant;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.os.*;
import java.util.*;

public class NexoraAccessibilityService extends AccessibilityService {
 private static NexoraAccessibilityService instance;
 public void onServiceConnected(){instance=this;}
 public void onAccessibilityEvent(AccessibilityEvent e){}
 public void onInterrupt(){}
 public void onDestroy(){instance=null;super.onDestroy();}
 public static boolean isEnabled(){return instance!=null;}
 public static boolean clickText(String label){
  if(instance==null||label==null||label.trim().isEmpty())return false;
  AccessibilityNodeInfo root=instance.getRootInActiveWindow();if(root==null)return false;
  ArrayList<AccessibilityNodeInfo> nodes=new ArrayList<>(root.findAccessibilityNodeInfosByText(label));
  for(AccessibilityNodeInfo n:nodes){if(n.isVisibleToUser()&&n.isEnabled()&&(n.isClickable()||n.getParent()!=null)){AccessibilityNodeInfo target=n;while(target!=null&&!target.isClickable())target=target.getParent();if(target!=null)return target.performAction(AccessibilityNodeInfo.ACTION_CLICK);}}
  return false;
 }
}