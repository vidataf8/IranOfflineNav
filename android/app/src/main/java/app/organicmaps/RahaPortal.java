package app.organicmaps;
import android.app.*;
import app.organicmaps.sdk.downloader.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import app.organicmaps.downloader.MapManagerHelper;
import android.view.*;
import java.util.ArrayList;
import android.widget.*;
import java.util.Locale;

public final class RahaPortal extends Activity {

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
 private void destination(){
   Intent i=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE,false).setPackage("com.google.android.googlequicksearchbox")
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
   new AlertDialog.Builder(this).setTitle("جست‌وجوی متنی مقصد").setMessage("نام مقصد یا نام ذخیره‌شده در دفترچه را بنویسید.").setView(input)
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
   ImageView pic=new ImageView(this);pic.setImageResource(R.drawable.raha_portrait);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
   pic.setBackground(bg(card,32));pic.setClipToOutline(true);top.addView(pic,dp(60),dp(60));
   TextView heading=label("رها مسیر",23,ink,true);heading.setGravity(Gravity.START);heading.setPadding(dp(9),0,dp(9),0);
   top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   TextView mode=label(dark?"حالت روز":"حالت شب",14,accent,true);mode.setBackground(bg(card,20));mode.setOnClickListener(v->{pref.edit().putBoolean("night07",!dark).apply();recreate();});top.addView(mode,dp(95),dp(46));
   TextView open=label("شروع مسیریابی آفلاین",18,Color.WHITE,true);open.setBackground(bg(0xff0666e4,16));open.setOnClickListener(v->map());
   LinearLayout.LayoutParams banner=new LinearLayout.LayoutParams(-1,dp(58));banner.setMargins(dp(5),dp(14),dp(5),dp(8));wrap.addView(open,banner);
   TextView mic=label("جست‌وجوی صوتی مقصد با گوگل",16,accent,true);
   mic.setBackground(bg(card,16));mic.setOnClickListener(v->destination());
   LinearLayout searches=row(wrap);
   TextView txt=label("جست‌وجوی متنی",15,ink,true);txt.setBackground(bg(card,14));txt.setOnClickListener(v->typed(""));
   mic.setText("جست‌وجوی صوتی گوگل");mic.setTextSize(14);
   for(TextView t:new TextView[]{txt,mic}){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(56),1);params.setMargins(dp(5),dp(4),dp(5),dp(6));searches.addView(t,params);}
   TextView sos=label("امداد جاده‌ای و شماره‌های ضروری",16,dark?0xffff9999:0xffac1525,true);
   sos.setBackground(bg(dark?0xff391920:0xffffe8eb,14));
   sos.setOnClickListener(v->roadHelp());
   LinearLayout.LayoutParams helpParams=new LinearLayout.LayoutParams(-1,dp(52));
   helpParams.setMargins(dp(5),dp(5),dp(5),dp(6));wrap.addView(sos,helpParams);
   LinearLayout r=row(wrap);
   tile(r,"M4 3H20V21H4Z M2 7H6 M2 12H6 M2 17H6 M10 8H16 M10 13H16","دفترچهٔ مکان‌ها",()->action("book"));
   tile(r,"M2 5L9 2L15 5L22 2V19L15 22L9 19L2 22Z M9 2V19 M15 5V22","دانلود نقشه",this::maps);
   r=row(wrap);
   tile(r,"M2 8H22V20H2Z M8 8V4H16V8 M6 8V20 M18 8V20","ابزارهای سفر",()->action("trip"));
   tile(r,"M3 17V11L6 4H18L21 11V17Z M3 11H21 M6 14H8 M16 14H18 M5 17V20 M19 17V20","سرویس خودرو",()->action("car"));
   r=row(wrap);
   tile(r,"M3 21V3H14V21 M2 21H15 M4 10H14 M14 13Q18 11 18 16V18Q21 21 21 17V8L18 4 M21 9H19V6","مصرف و هزینهٔ سوخت",()->action("fuel"));
   tile(r,"M3 4H21L23 17H1Z M12 15V7L8 11 M12 7L16 11","نمایش روی شیشه",()->action("hud"));
   r=row(wrap);
   tile(r,"M12 22Q4 14 4 9A8 8 0 1 1 20 9Q20 14 12 22 M12 6A3 3 0 1 1 11.99 6","ارسال موقعیت",()->action("share"));
   tile(r,"M4 4H20V21H4Z M8 9H16 M8 13H16 M8 17H13","راهنمای برنامه",this::guide);
   r=row(wrap);
   tile(r,"M4 3H20V22L12 16L4 22Z","مکان‌های منتخب",()->action("saved"));
   tile(r,"M4 5H20 M4 12H20 M4 19H20 M8 3V7 M16 10V14 M10 17V21","تنظیمات مسیریاب",()->action("settings"));
   r=row(wrap);
   tile(r,"M12 22Q3 13 4 9A8 8 0 1 1 20 9Q20 14 12 22 M9 9H15 M12 6V12","مکان‌های ضروری",()->{
     String[] names={"پمپ بنزین","جایگاه گاز","بیمارستان","داروخانه","پارکینگ","تعمیرگاه","خودپرداز","سرویس بهداشتی"};
     new AlertDialog.Builder(this).setTitle("مکان‌های ضروری").setItems(names,(d,i)->searchPlace(names[i])).show();
   });
   tile(r,"M4 4H20V16H12L6 21V16H4Z M8 9H16","تماس با ما",()->action("contact"));
   setContentView(scroll);
   if(b==null && getIntent().getBooleanExtra("guide",false))guide();
 }

 private void info(String title,String content){
   new AlertDialog.Builder(this).setTitle(title).setMessage(content).setPositiveButton("بستن",null).show();
 }
 private void roadHelp(){
   String[][] contacts={
     {"هلال احمر • امداد و نجات","112"},
     {"اورژانس پزشکی","115"},
     {"پلیس","110"},
     {"آتش‌نشانی","125"},
     {"وضعیت راه‌ها و ترافیک","141"},
     {"امداد خودرو ایران","096440"},
     {"امداد خودرو سایپا","096550"}
   };
   ScrollView sc=new ScrollView(this);sc.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
   LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
   list.setPadding(dp(12),dp(10),dp(12),dp(12));sc.addView(list);
   sc.setBackgroundColor(dark?0xff0b1120:0xfff3f6fa);
   list.addView(label("با انتخاب هر شماره، شماره‌گیر گوشی باز می‌شود. برای تماس دکمهٔ تماس گوشی را بزنید.",14,ink,false));
   for(int j=0;j<contacts.length;j++){
     if(j==0||j==4){
       TextView group=label(j==0?"خدمات اضطراری":"راه و خودرو",16,accent,true);
       group.setPadding(0,dp(12),0,dp(6));list.addView(group);
     }
     String name=contacts[j][0],number=contacts[j][1];
     StringBuilder digits=new StringBuilder();
     for(char digit:number.toCharArray())digits.append((char)('۰'+(digit-'0')));
     LinearLayout line=row(list);line.setBackground(bg(card,12));line.setMinimumHeight(dp(58));
     line.setPadding(dp(10),dp(6),dp(10),dp(6));
     ((LinearLayout.LayoutParams)line.getLayoutParams()).bottomMargin=dp(6);
     TextView title=label(name,15,ink,true);title.setGravity(Gravity.START);
     line.addView(title,new LinearLayout.LayoutParams(0,-2,1));
     TextView phone=label(digits.toString(),21,j<4?(dark?0xffff9999:0xffac1525):accent,true);
     phone.setTextDirection(View.TEXT_DIRECTION_LTR);line.addView(phone);
     line.setFocusable(true);line.setContentDescription(name+"، "+digits+"، باز کردن شماره‌گیر");
     line.setOnClickListener(v->{
       try{startActivity(new Intent(Intent.ACTION_DIAL,android.net.Uri.fromParts("tel",number,null)));}
       catch(ActivityNotFoundException|SecurityException e){
         Toast.makeText(this,"شماره‌گیر در دسترس نیست. شماره را دستی وارد کنید.",Toast.LENGTH_LONG).show();
       }
     });
   }
   new AlertDialog.Builder(this).setTitle("امداد جاده‌ای و شماره‌های ضروری").setView(sc).setNegativeButton("بستن",null).show();
 }
 private void guide(){
   String[] subjects={"انتخاب نقشهٔ مناسب سفر","رفع خطای فضای نقشه","ابزارهای سفر","اشتراک موقعیت با پیامک","امداد جاده‌ای و شماره‌های ضروری","دانلود نقشه","شروع مسیریابی آفلاین","جست‌وجوی متنی و صوتی","دفترچهٔ مکان‌ها","مکان‌های منتخب","مکان‌های ضروری","هشدار گردش و دوربین","سرویس خودرو","مصرف و هزینهٔ سوخت","نمایش روی شیشه","تنظیمات و ظاهر","تماس با ما و رفع اشکال"};
   String[] details={
    "بسته‌ها منطقه‌ای هستند و برای هر شهر فایل جدا نداریم. برای تهران، کرج، صالحیه و رباط‌کریم بستهٔ شمال را انتخاب کنید.\n\n"+areas+"\n\nبرای سفر بین‌شهری مبدأ، مقصد و همهٔ مناطق مسیر را بگیرید. مثلاً برای تهران به مشهد از مسیر سمنان، شمال و شرق لازم است. اگر مسیر برگشت یا جایگزین مشخص نیست کل ایران را بگیرید. پیش از سفر در حالت آفلاین یک مسیر آزمایشی بسازید.",
    "عدد فضای آزاد در دانلود نقشه مربوط به محل واقعی ذخیرهٔ نقشه است. علامت به‌روزرسانی کنار ایران لزوماً به معنی نبود نقشه نیست. اگر با وجود فضای کافی خطا دیدید، از منوی دانلود یک بخش را انتخاب کنید. وضعیت کارت حافظه و محل ذخیره را در تنظیمات و اتصال اینترنت را بررسی کنید. بدون اطمینان از دریافت مجدد، نقشهٔ قبلی یا داده‌های برنامه را پاک نکنید.",
    "در ابزارهای سفر، نام مقصد و یادداشت توقف‌ها را بنویسید. جست‌وجوی مقصد نام دفترچه را هم می‌شناسد. یادداشت‌ها خودکار به مسیر اضافه نمی‌شوند. از همین بخش می‌توانید مسیر را ضبط کنید، محل پارک را ذخیره کنید یا سوخت را حساب کنید.",
    "روی نقشه مکان من را بزنید و پس از مشخص شدن مکان، از منوی اصلی ارسال موقعیت را باز کنید. مختصات و لینک را بررسی کنید. پیامک یا سایر برنامه‌ها را بزنید و گیرنده را خودتان انتخاب کنید. تا تأیید شما چیزی ارسال نمی‌شود. موقعیت ثابت است و با حرکت تغییر نمی‌کند. برای پیامک شبکهٔ تلفن لازم است و ممکن است هزینه داشته باشد.",
    "شماره‌ها بدون اینترنت نمایش داده می‌شوند. برای امداد و نجات هلال احمر و برای مصدوم اورژانس پزشکی را انتخاب کنید. برای خرابی خودرو از بخش راه و خودرو استفاده کنید. تماس از شماره‌گیر گوشی با تأیید خودتان انجام می‌شود و به شبکهٔ تلفن نیاز دارد. موقعیت شما از این صفحه ارسال نمی‌شود.",
    "قبل از سفر با اینترنت گزینهٔ دانلود کامل ایران را بزنید. هر سه بخش با هم به صف می‌روند. در مدیریت دانلودها پایان دریافت را بررسی کنید. نقشهٔ پایهٔ جهان برای مرور است. برای جزئیات و مسیریابی خارج از ایران، نقشهٔ مقصد و کشورهای بین راه را هم از فهرست جهان بگیرید.",
    "موقعیت دقیق را فعال کنید و در نقشه روی مقصد نگه دارید. شروع مسیریابی، نوع خودرو و سپس شروع را انتخاب کنید. برای آزمایش، پس از دریافت نقشه‌ها اینترنت را قطع کنید و یک مسیر تازه بسازید. موقعیت گوشی روشن بماند.",
    "در خانه نام مقصد را تایپ کنید یا با اینترنت دکمهٔ گفتار گوگل را بزنید. صدا ممکن است برای گوگل ارسال شود. در نبود برنامهٔ گوگل از متن استفاده کنید. نتیجه را روی نقشه بررسی کنید.",
    "در محل مورد نظر، با موقعیت تازه، ثبت اینجا را بزنید و نامی مثل خونه علی بنویسید. همان نام را در جست‌وجوی متنی خانه وارد کنید یا مستقیماً از دفترچه انتخاب کنید. نام تکراری با تأیید شما جایگزین می‌شود. اطلاعات روی همین دستگاه می‌ماند.",
    "برای ذخیرهٔ یک نقطهٔ دیگر، آن را روی نقشه انتخاب و نشانک را بزنید. فهرست نشانک‌ها را از مکان‌های منتخب باز کنید. برای جست‌وجو با نام اختصاصی از دفترچه کمک بگیرید.",
    "نوع مکان مثل پمپ بنزین را انتخاب کنید. نتایج را از نظر فاصله و جهت بررسی کنید، سپس مقصد را انتخاب کنید. داده‌ها به پوشش و زمان آخرین دریافت نقشه بستگی دارند.",
    "راهنمای ضبط‌شده در مسیر فعال برای گردش و خروجی، در صورت وجود فاصلهٔ کافی، از حدود ۳۰۰ متر قبل و دوباره نزدیک ۴۰ متر پخش می‌شود. در مسیرهای کوتاه هشدار اول ممکن است نزدیک‌تر باشد. برای دوربین ثبت‌شده در مسیر، از حدود ۴۰۰ متر پیام تصویری و صدای «سرعت خود را کاهش دهید» پخش می‌شود. هشدار به دادهٔ نقشه، موقعیت و روشن بودن صدا و هشدار دوربین وابسته است. پوشش همهٔ دوربین‌ها تضمین نمی‌شود.",
    "نام خودرو، کارکرد، موعد سرویس، بیمه و معاینه را ثبت کنید. تاریخ میلادی را به شکل 2027-01-15 وارد کنید. سوابق را در یادداشت‌ها بنویسید و ذخیره کنید. یادآور خودکار ندارد.",
    "برای برآورد سفر، مسافت و مصرف در صد کیلومتر را وارد کنید. قیمت هر لیتر به تومان اختیاری است. برای محاسبهٔ مصرف واقعی، مسافت بین دو بار پر کردن باک و لیتر سوخت دفعهٔ دوم را بدهید.",
    "برای بازتاب روی شیشه، پیش از حرکت گوشی را ثابت کنید. برای دیدن گردش بعدی در مسیر خودرو، کادر فلش گردش را نگه دارید. دکمهٔ آینه تصویر را معکوس می‌کند. خط تیره یعنی دادهٔ تازه نداریم. با خروج به نقشه بازگردید.",
    "دکمهٔ روز و شب رنگ منو و کادرهای مسیر را عوض می‌کند. برای تغییر واحدها و ظاهر خود نقشه وارد تنظیمات مسیریاب شوید.",
    "از تماس با ما ایمیل پشتیبانی را باز کنید. مدل گوشی، نسخه، منطقه و مراحل خطا را بدون نشانی خصوصی بنویسید. در صورت خطای مسیر، دریافت کامل نقشه و مجوز مکان را بررسی کنید."
   };
   new AlertDialog.Builder(this).setTitle("راهنمای رها مسیر").setItems(subjects,(d,i)->info(subjects[i],details[i])).setNegativeButton("بازگشت",null).show();
 }
 private void map(){finish();}
 private static final String areas="شمال • تهران، البرز، قم، قزوین، سمنان، زنجان، گیلان، مازندران، گلستان، اردبیل، آذربایجان شرقی و غربی\n\nجنوب • اصفهان، فارس، مرکزی، لرستان، ایلام، بوشهر، همدان، خوزستان، کهگیلویه و بویراحمد، چهارمحال و بختیاری و هرمزگان\n\nشرق • سه استان خراسان، یزد، کرمان و سیستان و بلوچستان\n\nکردستان و کرمانشاه در محدودهٔ دو بستهٔ شمال و جنوب هستند. برای پوشش کامل هر دو را بگیرید.";
 private static final String[] regions={"Iran_North","Iran_South","Iran_East"};
 private static final String[] labels={"شمال • تهران و البرز","جنوب • اصفهان و فارس","شرق • مشهد و کرمان"};
 private static String size(long n){return String.format(new Locale("fa"),"%.1f مگابایت",n/1048576.0);}
 private void maps(){
   long total=0;String[] choices=new String[7];
   for(int i=0;i<3;i++){
     CountryItem item=CountryItem.fill(regions[i]);
     String status=switch(item.status){
       case CountryItem.STATUS_DONE -> "آماده";
       case CountryItem.STATUS_PROGRESS,CountryItem.STATUS_APPLYING,CountryItem.STATUS_ENQUEUED -> "در صف یا در حال دریافت";
       case CountryItem.STATUS_UPDATABLE -> "به‌روزرسانی";
       case CountryItem.STATUS_FAILED -> "تلاش دوباره";
       default -> "دانلود";
     };
     total+=item.totalSize;
     choices[i+1]=labels[i]+"\n"+status+" • "+size(item.totalSize);
   }
   long free=MapManagerHelper.mapSpace();
   choices[0]="دانلود کامل ایران • "+size(total);
   choices[4]="راهنمای پوشش استان‌ها";
   choices[5]="مدیریت دانلود و نقشه‌های جهان";
   choices[6]="رفع خطای فضای نقشه";
   new AlertDialog.Builder(this).setTitle("نقشه‌های آفلاین\n"+(free>=0?"فضای آزاد "+size(free):"فضای نقشه نامشخص است"))
    .setItems(choices,(d,i)->{
      if(i==5)downloads();else if(i==4)info("پوشش نقشه‌ها",areas);
      else if(i==6)info("بررسی حافظه","فضای محل نقشه و قابل نوشتن بودن آن بررسی می‌شود. اگر فضای کافی دارید، به‌روزرسانی را برای یک منطقه امتحان کنید. در صورت تداوم خطا، محل ذخیره در تنظیمات و اتصال شبکه را بررسی کنید.");
      else receive(i-1);
    }).setNegativeButton("بستن",null).show();
 }
 private void receive(int index){
   long bytes=0;ArrayList<String> ids=new ArrayList<>();
   for(int j=0;j<3;j++){
     if(index>=0&&index!=j)continue;
     CountryItem item=CountryItem.fill(regions[j]);
     if(item.status==CountryItem.STATUS_UPDATABLE||item.status==CountryItem.STATUS_DOWNLOADABLE||item.status==CountryItem.STATUS_FAILED){
       ids.add(regions[j]);bytes+=item.totalSize;
     }
   }
   if(ids.isEmpty()){downloads();return;}
   final long needed=bytes;
   new AlertDialog.Builder(this).setTitle("دریافت بخش‌های لازم").setMessage("حجم کامل بخش‌های انتخابی "+size(needed)+" است. بخش‌های آماده دوباره دانلود نمی‌شوند. برای دریافت از اینترنت استفاده می‌شود.")
    .setPositiveButton("دریافت",(d,i)->{
      if(!MapManagerHelper.verifiedSpace(needed)&&!MapManager.nativeHasSpaceToDownloadAmount(needed)){
        info("بررسی فضای نقشه","فضای لازم یا دسترسی نوشتن تأیید نشد. راهنمای رفع خطای فضای نقشه را بخوانید.");return;
      }
      for(String id:ids){
        int state=CountryItem.fill(id).status;
        if(state==CountryItem.STATUS_UPDATABLE)MapManagerHelper.startUpdate(id);
        else if(state==CountryItem.STATUS_FAILED)MapManagerHelper.retryDownload(id);
        else if(state==CountryItem.STATUS_DOWNLOADABLE)MapManagerHelper.startDownload(id);
      }
      downloads();
    }).setNegativeButton("لغو",null).show();
 }
 private void downloads(){startActivity(new Intent(this,app.organicmaps.downloader.DownloaderActivity.class));}


}

