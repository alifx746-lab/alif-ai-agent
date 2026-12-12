package ai.nexora.assistant;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Build;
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
 WebView web; SpeechRecognizer speech; TextToSpeech tts; ValueCallback<Uri[]> filePathCallback; static final int MIC=72; static final int FILE_CHOOSER=73; boolean wakeMode=false; boolean wakeAwaitingCommand=false; boolean pendingListen=false; boolean voiceChatActive=false; Handler handler=new Handler();
 public void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout root=new LinearLayout(this); root.setOrientation(1);
  web=new WebView(this); root.addView(web,new LinearLayout.LayoutParams(-1,-1)); setContentView(root);
  WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
  web.addJavascriptInterface(new Bridge(),"Nexora"); web.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView view,String url){super.onPageFinished(view,url);String pending=getSharedPreferences("nexora_overlay",MODE_PRIVATE).getString("pending_command","");if(!pending.isEmpty()){getSharedPreferences("nexora_overlay",MODE_PRIVATE).edit().remove("pending_command").apply();view.evaluateJavascript("if(window.nexoraVoiceResult)window.nexoraVoiceResult("+org.json.JSONObject.quote(pending)+")",null);}}}); web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onJsConfirm(WebView view,String url,String message,JsResult result){
    new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("হ্যাঁ",(d,w)->result.confirm()).setNegativeButton("বাতিল",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;
   }
   @Override public boolean onJsPrompt(WebView view,String url,String message,String defaultValue,JsPromptResult result){
    EditText input=new EditText(MainActivity.this);input.setSingleLine(true);input.setText(defaultValue==null?"":defaultValue);
    new AlertDialog.Builder(MainActivity.this).setTitle(message).setView(input).setPositiveButton("ঠিক আছে",(d,w)->result.confirm(input.getText().toString())).setNegativeButton("বাতিল",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;
   }
   @Override public boolean onJsAlert(WebView view,String url,String message,JsResult result){
    new AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("ঠিক আছে",(d,w)->result.confirm()).setOnCancelListener(d->result.confirm()).show();return true;
   }
   @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
    if(filePathCallback!=null)filePathCallback.onReceiveValue(null);filePathCallback=callback;
    try{startActivityForResult(params.createIntent(),FILE_CHOOSER);return true;}catch(Exception e){filePathCallback=null;callback.onReceiveValue(null);toast("ফাইল বাছাই করা যায়নি");return false;}
   }
  });
  tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS){int result=tts.setLanguage(Locale.forLanguageTag("bn-BD"));if(result==TextToSpeech.LANG_MISSING_DATA||result==TextToSpeech.LANG_NOT_SUPPORTED)tts.setLanguage(Locale.forLanguageTag("bn-IN"));tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener(){public void onStart(String id){} public void onError(String id){} public void onDone(String id){if(voiceChatActive)handler.postDelayed(()->{if(voiceChatActive)startListen();},400);}});}});
  showPermissionWelcome();
  String url=getString(getResources().getIdentifier("backend_url","string",getPackageName()));
  if(url.startsWith("https://"))web.loadUrl(url); else web.loadData("<h3>NEXORA AI</h3><p>Backend URL সেট করা হয়নি।</p>","text/html","UTF-8");
 }
 class Bridge {
  @JavascriptInterface public void listen(){runOnUiThread(()->{pauseWakeServiceForManualListen();pendingListen=true;if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);else{pendingListen=false;startListen();}});}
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
  @JavascriptInterface public void startWakeMode(){runOnUiThread(()->{getSharedPreferences("nexora_setup",MODE_PRIVATE).edit().putBoolean("wake_requested",true).putBoolean("bubble_requested",true).apply();ensureWakeSetup();});}
  @JavascriptInterface public void stopWakeMode(){runOnUiThread(()->{getSharedPreferences("nexora_setup",MODE_PRIVATE).edit().putBoolean("wake_requested",false).apply();stopService(new Intent(MainActivity.this,WakeWordService.class));toast("Hey Nexora বন্ধ হয়েছে");});}
  @JavascriptInterface public void enableFloating(){runOnUiThread(()->{getSharedPreferences("nexora_setup",MODE_PRIVATE).edit().putBoolean("bubble_requested",true).apply();if(Settings.canDrawOverlays(MainActivity.this))startService(new Intent(MainActivity.this,FloatingBubbleService.class).setAction("SHOW"));else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));});}
  @JavascriptInterface public void disableFloating(){runOnUiThread(()->{getSharedPreferences("nexora_setup",MODE_PRIVATE).edit().putBoolean("bubble_requested",false).apply();stopService(new Intent(MainActivity.this,FloatingBubbleService.class));});}
  @JavascriptInterface public void openAccessibilitySettings(){runOnUiThread(()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));}
  @JavascriptInterface public boolean clickOnScreen(String label){return NexoraAccessibilityService.clickText(label);}
  @JavascriptInterface public void setVoiceChat(boolean enabled){runOnUiThread(()->{voiceChatActive=enabled;if(enabled){try{startService(new Intent(MainActivity.this,WakeWordService.class).setAction("PAUSE"));}catch(Exception ignored){}}else{if(speech!=null){try{speech.cancel();speech.destroy();}catch(Exception ignored){}speech=null;}SharedPreferences p=getSharedPreferences("nexora_setup",MODE_PRIVATE);if(p.getBoolean("wake_requested",false)){try{Intent i=new Intent(MainActivity.this,WakeWordService.class).setAction("RESUME");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(Exception ignored){}}}});}
 }

 void pauseWakeServiceForManualListen(){SharedPreferences p=getSharedPreferences("nexora_setup",MODE_PRIVATE);if(p.getBoolean("wake_requested",false))try{startService(new Intent(this,WakeWordService.class).setAction("PAUSE"));}catch(Exception ignored){}}
 void resumeWakeServiceIfNeeded(){if(voiceChatActive)return;SharedPreferences p=getSharedPreferences("nexora_setup",MODE_PRIVATE);if(p.getBoolean("wake_requested",false)&&Settings.canDrawOverlays(this)&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)try{Intent i=new Intent(this,WakeWordService.class).setAction("RESUME");if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(Exception ignored){}}
 void handlePendingCommand(){if(web==null)return;String pending=getSharedPreferences("nexora_overlay",MODE_PRIVATE).getString("pending_command","");if(!pending.isEmpty()){getSharedPreferences("nexora_overlay",MODE_PRIVATE).edit().remove("pending_command").apply();web.evaluateJavascript("if(window.nexoraVoiceResult)window.nexoraVoiceResult("+org.json.JSONObject.quote(pending)+")",null);}}
 void ensureWakeSetup(){
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},74);return;}
  if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}
  startFloating();
  try{Intent service=new Intent(this,WakeWordService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);toast("Hey Nexora চালু হয়েছে।");}catch(Exception e){toast("Wake-up চালু হয়নি। আবার চেষ্টা করো।");}
  promptAccessibilitySetup();
 }
 boolean isNexoraAccessibilityEnabled(){String enabled=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);return enabled!=null&&enabled.toLowerCase(Locale.ROOT).contains((getPackageName()+"/"+NexoraAccessibilityService.class.getName()).toLowerCase(Locale.ROOT));}
 void promptAccessibilitySetup(){SharedPreferences p=getSharedPreferences("nexora_setup",MODE_PRIVATE);if(isNexoraAccessibilityEnabled()||p.getBoolean("accessibility_prompt_shown",false))return;p.edit().putBoolean("accessibility_prompt_shown",true).apply();new AlertDialog.Builder(this).setTitle("Screen Control চালু করবেন?").setMessage("স্ক্রিনের বাটনে চাপ দিতে NEXORA Accessibility অনুমতি প্রয়োজন। Android Settings-এ গিয়ে Downloaded Apps থেকে NEXORA Screen Actions চালু করুন।").setPositiveButton("Settings খুলুন",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("এখন নয়",null).show();}
 void startFloating(){if(Settings.canDrawOverlays(this))try{startService(new Intent(this,FloatingBubbleService.class));}catch(Exception e){toast("Floating Logo চালু হয়নি");}}
 @Override protected void onResume(){super.onResume();if(web!=null)web.postDelayed(()->handlePendingCommand(),500);SharedPreferences p=getSharedPreferences("nexora_setup",MODE_PRIVATE);if(p.getBoolean("bubble_requested",false)&&Settings.canDrawOverlays(this))startFloating();if(p.getBoolean("wake_requested",false)&&Settings.canDrawOverlays(this)&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED&&(Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)){try{Intent i=new Intent(this,WakeWordService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(Exception ignored){}if(web!=null)web.postDelayed(()->promptAccessibilitySetup(),700);}}
 void showPermissionWelcome(){
  SharedPreferences prefs=getSharedPreferences("nexora_setup",MODE_PRIVATE);
  if(prefs.getBoolean("welcome_shown",false))return;
  new AlertDialog.Builder(this)
   .setTitle("NEXORA AI — প্রাথমিক অনুমতি")
   .setMessage("Hey Nexora Wake-up ও ভাসমান লোগোর জন্য Microphone, Notification এবং Display over other apps অনুমতি লাগবে। Screen Control-এর জন্য Accessibility আলাদা করে আপনার সম্মতিতে চালু হবে।")
   .setPositiveButton("অনুমতি সেটআপ শুরু",(d,w)->{prefs.edit().putBoolean("welcome_shown",true).putBoolean("wake_requested",true).putBoolean("bubble_requested",true).apply();ensureWakeSetup();})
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
  String directPackage=null;
  if(wanted.equals("youtube")||wanted.equals("ইউটিউব")||wanted.equals("ইউটিউবটা")||wanted.equals("ইউটিউবঅ্যাপ"))directPackage="com.google.android.youtube";
  else if(wanted.equals("facebook")||wanted.equals("ফেসবুক")||wanted.equals("ফেইসবুক"))directPackage="com.facebook.katana";
  else if(wanted.equals("whatsapp")||wanted.equals("হোয়াটসঅ্যাপ")||wanted.equals("হোয়াটসঅ্যাপ"))directPackage="com.whatsapp";
  else if(wanted.equals("instagram")||wanted.equals("ইনস্টাগ্রাম")||wanted.equals("ইন্সটাগ্রাম"))directPackage="com.instagram.android";
  else if(wanted.equals("telegram")||wanted.equals("টেলিগ্রাম"))directPackage="org.telegram.messenger";
  else if(wanted.equals("tiktok")||wanted.equals("টিকটক")||wanted.equals("টিকটক"))directPackage="com.zhiliaoapp.musically";
  else if(wanted.equals("gmail")||wanted.equals("জিমেইল")||wanted.equals("জিমেল"))directPackage="com.google.android.gm";
  else if(wanted.equals("chrome")||wanted.equals("ক্রোম")||wanted.equals("গুগলক্রোম"))directPackage="com.android.chrome";
  if(directPackage!=null){
   Intent direct=getPackageManager().getLaunchIntentForPackage(directPackage);
   if(direct!=null){direct.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(direct);}catch(Exception e){toast("অ্যাপটি খোলা যায়নি");}return;}
   if(wanted.equals("youtube")){toast("এই ফোনে YouTube অ্যাপ ইনস্টল বা চালু নেই।");return;}
  }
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
 void voiceStatus(String message){if(web!=null)web.post(()->web.evaluateJavascript("if(window.nexoraVoiceStatus)window.nexoraVoiceStatus("+org.json.JSONObject.quote(message)+")",null));}
 void voiceError(String message){if(web!=null)web.post(()->web.evaluateJavascript("if(window.nexoraVoiceError)window.nexoraVoiceError("+org.json.JSONObject.quote(message)+")",null));}
 String speechError(int code){
  switch(code){
   case SpeechRecognizer.ERROR_AUDIO:return "মাইক্রোফোনে সমস্যা হয়েছে। আবার চেষ্টা করো।";
   case SpeechRecognizer.ERROR_CLIENT:return "ভয়েস সার্ভিস থেমে গেছে। মাইক্রোফোন বাটনে আবার চাপো।";
   case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:return "Microphone অনুমতি দেওয়া নেই। Android Settings থেকে অনুমতি দাও।";
   case SpeechRecognizer.ERROR_NETWORK:case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:return "ইন্টারনেট সংযোগ পরীক্ষা করে আবার বলো।";
   case SpeechRecognizer.ERROR_NO_MATCH:case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:return "কথা বোঝা যায়নি। একটু স্পষ্ট করে আবার বলো।";
   case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:return "বাংলা Speech Recognition এই ফোনে সমর্থিত নয়। Google Speech Services আপডেট করো।";
   case SpeechRecognizer.ERROR_SERVER:return "Google Speech সার্ভার সাড়া দেয়নি। পরে আবার চেষ্টা করো।";
   default:return "ভয়েস শনাক্ত করা যায়নি। আবার চেষ্টা করো।";
  }
 }
 void startListen(){
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){pendingListen=true;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
  if(!SpeechRecognizer.isRecognitionAvailable(this)){voiceError("এই ফোনে Speech Recognition পাওয়া যাচ্ছে না। Google Speech Services ইনস্টল/আপডেট করো।");return;}
  try{
   if(speech==null){
    speech=SpeechRecognizer.createSpeechRecognizer(this);
    speech.setRecognitionListener(new RecognitionListener(){
     public void onReadyForSpeech(Bundle b){voiceStatus(wakeMode?"Wake Mode শুনছে… 'NEXORA' বলো":"শুনছি… এখন বাংলায় বলো");}
     public void onBeginningOfSpeech(){voiceStatus("কথা শুনছি…");}
     public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){}
     public void onEndOfSpeech(){voiceStatus("কথা বিশ্লেষণ করছি…");}
     public void onError(int e){
      if(speech!=null){try{speech.destroy();}catch(Exception ignored){}speech=null;}
      if(wakeMode){voiceStatus("Wake Mode আবার শুনছে…");handler.postDelayed(()->{if(wakeMode)startListen();},1200);}
      else{voiceError(speechError(e));resumeWakeServiceIfNeeded();}
     }
     public void onResults(Bundle b){
      ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      if(a!=null&&!a.isEmpty()){
       String heard=a.get(0);
       if(wakeMode){
        if(wakeAwaitingCommand){wakeAwaitingCommand=false;if(web!=null)web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(heard)+")",null);}
        else{
         String lower=heard.toLowerCase(Locale.ROOT);int p=lower.indexOf("nexora");boolean english=p>=0;
         if(p<0)p=heard.indexOf("নেক্সোরা");
         if(p>=0){String command=heard.substring(p+(english?6:"নেক্সোরা".length())).trim();if(command.isEmpty()){wakeAwaitingCommand=true;if(tts!=null)tts.speak("বলুন, কী করতে পারি?",TextToSpeech.QUEUE_FLUSH,null,"wake");}else if(web!=null)web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(command)+")",null);}
        }
       }else if(web!=null)web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(heard)+")",null);
       if(!voiceChatActive)resumeWakeServiceIfNeeded();
      }else if(!wakeMode){voiceError("কথা বোঝা যায়নি। আবার চেষ্টা করো।");resumeWakeServiceIfNeeded();}
      if(wakeMode)handler.postDelayed(()->{if(wakeMode)startListen();},800);
     }
     public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
    });
   }
   Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"bn-BD");
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
   i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,false);
   i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
   speech.startListening(i);
  }catch(Exception e){if(speech!=null){try{speech.destroy();}catch(Exception ignored){}speech=null;}voiceError("ভয়েস চালু হয়নি। Google Speech Services ও Microphone permission পরীক্ষা করো।");}
 }
 public void onRequestPermissionsResult(int r,String[]p,int[]g){super.onRequestPermissionsResult(r,p,g);if(r==74){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)ensureWakeSetup();else toast("Notification অনুমতি ছাড়া Wake-up চালু নাও হতে পারে।");}if(r==MIC){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED){if(getSharedPreferences("nexora_setup",MODE_PRIVATE).getBoolean("wake_requested",false)){ensureWakeSetup();}if(pendingListen){pendingListen=false;startListen();}else voiceStatus("Microphone অনুমতি চালু হয়েছে। এখন মাইক্রোফোন চাপো।");}else{pendingListen=false;wakeMode=false;if(web!=null)web.evaluateJavascript("if(window.nexoraWakeModeDenied)window.nexoraWakeModeDenied()",null);voiceError("Microphone permission প্রয়োজন। Android Settings থেকে অনুমতি দাও।");}}}
 protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);if(requestCode==FILE_CHOOSER){if(filePathCallback==null)return;Uri[] results=WebChromeClient.FileChooserParams.parseResult(resultCode,data);filePathCallback.onReceiveValue(results);filePathCallback=null;}}
 public void onBackPressed(){if(wakeMode){wakeMode=false;handler.removeCallbacksAndMessages(null);if(speech!=null){speech.destroy();speech=null;}voiceStatus("Wake Mode বন্ধ হয়েছে");}if(web.canGoBack())web.goBack();else super.onBackPressed();}
 protected void onDestroy(){wakeMode=false;pendingListen=false;handler.removeCallbacksAndMessages(null);if(speech!=null){speech.destroy();speech=null;}if(tts!=null)tts.shutdown();if(web!=null)web.destroy();super.onDestroy();}
}