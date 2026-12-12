package ai.nexora.assistant;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public class FloatingBubbleService extends Service {
 private WindowManager wm; private View bubble; private BroadcastReceiver wakeReceiver;
 @Override public void onCreate(){super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);showBubble();
  wakeReceiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(bubble!=null){bubble.setVisibility(View.VISIBLE);bubble.setAlpha(1f);bubble.setContentDescription("NEXORA জেগে উঠেছে");}String cmd=i.getStringExtra("command");if(cmd!=null&&!cmd.isEmpty())getSharedPreferences("nexora_overlay",MODE_PRIVATE).edit().putString("pending_command",cmd).apply();}};
  if(Build.VERSION.SDK_INT>=33)registerReceiver(wakeReceiver,new IntentFilter(WakeWordService.ACTION_WAKE),RECEIVER_NOT_EXPORTED);else registerReceiver(wakeReceiver,new IntentFilter(WakeWordService.ACTION_WAKE));
 }
 private void showBubble(){
  if(!Settings.canDrawOverlays(this)){stopSelf();return;}
  ImageView v=new ImageView(this);v.setImageResource(R.drawable.ic_nexora_launcher);v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setPadding(7,7,7,7);v.setElevation(12);v.setVisibility(View.INVISIBLE);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff42c8ff,0xff6557ed});bg.setShape(GradientDrawable.OVAL);bg.setStroke(3,0xffd8f7ff);v.setBackground(bg);
  int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(58,58,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.END;p.x=18;p.y=260;
  v.setOnClickListener(view->{Intent open=new Intent(this,MainActivity.class);open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);startActivity(open);});
  v.setOnTouchListener(new View.OnTouchListener(){int sx,sy;float tx,ty;public boolean onTouch(View view,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=p.x;sy=p.y;tx=e.getRawX();ty=e.getRawY();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){p.x=Math.max(0,sx+(int)(tx-e.getRawX()));p.y=Math.max(0,sy+(int)(e.getRawY()-ty));wm.updateViewLayout(v,p);return true;}if(e.getAction()==MotionEvent.ACTION_UP){if(Math.abs(e.getRawX()-tx)<12&&Math.abs(e.getRawY()-ty)<12)view.performClick();return true;}return false;}});
  bubble=v;wm.addView(v,p);
 }
 @Override public int onStartCommand(Intent intent,int flags,int startId){if(intent!=null&&"SHOW".equals(intent.getAction())&&bubble!=null)bubble.setVisibility(View.VISIBLE);return START_STICKY;}
 @Override public void onDestroy(){if(wakeReceiver!=null){try{unregisterReceiver(wakeReceiver);}catch(Exception ignored){}}if(bubble!=null){try{wm.removeView(bubble);}catch(Exception ignored){}}super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}