package app.yoman;
import android.content.*;import org.json.*;
/** Sounds, vibration, notification and bubble wording. The page sends its own version of config.json at start, so these change without a new app. */
final class Conf{
 private static JSONObject o,base;
 private static JSONObject base(Context c){if(base==null)try{base=new JSONObject(new String(c.getAssets().open("config.json").readAllBytes(),"UTF-8"));}catch(Exception e){base=new JSONObject();}return base;}
 private static SharedPreferences p(Context c){return c.getSharedPreferences("conf",0);}
 static synchronized void set(Context c,String j){try{JSONObject n=new JSONObject(j);for(String k:new String[]{"sounds","notes","bubble"})n.getJSONObject(k);p(c).edit().putString("j",j).apply();o=n;}catch(JSONException e){android.util.Log.w("yoman","config",e);}}
 static synchronized void clear(Context c){p(c).edit().clear().commit();o=null;}
 static synchronized JSONObject get(Context c,String part,String key){if(o==null)try{o=new JSONObject(p(c).getString("j","{}"));}catch(JSONException e){o=new JSONObject();}
  JSONObject x=o.optJSONObject(part);x=x==null?null:x.optJSONObject(key);if(x!=null)return x;x=base(c).optJSONObject(part);x=x==null?null:x.optJSONObject(key);return x==null?new JSONObject():x;}
 static String fill(String t,JSONObject i,String left){if(i==null)i=new JSONObject();return t.replace("{name}",i.optString("name")).replace("{set}",i.has("j")?""+(i.optInt("j")+1):"").replace("{txt}",i.optString("txt")).replace("{left}",left);}
}
