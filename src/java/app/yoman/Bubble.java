package app.yoman;
import android.content.Intent;import android.graphics.*;import android.graphics.drawable.GradientDrawable;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;
/** The floating countdown over other apps. Drag to move. Tap during a set = done. Tap during a rest, or hold = pause, +30, stop, open. */
final class Bubble{
 private final TimerService s;private final WindowManager wm;private final Handler h=new Handler(Looper.getMainLooper());private LinearLayout v,row;private TextView t,l,pause;private WindowManager.LayoutParams p;private final GradientDrawable bg=new GradientDrawable();private final Engine e;private long openUntil;
 Bubble(TimerService s){this.s=s;wm=s.getSystemService(WindowManager.class);e=Engine.get(s);}
 private int dp(float x){return Math.round(x*s.getResources().getDisplayMetrics().density);}
 /** false: the phone refused the window for now, so it is worth another try */
 boolean update(){if(MainActivity.visible||!e.active()){hide();return true;}String no=!e.pref("bubble")?"off":!Settings.canDrawOverlays(s)?"perm":e.phase.equals("finished")?"finished":"";
  if(!no.isEmpty()){hide();if(e.out().isEmpty())e.out(no);return true;}if(v!=null&&!v.isAttachedToWindow()&&System.currentTimeMillis()-shown>1000)hide();if(v==null)show();if(v==null){e.out("fail");return false;}e.out("ok");draw();return true;}
 private long shown;
 private TextView button(String x,String say,Runnable r){TextView b=new TextView(s);b.setText(x);b.setContentDescription(say);b.setTextColor(Color.WHITE);b.setTextSize(14);b.setGravity(Gravity.CENTER);b.setMinWidth(dp(48));b.setMinHeight(dp(44));b.setPadding(dp(6),0,dp(6),0);b.setOnClickListener(z->{openUntil=System.currentTimeMillis()+5000;r.run();});row.addView(b);return b;}
 private void show(){v=new LinearLayout(s);v.setOrientation(LinearLayout.VERTICAL);v.setGravity(Gravity.CENTER);v.setPadding(dp(14),dp(6),dp(14),dp(7));bg.setCornerRadius(dp(18));v.setBackground(bg);
  t=new TextView(s);t.setTextColor(Color.WHITE);t.setTextSize(22);t.setTypeface(Typeface.DEFAULT_BOLD);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);l=new TextView(s);l.setTextColor(0xe6ffffff);l.setTextSize(12);l.setGravity(Gravity.CENTER);v.addView(t);v.addView(l);
  row=new LinearLayout(s);row.setVisibility(View.GONE);v.addView(row);org.json.JSONArray bs=Conf.get(s,"bubble","rest").optJSONArray("buttons");if(bs!=null)for(int k=0;k<bs.length();k++){org.json.JSONArray y=bs.optJSONArray(k);String act=y==null?"":y.optString(1);if(act.equals("open"))button(y.optString(0),y.optString(0),()->{openUntil=0;s.startActivity(new Intent(s,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));});else if(TimerService.ACTS.contains(act)){TextView b=button(y.optString(0),y.optString(0),()->TimerService.send(s,act));if(act.equals("pause"))pause=b;}}
  p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.x=e.num("bx",dp(16));p.y=e.num("by",dp(90));openUntil=0;
  v.setOnTouchListener(new View.OnTouchListener(){float dx,dy;int x0,y0;boolean mv;final Runnable hold=()->{mv=true;open();};public boolean onTouch(View w,MotionEvent m){switch(m.getAction()){case MotionEvent.ACTION_DOWN:dx=m.getRawX();dy=m.getRawY();x0=p.x;y0=p.y;mv=false;h2.postDelayed(hold,450);return true;
    case MotionEvent.ACTION_MOVE:float a=m.getRawX()-dx,b=m.getRawY()-dy;if(!mv&&Math.hypot(a,b)<dp(10))return true;h2.removeCallbacks(hold);mv=true;p.x=x0+(int)a;p.y=y0+(int)b;if(v!=null)wm.updateViewLayout(v,p);return true;
    case MotionEvent.ACTION_CANCEL:h2.removeCallbacks(hold);return true;
    case MotionEvent.ACTION_UP:h2.removeCallbacks(hold);if(mv){e.setNum("bx",p.x);e.setNum("by",p.y);}else if((e.phase.equals("ready")||e.phase.equals("work"))&&e.paused==0&&row.getVisibility()==View.GONE)TimerService.send(s,"done");else open();return true;}return false;}});
  shown=System.currentTimeMillis();try{wm.addView(v,p);}catch(RuntimeException x){v=null;}}
 private final Handler h2=new Handler(Looper.getMainLooper());
 private void open(){openUntil=openUntil>System.currentTimeMillis()?0:System.currentTimeMillis()+5000;draw();}
 private void draw(){h.removeCallbacksAndMessages(null);if(v==null)return;boolean z=e.paused>0;org.json.JSONObject c=Conf.get(s,"bubble",z?"paused":e.phase);try{bg.setColor(Color.parseColor(c.optString("color","#1c1714")));}catch(IllegalArgumentException x){}
  long n=z?e.paused:System.currentTimeMillis(),q=Math.max(0,(e.end-n+999)/1000);t.setText(e.clock()?String.format(java.util.Locale.US,"%d:%02d",q/60,q%60):Conf.fill(c.optString("big","{set}"),e.item(),""));l.setText(Conf.fill(c.optString("small"),e.item(),""));
  row.setVisibility(openUntil>System.currentTimeMillis()?View.VISIBLE:View.GONE);if(pause!=null){if(z)pause.setText(c.optString("resume","המשך"));else pause.setText(pause.getContentDescription());pause.setVisibility(e.clock()?View.VISIBLE:View.GONE);}h.postDelayed(this::draw,300);}
 void hide(){h.removeCallbacksAndMessages(null);h2.removeCallbacksAndMessages(null);if(v!=null){try{wm.removeView(v);}catch(RuntimeException x){}v=null;}}
}
