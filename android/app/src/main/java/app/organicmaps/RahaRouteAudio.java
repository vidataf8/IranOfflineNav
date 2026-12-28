package app.organicmaps;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.widget.Toast;
import app.organicmaps.sdk.routing.RoutingInfo;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.zip.*;

public final class RahaRouteAudio {
 private static final String TAG="RahaRouteAudio";
 private static final Handler main=new Handler(Looper.getMainLooper());
 private static final ExecutorService io=Executors.newSingleThreadExecutor();
 private static int generation;
 private static MediaPlayer player;
 private static AudioManager manager;
 private static final AudioManager.OnAudioFocusChangeListener focus=change->{if(change<0)main.post(RahaRouteAudio::stop);};
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("raha_local",0);}
 public static boolean enabled(Context c){return prefs(c).getBoolean("routeVoice05",true);}
 public static void toggle(Context c){boolean b=!enabled(c);prefs(c).edit().putBoolean("routeVoice05",b).apply();if(!b)stop();}
 public static void settings(Activity a){
   new AlertDialog.Builder(a).setTitle(RahaLang.t(a,182)).setPositiveButton(enabled(a)?RahaLang.t(a,183):RahaLang.t(a,184),(d,i)->toggle(a)).setNegativeButton(RahaLang.t(a,33),null).show();
 }
 private static File file(Context c,int id)throws IOException{
   File dir=new File(c.getCacheDir(),"raha_boost12");
   if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("cache");
   File dest=new File(dir,id+".wav");
   if(dest.length()>44)return dest;
   String asset="raha_route/"+id+".wav";
   try(InputStream in=c.getAssets().open(asset)){
     File slim=new File(dir,"single.tmp");
     try(OutputStream out=new FileOutputStream(slim)){
       byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
     }
     if(slim.length()<=44||!slim.renameTo(dest))throw new IOException("clip");
     return dest;
   }catch(FileNotFoundException ignored){}
   File bank=new File(dir,"bank.zip");
   byte[] buf=new byte[32768];
   if(bank.length()!=19999967L){
     File tmp=new File(dir,"bank.tmp");
     try(OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){
       for(int i=0;i<306;i++){
         String part=String.format(Locale.ROOT,"raha_nav_parts/part%04d",i);
         try(InputStream in=c.getAssets().open(part)){int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
       }
     }
     if(tmp.length()!=19999967L||!tmp.renameTo(bank))throw new IOException("bank");
   }
   File tmp=new File(dir,"clip.tmp");
   try(ZipFile zip=new ZipFile(bank)){
     ZipEntry entry=zip.getEntry(dest.getName());
     if(entry==null)throw new IOException("missing "+id);
     try(InputStream in=zip.getInputStream(entry);OutputStream out=new FileOutputStream(tmp)){
       int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
     }
     if(tmp.length()!=entry.getSize()||!tmp.renameTo(dest))throw new IOException("clip");
   }
   return dest;
 }
 private static void release(){
   if(player!=null){player.release();player=null;}
   if(manager!=null){manager.abandonAudioFocus(focus);manager=null;}
 }
 private static long cameraUntil;
 private static boolean busy;
 private static boolean starting;
 private static Runnable pendingTurn;
 private static void flushStart(){
   starting=false;
   Runnable next=pendingTurn;pendingTurn=null;
   if(next!=null)next.run();
 }
 public static void stop(){generation++;release();busy=false;cameraUntil=0;starting=false;pendingTurn=null;}
 private static void camera(Context c){
   if(cameraUntil>android.os.SystemClock.elapsedRealtime()&&!busy&&enabled(c)){
     cameraUntil=0;
     play(c,558,false);
   }
 }
 private static void failure(Context c,int ticket,Exception e){
   if(ticket!=generation)return;
   Log.e(TAG,"playback",e);Runnable retry=pendingTurn;stop();if(retry!=null)retry.run();
   Toast.makeText(c,RahaLang.t(c,185),Toast.LENGTH_LONG).show();
 }
 private static void playPair(Context context,int id,int after){
   playClip(context,id,false,after);
 }
 public static void play(Context context,int id,boolean test){playClip(context,id,test,0);}
 private static void playClip(Context context,int id,boolean test,int after){
   if(id<=0||(!test&&!enabled(context)))return;
   Context c=context.getApplicationContext();
   if(id==13||id==9){pendingTurn=null;starting=id==13;}
   generation++;release();busy=true;int ticket=generation;
   io.execute(()->{
     try{
       File f=file(c,id);
       main.post(()->{
         if(ticket!=generation||(!test&&!enabled(c)))return;
         try{
           manager=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE);
           if(manager.requestAudioFocus(focus,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
             release();busy=false;flushStart();if(test)Toast.makeText(c,RahaLang.t(c,186),Toast.LENGTH_LONG).show();return;
           }
           MediaPlayer m=new MediaPlayer();player=m;
           m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
           m.setDataSource(f.getAbsolutePath());
           m.setOnErrorListener((p,w,x)->{failure(c,ticket,new IOException(w+"/"+x));return true;});
           m.setOnCompletionListener(p->{if(p==player){release();busy=false;if(id==13){flushStart();camera(c);return;}if(after>0)play(c,after,false);else camera(c);}});
           m.setOnPreparedListener(p->{if(p==player){try{p.start();Log.i(TAG,"clip "+id);}catch(RuntimeException e){failure(c,ticket,e);}}});
           m.prepareAsync();
         }catch(Exception e){failure(c,ticket,e);}
       });
     }catch(Exception e){main.post(()->failure(c,ticket,e));}
   });
 }
 private String last="",state="";
 private int stage=0;
 private double previous=-1;
 public void update(Context c,RoutingInfo route){
   if(starting&&enabled(c)){
     pendingTurn=()->update(c,route);
     return;
   }
   if(!enabled(c)){last="";previous=-1;stage=0;return;}
   String next=route.routingSessionState.name();
   boolean changed=!state.equals(next);state=next;
   if(!next.equals("OnRoute")){
     if(changed){
       if(next.equals("OffRoute"))play(c,11,false);
       if(next.equals("RouteRebuilding"))play(c,10,false);
       last="";previous=-1;
     }
     return;
   }
   int cam=app.organicmaps.sdk.Framework.nativeTakeRahaCameraAlert();
   if(cam>=0){
     Toast.makeText(c,String.format(RahaLang.locale(c),RahaLang.t(c,187),cam),Toast.LENGTH_LONG).show();
     cameraUntil=android.os.SystemClock.elapsedRealtime()+5000;
   }
   String direction=route.carDirection.name();
   if(direction.equals("NO_TURN"))direction=route.pedestrianTurnDirection.name();
   String key=route.routeId+"|"+route.currentStep+"|"+direction+"|"+route.nextStreet;
   double meters=route.distToTurn.mDistance*switch(route.distToTurn.mUnits){case Meters->1.0;case Kilometers->1000.0;case Feet->0.3048;case Miles->1609.344;};
   if(!route.distToTurn.isValid()){camera(c);return;}
   if(!key.equals(last)||previous>=0&&previous<35&&meters>previous+45){stage=0;last=key;}
   previous=meters;
   int clip=switch(direction){
     case "TURN_RIGHT"->1;case "TURN_LEFT"->2;case "GO_STRAIGHT"->3;
     case "TURN_SHARP_RIGHT"->504;case "TURN_SHARP_LEFT"->505;
     case "TURN_SLIGHT_RIGHT"->5;case "TURN_SLIGHT_LEFT"->6;
     case "U_TURN_LEFT","U_TURN_RIGHT"->4;
     case "ENTER_ROUND_ABOUT"->7;case "LEAVE_ROUND_ABOUT"->8;
     case "EXIT_HIGHWAY_TO_LEFT"->18;case "EXIT_HIGHWAY_TO_RIGHT"->17;
     default->0;
   };
   if(clip==0){camera(c);return;}
   if(clip==7&&route.exitNum>0&&route.exitNum<=6)clip=261+route.exitNum;
   if(meters<=40&&stage<2){
     stage=2;play(c,clip,false);
   }else if(stage==0&&meters>40&&meters<=310){
     stage=1;
     int distance=meters>=250?300:meters>=150?200:meters>=75?100:50;
     if(clip==1||clip==2){
       int right=switch(distance){case 300->42;case 200->39;case 100->36;default->33;};
       play(c,right+clip-1,false);
     }else{
       int prefix=switch(distance){case 300->41;case 200->38;case 100->35;default->32;};
       playPair(c,prefix,clip);
     }
   }
   camera(c);
 }
}
