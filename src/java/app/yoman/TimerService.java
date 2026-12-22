package app.yoman;
import android.app.*;import android.content.*;import android.content.pm.ServiceInfo;import android.os.*;import org.json.JSONObject;
/** Keeps the timer alive with the app closed or the screen locked: notification, exact alarm, sounds, bubble. */
public final class TimerService extends Service{
 private final Handler h=new Handler(Looper.getMainLooper());private final Runnable due=this::due;private Engine e;private PowerManager.WakeLock wl;private Bubble bubble;private boolean soundHold;static TimerService live;
 static void send(Context c,String act){c.startForegroundService(new Intent(c,TimerService.class).setAction(act));}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onCreate(){live=this;e=Engine.get(this);wl=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"yoman:timer");wl.setReferenceCounted(false);bubble=new Bubble(this);
  NotificationChannel c=new NotificationChannel("timer","טיימר אימון",NotificationManager.IMPORTANCE_DEFAULT);c.setSound(null,null);c.enableVibration(false);c.setShowBadge(false);c.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);getSystemService(NotificationManager.class).createNotificationChannel(c);}
 @Override public int onStartCommand(Intent i,int f,int id){String a=i==null||i.getAction()==null?"sync":i.getAction();
  startForeground(1,note(),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
  switch(a){case"done":e.done();buzz();changed();break;case"skip":e.skip();buzz();changed();break;case"plus":e.plus();break;case"pause":e.pause();buzz();break;case"snd1":preview(Engine.OVER);break;case"snd2":preview(Engine.GO);break;case"log":e.logPending();buzz();changed();break;case"stop":e.stop();changed();break;case"test":test();break;default:}
  due();return START_STICKY;}
 private void preview(int k){soundHold=true;Tone.play(this,k,h);h.postDelayed(()->{soundHold=false;due();},2600);}
 private void test(){soundHold=true;Tone.play(this,Engine.OVER,h);wl.acquire(15000);h.postDelayed(()->{Tone.play(this,Engine.GO,h);h.postDelayed(()->{soundHold=false;due();},2600);},10000);}
 private void buzz(){getSystemService(VibratorManager.class).getDefaultVibrator().vibrate(VibrationEffect.createOneShot(40,200),VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));}
 private void changed(){MainActivity.changed();}
 private void due(){int s=e.tick();if(s!=Engine.NONE){Tone.play(this,s,h);soundHold=true;h.postDelayed(()->{soundHold=false;if(!e.active())due();},2600);changed();}refresh();}
 void refresh(){h.removeCallbacks(due);AlarmManager am=getSystemService(AlarmManager.class);PendingIntent al=pi("alarm");am.cancel(al);
  if(!e.active()){bubble.hide();if(!soundHold){if(wl.isHeld())wl.release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}return;}
  if(e.timed()){long left=Math.max(0,e.end-System.currentTimeMillis());wl.acquire(left+8000);h.postDelayed(due,left);am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,e.end,al);}
  else if(!soundHold&&wl.isHeld())wl.release();
  getSystemService(NotificationManager.class).notify(1,note());bubble.update();}
 private PendingIntent pi(String a){return PendingIntent.getForegroundService(this,a.hashCode(),new Intent(this,TimerService.class).setAction(a),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private Notification.Action act(String t,String a){return new Notification.Action.Builder(null,t,pi(a)).build();}
 static String label(JSONObject i){return i==null?"":i.optString("name")+" · סט "+(i.optInt("j")+1);}
 private Notification note(){JSONObject i=e.item();Notification.Builder b=new Notification.Builder(this,"timer").setSmallIcon(R.drawable.ic_n).setColor(0xffd6392a).setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_STOPWATCH).setVisibility(Notification.VISIBILITY_PUBLIC).setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
   .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE));
  Bundle x=new Bundle();x.putBoolean("android.requestPromotedOngoing",true);b.addExtras(x);String t,s;
  if(e.paused>0){long q=Math.max(0,(e.end-e.paused+999)/1000);t="מושהה · "+String.format(java.util.Locale.US,"%d:%02d",q/60,q%60);s=label(i)+" · "+i.optString("txt");b.setShowWhen(false).addAction(act("המשך","pause")).addAction(act("עצירה","stop"));}
  else switch(e.phase){
   case"rest":t="מנוחה";s="הבא: "+label(i)+" · "+i.optString("txt");b.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(e.end);b.addAction(act("להתחיל עכשיו","skip"));b.addAction(e.pendingCount()>0?act("✓ לרשום קודם","log"):act("השהיה","pause"));b.addAction(act("עצירה","stop"));break;
   case"work":t=label(i);s=i.optString("txt");b.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(e.end);b.addAction(act("סיימתי ✓","done")).addAction(act("השהיה","pause")).addAction(act("עצירה","stop"));break;
   case"ready":t="עכשיו: "+label(i);s=i.optString("txt");b.setShowWhen(false);b.addAction(act("סיימתי ✓","done"));if(e.pendingCount()>0)b.addAction(act("✓ לרשום קודם","log"));b.addAction(act("עצירה","stop"));break;
   case"finished":t="כל הסטים הסתיימו";s="לחץ כדי לסיים ולקבל ניתוח";b.setShowWhen(false);if(e.pendingCount()>0)b.addAction(act("✓ לרשום קודם","log"));b.addAction(act("סגירה","stop"));break;
   default:t="יומן אימונים";s="";b.setShowWhen(false);}
  return b.setContentTitle(t).setContentText(s).setStyle(new Notification.BigTextStyle().bigText(s)).build();}
 @Override public void onDestroy(){h.removeCallbacksAndMessages(null);bubble.hide();if(wl.isHeld())wl.release();live=null;}
}
