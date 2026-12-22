package app.yoman;
import android.content.*;
public final class Dbg extends BroadcastReceiver{public void onReceive(Context c,Intent i){Engine e=Engine.get(c);String a=i.getStringExtra("a");
 if("begin".equals(a)){Db.get(c).put("sessions/t","{\"ex\":{\"bench\":{\"ex\":\"bench\",\"sets\":[{\"r\":8,\"w\":60},{\"r\":8,\"w\":60},{\"r\":8,\"w\":60}]}}}");e.pref("bubble",true);
  e.begin("t","[{'k':'bench','j':0,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':0,'work':20,'auto':false},{'k':'bench','j':1,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':40,'work':20,'auto':true},{'k':'bench','j':2,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':40,'work':20,'auto':true}]".replace('\'','"'),"now");TimerService.send(c,"sync");}
 else if("bubble".equals(a))e.pref("bubble",true);
 else if("update".equals(a)){Updater.base=i.getStringExtra("base");Updater.check(c,true);}
 else if(!"x".equals(a))TimerService.send(c,a);
 try{android.util.Log.i("YT",e.state()+" DOC "+new org.json.JSONObject(Db.get(c).all()).optJSONObject("sessions/t"));}catch(Exception x){}}}
