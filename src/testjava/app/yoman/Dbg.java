package app.yoman;
import android.content.*;import android.health.connect.datatypes.*;import android.health.connect.datatypes.Record;import java.util.*;
public final class Dbg extends BroadcastReceiver{public void onReceive(Context c,Intent i){Engine e=Engine.get(c);String a=i.getStringExtra("a");
 if("begin".equals(a)){Db.get(c).put("sessions/t","{\"ex\":{\"bench\":{\"ex\":\"bench\",\"sets\":[{\"r\":8,\"w\":60},{\"r\":8,\"w\":60},{\"r\":8,\"w\":60}]}}}");e.pref("bubble",true);
  e.begin("t","[{'k':'bench','j':0,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':0,'work':20,'auto':false},{'k':'bench','j':1,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':40,'work':20,'auto':true},{'k':'bench','j':2,'name':'לחיצת חזה במוט','txt':'60 ק״ג × 8','rest':40,'work':20,'auto':true}]".replace('\'','"'),"now");TimerService.send(c,"sync");}
 else if("bubble".equals(a))e.pref("bubble",true);
 else if("update".equals(a)){Updater.base=i.getStringExtra("base");Updater.check(c,true);}
 else if("run".equals(a))run(c);
 else if(!"x".equals(a))TimerService.send(c,a);
 try{android.util.Log.i("YT",e.state()+" DOC "+new org.json.JSONObject(Db.get(c).all()).optJSONObject("sessions/t"));}catch(Exception x){}}
 /** a 30 minute, 5 km run two hours ago with a 2 minute pause, saved in Health Connect the way a running app does */
 private static void run(Context c){java.time.Instant a=java.time.Instant.now().minusSeconds(7200),b=a.plusSeconds(1920);Metadata m=new Metadata.Builder().build();List<Record> l=new ArrayList<>();
  l.add(new ExerciseSessionRecord.Builder(m,a,b,ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING).setSegments(List.of(new ExerciseSegment.Builder(a.plusSeconds(600),a.plusSeconds(720),ExerciseSegmentType.EXERCISE_SEGMENT_TYPE_PAUSE).build())).build());
  for(int i=0;i<2;i++)l.add(new DistanceRecord.Builder(m,a.plusSeconds(960*i),a.plusSeconds(960*i+960),android.health.connect.datatypes.units.Length.fromMeters(2500)).build());
  c.getSystemService(android.health.connect.HealthConnectManager.class).insertRecords(l,Runnable::run,new android.os.OutcomeReceiver<android.health.connect.InsertRecordsResponse,android.health.connect.HealthConnectException>(){public void onResult(android.health.connect.InsertRecordsResponse r){android.util.Log.i("YT","RUN saved");}public void onError(android.health.connect.HealthConnectException e){android.util.Log.e("YT","RUN",e);}});}}
