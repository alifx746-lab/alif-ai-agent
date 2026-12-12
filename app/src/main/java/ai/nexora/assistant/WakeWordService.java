package ai.nexora.assistant;

import android.app.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import java.util.*;

public class WakeWordService extends Service {
 public static final String ACTION_WAKE="ai.nexora.assistant.WAKE_DETECTED";
 private SpeechRecognizer recognizer;
 private boolean active=true, waitingForCommand=false;
 private Handler handler=new Handler();
 @Override public void onCreate(){super.onCreate();startForeground(41,notification());startRecognition();}
 @Override public int onStartCommand(Intent intent,int flags,int startId){return START_STICKY;}
 private Notification notification(){
  String channel="nexora_wake";
  if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(channel,"NEXORA Wake-up",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}
  Intent stop=new Intent(this,WakeWordService.class);stop.setAction("STOP");
  PendingIntent pi=PendingIntent.getService(this,42,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,channel).setSmallIcon(R.drawable.ic_nexora_launcher).setContentTitle("NEXORA Wake-up চালু").setContentText("“Hey Nexora” বললে সহকারী জেগে উঠবে").setOngoing(true).addAction(0,"বন্ধ করুন",pi).build();
 }
 private void startRecognition(){
  if(!active)return;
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
       Intent out=new Intent(ACTION_WAKE);out.setPackage(getPackageName());out.putExtra("command",heard);sendBroadcast(out);
      } else if(lower.contains("hey nexora")||lower.contains("হেই নেক্সোরা")||lower.contains("হে নেক্সোরা")||lower.contains("নেক্সোরা")){
       waitingForCommand=true;
       Intent out=new Intent(ACTION_WAKE);out.setPackage(getPackageName());out.putExtra("wake",true);sendBroadcast(out);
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
 private void schedule(){if(active)handler.postDelayed(this::startRecognition,900);}
 @Override public int onStartCommand(Intent i,int f,int id){if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}return START_STICKY;}
 @Override public void onDestroy(){active=false;handler.removeCallbacksAndMessages(null);if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}}super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}