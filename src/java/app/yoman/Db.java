package app.yoman;
import android.content.*;import android.database.Cursor;import android.database.sqlite.*;import java.util.Iterator;import org.json.*;
/** Every saved document, by path ("sessions/<id>"). The web page and the timer service share it. */
final class Db extends SQLiteOpenHelper{
 private static Db I;private final Context c;
 static synchronized Db get(Context c){if(I==null)I=new Db(c.getApplicationContext());return I;}
 private Db(Context c){super(c,"yoman.db",null,1);this.c=c;}
 @Override public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE docs(path TEXT PRIMARY KEY, data TEXT NOT NULL)");
  try{JSONObject o=new JSONObject(new String(c.getAssets().open("seed.json").readAllBytes(),"UTF-8"));for(Iterator<String> i=o.keys();i.hasNext();){String k=i.next();put(d,k,o.getJSONObject(k).toString());}}catch(Exception e){android.util.Log.w("yoman","seed",e);}}
 @Override public void onUpgrade(SQLiteDatabase d,int a,int b){}
 private static void put(SQLiteDatabase d,String p,String j){ContentValues v=new ContentValues();v.put("path",p);v.put("data",j);d.insertWithOnConflict("docs",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
 synchronized void put(String p,String j){put(getWritableDatabase(),p,j);}
 synchronized void del(String p){getWritableDatabase().delete("docs","path=?",new String[]{p});}
 synchronized String all(){JSONObject o=new JSONObject();try(Cursor q=getReadableDatabase().rawQuery("SELECT path,data FROM docs",null)){while(q.moveToNext())o.put(q.getString(0),new JSONObject(q.getString(1)));}catch(JSONException e){throw new RuntimeException(e);}return o.toString();}
 /** Import merges: a document in the file replaces the one here unless the one here was saved later. */
 synchronized int merge(String json)throws JSONException{return merge(json,false);}
 synchronized int merge(String json,boolean force)throws JSONException{JSONObject o=new JSONObject(json),have=new JSONObject(all());int n=0;for(Iterator<String> i=o.keys();i.hasNext();){String k=i.next();if(!k.matches("(sessions|runs|body|settings|coach)/[^/]+"))throw new JSONException("path "+k);JSONObject d=o.getJSONObject(k),h=have.optJSONObject(k);if(!force&&h!=null&&h.optLong("savedAt")>d.optLong("savedAt"))continue;put(k,d.toString());n++;}return n;}
 synchronized boolean mark(String sid,String k,int j){try(Cursor q=getReadableDatabase().rawQuery("SELECT data FROM docs WHERE path=?",new String[]{"sessions/"+sid})){if(!q.moveToFirst())return false;
   JSONObject s=new JSONObject(q.getString(0)),x=s.getJSONObject("ex").getJSONObject(k).getJSONArray("sets").getJSONObject(j);if(x.optInt("r")<=0)return false;x.put("done",true);s.put("savedAt",System.currentTimeMillis());put("sessions/"+sid,s.toString());return true;}catch(JSONException e){return false;}}
}
