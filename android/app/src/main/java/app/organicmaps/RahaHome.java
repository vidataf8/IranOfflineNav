package app.organicmaps;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Date;

final class RahaHome {
  private final MwmActivity a;
  private final SharedPreferences prefs;
  private Dialog home;
  private LinearLayout body;
  RahaHome(MwmActivity a) { this.a=a; prefs=a.getSharedPreferences("raha_local",0); }
  private int dp(int n) { return Math.round(n*a.getResources().getDisplayMetrics().density); }
  private void button(LinearLayout parent,String label,Runnable action) {
    Button b=new Button(a); b.setText(label); b.setAllCaps(false); b.setMinHeight(dp(52));
    parent.addView(b,new LinearLayout.LayoutParams(-1,-2)); b.setOnClickListener(v->action.run());
  }
  private void go(String label,Runnable action) { button(body,label,()->{home.dismiss();action.run();}); }
  private void section(String text) { TextView t=new TextView(a);t.setText(text);t.setTextSize(19);t.setPadding(0,dp(16),0,dp(4));body.addView(t); }
  void show() {
    home=new Dialog(a); ScrollView scroll=new ScrollView(a); body=new LinearLayout(a);
    body.setOrientation(LinearLayout.VERTICAL);body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);body.setPadding(dp(12),dp(12),dp(12),dp(20));scroll.addView(body);
    a.getLayoutInflater().inflate(R.layout.raha_menu_header,body,true);
    go("شروع مسیریابی آفلاین",a::rahaMapSearch);go("دانلود نقشه‌ها",a::rahaMaps);go("راهنمای استفاده از برنامه",()->a.startActivity(new Intent(a,RahaPortal.class).putExtra("guide",true)));
    section("خودرو و سفر");button(body,"مدیریت خودرو و موعد سرویس",this::vehicle);button(body,"محاسبه هزینه سوخت",this::fuel);button(body,"محل پارک خودرو",this::parking);
    go("مکان‌های موردعلاقه",a::rahaBookmarks);go("ضبط مسیر",a::rahaTracks);go("اشتراک موقعیت",a::rahaShare);
    section("تنظیمات و اطلاعات");go("تنظیمات مسیریاب",a::rahaSettings);
    go("امکانات برنامه",()->a.startActivity(new Intent(a,RahaPortal.class).putExtra("guide",true)));
    go("گزینه‌های اصلی نقشه",a::rahaOriginalMenu);go("تماس با ما",a::rahaContact);
    home.setContentView(scroll);home.show();if(home.getWindow()!=null)home.getWindow().setLayout(-1,-1);
    String due=dueText();if(!due.isEmpty())info("موعد خودرو",due);
  }
  private void info(String title,String msg){new MaterialAlertDialogBuilder(a).setTitle(title).setMessage(msg).setPositiveButton("باشه",null).show();}
  private LinearLayout form(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);l.setPadding(dp(20),dp(8),dp(20),dp(8));return l;}
  private EditText field(LinearLayout l,String hint,String value,int type){EditText e=new EditText(a);e.setHint(hint);e.setText(value);e.setInputType(type);l.addView(e);return e;}
  private String text(EditText e){return e.getText().toString().trim();}
  private String dueText(){StringBuilder b=new StringBuilder();String today=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());String[] keys={"service","insurance","inspection"};String[] labels={"سرویس","بیمه","معاینه فنی"};for(int i=0;i<keys.length;i++){String v=prefs.getString(keys[i],"");if(!v.isEmpty()&&v.compareTo(today)<=0)b.append(labels[i]).append(": ").append(v).append("\n");}return b.toString();}
  private boolean date(String s){if(s.isEmpty())return true;try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);return s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")&&f.parse(s)!=null;}catch(Exception e){return false;}}
  void vehicle(){LinearLayout l=form();EditText name=field(l,"نام خودرو",prefs.getString("car",""),1);EditText km=field(l,"کیلومتر فعلی",prefs.getString("km",""),2);EditText service=field(l,"سرویس بعدی (میلادی YYYY-MM-DD)",prefs.getString("service",""),1);EditText insurance=field(l,"بیمه (میلادی YYYY-MM-DD)",prefs.getString("insurance",""),1);EditText inspection=field(l,"معاینه فنی (میلادی YYYY-MM-DD)",prefs.getString("inspection",""),1);EditText notes=field(l,"سوابق و هزینه‌ها",prefs.getString("notes",""),131073);ScrollView sc=new ScrollView(a);sc.addView(l);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle("مدیریت خودرو").setView(sc).setPositiveButton("ذخیره",null).setNegativeButton("لغو",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{if(!date(text(service))||!date(text(insurance))||!date(text(inspection))){info("تاریخ نامعتبر","تاریخ میلادی را به شکل 2027-01-15 وارد کنید.");return;}prefs.edit().putString("car",text(name)).putString("km",text(km)).putString("service",text(service)).putString("insurance",text(insurance)).putString("inspection",text(inspection)).putString("notes",text(notes)).apply();d.dismiss();}));d.show();}
  private double num(EditText e){String s=text(e).replace('٫','.');StringBuilder b=new StringBuilder();for(char c:s.toCharArray()){int n=Character.digit(c,10);b.append(n>=0?(char)('0'+n):c);}double x=Double.parseDouble(b.toString());if(!Double.isFinite(x)||x<0)throw new IllegalArgumentException();return x;}
  void fuel(){
    new MaterialAlertDialogBuilder(a).setTitle("سوخت خودرو").setItems(new String[]{"برآورد سوخت و هزینهٔ سفر","مصرف واقعی در صد کیلومتر"},(dlg,index)->{
      if(index==0){estimate();return;}
      LinearLayout box=form();EditText km=field(box,"مسافت پیموده‌شده (کیلومتر)","",8194),liters=field(box,"سوخت مصرفی (لیتر)","",8194);
      new MaterialAlertDialogBuilder(a).setTitle("مصرف واقعی").setView(box).setPositiveButton("محاسبه",(d,i)->{
        try{double value=100*num(liters)/num(km);if(!Double.isFinite(value))throw new IllegalArgumentException();info("مصرف در صد کیلومتر",String.format(new Locale("fa"),"%.2f لیتر",value));}catch(Exception e){info("ورودی نامعتبر","مسافت مثبت و سوخت مصرفی را وارد کنید.");}
      }).show();
    }).show();
  }
  private void estimate(){LinearLayout l=form();EditText km=field(l,"مسافت (کیلومتر)","",8194);EditText rate=field(l,"مصرف در صد کیلومتر (لیتر)","",8194);EditText price=field(l,"قیمت هر لیتر (تومان)","",8194);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle("هزینه تقریبی سوخت").setView(l).setPositiveButton("محاسبه",null).setNegativeButton("بستن",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{double liters=num(km)*num(rate)/100;if(text(price).isEmpty()){info("سوخت سفر",String.format(new Locale("fa"),"%.2f لیتر",liters));return;}double cost=liters*num(price);if(!Double.isFinite(cost)||!Double.isFinite(liters))throw new IllegalArgumentException();info("نتیجه",String.format(new Locale("fa"),"سوخت: %.2f لیتر\nهزینه: %,.0f تومان",liters,cost));}catch(Exception e){info("خطا","اعداد معتبر وارد کنید.");}}));d.show();}
  void parking(){new MaterialAlertDialogBuilder(a).setTitle("محل پارک").setItems(new String[]{"ذخیره موقعیت فعلی","نمایش محل ذخیره‌شده","حذف محل پارک"},(d,w)->{if(w==0){android.location.Location loc=a.rahaLocation();if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>120000000000L){info("موقعیت ناموجود","GPS را روشن کنید و پس از دریافت موقعیت تازه دوباره تلاش کنید.");return;}prefs.edit().putString("park",loc.getLatitude()+","+loc.getLongitude()).apply();info("محل پارک","موقعیت ذخیره شد.");}else if(w==1){String p=prefs.getString("park","");if(p.isEmpty()){info("محل پارک","هنوز موقعیتی ذخیره نشده است.");return;}if(home!=null)home.dismiss();Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+p));i.setClass(a,SplashActivity.class);a.startActivity(i);}else{prefs.edit().remove("park").apply();}}).show();}

  private String norm(String s){return s.trim().replace('ي','ی').replace('ك','ک').replace("‌","").replace(" ","").toLowerCase(Locale.ROOT);}
  private SharedPreferences places(){return a.getSharedPreferences("places_rc",0);}
  void lookup(String s){
    for(String name:places().getAll().keySet())if(norm(s).equals(norm(name))){route(name);return;}
    a.rahaQuery(s);
  }
  private void route(String name){
    String[] point=places().getString(name,"").split(",");
    if(point.length!=2)return;
    a.startLocationToPoint(app.organicmaps.sdk.bookmarks.data.MapObject.createMapObject(
      app.organicmaps.sdk.bookmarks.data.FeatureId.EMPTY,app.organicmaps.sdk.bookmarks.data.MapObject.API_POINT,
      name,"دفترچه",Double.parseDouble(point[0]),Double.parseDouble(point[1])));
  }
  void book(){
    java.util.ArrayList<String> options=new java.util.ArrayList<>(places().getAll().keySet());
    java.util.Collections.sort(options);options.add(0,"＋ ثبت اینجا با نام");
    new MaterialAlertDialogBuilder(a).setTitle("دفترچهٔ مکان‌ها").setItems(options.toArray(new String[0]),(dlg,index)->{
      String name=options.get(index);
      if(index>0){
        new MaterialAlertDialogBuilder(a).setTitle(name).setMessage(places().getString(name,"")).setPositiveButton("شروع مسیریابی",(d,i)->route(name))
        .setNeutralButton("حذف",(d,i)->new MaterialAlertDialogBuilder(a).setTitle("حذف "+name+"؟").setPositiveButton("حذف",(v,j)->{places().edit().remove(name).apply();book();}).setNegativeButton("لغو",null).show()).setNegativeButton("بازگشت",(d,i)->book()).show();return;
      }
      android.location.Location loc=a.rahaLocation();
      if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>60000000000L){
        info("موقعیت تازه نداریم","مکان دقیق را روشن کنید و روی نقشه دکمهٔ مکان من را بزنید. بعد از دریافت موقعیت دوباره امتحان کنید.");return;}
      LinearLayout l=form();EditText entry=field(l,"مثلاً خونه علی","",1);
      String point=loc.getLatitude()+","+loc.getLongitude();
      new MaterialAlertDialogBuilder(a).setTitle("ثبت اینجا").setMessage(point+"\nدقت تقریبی "+Math.round(loc.getAccuracy())+" متر").setView(l).setPositiveButton("ذخیره",(d,i)->{
        String key=text(entry);if(norm(key).isEmpty()){info("نام خالی است","برای ذخیره نام بنویسید.");return;}
        for(String old:places().getAll().keySet())if(norm(key).equals(norm(old))){
          new MaterialAlertDialogBuilder(a).setTitle("جایگزینی "+old+"؟").setPositiveButton("جایگزینی",(v,j)->{places().edit().remove(old).putString(key,point).apply();book();}).setNegativeButton("لغو",null).show();return;
        }
        places().edit().putString(key,point).apply();book();
      }).setNegativeButton("لغو",null).show();
    }).setNegativeButton("بستن",null).show();
  }

  void trip(){
    new MaterialAlertDialogBuilder(a).setTitle("ابزارهای سفر").setItems(new String[]{"برنامه و یادداشت سفر","ضبط مسیر روی نقشه","مسیرها و مکان‌های ذخیره‌شده","ارسال موقعیت","محل پارک خودرو","محاسبهٔ سوخت"},(d,i)->{
      switch(i){
        case 0 -> plan();
        case 1 -> a.rahaTracks();
        case 2 -> a.rahaBookmarks();
        case 3 -> sendPosition();
        case 4 -> parking();
        case 5 -> fuel();
      }
    }).setNegativeButton("بستن",null).show();
  }
  void plan(){
    LinearLayout l=form();
    EditText to=field(l,"مقصد یا نام دفترچه",prefs.getString("tripTo",""),1);
    EditText stops=field(l,"توقف‌ها و برنامهٔ سفر",prefs.getString("tripNote",""),131073);
    Runnable save=()->prefs.edit().putString("tripTo",text(to)).putString("tripNote",text(stops)).apply();
    new MaterialAlertDialogBuilder(a).setTitle("برنامهٔ سفر").setView(l).setPositiveButton("ذخیره",(d,i)->save.run())
      .setNeutralButton("جست‌وجوی مقصد",(d,i)->{save.run();if(!text(to).isEmpty())lookup(text(to));}).setNegativeButton("بستن",null).show();
  }
  void sendPosition(){
    android.location.Location loc=a.rahaLocation();
    if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>60000000000L){
      info("موقعیت تازه در دسترس نیست","مکان دقیق را روشن کنید، در نقشه مکان من را بزنید و پس از مشخص شدن موقعیت دوباره تلاش کنید.");return;
    }
    String xy=String.format(Locale.US,"%.6f,%.6f",loc.getLatitude(),loc.getLongitude());
    String bodyText="موقعیت من در رها مسیر\n"+xy+"\nhttps://maps.google.com/?q="+xy;
    new MaterialAlertDialogBuilder(a).setTitle("اشتراک موقعیت فعلی").setMessage(bodyText+"\n\nاین موقعیت ثابت است. گیرنده را در برنامهٔ مقصد انتخاب کنید.")
      .setPositiveButton("پیامک",(d,i)->{
        try{a.startActivity(new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:")).putExtra("sms_body",bodyText));}
        catch(android.content.ActivityNotFoundException|SecurityException ex){info("پیامک در دسترس نیست","از اشتراک با سایر برنامه‌ها استفاده کنید.");}
      }).setNeutralButton("سایر برنامه‌ها",(d,i)->{
        try{a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,bodyText),"ارسال موقعیت"));}
        catch(android.content.ActivityNotFoundException|SecurityException ex){info("ارسال انجام نشد","برنامه‌ای برای اشتراک پیدا نشد.");}
      }).setNegativeButton("لغو",null).show();
  }
}
