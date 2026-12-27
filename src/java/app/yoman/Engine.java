package app.yoman;
import android.content.*;import org.json.*;
/** The workout timer as a state machine, saved after every change so it survives the process being killed.
 *  phase: idle | rest (until end) | work (a timed set, until end) | ready (a set with no clock) | finished
 *  items[0] is the set that is next or in progress; pending = sets whose time ran out but were not logged. */
final class Engine{
 static final int NONE=0,GO=1,OVER=2;
 private static Engine I;private final SharedPreferences p;private final Db db;
 String phase="idle",sid="";long start,end,paused;JSONArray items=new JSONArray(),pending=new JSONArray();
 static synchronized Engine get(Context c){if(I==null)I=new Engine(c.getApplicationContext());return I;}
 private Engine(Context c){p=c.getSharedPreferences("timer",0);db=Db.get(c);try{JSONObject o=new JSONObject(p.getString("st","{}"));phase=o.optString("phase","idle");sid=o.optString("sid");start=o.optLong("start");end=o.optLong("end");paused=o.optLong("paused");if(o.has("items"))items=o.getJSONArray("items");if(o.has("pending"))pending=o.getJSONArray("pending");}catch(JSONException e){phase="idle";}}
 private JSONObject json(){try{return new JSONObject().put("phase",phase).put("sid",sid).put("start",start).put("end",end).put("paused",paused).put("items",items).put("pending",pending);}catch(JSONException e){throw new RuntimeException(e);}}
 private void save(){p.edit().putString("st",json().toString()).apply();}
 synchronized String state(){return json().toString();}
 synchronized boolean active(){return!phase.equals("idle");}
 synchronized boolean timed(){return paused==0&&clock();}
 synchronized boolean clock(){return phase.equals("rest")||phase.equals("work");}
 synchronized JSONObject item(){return items.optJSONObject(0);}
 synchronized int pendingCount(){return pending.length();}
 /** how: "rest" starts with the rest before the first item, "now" starts with the set itself */
 synchronized void begin(String sid,String q,String how){try{items=new JSONArray(q);}catch(JSONException e){return;}pending=new JSONArray();this.sid=sid;long n=System.currentTimeMillis();if(items.length()==0)finish(n);else if(how.equals("rest"))rest(n);else go(n);save();}
 /** weights, order or sets were edited in the page: new list, same clock */
 synchronized void queue(String q){if(!active())return;try{JSONArray a=new JSONArray(q);boolean was=items.length()==0;items=a;long n=System.currentTimeMillis();if(a.length()==0)finish(n);else if(was)ready(n);save();}catch(JSONException e){}}
 private void finish(long n){paused=0;phase="finished";start=n;end=0;}
 private void ready(long n){paused=0;phase="ready";start=n;end=0;}
 private void rest(long n){long s=item().optLong("rest");if(s<=0){go(n);return;}paused=0;phase="rest";start=n;end=n+s*1000;}
 private void go(long n){JSONObject i=item();if(i.optBoolean("auto")&&i.optLong("work")>0){paused=0;phase="work";start=n;end=n+i.optLong("work")*1000;}else ready(n);}
 private void next(boolean log,long n){JSONObject i=item();if(i==null){finish(n);return;}if(!(log&&db.mark(sid,i.optString("k"),i.optInt("j"))))pending.put(i);items.remove(0);if(items.length()==0)finish(n);else rest(n);}
 synchronized void done(){if(phase.equals("work")||phase.equals("ready")){next(true,System.currentTimeMillis());save();}}
 synchronized void skip(){if(phase.equals("rest")){go(System.currentTimeMillis());save();}}
 synchronized void plus(){if(clock()){end+=30000;save();}}
 synchronized void logPending(){JSONArray left=new JSONArray();for(int i=0;i<pending.length();i++){JSONObject o=pending.optJSONObject(i);if(!db.mark(sid,o.optString("k"),o.optInt("j")))left.put(o);}pending=new JSONArray();save();}
 synchronized void pause(){if(!clock())return;long n=System.currentTimeMillis();if(paused==0)paused=n;else{long d=n-paused;start+=d;end+=d;paused=0;}save();}
 synchronized void stop(){paused=0;phase="idle";items=new JSONArray();pending=new JSONArray();save();}
 /** moves on if the clock ran out; returns the sound that is due */
 synchronized int tick(){long n=System.currentTimeMillis();int s=NONE;if(paused>0){if(n-paused>90*60000L)stop();return NONE;}
  if(phase.equals("rest")&&n>=end){go(n);s=GO;}
  else if(phase.equals("work")&&n>=end){next(p.getBoolean("autolog",false),n);s=OVER;}
  else if((phase.equals("ready")||phase.equals("finished"))&&n-start>90*60000L){stop();return NONE;}
  if(s!=NONE)save();return s;}
 boolean pref(String k){return p.getBoolean(k,false);}
 void pref(String k,boolean v){p.edit().putBoolean(k,v).apply();}
 /** what became of the floating timer the last time the app was left: ok, idle, finished, off, perm or fail, and when */
 String out(){return p.getString("out","");}
 void out(String s){if(s.isEmpty())p.edit().remove("out").apply();else if(!out().startsWith(s+" "))p.edit().putString("out",s+" "+System.currentTimeMillis()).apply();}
 int num(String k,int d){return p.getInt(k,d);}
 void setNum(String k,int v){p.edit().putInt(k,v).apply();}
}
