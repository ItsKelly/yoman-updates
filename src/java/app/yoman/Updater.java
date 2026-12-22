package app.yoman;
import android.app.PendingIntent;import android.content.*;import android.content.pm.*;import android.util.*;import java.io.*;import java.net.*;import java.security.*;import org.json.JSONObject;
/** Updates from the public repository. The page (index.html) swaps in place; the app itself (yoman.apk) goes through Android's installer.
 *  Nothing runs unless it is signed with the key this app was signed with. A page that fails to start is dropped for the built-in one. */
final class Updater{
 static String base="https://raw.githubusercontent.com/ItsKelly/yoman-updates/main/";private static String status="",notes="";private static int apk;private static boolean busy;
 private static SharedPreferences p(Context c){return c.getSharedPreferences("update",0);}
 private static File prev(Context c){return new File(c.getFilesDir(),"page.prev.html");}
 private static File file(Context c){return new File(c.getFilesDir(),"page.html");}
 private static int built(Context c){try(InputStream i=c.getAssets().open("web.txt")){return Integer.parseInt(new String(i.readAllBytes()).trim());}catch(IOException e){return 0;}}
 private static int code(Context c){try{return(int)c.getPackageManager().getPackageInfo(c.getPackageName(),0).getLongVersionCode();}catch(PackageManager.NameNotFoundException e){return 0;}}
 private static int have(Context c){return file(c).exists()?p(c).getInt("v",0):0;}
 private static int shown(Context c){return Math.max(built(c),have(c));}
 static InputStream page(Context c)throws IOException{return have(c)>built(c)?new FileInputStream(file(c)):c.getAssets().open("index.html");}
 /** called before the page loads: if the last two loads of a downloaded page never finished starting, go back */
 static void starting(Context c){if(have(c)>built(c)){int n=p(c).getInt("tries",0);if(n>=2){drop(c);}else p(c).edit().putInt("tries",n+1).commit();}loaded=shown(c);}
 private static int loaded;
 private static void drop(Context c){p(c).edit().putInt("bad",have(c)).putInt("tries",0).commit();file(c).delete();Conf.clear(c);if(prev(c).exists()&&prev(c).renameTo(file(c)))p(c).edit().putInt("v",p(c).getInt("pv",0)).commit();}
 /** the user did not like the new page: the one before it comes back, and this version is not offered again */
 static boolean back(Context c){if(have(c)<=built(c))return false;drop(c);status="latest";return true;}
 private static File[] backups(Context c){File[] a=new File(c.getFilesDir(),"backups").listFiles();if(a==null)a=new File[0];java.util.Arrays.sort(a);return a;}
 /** every update first keeps a copy of all the data, the last five */
 static void backup(Context c){try{File d=new File(c.getFilesDir(),"backups");d.mkdirs();try(FileOutputStream w=new FileOutputStream(new File(d,System.currentTimeMillis()+".json"))){w.write(Db.get(c).all().getBytes("UTF-8"));}File[] a=backups(c);for(int i=0;i<a.length-5;i++)a[i].delete();}catch(IOException e){Log.w("yoman","backup",e);}}
 static int restore(Context c){File[] a=backups(c);if(a.length==0)return-1;try{String j;try(FileInputStream i=new FileInputStream(a[a.length-1])){j=new String(i.readAllBytes(),"UTF-8");}backup(c);return Db.get(c).merge(j,true);}catch(Exception e){return-1;}}
 static void booted(Context c){p(c).edit().putInt("tries",0).apply();}
 static String state(Context c){try{return new JSONObject().put("web",loaded).put("app",code(c)).put("status",status).put("notes",notes).toString();}catch(org.json.JSONException e){return"{}";}}
 private static void set(String s){status=s;MainActivity.js("window.onUpdate&&onUpdate()");}
 static synchronized void check(Context x,boolean now){Context c=x.getApplicationContext();long t=System.currentTimeMillis();if(busy||(!now&&t-p(c).getLong("at",0)<3600000L))return;busy=true;set("checking");
  new Thread(()->{String r="error";try{JSONObject o=new JSONObject(new String(get("latest.json?t="+t/60000),"UTF-8"));p(c).edit().putLong("at",t).apply();int web=o.getInt("web");notes=o.optString("notes");apk=o.getInt("apk");
    if(web>shown(c)&&web!=p(c).getInt("bad",0)&&o.getInt("needsApk")<=code(c)){byte[] b=get("index.html?v="+web);if(!signed(c,web,b,o.getString("sig")))throw new IOException("signature");File f=new File(c.getFilesDir(),"page.tmp");try(FileOutputStream w=new FileOutputStream(f)){w.write(b);w.getFD().sync();}backup(c);if(have(c)>0){prev(c).delete();if(file(c).renameTo(prev(c)))p(c).edit().putInt("pv",p(c).getInt("v",0)).commit();}if(!f.renameTo(file(c)))throw new IOException("rename");p(c).edit().putInt("v",web).putInt("tries",0).commit();r="web";}
    else r=shown(c)>loaded?"web":apk>code(c)?"apk":"latest";}catch(Exception e){Log.w("yoman","update",e);}busy=false;set(r);}).start();}
 private static byte[] get(String f)throws IOException{HttpURLConnection h=(HttpURLConnection)new URL(base+f).openConnection();h.setConnectTimeout(10000);h.setReadTimeout(20000);h.setUseCaches(false);try{if(h.getResponseCode()!=200)throw new IOException("http "+h.getResponseCode());try(InputStream i=h.getInputStream()){return i.readAllBytes();}}finally{h.disconnect();}}
 private static boolean signed(Context c,int v,byte[] b,String sig)throws Exception{android.content.pm.Signature[] a=c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners();
  PublicKey k=java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(a[0].toByteArray())).getPublicKey();java.security.Signature s=java.security.Signature.getInstance("SHA256withRSA");s.initVerify(k);s.update((v+"\n").getBytes());s.update(b);return s.verify(Base64.decode(sig,Base64.DEFAULT));}
 /** true: reload the page now. An app update downloads and hands over to Android, which checks its signature. */
 static boolean apply(Context x){if(status.equals("web")){status="latest";return true;}if(!status.equals("apk"))return false;Context c=x.getApplicationContext();set("loading");
  new Thread(()->{try{backup(c);byte[] b=get("yoman.apk?v="+apk);PackageInstaller pi=c.getPackageManager().getPackageInstaller();PackageInstaller.SessionParams q=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);q.setAppPackageName(c.getPackageName());q.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
    try(PackageInstaller.Session s=pi.openSession(pi.createSession(q))){try(OutputStream o=s.openWrite("a",0,b.length)){o.write(b);s.fsync(o);}s.commit(PendingIntent.getActivity(c,7,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE).getIntentSender());}set("apk");}catch(Exception e){Log.w("yoman","apk",e);set("error");}}).start();return false;}
}
