package ai.nexora.assistant;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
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
  AccessibilityNodeInfo root=instance.getRootInActiveWindow();
  if(root==null)return false;
  String wanted=norm(label);
  if(wanted.isEmpty())return false;
  boolean clicked=clickMatching(root,wanted,true,new int[]{0});
  if(!clicked)clicked=clickMatching(root,wanted,false,new int[]{0});
  return clicked;
 }
 private static String norm(CharSequence value){
  return value==null?"":value.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
 }
 private static boolean clickMatching(AccessibilityNodeInfo node,String wanted,boolean exact,int[] visited){
  if(node==null||visited[0]++>600)return false;
  if(node.isVisibleToUser()&&node.isEnabled()){
   String text=norm(node.getText());
   String desc=norm(node.getContentDescription());
   boolean match=exact?(wanted.equals(text)||wanted.equals(desc)):
     ((!text.isEmpty()&&text.contains(wanted))||(!desc.isEmpty()&&desc.contains(wanted)));
   if(match){
    AccessibilityNodeInfo target=node;
    while(target!=null){
     if(target.isVisibleToUser()&&target.isEnabled()&&target.isClickable()&&target.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
     target=target.getParent();
    }
   }
  }
  for(int i=0;i<node.getChildCount();i++){
   AccessibilityNodeInfo child=node.getChild(i);
   if(clickMatching(child,wanted,exact,visited))return true;
  }
  return false;
 }
}