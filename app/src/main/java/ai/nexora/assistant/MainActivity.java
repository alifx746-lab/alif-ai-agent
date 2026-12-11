package ai.nexora.assistant;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.widget.*;
import android.net.Uri;
import java.util.*;

public class MainActivity extends Activity {
 WebView web; SpeechRecognizer speech; TextToSpeech tts; static final int MIC=72;
 public void onCreate(Bundle b){
  super.onCreate(b);
  LinearLayout root=new LinearLayout(this); root.setOrientation(1);
  web=new WebView(this); root.addView(web,new LinearLayout.LayoutParams(-1,-1)); setContentView(root);
  WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
  web.addJavascriptInterface(new Bridge(),"Nexora"); web.setWebViewClient(new WebViewClient()); web.setWebChromeClient(new WebChromeClient());
  tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("bn","BD"));});
  String url=getString(getResources().getIdentifier("backend_url","string",getPackageName()));
  if(url.startsWith("https://"))web.loadUrl(url); else web.loadData("<h3>NEXORA AI</h3><p>Backend URL সেট করা হয়নি।</p>","text/html","UTF-8");
 }
 class Bridge {
  @JavascriptInterface public void listen(){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);else startListen();});}
  @JavascriptInterface public void speak(String text){runOnUiThread(()->{if(tts!=null)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"nexora");});}
  @JavascriptInterface public void openApp(String name){runOnUiThread(()->launchMatchingApp(name));}
  @JavascriptInterface public void deviceAction(String action){runOnUiThread(()->runDeviceAction(action));}
  @JavascriptInterface public void search(String q){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(q)));startActivitySafe(i,"ব্রাউজার পাওয়া যায়নি");});}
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
   default: toast("এই ফোনের কাজটি এখনো যোগ করা হয়নি"); return;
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
   public void onError(int e){toast("ভয়েস শনাক্ত হয়নি; আবার চেষ্টা করো");}
   public void onResults(Bundle b){ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty())web.evaluateJavascript("window.nexoraVoiceResult("+org.json.JSONObject.quote(a.get(0))+")",null);}
   public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
  });
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);speech.startListening(i);
 }
 public void onRequestPermissionsResult(int r,String[]p,int[]g){super.onRequestPermissionsResult(r,p,g);if(r==MIC&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startListen();else if(r==MIC)toast("Microphone permission প্রয়োজন");}
 public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
 protected void onDestroy(){if(speech!=null)speech.destroy();if(tts!=null)tts.shutdown();if(web!=null)web.destroy();super.onDestroy();}
}