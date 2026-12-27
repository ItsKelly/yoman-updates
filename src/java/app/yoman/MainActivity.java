package app.yoman;
import android.*;import android.app.Activity;import android.content.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.webkit.*;import android.widget.Toast;import java.io.*;
public final class MainActivity extends Activity{
 static boolean visible;private static int crashes;private static MainActivity me;private WebView w;private static final String HOME="https://yoman.local/index.html";
 @Override protected void onCreate(Bundle b){super.onCreate(b);me=this;w=new WebView(this);w.setBackgroundColor(getColor(R.color.bg));setContentView(w);WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setTextZoom(100);w.addJavascriptInterface(new Bridge(),"YNative");
  w.setWebViewClient(new WebViewClient(){
   @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){if(crashes++<2)recreate();else say("היומן לא נטען. סגור את האפליקציה ופתח שוב.");return true;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){Uri u=r.getUrl();if(!"yoman.local".equals(u.getHost()))return null;String p=u.getPath().substring(1);try{if(p.equals("index.html"))return new WebResourceResponse("text/html","utf-8",Updater.page(getApplicationContext()));return new WebResourceResponse(p.endsWith(".html")?"text/html":"font/woff2",p.endsWith(".html")?"utf-8":null,getAssets().open(p));}catch(IOException e){return new WebResourceResponse("text/plain","utf-8",404,"Not found",null,new ByteArrayInputStream(new byte[0]));}}
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){Uri u=r.getUrl();if("yoman.local".equals(u.getHost()))return false;if("https".equals(u.getScheme()))try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){}return true;}});
  Updater.starting(this);w.loadUrl(HOME);
  if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);why(getIntent());}
 /** Android's own "why does this app read your health data" link opens the app here */
 private void why(Intent i){if("android.intent.action.VIEW_PERMISSION_USAGE".equals(i.getAction()))new android.app.AlertDialog.Builder(this).setTitle("למה עוד סט קורא ריצות").setMessage("עוד סט קורא רק ריצות ומרחק מ-Health Connect, כדי להכניס אותן ליומן ולחשב את הריצה הבאה. הוא לא כותב לשם, והנתונים נשארים בטלפון.").setPositiveButton("הבנתי",null).show();}
 static void changed(){if(me!=null)me.runOnUiThread(()->{if(me!=null)me.w.evaluateJavascript("window.onNative&&onNative()",null);});}
 static void js(String s){if(me!=null)me.runOnUiThread(()->{if(me!=null)me.w.evaluateJavascript(s,null);});}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);why(i);if(i.hasExtra(android.content.pm.PackageInstaller.EXTRA_STATUS)){int s=i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS,1);if(s==android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION)startActivity(i.getParcelableExtra(Intent.EXTRA_INTENT,Intent.class));else if(s!=0)say("העדכון לא הותקן. ייתכן שהחוסם האוטומטי של סמסונג פעיל.");}}
 /** The floating timer follows the moment the app loses or gains the front. onStop can come up to ten seconds later, and a rest may be over by then.
  *  A running timer whose service was stopped by the phone is started again here, while Android still allows it. */
 private void front(boolean on){visible=on;Engine e=Engine.get(this);if(!on){e.out("");if(!e.active())e.out("idle");}if(TimerService.live!=null)TimerService.live.refresh();else if(e.active())try{TimerService.send(this,"sync");}catch(IllegalStateException x){android.util.Log.w("yoman","timer",x);}}
 @Override protected void onStart(){super.onStart();changed();Updater.check(this,false);}
 @Override protected void onResume(){super.onResume();front(true);js("window.onShow&&onShow()");}
 @Override protected void onPause(){front(false);super.onPause();}
 @Override protected void onDestroy(){if(me==this)me=null;w.destroy();super.onDestroy();}
 @Override public void onBackPressed(){w.evaluateJavascript("window.nativeBack?nativeBack():false",r->{if(!"true".equals(r))moveTaskToBack(true);});}
 private void say(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
 @Override protected void onActivityResult(int q,int r,Intent d){if(r!=RESULT_OK||d==null||d.getData()==null)return;try{
   if(q==10)try(OutputStream o=getContentResolver().openOutputStream(d.getData(),"wt")){o.write(Db.get(this).all().getBytes("UTF-8"));say("הגיבוי נשמר.");}
   if(q==11)try(InputStream i=getContentResolver().openInputStream(d.getData())){int n=Db.get(this).merge(new String(i.readAllBytes(),"UTF-8"));say("נטענו "+n+" רשומות.");w.reload();}}catch(Exception e){say("הקובץ לא נקרא. בדוק שזה קובץ גיבוי של עוד סט.");}}
 private final class Bridge{
  private final Context c=getApplicationContext();private final Engine e=Engine.get(c);
  @JavascriptInterface public String all(){return Db.get(c).all();}
  @JavascriptInterface public void put(String p,String j){Db.get(c).put(p,j);}
  @JavascriptInterface public void del(String p){Db.get(c).del(p);}
  @JavascriptInterface public String state(){return e.state();}
  @JavascriptInterface public void begin(String sid,String q,String how){e.begin(sid,q,how);TimerService.send(c,"sync");}
  @JavascriptInterface public void queue(String q){if(e.active()){e.queue(q);TimerService.send(c,"sync");}}
  @JavascriptInterface public void act(String a){if(a.equals("test")||a.startsWith("snd")||e.active())TimerService.send(c,a);}
  @JavascriptInterface public boolean pref(String k){return e.pref(k);}
  @JavascriptInterface public void setPref(String k,boolean v){e.pref(k,v);}
  @JavascriptInterface public int num(String k,int d){return e.num(k,d);}
  @JavascriptInterface public void setNum(String k,int v){e.setNum(k,v);}
  @JavascriptInterface public String update(){return Updater.state(c);}
  @JavascriptInterface public void checkUpdate(boolean now){Updater.check(c,now);}
  @JavascriptInterface public void applyUpdate(){runOnUiThread(()->{if(Updater.apply(MainActivity.this))recreate();});}
  @JavascriptInterface public void setConfig(String j){Conf.set(c,j);}
  @JavascriptInterface public void back(){runOnUiThread(()->{if(Updater.back(MainActivity.this))recreate();else say("אין גרסה קודמת לחזור אליה.");});}
  @JavascriptInterface public void restore(){runOnUiThread(()->{int n=Updater.restore(MainActivity.this);say(n<0?"אין עדיין גיבוי אוטומטי.":"שוחזרו "+n+" רשומות מהגיבוי האוטומטי.");if(n>0)w.reload();});}
  @JavascriptInterface public void booted(){Updater.booted(c);}
  @JavascriptInterface public String perms(){return (Settings.canDrawOverlays(c)?"o":"")+(getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())?"b":"")+(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==0?"n":"");}
  @JavascriptInterface public String lastOut(){return e.out();}
  @JavascriptInterface public String health(){return Health.state(c);}
  @JavascriptInterface public void healthRead(String known){Health.read(c,known);}
  @JavascriptInterface public void ask(String k){runOnUiThread(()->{Uri u=Uri.parse("package:"+getPackageName());try{switch(k){
    case"o":startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,u));break;
    case"b":startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,u));break;
    case"n":startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));break;
    case"health":if(Health.state(c).equals("off"))requestPermissions(Health.PERMS,2);break;
    case"healthset":startActivity(new Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").putExtra(Intent.EXTRA_PACKAGE_NAME,getPackageName()));break;
    case"export":startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"od-set-backup.json"),10);break;
    case"import":startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),11);break;}}catch(ActivityNotFoundException|SecurityException x){say("הטלפון לא פתח את המסך הזה.");}});}
 }
}
