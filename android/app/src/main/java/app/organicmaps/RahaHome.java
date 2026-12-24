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
    go("شروع مسیریابی آفلاین",a::rahaMapSearch);go("دانلود نقشه‌ها",a::rahaMaps);go("راهنمای استفاده از برنامه",a::rahaGuide);
    section("خودرو و سفر");button(body,"مدیریت خودرو و موعد سرویس",this::vehicle);button(body,"محاسبه هزینه سوخت",this::fuel);button(body,"محل پارک خودرو",this::parking);
    go("مکان‌های موردعلاقه",a::rahaBookmarks);go("ضبط مسیر",a::rahaTracks);go("اشتراک موقعیت",a::rahaShare);
    section("تنظیمات و اطلاعات");go("تنظیمات مسیریاب",a::rahaSettings);
    button(body,"تنظیم صفحه شروع",()->new MaterialAlertDialogBuilder(a).setTitle("صفحه شروع").setSingleChoiceItems(new String[]{"منوی اصلی","مستقیم نقشه"},prefs.getBoolean("direct_map",false)?1:0,(d,w)->{prefs.edit().putBoolean("direct_map",w==1).apply();d.dismiss();}).show());
    go("امکانات برنامه",a::rahaFeatures);button(body,"سایر برنامه‌های ما",()->info("سایر برنامه‌های ما","رها جون و همه‌چی‌دان؛ لینک رسمی پس از انتشار اضافه می‌شود."));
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
  private void vehicle(){LinearLayout l=form();EditText name=field(l,"نام خودرو",prefs.getString("car",""),1);EditText km=field(l,"کیلومتر فعلی",prefs.getString("km",""),2);EditText service=field(l,"سرویس بعدی (میلادی YYYY-MM-DD)",prefs.getString("service",""),1);EditText insurance=field(l,"بیمه (میلادی YYYY-MM-DD)",prefs.getString("insurance",""),1);EditText inspection=field(l,"معاینه فنی (میلادی YYYY-MM-DD)",prefs.getString("inspection",""),1);EditText notes=field(l,"سوابق و هزینه‌ها",prefs.getString("notes",""),131073);ScrollView sc=new ScrollView(a);sc.addView(l);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle("مدیریت خودرو").setView(sc).setPositiveButton("ذخیره",null).setNegativeButton("لغو",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{if(!date(text(service))||!date(text(insurance))||!date(text(inspection))){info("تاریخ نامعتبر","تاریخ میلادی را به شکل 2027-01-15 وارد کنید.");return;}prefs.edit().putString("car",text(name)).putString("km",text(km)).putString("service",text(service)).putString("insurance",text(insurance)).putString("inspection",text(inspection)).putString("notes",text(notes)).apply();d.dismiss();}));d.show();}
  private double num(EditText e){String s=text(e).replace('٫','.');StringBuilder b=new StringBuilder();for(char c:s.toCharArray()){int n=Character.digit(c,10);b.append(n>=0?(char)('0'+n):c);}double x=Double.parseDouble(b.toString());if(!Double.isFinite(x)||x<0)throw new IllegalArgumentException();return x;}
  private void fuel(){LinearLayout l=form();EditText km=field(l,"مسافت (کیلومتر)","",8194);EditText rate=field(l,"مصرف در صد کیلومتر (لیتر)","",8194);EditText price=field(l,"قیمت هر لیتر (تومان)","",8194);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle("هزینه تقریبی سوخت").setView(l).setPositiveButton("محاسبه",null).setNegativeButton("بستن",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{double liters=num(km)*num(rate)/100;double cost=liters*num(price);if(!Double.isFinite(cost)||!Double.isFinite(liters))throw new IllegalArgumentException();info("نتیجه",String.format(Locale.US,"سوخت: %.2f لیتر\nهزینه: %,.0f تومان",liters,cost));}catch(Exception e){info("خطا","اعداد معتبر وارد کنید.");}}));d.show();}
  private void parking(){new MaterialAlertDialogBuilder(a).setTitle("محل پارک").setItems(new String[]{"ذخیره موقعیت فعلی","نمایش محل ذخیره‌شده","حذف محل پارک"},(d,w)->{if(w==0){android.location.Location loc=a.rahaLocation();if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>120000000000L){info("موقعیت ناموجود","GPS را روشن کنید و پس از دریافت موقعیت تازه دوباره تلاش کنید.");return;}prefs.edit().putString("park",loc.getLatitude()+","+loc.getLongitude()).apply();info("محل پارک","موقعیت ذخیره شد.");}else if(w==1){String p=prefs.getString("park","");if(p.isEmpty()){info("محل پارک","هنوز موقعیتی ذخیره نشده است.");return;}home.dismiss();Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+p));i.setClass(a,SplashActivity.class);a.startActivity(i);}else{prefs.edit().remove("park").apply();}}).show();}
}
