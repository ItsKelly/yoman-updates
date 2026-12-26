package app.yoman;
import android.content.*;import android.health.connect.*;import android.health.connect.datatypes.*;import android.health.connect.datatypes.Record;import android.os.*;import java.time.*;import java.util.*;import java.util.concurrent.*;import org.json.*;
/** Runs that other apps (Strava, Nike, Samsung Health) saved in Health Connect, Android's shared health store. Read only; the page decides what enters the journal. */
final class Health{
 static final String[] PERMS={"android.permission.health.READ_EXERCISE","android.permission.health.READ_DISTANCE"};private static boolean busy;
 /** none: this phone has no Health Connect. off: not allowed yet. on */
 static String state(Context c){if(Build.VERSION.SDK_INT<34||c.getSystemService(HealthConnectManager.class)==null)return"none";for(String p:PERMS)if(c.checkSelfPermission(p)!=0)return"off";return"on";}
 /** the last 29 days (without more permissions Android allows 30) go to the page's onHealth(). known: a JSON list of ids whose distance is not needed again */
 static void read(Context c,String known){synchronized(Health.class){if(busy||!state(c).equals("on"))return;busy=true;}
  new Thread(()->{JSONObject o=new JSONObject();try{try{o.put("runs",runs(c.getSystemService(HealthConnectManager.class),known));}catch(Exception e){android.util.Log.w("yoman","health",e);o.put("error",true);}}catch(JSONException e){}
   synchronized(Health.class){busy=false;}MainActivity.js("window.onHealth&&onHealth("+o+")");}).start();}
 private static JSONArray runs(HealthConnectManager m,String known)throws Exception{Set<String> have=new HashSet<>();JSONArray k=new JSONArray(known),out=new JSONArray();for(int i=0;i<k.length();i++)have.add(k.getString(i));Instant now=Instant.now();
  for(ExerciseSessionRecord r:all(m,ExerciseSessionRecord.class,now.minus(Duration.ofDays(29)),now,null)){if(r.getExerciseType()!=ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING&&r.getExerciseType()!=ExerciseSessionType.EXERCISE_SESSION_TYPE_RUNNING_TREADMILL)continue;
   Instant a=r.getStartTime(),b=r.getEndTime();long ms=Duration.between(a,b).toMillis();for(ExerciseSegment s:r.getSegments())if(s.getSegmentType()==ExerciseSegmentType.EXERCISE_SEGMENT_TYPE_PAUSE)ms-=Duration.between(s.getStartTime(),s.getEndTime()).toMillis();
   DataOrigin from=r.getMetadata().getDataOrigin();String id=r.getMetadata().getId();ZoneOffset z=r.getStartZoneOffset();
   JSONObject j=new JSONObject().put("id",id).put("app",from.getPackageName()).put("start",a.toEpochMilli()).put("end",b.toEpochMilli()).put("date",a.atZone(z!=null?z:ZoneId.systemDefault()).toLocalDate().toString()).put("min",ms/60000.0);
   if(!have.contains(id))j.put("m",metres(m,a,b,from));out.put(j);}return out;}
 /** an app may save one total or many small pieces, or both: a piece inside one already counted is skipped */
 private static double metres(HealthConnectManager m,Instant a,Instant b,DataOrigin from)throws Exception{double sum=0;Instant last=Instant.MIN;for(DistanceRecord d:all(m,DistanceRecord.class,a.minusSeconds(1),b.plusSeconds(1),from)){if(d.getStartTime().isBefore(last))continue;sum+=d.getDistance().getInMeters();last=d.getEndTime();}return sum;}
 private static <T extends Record> List<T> all(HealthConnectManager m,Class<T> t,Instant a,Instant b,DataOrigin from)throws Exception{List<T> l=new ArrayList<>();long page=-1;
  do{ReadRecordsRequestUsingFilters.Builder<T> q=new ReadRecordsRequestUsingFilters.Builder<>(t).setTimeRangeFilter(new TimeInstantRangeFilter.Builder().setStartTime(a).setEndTime(b).build()).setPageSize(1000);if(from!=null)q.addDataOrigins(from);if(page!=-1)q.setPageToken(page);
   CompletableFuture<ReadRecordsResponse<T>> f=new CompletableFuture<>();m.readRecords(q.build(),Runnable::run,new OutcomeReceiver<ReadRecordsResponse<T>,HealthConnectException>(){public void onResult(ReadRecordsResponse<T> r){f.complete(r);}public void onError(HealthConnectException e){f.completeExceptionally(e);}});
   ReadRecordsResponse<T> r=f.get(20,TimeUnit.SECONDS);l.addAll(r.getRecords());page=r.getNextPageToken();}while(page!=-1);
  l.sort(Comparator.comparing((T r)->((IntervalRecord)r).getStartTime()).thenComparing(r->((IntervalRecord)r).getEndTime(),Comparator.reverseOrder()));return l;}
}
