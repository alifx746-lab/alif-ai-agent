package ai.nexora.assistant;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.widget.*;
import android.net.Uri;
import android.content.SharedPreferences;
import java.util.*;

public class MainActivity extends Activity {
 WebView web; SpeechRecognizer speech; TextToSpeech tts; static final int MIC=72; boolean wakeMode=false; Handler handler=new Handler();
 public void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout root=new LinearLayout(this); root.setOrientation(1);
  web=new WebView(this); root.addView(web,new LinearLayout.LayoutParams(-1,-1)); setContentView(root);
  WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
  web.addJavascriptInterface(new Bridge(),"Nexora"); web.setWebViewClient(new WebViewClient()); web.setWebChromeClient(new WebChromeClient());
  tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("bn","BD"));});
  showPermissionWelcome();
  String url=getString(getResources().getIdentifier("backend_url","string",getPackageName()));
  if(url.startsWith("https://"))web.loadUrl(url); else web.loadData("<h3>NEXORA AI</h3><p>Backend URL সেট করা হয়নি।</p>","text/html","UTF-8");
 }
 class Bridge {
  @JavascriptInterface public void listen(){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);else startListen();});}
  @JavascriptInterface public void speak(String text){runOnUiThread(()->{if(tts!=null)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"nexora");});}
  @JavascriptInterface public void openApp(String name){runOnUiThread(()->launchMatchingApp(name));}
  @JavascriptInterface public void deviceAction(String action){runOnUiThread(()->runDeviceAction(action));}
  @JavascriptInterface public void openUrl(String url){runOnUiThread(()->{try{Uri u=Uri.parse(url);if("https".equals(u.getScheme()))startActivitySafe(new Intent(Intent.ACTION_VIEW,u),"লিংক খোলা যায়নি");else toast("নিরাপত্তার জন্য শুধু HTTPS লিংক খোলা যাবে");}catch(Exception e){toast("লিংকটি সঠিক নয়");}});}
  @JavascriptInterface public void search(String q){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(q)));startActivitySafe(i,"ব্রাউজার পাওয়া যায়নি");});}
  @JavascriptInterface public void openNotificationAccess(){runOnUiThread(()->startActivitySafe(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),"Notification Access সেটিংস পাওয়া যায়নি"));}
  @JavascriptInterface public boolean hasNotificationAccess(){String enabled=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");return enabled!=null&&enabled.contains(getPackageName());}
  @JavascriptInterface public String readNotifications(){return getSharedPreferences("nexora_notifications",MODE_PRIVATE).getString("items","[]");}
  @JavascriptInterface public void sendWhatsApp(String message){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/?text="+Uri.encode(message)));i.setPackage("com.whatsapp");startActivitySafe(i,"WhatsApp পাওয়া যায়নি");}catch(Exception e){toast("WhatsApp খোলা যায়নি");}});}
  @JavascriptInterface public void setAlarm(int hour,int minute,String label){runOnUiThread(()->{Intent i=new Intent(AlarmClock.ACTION_SET_ALARM);i.putExtra(AlarmClock.EXTRA_HOUR,hour);i.putExtra(AlarmClock.EXTRA_MINUTES,minute);i.putExtra(AlarmClock.EXTRA_MESSAGE,label);i.putExtra(AlarmClock.EXTRA_SKIP_UI,false);startActivitySafe(i,"অ্যালার্ম অ্যাপ পাওয়া যায়নি");});}
  @JavascriptInterface public void startWakeMode(){runOnUiThread(()->{wakeMode=true;if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);toast("Microphone অনুমতি দিলে Wake Mode চালু করতে পারবে");return;}toast("Wake Mode চালু। অ্যাপ খোলা রাখো এবং 'NEXORA' বলে কমান্ড দাও।");startListen();});}
  @JavascriptInterface public void stopWakeMode(){runOnUiThread(()->{wakeMode=false;if(speech!=null){speech.cancel();speech.destroy();speech=null;}toast("Wake Mode বন্ধ হয়েছে");});}
 }

 void showPermissionWelcome(){
  SharedPreferences prefs=getSharedPreferences("nexora_setup",MODE_PRIVATE);
  if(prefs.getBoolean("welcome_shown",false))return;
  new AlertDialog.Builder(this)
   .setTitle("NEXORA AI — অনুমতি সেটআপ")
   .setMessage("ভয়েস কমান্ডের জন্য Microphone অনুমতি প্রয়োজন।\n\nঅন্যান্য সুবিধা ব্যবহার করার সময় প্রয়োজন হলে আলাদা অনুমতি চাইবে। Accessibility, Notification Access ও Screen Capture-এর মতো বিশেষ অনুমতি সবসময় আপনার নিজস্ব সম্মতিতে চালু হবে।")
   .setPositiveButton("মাইক্রোফোন চালু করুন",(d,w)->{prefs.edit().putBoolean("welcome_shown",true).apply();if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);})
   .setNegativeButton("এখন নয়",(d,w)->prefs.edit().putBoolean("welcome_shown",true).apply())
   .setCancelable(false).show();
 }

 void runDeviceAction(String action){
  Intent i=null;
  switch(action){
   case "wifi": i=new Intent(Settings.ACTION_WIFI_SETTINGS); break;
   case "bluetooth": i=new Intent(Settings.ACTION_BLUETOOTH_SETTINGS); break;
   case "location": i=new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS); break;
   case "display": i=new Intent(Settings.ACTION_DISPLAY_SETTINGS); break;
   case "sound": i=new Intent(Settings.ACTION_SOUND_SETTINGS); break;
   case "battery": i=new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS); break;
   case "apps": i=new Intent(Settings.ACTION_APPLICATION_SETTINGS); break;
   case "settings": i=new Intent(Settings.ACTION_SETTINGS); break;
   case "camera": i=new Intent("android.media.action.IMAGE_CAPTURE"); break;
   case "dialer": i=new Intent(Intent.ACTION_DIAL); break;
   case "sms": i=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:")); break;
   case "alarm": i=new Intent(AlarmClock.ACTION_SET_ALARM); i.putExtra(AlarmClock.EXTRA_SKIP_UI,false); break;
   case "calendar": i=new Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI); i.putExtra(CalendarContract.Events.TITLE,"NEXORA Reminder"); break;
   case "maps": i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q=Gazipur%2C%20Bangladesh")); break;
   case "share": i=new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT,"NEXORA AI থেকে শেয়ার করা হয়েছে"); i=Intent.createChooser(i,"কোথায় শেয়ার করবেন?"); break;
   default: if(action.startsWith("youtube:")){String q=action.substring(8).trim();i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/results?search_query="+Uri.encode(q)));} else if(action.startsWith("maps:")){String q=action.substring(5).trim();i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(q)));} else {toast("এই ফোনের কাজটি এখনো যোগ করা হয়নি");return;} break;
  }
  startActivitySafe(i,"এই কাজটি এই Android সংস্করণে সমর্থিত নয়");
 }
 void startActivitySafe(Intent i,String error){
  try{if(i.resolveActivity(getPackageManager())!=null)startActivity(i);else toast(error);}
  catch(Exception e){toast(error);}
 }
 String norm(String s){return s==null?"":s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","").trim();}
 void launchMatchingApp(String requested){
  String wanted=norm(requested);
  if(wanted.isEmpty()){toast("অ্যাপের নাম বুঝতে পারিনি");return;}
  Intent query=new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
  List<ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
  ResolveInfo exact=null; ArrayList<ResolveInfo> partial=new ArrayList<>();
  for(ResolveInfo info:apps){
   String label=norm(info.loadLabel(getPackageManager()).toString());
   if(label.equals(wanted)){exact=info;break;}
   if(!label.isEmpty()&&(label.contains(wanted)||wanted.contains(label)))partial.add(info);
  }
  if(exact!=null){launchInfo(exact);return;}
  if(partial.size()==1){launchInfo(partial.get(0));return;}
  if(partial.size()>1){
   String[] labels=new String[partial.size()]; for(int i=0;i<partial.size();i++)labels[i]=partial.get(i).loadLabel(getPackageManager()).toString();
   new AlertDialog.Builder(MainActivity.this).setTitle("কোন অ্যাপটি খুলব?").setItems(labels,(d,which)->launchInfo(partial.get(which))).setNegativeButton("বাতিল",null).show();
   return;
  }
  toast("‘"+requested+"’ নামে কোনো চালু করার অ্যাপ পাওয়া যায়নি।");
 }
 void launchInfo(ResolveInfo info){
  try{String pkg=info.activityInfo.packageName;Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
   if(launch==null){toast("এই অ্যাপটির Launch অপশন নেই");return;}
   launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(launch);
  }catch(Exception e){toast("অ্যাপটি খোলা যায়নি");}
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void startListen(){
  if(!SpeechRecognizer.isRecognitionAvailable(this)){toast("Speech Recognition পাওয়া যায়নি");return;}
  if(speech!=null)speech.destroy(); speech=SpeechRecognizer.createSpeechRecognizer(this);
  speech.setRecognitionListener(new RecognitionListener(){
   public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){}
   public void onError(int e){if(wakeMode){handler.postDelayed(()->{if(wakeMode)startListen();},900);}else toast("ভয়েস শনাক্ত হয়নি; আবার চেষ্টা করো");}
   public void onResults(Bundle b){ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty()){String heard=a.get(0);if(wakeMode){String lower=heard.toLowerCase(Locale.ROOT);int p=lower.indexOf("nexora");if(p<0)p=lower.indexOf("নেক্সোরা");if(p>=0){String command=heard.substring(p+(lower.startsWith("nexora",p)?6:7)).trim();if(command.isEmpty())tts.speak("বলুন, কী করতে পারি?",TextToSpeech.QUEUE_FLUSH,null,"wake");else web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(command)+")",null);}}else web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(heard)+")",null);}if(wakeMode)handler.postDelayed(()->{if(wakeMode)startListen();},1000);}
   public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
  });
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);speech.startListening(i);
 }
 public void onRequestPermissionsResult(int r,String[]p,int[]g){super.onRequestPermissionsResult(r,p,g);if(r==MIC&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startListen();else if(r==MIC){wakeMode=false;if(web!=null)web.evaluateJavascript("if(window.nexoraWakeModeDenied)window.nexoraWakeModeDenied()",null);toast("Microphone permission প্রয়োজন");}}
 public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
 protected void onDestroy(){wakeMode=false;handler.removeCallbacksAndMessages(null);if(speech!=null)speech.destroy();if(tts!=null)tts.shutdown();if(web!=null)web.destroy();super.onDestroy();}
}