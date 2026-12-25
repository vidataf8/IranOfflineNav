package app.organicmaps;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Telephony;
import android.service.notification.*;
import android.telecom.TelecomManager;
import android.view.*;
import android.widget.*;
import java.lang.ref.WeakReference;

public final class RahaNotices extends NotificationListenerService {
  private static WeakReference<Activity> front=new WeakReference<>(null);
  @android.annotation.SuppressLint("StaticFieldLeak") private static AlertDialog dialog;
  private static String current;
  private static boolean phone;
  private static long last;
  private static String signature="";
  static boolean enabled(Context c){return c.getSharedPreferences("raha_local",0).getBoolean("notices08",false);}
  static void enter(Activity a){front=new WeakReference<>(a);}
  static void leave(Activity a){
    if(front.get()==a){front.clear();close();}
  }
  private static void close(){if(dialog!=null)dialog.dismiss();dialog=null;current=null;}
  @Override public void onNotificationRemoved(StatusBarNotification sb){
    if(sb!=null)new Handler(Looper.getMainLooper()).post(()->{if(sb.getKey().equals(current))close();});
  }
  @Override public void onNotificationPosted(StatusBarNotification sb){
    if(sb==null||!enabled(this)||front.get()==null)return;
    new Handler(Looper.getMainLooper()).post(()->{
      try {present(sb);}catch(RuntimeException ignored){close();}
    });
  }
  private void present(StatusBarNotification sb){
    Activity a=front.get();
    if(a==null||a.isFinishing()||a.isDestroyed()||!enabled(a))return;
    Notification n=sb.getNotification();
    if(n==null||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return;
    String pkg=sb.getPackageName();
    TelecomManager tm=(TelecomManager)getSystemService(TELECOM_SERVICE);
    boolean call=Notification.CATEGORY_CALL.equals(n.category)&&
      ((Build.VERSION.SDK_INT>=23&&tm!=null&&pkg.equals(tm.getDefaultDialerPackage()))||
       pkg.equals("com.samsung.android.incallui")||pkg.equals("com.android.incallui"));
    if(!call&&!pkg.equals(Telephony.Sms.getDefaultSmsPackage(this)))return;
    if(!call&&!Notification.CATEGORY_MESSAGE.equals(n.category))return;
    if(!call&&dialog!=null&&phone)return;
    PendingIntent answer=null,reject=null;
    if(call&&n.actions!=null)for(Notification.Action action:n.actions){
      String label=String.valueOf(action.title).trim().toLowerCase(java.util.Locale.ROOT);
      if(label.equals("answer")||label.equals("accept")||label.equals("پاسخ")||label.equals("پاسخ دادن")||label.equals("قبول"))answer=action.actionIntent;
      if(label.equals("decline")||label.equals("reject")||label.equals("رد")||label.equals("رد تماس"))reject=action.actionIntent;
    }
    if(call&&answer==null&&reject==null){
      if(sb.getKey().equals(current))close();
      String text=String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT)).toLowerCase(java.util.Locale.ROOT);
      if(!text.contains("incoming")&&!text.contains("ورودی")&&!text.contains("در حال تماس"))return;
    }
    CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
    String who=title==null?"ناشناس":title.toString();
    String key=sb.getKey()+"|"+who+"|"+n.when;
    if(signature.equals(key)&&SystemClock.elapsedRealtime()-last<15000)return;
    signature=key;last=SystemClock.elapsedRealtime();
    close();phone=call;current=sb.getKey();
    PendingIntent yes=answer!=null?answer:n.contentIntent,no=reject;
    AlertDialog card=new AlertDialog.Builder(a)
      .setTitle(call?"تماس ورودی":"پیام جدید")
      .setMessage(call?who+" زنگ می‌زند. پاسخ می‌دهی؟":"از "+who+" پیام داری. برای پاسخ باز کنم؟")
      .setPositiveButton(call?(answer==null?"نمایش تماس":"پاسخ"):"باز کردن پیام",(d,i)->launch(a,yes))
      .setNegativeButton(no==null?"نادیده بگیر":"رد تماس",(d,i)->{if(no!=null)launch(a,no);})
      .create();
    card.setOnDismissListener(d->{if(dialog==card){dialog=null;current=null;}});
    dialog=card;
    Window w=card.getWindow();
    if(w!=null){w.setGravity(Gravity.BOTTOM);w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);}
    card.show();
    new Handler(Looper.getMainLooper()).postDelayed(()->{if(dialog==card)close();},call?30000:12000);
  }
  private static void launch(Activity a,PendingIntent p){
    if(p!=null)try{p.send();return;}catch(PendingIntent.CanceledException ignored){}
    Toast.makeText(a,"این اعلان دیگر فعال نیست",Toast.LENGTH_SHORT).show();
  }
}