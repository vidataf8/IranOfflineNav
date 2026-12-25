package app.organicmaps;
import android.app.*;
import android.view.*;
import android.widget.*;
import app.organicmaps.sdk.Framework;
import app.organicmaps.sdk.routing.RoutingController;
public final class RahaHud {
 public static void show(Activity a){
   Dialog d=new Dialog(a,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
   d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
   LinearLayout root=new LinearLayout(a),screen=new LinearLayout(a),buttons=new LinearLayout(a);
   root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff000000);root.setGravity(Gravity.CENTER);root.setPadding(16,64,16,88);
   screen.setOrientation(LinearLayout.VERTICAL);screen.setGravity(Gravity.CENTER);screen.setScaleX(-1);
   ImageView arrow=new ImageView(a);arrow.setColorFilter(0xff63ff42);
   screen.addView(arrow,-1,0);((LinearLayout.LayoutParams)arrow.getLayoutParams()).weight=1;
   TextView turn=new TextView(a),speed=new TextView(a);turn.setTextSize(30);speed.setTextSize(32);
   turn.setTextColor(0xff00eaff);speed.setTextColor(0xff63ff42);
   for(TextView t:new TextView[]{turn,speed}){t.setGravity(Gravity.CENTER);t.setMaxLines(2);screen.addView(t,-1,-2);}
   root.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
   Button flip=new Button(a),exit=new Button(a);flip.setText("آینه / مستقیم");exit.setText("خروج از نمایش");
   flip.setOnClickListener(v->screen.setScaleX(-screen.getScaleX()));exit.setOnClickListener(v->d.dismiss());
   buttons.addView(flip);buttons.addView(exit);root.addView(buttons);d.setContentView(root);d.show();
   Runnable refresh=new Runnable(){public void run(){
     if(!d.isShowing()||a.isFinishing()||a.isDestroyed())return;
     android.location.Location loc=MwmApplication.from(a).getLocationHelper().getSavedLocation();
     boolean fresh=loc!=null&&Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())<5000000000L;
     speed.setText((fresh&&loc.hasSpeed()?String.format(new java.util.Locale("fa"),"%.0f",loc.getSpeed()*3.6):"—")+" کیلومتر در ساعت");
     arrow.setImageDrawable(null);turn.setText(fresh?"بدون مسیر فعال":"در انتظار موقعیت");
     if(fresh&&RoutingController.get().isNavigating()){
       var info=Framework.nativeGetRouteFollowingInfo();
       if(info!=null&&info.distToTurn.isValid()){
         info.carDirection.setTurnDrawable(arrow);turn.setText(info.distToTurn.toString(a)+"\n"+info.getNextRoadName());
       }else turn.setText("—");
     }
     root.postDelayed(this,500);
   }};
   d.setOnDismissListener(v->root.removeCallbacks(refresh));root.post(refresh);
 }
}