package app.yoman;
import android.content.Intent;import android.graphics.*;import android.graphics.drawable.GradientDrawable;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;
/** The floating countdown over other apps. Drag to move. Tap during a set = done. Tap during a rest, or hold = pause, +30, stop, open. */
final class Bubble{
 private final TimerService s;private final WindowManager wm;private final Handler h=new Handler(Looper.getMainLooper());private LinearLayout v,row;private TextView t,l,pause;private WindowManager.LayoutParams p;private final GradientDrawable bg=new GradientDrawable();private final Engine e;private long openUntil;
 Bubble(TimerService s){this.s=s;wm=s.getSystemService(WindowManager.class);e=Engine.get(s);}
 private int dp(float x){return Math.round(x*s.getResources().getDisplayMetrics().density);}
 void update(){boolean want=e.active()&&!e.phase.equals("finished")&&e.pref("bubble")&&!MainActivity.visible&&Settings.canDrawOverlays(s);if(!want){hide();return;}if(v==null)show();draw();}
 private TextView button(String x,String say,Runnable r){TextView b=new TextView(s);b.setText(x);b.setContentDescription(say);b.setTextColor(Color.WHITE);b.setTextSize(14);b.setGravity(Gravity.CENTER);b.setMinWidth(dp(48));b.setMinHeight(dp(44));b.setPadding(dp(6),0,dp(6),0);b.setOnClickListener(z->{openUntil=System.currentTimeMillis()+5000;r.run();});row.addView(b);return b;}
 private void show(){v=new LinearLayout(s);v.setOrientation(LinearLayout.VERTICAL);v.setGravity(Gravity.CENTER);v.setPadding(dp(14),dp(6),dp(14),dp(7));bg.setCornerRadius(dp(18));v.setBackground(bg);
  t=new TextView(s);t.setTextColor(Color.WHITE);t.setTextSize(22);t.setTypeface(Typeface.DEFAULT_BOLD);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);l=new TextView(s);l.setTextColor(0xe6ffffff);l.setTextSize(12);l.setGravity(Gravity.CENTER);v.addView(t);v.addView(l);
  row=new LinearLayout(s);row.setVisibility(View.GONE);v.addView(row);pause=button("השהיה","השהיה",()->TimerService.send(s,"pause"));button("+30","עוד 30 שניות",()->TimerService.send(s,"plus"));button("עצירה","עצירת הטיימר",()->TimerService.send(s,"stop"));button("יומן","פתיחת היומן",()->{openUntil=0;s.startActivity(new Intent(s,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));});
  p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.x=e.num("bx",dp(16));p.y=e.num("by",dp(90));openUntil=0;
  v.setOnTouchListener(new View.OnTouchListener(){float dx,dy;int x0,y0;boolean mv;final Runnable hold=()->{mv=true;open();};public boolean onTouch(View w,MotionEvent m){switch(m.getAction()){case MotionEvent.ACTION_DOWN:dx=m.getRawX();dy=m.getRawY();x0=p.x;y0=p.y;mv=false;h2.postDelayed(hold,450);return true;
    case MotionEvent.ACTION_MOVE:float a=m.getRawX()-dx,b=m.getRawY()-dy;if(!mv&&Math.hypot(a,b)<dp(10))return true;h2.removeCallbacks(hold);mv=true;p.x=x0+(int)a;p.y=y0+(int)b;if(v!=null)wm.updateViewLayout(v,p);return true;
    case MotionEvent.ACTION_CANCEL:h2.removeCallbacks(hold);return true;
    case MotionEvent.ACTION_UP:h2.removeCallbacks(hold);if(mv){e.setNum("bx",p.x);e.setNum("by",p.y);}else if((e.phase.equals("ready")||e.phase.equals("work"))&&e.paused==0&&row.getVisibility()==View.GONE)TimerService.send(s,"done");else open();return true;}return false;}});
  try{wm.addView(v,p);}catch(RuntimeException x){v=null;}}
 private final Handler h2=new Handler(Looper.getMainLooper());
 private void open(){openUntil=openUntil>System.currentTimeMillis()?0:System.currentTimeMillis()+5000;draw();}
 private void draw(){h.removeCallbacksAndMessages(null);if(v==null)return;boolean r=e.phase.equals("rest"),z=e.paused>0;bg.setColor(z?0xf05a524c:r?0xf01c1714:0xf016794a);
  long n=z?e.paused:System.currentTimeMillis(),q=Math.max(0,(e.end-n+999)/1000);t.setText(e.clock()?String.format(java.util.Locale.US,"%d:%02d",q/60,q%60):"סט "+(e.item()==null?"":e.item().optInt("j")+1));l.setText(z?"מושהה":r?"מנוחה":"סיימתי ✓");
  row.setVisibility(openUntil>System.currentTimeMillis()?View.VISIBLE:View.GONE);pause.setText(z?"המשך":"השהיה");pause.setVisibility(e.clock()?View.VISIBLE:View.GONE);h.postDelayed(this::draw,300);}
 void hide(){h.removeCallbacksAndMessages(null);h2.removeCallbacksAndMessages(null);if(v!=null){try{wm.removeView(v);}catch(RuntimeException x){}v=null;}}
}
