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
 private boolean dark;
 private int ink,accent,card;
 private void tile(LinearLayout row,String path,String title,Runnable click){
   LinearLayout box=new LinearLayout(this);
   box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   GradientDrawable back=bg(card,16);
   back.setStroke(dp(1),dark?0xff354258:0xffd5dde6);
   box.setBackground(back);box.setElevation(dp(2));box.setPadding(dp(14),dp(10),dp(14),dp(10));
   box.setMinimumHeight(dp(99));box.setFocusable(true);
   box.setOnClickListener(v->click.run());
   int tone=dark?0xff3085ff:(row.getChildCount()==0?0xff0566dc:0xff09846a);
   View icon=new View(this){
     final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
     final Path shape=androidx.core.graphics.PathParser.createPathFromPathData(path);
     @Override protected void onDraw(Canvas c){
       c.scale(getWidth()/24f,getHeight()/24f);paint.setColor(tone);
       paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.85f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);c.drawPath(shape,paint);
     }
   };
   box.addView(icon,dp(28),dp(28));
   TextView text=label(title,15,ink,true);text.setGravity(Gravity.START);text.setPadding(0,dp(10),0,0);box.addView(text,-1,-2);
   box.setOnTouchListener((v,e)->{boolean down=e.getActionMasked()==MotionEvent.ACTION_DOWN;back.setStroke(dp(down?2:1),down?accent:dark?0xff354258:0xffd5dde6);return false;});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(5),dp(5),dp(5),dp(5));row.addView(box,lp);
 }
 private void action(String key){setResult(RESULT_OK,new Intent().putExtra("portal",key));finish();}
 private void communication(){
   boolean on=RahaNotices.enabled(this);
   new AlertDialog.Builder(this).setTitle("کارت متنی تماس و پیامک")
     .setMessage("فقط روی نقشه نام تماس‌گیرنده یا فرستنده نمایش داده می‌شود. پاسخ به پیام در برنامهٔ پیامک است. دسترسی اعلان‌ها گسترده است. رها اعلان‌ها را ذخیره نمی‌کند. با خاموش کردن کارت‌ها می‌توانید مجوز را هم در تنظیمات گوشی لغو کنید.")
     .setPositiveButton(on?"خاموش کردن":"فعال‌سازی",(d,i)->{
       getSharedPreferences("raha_local",0).edit().putBoolean("notices08",!on).apply();
       if(!on)noticeAccess();
     }).setNeutralButton("دسترسی اعلان‌ها",(d,i)->noticeAccess()).setNegativeButton("بستن",null).show();
 }
 private void noticeAccess(){
   try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}
   catch(ActivityNotFoundException e){Toast.makeText(this,"در تنظیمات گوشی دسترسی به اعلان‌ها را جست‌وجو کنید",Toast.LENGTH_LONG).show();}
 }
 private void destination(){
   Intent i=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .setPackage("com.google.android.googlequicksearchbox")
      .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,"fa-IR")
      .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,"مقصد را بگویید");
   try{startActivityForResult(i,809);}
   catch(ActivityNotFoundException|SecurityException ex){typed("");}
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
   super.onActivityResult(code,result,data);
   if(code!=809||result!=RESULT_OK)return;
   ArrayList<String> texts=data==null?null:data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
   if(texts==null||texts.isEmpty())typed("");else searchPlace(texts.get(0));
 }
 private void typed(String query){
   EditText input=new EditText(this);input.setText(query);input.setHint("نام مقصد");
   new AlertDialog.Builder(this).setTitle("جست‌وجوی متنی مقصد").setMessage("گفتار گوگل در دسترس نیست.").setView(input)
    .setPositiveButton("جست‌وجو",(d,i)->searchPlace(input.getText().toString())).setNegativeButton("لغو",null).show();
 }
 private void searchPlace(String text){
   if(text==null||text.trim().isEmpty())return;
   setResult(RESULT_OK,new Intent().putExtra("portal","search").putExtra("destination",text.trim()));finish();
 }
 private LinearLayout row(LinearLayout wrap){
   LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER);wrap.addView(r,-1,-2);return r;
 }
 @Override protected void onCreate(Bundle b){
   super.onCreate(b);if(getActionBar()!=null)getActionBar().hide();
   if(!MwmApplication.from(this).getOrganicMaps().arePlatformAndCoreInitialized()){finish();return;}
   ScrollView scroll=new ScrollView(this);SharedPreferences pref=getSharedPreferences("raha_local",0);
   dark=pref.getBoolean("night07",(getResources().getConfiguration().uiMode&48)==32);
   ink=dark?0xfff5f7ff:0xff10243b;accent=dark?0xff4094ff:0xff0465df;card=dark?0xff151f32:Color.WHITE;
   int canvas=dark?0xff0b1120:0xfff3f6fa;scroll.setBackgroundColor(canvas);
   getWindow().setStatusBarColor(dark?canvas:0xff18344f);getWindow().setNavigationBarColor(canvas);
   if(android.os.Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets x=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(x.left,x.top,x.right,x.bottom);return in;});
   scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
   wrap.setPadding(dp(12),dp(24),dp(12),dp(26));scroll.addView(wrap);
   LinearLayout top=row(wrap);
   TextView heading=label("رها مسیر",23,ink,true);heading.setGravity(Gravity.START);heading.setPadding(dp(9),0,dp(9),0);
   top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   TextView mode=label(dark?"حالت روز":"حالت شب",14,accent,true);mode.setBackground(bg(card,20));mode.setOnClickListener(v->{pref.edit().putBoolean("night07",!dark).apply();recreate();});top.addView(mode,dp(95),dp(46));
   TextView open=label("ورود به نقشه و مسیریابی",18,Color.WHITE,true);open.setBackground(bg(0xff0666e4,16));open.setOnClickListener(v->map());
   LinearLayout.LayoutParams banner=new LinearLayout.LayoutParams(-1,dp(58));banner.setMargins(dp(5),dp(14),dp(5),dp(8));wrap.addView(open,banner);
   TextView mic=label("جست‌وجوی صوتی مقصد با گوگل",16,accent,true);
   mic.setBackground(bg(card,16));mic.setOnClickListener(v->destination());
   wrap.addView(mic,-1,dp(52));
   LinearLayout r=row(wrap);
   tile(r,"M3 4L8 3L10 8L7 10Q9 15 14 17L16 14L21 16L20 21Q5 20 3 4 M14 3Q21 3 21 10 M14 7Q17 7 17 10","کارت تماس و پیامک",this::communication);
   tile(r,"M2 5L9 2L15 5L22 2V19L15 22L9 19L2 22Z M9 2V19 M15 5V22","نقشه‌های آفلاین",this::maps);
   r=row(wrap);
   tile(r,"M9 5A3 3 0 0 1 15 5V11A3 3 0 0 1 9 11Z M5 10A7 7 0 0 0 19 10 M12 17V22 M9 22H15","صدای راهنمای رها",this::voice);
   tile(r,"M3 17V11L6 4H18L21 11V17Z M3 11H21 M6 14H8 M16 14H18 M5 17V20 M19 17V20","مدیریت خودرو",()->action("car"));
   r=row(wrap);
   tile(r,"M3 21V3H14V21 M2 21H15 M4 10H14 M14 13Q18 11 18 16V18Q21 21 21 17V8L18 4 M21 9H19V6","محاسبه هزینه سفر",()->action("fuel"));
   tile(r,"M7 21V3H14A6 6 0 0 1 14 15H7","محل پارک خودرو",()->action("park"));
   r=row(wrap);
   tile(r,"M12 2A10 10 0 1 1 11.99 2 M12 6V12L16 15","اعلام ساعت",this::clock);
   tile(r,"M4 4H20V21H4Z M8 9H16 M8 13H16 M8 17H13","راهنمای صوتی",this::guide);
   r=row(wrap);
   tile(r,"M4 3H20V22L12 16L4 22Z","مکان‌های دلخواه",()->action("saved"));
   tile(r,"M4 5H20 M4 12H20 M4 19H20 M8 3V7 M16 10V14 M10 17V21","تنظیمات مسیریاب",()->action("settings"));
   r=row(wrap);
   tile(r,"M5 12H19 M12 5V19","ابزارهای بیشتر",this::more);
   tile(r,"M4 4H20V16H12L6 21V16H4Z M8 9H16","تماس با ما",()->action("contact"));
   setContentView(scroll);
   if(b==null && getIntent().getBooleanExtra("guide",false))guide();
 }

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
 @Override protected void onStop(){stopClock();if(speech!=null)speech.stop();super.onStop();}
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
   String[] subjects={"آماده‌سازی نقشه‌های ایران","انتخاب مقصد و شروع حرکت","آزمایش مسیریابی آفلاین","تنظیم صدای مسیر","کارت تماس و پیامک","اعلام ساعت","رفع اشکال و گزارش خطا"};
   String[] details={
    "پیش از سفر به اینترنت وصل شوید و نقشه‌های ایران را باز کنید. شهر را جست‌وجو کنید یا یکی از سه بستهٔ شمال، جنوب و شرق ایران را انتخاب کنید. منطقهٔ شامل شهر مبدأ، مقصد و تمام مناطق بین راه را دانلود کنید. بسته‌ها ممکن است چند شهر را پوشش دهند. تا پایان دانلود صبر کنید.",
    "از صفحهٔ اصلی وارد نقشه شوید. مکان گوشی را روشن کنید و مجوز موقعیت دقیق را بدهید. مقصد را جست‌وجو کنید یا روی نقشه نگه دارید. گزینهٔ مسیر به اینجا را بزنید، مبدأ و حالت خودرو را انتخاب کنید و پس از محاسبه، شروع را بزنید.",
    "بعد از دانلود نقشه‌ها، اینترنت همراه و وای‌فای را خاموش کنید. مکان گوشی روشن بماند. مقصد تازه‌ای در منطقهٔ دانلودشده انتخاب کنید. اگر مسیری پیدا نشد، کامل بودن نقشه‌های بین راه و دسترسی به موقعیت را بررسی کنید.",
    "ابتدا از صفحهٔ اصلی صدای رها را آزمایش کنید. بلندی صدای رسانه و اتصال بلوتوث را بررسی کنید. هنگام مسیریابی، علامت بلندگو نباید بی‌صدا باشد. فرمان گردش هنگام نزدیک شدن به مانور پخش می‌شود. انتخاب مقصد به تنهایی تست پخش فرمان نیست.",
    "برای مشاهدهٔ نام تماس‌گیرنده یا فرستنده روی نقشه، کارت تماس و پیامک را فعال کنید. برای جست‌وجوی صوتی مقصد، گفتار شما ممکن است برای گوگل ارسال شود. مسیریابی و ساعت از ضبط‌های رها استفاده می‌کنند.",
    "برای شنیدن ساعت با صدای ضبط‌شدهٔ رها، اعلام ساعت را بزنید. ساعت و دقیقه از زمان محلی گوشی خوانده می‌شوند. برای خواندن متن راهنما، خروجی گفتار فارسی گوشی را فعال کنید.",
    "اگر برنامه بسته شد، مدل گوشی، نسخهٔ اندروید، نسخهٔ برنامه و آخرین کاری را که انجام دادید ثبت کنید. در صورت سکوت، نتیجهٔ آزمایش صدا و نام محدودهٔ نقشه را هم یادداشت کنید. هنگام رانندگی با گوشی کار نکنید."
   };
   new AlertDialog.Builder(this).setTitle("امکانات و راهنمای صوتی").setItems(subjects,(d,i)->info(subjects[i],details[i])).setNegativeButton("بازگشت",null).show();
 }
 private static String number(int n){
  String[] ones={"صفر","یک","دو","سه","چهار","پنج","شش","هفت","هشت","نه","ده","یازده","دوازده","سیزده","چهارده","پانزده","شانزده","هفده","هجده","نوزده"};
  String[] tens={"","","بیست","سی","چهل","پنجاه"};
  return n<20?ones[n]:tens[n/10]+(n%10==0?"":" و "+ones[n%10]);
 }
  private android.media.MediaPlayer clockPlayer;
 private int clockGeneration;
 private void stopClock(){
   clockGeneration++;
   if(clockPlayer!=null){clockPlayer.release();clockPlayer=null;}
 }
 private void playTime(int h,int m){
   stopClock();
   if(speech!=null)speech.stop();
   int token=clockGeneration;
   int[] sequence=m==0?new int[]{193,h+74,788}:new int[]{193,h+74,187,m+74,194,788};
   new Thread(()->{
     try(java.util.zip.ZipInputStream z=new java.util.zip.ZipInputStream(getAssets().open("raha_clock.zip"))){
       java.util.Map<Integer,java.io.File> data=new java.util.HashMap<>();
       java.util.zip.ZipEntry entry;
       while((entry=z.getNextEntry())!=null){
         int id=Integer.parseInt(entry.getName());
         for(int wanted:sequence)if(id==wanted&&!data.containsKey(id)){
           java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream();
           byte[] b=new byte[8192];int n;
           while((n=z.read(b))!=-1)buffer.write(b,0,n);
           java.io.File clip=new java.io.File(getCacheDir(),"clock07_"+id+".ogg");
           synchronized(RahaPortal.class){
             if(clip.length()!=buffer.size()){
               try(java.io.FileOutputStream output=new java.io.FileOutputStream(clip)){buffer.writeTo(output);}
             }
           }
           data.put(id,clip);
         }
       }
       runOnUiThread(()->nextClip(token,sequence,0,data));
     }catch(Exception ex){runOnUiThread(()->clockError(token));}
   },"raha-clock").start();
 }
 private void clockError(int token){
   if(token!=clockGeneration)return;
   stopClock();Toast.makeText(this,"پخش ساعت با صدای رها انجام نشد",Toast.LENGTH_SHORT).show();
 }
 private void nextClip(int token,int[] seq,int pos,java.util.Map<Integer,java.io.File> clips){
   if(token!=clockGeneration||pos>=seq.length)return;
   try{
     java.io.File audioClip=clips.get(seq[pos]);
     android.media.MediaPlayer p=new android.media.MediaPlayer();clockPlayer=p;
     p.setDataSource(audioClip.getAbsolutePath());
     p.setOnPreparedListener(v->{if(token==clockGeneration)v.start();});
     p.setOnErrorListener((v,w,x)->{clockError(token);return true;});
     p.setOnCompletionListener(v->{if(token==clockGeneration){clockPlayer=null;v.release();nextClip(token,seq,pos+1,clips);}});
     p.prepareAsync();
   }catch(Exception ex){clockError(token);}
 }
 private void clock(){
   java.util.Calendar c=java.util.Calendar.getInstance();
   int h=c.get(java.util.Calendar.HOUR_OF_DAY),m=c.get(java.util.Calendar.MINUTE);
   String t="ساعت "+number(h)+(m==0?"":" و "+number(m)+" دقیقه")+" است";
   Toast.makeText(this,t,Toast.LENGTH_LONG).show();
   playTime(h,m);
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

