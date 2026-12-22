package app.yoman;
import android.content.Context;import android.media.*;import android.os.*;
/** Two soft bells. They ask other apps to turn their volume down for a moment, never to stop. */
final class Tone{
 static final int HZ=44100;static final double LEN=2.4;private static AudioTrack cur;
 /** one struck bell: a warm fundamental, with overtones that fade faster than it does */
 private static void bell(double[] d,double at,double f,double g,double fade){double[] m={1,2,3.01,4.17},a={1,.42,.16,.07};for(int i=(int)(at*HZ);i<d.length;i++){double t=i/(double)HZ-at,v=0;for(int k=0;k<4;k++)v+=a[k]*Math.exp(-t/(fade/(1+.9*k)))*Math.sin(2*Math.PI*f*m[k]*t);d[i]+=g*Math.min(1,t/.006)*v;}}
 static short[] pcm(org.json.JSONArray notes,int vol){double[] d=new double[(int)(LEN*HZ)];
  for(int i=0;i<notes.length();i++){org.json.JSONArray n=notes.optJSONArray(i);if(n!=null&&n.optDouble(1)>40)bell(d,Math.max(0,n.optDouble(0,0)),n.optDouble(1),n.optDouble(2,1),Math.max(.05,n.optDouble(3,.7)));}
  double mx=1e-6;for(double x:d)mx=Math.max(mx,Math.abs(x));double g=new double[]{.3,.6,.95}[Math.max(1,Math.min(3,vol))-1]*32000/mx;short[] o=new short[d.length];for(int i=0;i<o.length;i++)o[i]=(short)(d[i]*g*Math.min(1,(o.length-i)/(.15*HZ)));return o;}
 static synchronized void play(Context c,int kind,Handler h){org.json.JSONObject cf=Conf.get(c,"sounds",kind==Engine.OVER?"over":"go");AudioManager am=c.getSystemService(AudioManager.class);
  // with music or headphones: the media volume, in the ears. Otherwise the alarm volume, out loud.
  boolean ears=am.isMusicActive();for(AudioDeviceInfo x:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){int t=x.getType();if(t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||t==AudioDeviceInfo.TYPE_BLE_HEADSET||t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET||t==AudioDeviceInfo.TYPE_USB_HEADSET)ears=true;}
  AudioAttributes a=new AudioAttributes.Builder().setUsage(ears?AudioAttributes.USAGE_MEDIA:AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
  AudioFocusRequest f=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(a).build();
  try{if(cur!=null){cur.release();cur=null;}am.requestAudioFocus(f);short[] d=pcm(cf.optJSONArray("bells")==null?new org.json.JSONArray():cf.optJSONArray("bells"),Engine.get(c).num("vol",2));
   AudioTrack t=new AudioTrack.Builder().setAudioAttributes(a).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(d.length*2).setAudioFormat(new AudioFormat.Builder().setSampleRate(HZ).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).build();
   t.write(d,0,d.length);cur=t;t.play();}catch(RuntimeException e){android.util.Log.w("yoman","tone",e);}
  h.postDelayed(()->am.abandonAudioFocusRequest(f),2450);
  org.json.JSONArray z=cf.optJSONArray("vibrate");if(z==null||z.length()==0)return;long[] ms=new long[z.length()];int[] amp=new int[ms.length];for(int i=0;i<ms.length;i++){ms[i]=z.optLong(i);amp[i]=i%2==0?0:cf.optInt("strength",180);}VibrationEffect v;try{v=VibrationEffect.createWaveform(ms,amp,-1);}catch(IllegalArgumentException e){return;}
  c.getSystemService(VibratorManager.class).getDefaultVibrator().vibrate(v,VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));}
}
