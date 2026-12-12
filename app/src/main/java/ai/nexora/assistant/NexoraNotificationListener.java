package ai.nexora.assistant;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;

public class NexoraNotificationListener extends NotificationListenerService {
 @Override public void onNotificationPosted(StatusBarNotification sbn) {
  if(sbn==null || getPackageName().equals(sbn.getPackageName())) return;
  try {
   Bundle extras=sbn.getNotification().extras;
   if(extras==null) return;
   String title=String.valueOf(extras.getCharSequence(Notification.EXTRA_TITLE,""));
   CharSequence body=extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
   if(body==null) body=extras.getCharSequence(Notification.EXTRA_TEXT);
   String message=body==null?"":body.toString();
   if(message.trim().isEmpty() && title.trim().isEmpty()) return;
   message=message.replaceAll("(?i)\\b(?:otp|verification|security)\\s*(?:code)?\\s*[:：-]?\\s*\\d{4,8}\\b","[গোপন কোড লুকানো হয়েছে]");
   message=message.replaceAll("\\b\\d{4,8}\\b","[সংখ্যার কোড লুকানো হয়েছে]");
   JSONObject item=new JSONObject();
   item.put("title",title.substring(0,Math.min(160,title.length())));
   item.put("text",message.substring(0,Math.min(500,message.length())));
   item.put("package",sbn.getPackageName());
   item.put("time",sbn.getPostTime());
   android.content.SharedPreferences prefs=getSharedPreferences("nexora_notifications",MODE_PRIVATE);
   JSONArray old=new JSONArray(prefs.getString("items","[]"));
   JSONArray next=new JSONArray();
   next.put(item);
   for(int i=0;i<old.length() && next.length()<10;i++) next.put(old.getJSONObject(i));
   prefs.edit().putString("items",next.toString()).apply();
  } catch(Exception ignored) { }
 }
 @Override public void onNotificationRemoved(StatusBarNotification sbn) { }
}
