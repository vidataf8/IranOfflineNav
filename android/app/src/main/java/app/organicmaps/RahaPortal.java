package app.organicmaps;
import android.app.*;
import app.organicmaps.sdk.downloader.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.*;
import java.util.ArrayList;
import android.widget.*;
import java.util.Locale;

public final class RahaPortal extends Activity {
 private TextToSpeech speech;
 private boolean ready;
 private String pending;
 private final int navy=0xff12354b,teal=0xff00776e;
 private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 private GradientDrawable bg(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
 private TextView label(String t,int size,int color,boolean bold){
   TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);
   if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
 }
 private void tile(LinearLayout row,int glyph,String title,String caption,Runnable click){
   LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
   box.setGravity(Gravity.CENTER);box.setBackground(bg(glyph==0?teal:Color.WHITE,20));
   box.setElevation(dp(2));box.setPadding(dp(6),dp(16),dp(6),dp(16));
   box.setMinimumHeight(dp(glyph==0?110:138));
   box.setClickable(true);box.setFocusable(true);
   android.util.TypedValue val=new android.util.TypedValue();
   if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,val,true)&&android.os.Build.VERSION.SDK_INT>=23)
     box.setForeground(getDrawable(val.resourceId));
   box.setOnClickListener(v->click.run());
   int[] icons={android.R.drawable.ic_menu_directions,android.R.drawable.ic_menu_mapmode,android.R.drawable.ic_lock_silent_mode_off,android.R.drawable.ic_menu_call,android.R.drawable.ic_dialog_email,android.R.drawable.ic_menu_recent_history,android.R.drawable.ic_menu_help,android.R.drawable.ic_menu_preferences,android.R.drawable.ic_menu_info_details};
   ImageView icon=new ImageView(this);icon.setImageResource(icons[glyph]);icon.setColorFilter(glyph==0?Color.WHITE:teal);
   box.addView(icon,dp(34),dp(34));
   box.addView(label(title,18,glyph==0?Color.WHITE:navy,true));
   box.addView(label(caption,14,glyph==0?0xffd6fffa:0xff446079,false));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(6),dp(6),dp(6),dp(6));row.addView(box,lp);
 }
 private LinearLayout row(LinearLayout wrap){
   LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER);wrap.addView(r,-1,-2);return r;
 }
 @Override protected void onCreate(Bundle b){
   super.onCreate(b);if(getActionBar()!=null)getActionBar().hide();
   if(!MwmApplication.from(this).getOrganicMaps().arePlatformAndCoreInitialized()){finish();return;}
   ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xffeff5f8);
   if(android.os.Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets x=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(x.left,x.top,x.right,x.bottom);return in;});
   scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
   wrap.setPadding(dp(12),dp(24),dp(12),dp(26));scroll.addView(wrap);
   wrap.addView(label("رها مسیر",30,navy,true));wrap.addView(label("مسیریاب آفلاین ایران",16,teal,false));
   LinearLayout r=row(wrap);
   tile(r,0,"ورود به نقشه","جست‌وجو و مسیریابی",this::map);
   r=row(wrap);
   tile(r,1,"نقشه‌های ایران","دانلود و مدیریت مناطق",this::maps);
   tile(r,2,"صدای رها","آزمایش راهنمای مسیر",this::voice);
   r=row(wrap);
   tile(r,3,"تماس صوتی","نام یا شماره",()->contact(false));
   tile(r,4,"پیامک صوتی","دیکته و بازبینی",()->contact(true));
   r=row(wrap);
   tile(r,5,"اعلام ساعت","شنیدن ساعت گوشی",this::clock);
   tile(r,6,"امکانات و راهنما","آموزش متنی و صوتی",this::guide);
   r=row(wrap);
   tile(r,7,"ابزارها و تنظیمات","خودرو، پارکینگ، علاقه‌مندی‌ها و تنظیمات",this::more);
   setContentView(scroll);
   if(b==null && getIntent().getBooleanExtra("guide",false))guide();
 }
 private void contact(boolean sms){startActivity(new Intent(this,RahaVoiceContact.class).putExtra("sms",sms));}
 private void say(String s){
   pending=s;
   if(speech==null){
     speech=new TextToSpeech(getApplicationContext(),code->runOnUiThread(()->{
       if(isFinishing()||speech==null)return;
       ready=code==TextToSpeech.SUCCESS&&speech.setLanguage(new Locale("fa","IR"))>=0;
       if(ready)say(pending);else Toast.makeText(this,"صدای فارسی سیستم نصب نیست. متن را بخوانید یا صدای فارسی گوشی را نصب کنید.",Toast.LENGTH_LONG).show();
     }));
   }else if(ready){if(!s.isEmpty())speech.speak(s,TextToSpeech.QUEUE_FLUSH,null,"raha_help");}
   else Toast.makeText(this,"صدای فارسی گوشی آماده نیست.",Toast.LENGTH_LONG).show();
 }
 @Override protected void onStop(){if(speech!=null)speech.stop();super.onStop();}
 @Override protected void onDestroy(){if(speech!=null){speech.shutdown();speech=null;}super.onDestroy();}
 private void info(String title,String content){
  AlertDialog dlg=new AlertDialog.Builder(this).setTitle(title).setMessage(content).setPositiveButton("بستن",null)
    .setNeutralButton("خواندن راهنما",null).setNegativeButton("توقف صدا",null).create();
  dlg.setOnDismissListener(d->{if(speech!=null)speech.stop();pending="";});
  dlg.show();
  dlg.getButton(-3).setOnClickListener(v->say(content));
  dlg.getButton(-2).setOnClickListener(v->{pending="";if(speech!=null)speech.stop();});
 }
 private void guide(){
   String[] subjects={"آماده‌سازی نقشه‌های ایران","انتخاب مقصد و شروع حرکت","آزمایش مسیریابی آفلاین","تنظیم صدای مسیر","تماس و پیامک صوتی","اعلام ساعت","رفع اشکال و گزارش خطا"};
   String[] details={
    "پیش از سفر به اینترنت وصل شوید و نقشه‌های ایران را باز کنید. شهر را جست‌وجو کنید یا یکی از سه بستهٔ شمال، جنوب و شرق ایران را انتخاب کنید. منطقهٔ شامل شهر مبدأ، مقصد و تمام مناطق بین راه را دانلود کنید. بسته‌ها ممکن است چند شهر را پوشش دهند. تا پایان دانلود صبر کنید.",
    "از صفحهٔ اصلی وارد نقشه شوید. مکان گوشی را روشن کنید و مجوز موقعیت دقیق را بدهید. مقصد را جست‌وجو کنید یا روی نقشه نگه دارید. گزینهٔ مسیر به اینجا را بزنید، مبدأ و حالت خودرو را انتخاب کنید و پس از محاسبه، شروع را بزنید.",
    "بعد از دانلود نقشه‌ها، اینترنت همراه و وای‌فای را خاموش کنید. مکان گوشی روشن بماند. مقصد تازه‌ای در منطقهٔ دانلودشده انتخاب کنید. اگر مسیری پیدا نشد، کامل بودن نقشه‌های بین راه و دسترسی به موقعیت را بررسی کنید.",
    "ابتدا از صفحهٔ اصلی صدای رها را آزمایش کنید. بلندی صدای رسانه و اتصال بلوتوث را بررسی کنید. هنگام مسیریابی، علامت بلندگو نباید بی‌صدا باشد. فرمان گردش هنگام نزدیک شدن به مانور پخش می‌شود. انتخاب مقصد به تنهایی تست پخش فرمان نیست.",
    "تماس صوتی یا پیامک صوتی را انتخاب کنید. نام مخاطب را دقیقاً مانند دفترچه تلفن بگویید یا شماره را وارد کنید. برای پیامک، متن را جداگانه بگویید. نام، شماره و متن را بررسی و سپس در برنامهٔ گوشی تأیید کنید. گفتار فارسی ممکن است به اینترنت نیاز داشته باشد.",
    "برای شنیدن ساعت با صدای فارسی سیستم، اعلام ساعت را بزنید. ساعت و دقیقه از زمان محلی گوشی خوانده می‌شوند. برای خواندن متن راهنما، خروجی گفتار فارسی گوشی را فعال کنید.",
    "اگر برنامه بسته شد، مدل گوشی، نسخهٔ اندروید، نسخهٔ برنامه و آخرین کاری را که انجام دادید ثبت کنید. در صورت سکوت، نتیجهٔ آزمایش صدا و نام محدودهٔ نقشه را هم یادداشت کنید. هنگام رانندگی با گوشی کار نکنید."
   };
   new AlertDialog.Builder(this).setTitle("امکانات و راهنمای صوتی").setItems(subjects,(d,i)->info(subjects[i],details[i])).setNegativeButton("بازگشت",null).show();
 }
 private static String number(int n){
  String[] ones={"صفر","یک","دو","سه","چهار","پنج","شش","هفت","هشت","نه","ده","یازده","دوازده","سیزده","چهارده","پانزده","شانزده","هفده","هجده","نوزده"};
  String[] tens={"","","بیست","سی","چهل","پنجاه"};
  return n<20?ones[n]:tens[n/10]+(n%10==0?"":" و "+ones[n%10]);
 }
 private void clock(){
   java.util.Calendar c=java.util.Calendar.getInstance();
   int h=c.get(java.util.Calendar.HOUR_OF_DAY),m=c.get(java.util.Calendar.MINUTE);
   String t="ساعت "+number(h)+(m==0?"":" و "+number(m)+" دقیقه")+" است";
   Toast.makeText(this,t,Toast.LENGTH_LONG).show();
   say(t);
 }
 private void map(){finish();}
 private void more(){setResult(RESULT_OK);finish();}
 private static final String[] cities={"تهران","کرج","صالحیه","رباط‌کریم","اسلامشهر","شهریار","قم","مشهد","اصفهان","تبریز","شیراز","اهواز","رشت","اراک","اردبیل","ارومیه","ایلام","بجنورد","بندرعباس","بوشهر","بیرجند","خرم‌آباد","زاهدان","زنجان","ساری","سمنان","سنندج","شهرکرد","قزوین","کرمان","کرمانشاه","گرگان","همدان","یاسوج","یزد","کیش","قشم","چابهار","کاشان","دزفول","بابل","آمل","نیشابور","سبزوار","مراغه","بروجرد","آبادان","بندر انزلی"};
 private static final double[][] points={{35.689,51.389},{35.83,50.99},{35.60,51.16},{35.48,51.08},{35.54,51.23},{35.66,51.06},{34.64,50.88},{36.30,59.60},{32.65,51.67},{38.08,46.29},{29.61,52.53},{31.32,48.68},{37.28,49.58},{34.09,49.69},{38.25,48.30},{37.55,45.07},{33.64,46.42},{37.47,57.33},{27.18,56.27},{28.92,50.84},{32.87,59.22},{33.49,48.35},{29.50,60.86},{36.67,48.48},{36.56,53.06},{35.57,53.40},{35.31,46.99},{32.33,50.86},{36.27,50.00},{30.28,57.08},{34.31,47.06},{36.84,54.43},{34.80,48.51},{30.67,51.59},{31.90,54.36},{26.54,53.98},{26.96,56.27},{25.29,60.64},{33.98,51.44},{32.38,48.40},{36.55,52.68},{36.47,52.35},{36.21,58.80},{36.21,57.68},{37.39,46.24},{33.90,48.75},{30.34,48.30},{37.47,49.46}};
 private void maps(){
   AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("نقشهٔ آفلاین شهرهای ایران");
   String[] labels={"شمال ایران","جنوب ایران","شرق ایران"};
   String[] ids={"Iran_North","Iran_South","Iran_East"};
   ArrayList<String> options=new ArrayList<>(java.util.Arrays.asList(labels));
   options.addAll(java.util.Arrays.asList(cities));
   ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(options));
   LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(8),dp(16),dp(8));
   EditText search=new EditText(this);search.setHint("جست‌وجوی شهر");box.addView(search);
   ListView list=new ListView(this);list.setAdapter(adapter);box.addView(list,-1,dp(280));
   search.addTextChangedListener(new android.text.TextWatcher(){
     public void beforeTextChanged(CharSequence s,int start,int count,int after){}
     public void onTextChanged(CharSequence s,int start,int before,int count){String q=s.toString().trim().replace("‌","").replace(" ","").replace('ي','ی').replace('ك','ک');
      adapter.setNotifyOnChange(false);adapter.clear();
      for(String option:options)if(option.replace("‌","").replace(" ","").contains(q))adapter.add(option);
      adapter.notifyDataSetChanged();}
     public void afterTextChanged(android.text.Editable e){}
   });
   list.setOnItemClickListener((parent,view,position,id)->{
     String city=adapter.getItem(position);int k=java.util.Arrays.asList(cities).indexOf(city);
     int j=java.util.Arrays.asList(labels).indexOf(city);
     if(k<0&&j<0)return;
     String region=j>=0?ids[j]:MapManager.nativeFindCountry(points[k][0],points[k][1]);
     if(region==null||region.isEmpty()){info("نقشه پیدا نشد","فهرست همهٔ مناطق را باز کنید و ایران را جست‌وجو کنید.");return;}
     int index=java.util.Arrays.asList(ids).indexOf(region);
     if(index<0){info("بررسی محدوده","محدودهٔ شهر تغییر کرده است. از فهرست همهٔ مناطق استفاده کنید.");return;}
     CountryItem item=CountryItem.fill(region);
     String status=switch(item.status){
       case CountryItem.STATUS_DONE->"دانلود شده";
       case CountryItem.STATUS_UPDATABLE->"قابل به‌روزرسانی";
       case CountryItem.STATUS_PROGRESS,CountryItem.STATUS_ENQUEUED,CountryItem.STATUS_APPLYING->"در حال دریافت یا نصب";
       case CountryItem.STATUS_FAILED->"خطا در دانلود";
       default->"نیاز به دریافت";
     };
     AlertDialog.Builder detail=new AlertDialog.Builder(this).setTitle(city).setMessage("بستهٔ منطقهٔ "+labels[index]+"\n"+status+"\n"+String.format(new Locale("fa"),"حجم کل %.1f مگابایت",item.totalSize/1048576.0)+"\nاین بسته ممکن است چند شهر را پوشش دهد. برای سفر بین‌شهری مناطق بین راه را هم دریافت کنید.").setNegativeButton("بازگشت",null);
     if(item.status==CountryItem.STATUS_DOWNLOADABLE||item.status==CountryItem.STATUS_FAILED)
       detail.setPositiveButton("دانلود با اینترنت",(d,w)->{
         if(!MapManager.nativeHasSpaceToDownloadCountry(region)){Toast.makeText(this,"فضای کافی ندارید.",Toast.LENGTH_LONG).show();return;}
         if(item.status==CountryItem.STATUS_FAILED)MapManager.retryDownload(region);else MapManager.startDownload(region);
         downloads();
       });
     if(item.status==CountryItem.STATUS_UPDATABLE)detail.setPositiveButton("به‌روزرسانی با اینترنت",(d,w)->{MapManager.startUpdate(region);downloads();});
     detail.setNeutralButton("مدیریت دانلودها",(d,w)->downloads()).show();
   });
   b.setView(box).setPositiveButton("همهٔ مناطق",(d,w)->downloads()).setNegativeButton("بازگشت",null).show();
 }
 private void downloads(){startActivity(new Intent(this,app.organicmaps.downloader.DownloaderActivity.class));}
 private void voice(){RahaRouteAudio.settings(this);}

}

