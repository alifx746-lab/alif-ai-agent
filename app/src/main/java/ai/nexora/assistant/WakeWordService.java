package ai.nexora.assistant;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;

public class WakeWordService extends Service {
 public static final String ACTION_WAKE="ai.nexora.assistant.WAKE_DETECTED";
 private SpeechRecognizer recognizer;
 private boolean active=true, waitingForCommand=false, paused=false;
 private Runnable commandTimeout;
 private Handler handler=new Handler();
 @Override public void onCreate(){super.onCreate();startForeground(41,notification());startRecognition();}
 private Notification notification(){
  String channel="nexora_wake";
  if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"NEXORA Wake-up",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}
  Intent stop=new Intent(this,WakeWordService.class);stop.setAction("STOP");
  PendingIntent pi=PendingIntent.getService(this,42,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this);
  return builder.setSmallIcon(R.drawable.ic_nexora_launcher).setContentTitle("NEXORA Wake-up চালু").setContentText("“Hey Nexora” বললে সহকারী জেগে উঠবে").setOngoing(true).addAction(0,"বন্ধ করুন",pi).build();
 }
 private void startRecognition(){
  if(!active||paused)return;
  try{
   if(!SpeechRecognizer.isRecognitionAvailable(this)){stopSelf();return;}
   if(recognizer!=null){try{recognizer.destroy();}catch(Exception ignored){}}
   recognizer=SpeechRecognizer.createSpeechRecognizer(this);
   recognizer.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){}
    public void onBeginningOfSpeech(){}
    public void onRmsChanged(float v){}
    public void onBufferReceived(byte[] b){}
    public void onEndOfSpeech(){}
    public void onError(int e){schedule();}
    public void onResults(Bundle b){
     ArrayList<String> list=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
     if(list!=null&&!list.isEmpty()){
      String heard=list.get(0), lower=heard.toLowerCase(Locale.ROOT);
      if(waitingForCommand){
       waitingForCommand=false;
       if(commandTimeout!=null)handler.removeCallbacks(commandTimeout);
       Intent out=new Intent(ACTION_WAKE);out.setPackage(getPackageName());out.putExtra("command",heard);sendBroadcast(out);
      } else {
       int wakeAt=lower.indexOf("hey nexora");
       int wakeLength="hey nexora".length();
       if(wakeAt<0){wakeAt=lower.indexOf("হেই নেক্সোরা");wakeLength="হেই নেক্সোরা".length();}
       if(wakeAt<0){wakeAt=lower.indexOf("হে নেক্সোরা");wakeLength="হে নেক্সোরা".length();}
       if(wakeAt<0){wakeAt=lower.indexOf("নেক্সোরা");wakeLength="নেক্সোরা".length();}
       if(wakeAt>=0){
        Intent wake=new Intent(ACTION_WAKE);wake.setPackage(getPackageName());wake.putExtra("wake",true);sendBroadcast(wake);
        String command=heard.substring(Math.min(heard.length(),wakeAt+wakeLength)).replaceFirst("^[\\s,，।:：-]+","");
        if(!command.trim().isEmpty()){
         Intent out=new Intent(ACTION_WAKE);out.setPackage(getPackageName());out.putExtra("command",command.trim());sendBroadcast(out);
        }else{
         waitingForCommand=true;
         commandTimeout=()->{waitingForCommand=false;};handler.postDelayed(commandTimeout,10000);
        }
       }
      }
     }
     schedule();
    }
    public void onPartialResults(Bundle b){}
    public void onEvent(int e,Bundle b){}
   });
   Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"bn-BD");
   i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
   i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,2);
   recognizer.startListening(i);
  }catch(Exception e){schedule();}
 }
 private void schedule(){if(active&&!paused)handler.postDelayed(this::startRecognition,900);}
 @Override public int onStartCommand(Intent i,int f,int id){if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(i!=null&&"PAUSE".equals(i.getAction())){paused=true;waitingForCommand=false;if(commandTimeout!=null)handler.removeCallbacks(commandTimeout);if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}recognizer=null;}handler.removeCallbacksAndMessages(null);return START_STICKY;}
  if(i!=null&&"RESUME".equals(i.getAction())){paused=false;handler.postDelayed(this::startRecognition,500);return START_STICKY;}
  return START_STICKY;}
 @Override public void onDestroy(){active=false;paused=true;handler.removeCallbacksAndMessages(null);if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}}super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}