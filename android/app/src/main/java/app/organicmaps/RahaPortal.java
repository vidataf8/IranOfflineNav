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
 private void typed(String query){
   EditText input=new EditText(this);input.setText(query);input.setHint(RahaLang.t(RahaPortal.this,0));
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,1)).setMessage(RahaLang.t(RahaPortal.this,2)).setView(input)
    .setPositiveButton(RahaLang.t(RahaPortal.this,3),(d,i)->searchPlace(input.getText().toString())).setNegativeButton(RahaLang.t(RahaPortal.this,4),null).show();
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
   scroll.setLayoutDirection(RahaLang.direction(this));
   LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
   wrap.setPadding(dp(12),dp(24),dp(12),dp(26));scroll.addView(wrap);
   LinearLayout top=row(wrap);
   ImageView pic=new ImageView(this);pic.setImageResource(R.drawable.raha_portrait);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
   pic.setBackground(bg(card,32));pic.setClipToOutline(true);top.addView(pic,dp(60),dp(60));
   TextView heading=label(RahaLang.t(RahaPortal.this,5),23,ink,true);heading.setGravity(Gravity.START);heading.setPadding(dp(9),0,dp(9),0);
   top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
   TextView mode=label(dark?RahaLang.t(RahaPortal.this,6):RahaLang.t(RahaPortal.this,7),14,accent,true);mode.setBackground(bg(card,20));mode.setOnClickListener(v->{pref.edit().putBoolean("night07",!dark).apply();recreate();});top.addView(mode,dp(95),dp(46));
   TextView open=label(RahaLang.t(RahaPortal.this,8),18,Color.WHITE,true);open.setBackground(bg(0xff0666e4,16));open.setOnClickListener(v->map());
   LinearLayout.LayoutParams banner=new LinearLayout.LayoutParams(-1,dp(58));banner.setMargins(dp(5),dp(14),dp(5),dp(8));wrap.addView(open,banner);
   LinearLayout searches=row(wrap);
   TextView txt=label(RahaLang.t(RahaPortal.this,9),15,ink,true);txt.setBackground(bg(card,14));txt.setOnClickListener(v->typed(""));
   TextView lang=label("فارسی  /  EN  /  عربي",14,accent,true);
   lang.setBackground(bg(card,14));lang.setOnClickListener(v->language());
   for(TextView t:new TextView[]{txt,lang}){LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,dp(56),1);params.setMargins(dp(5),dp(4),dp(5),dp(6));searches.addView(t,params);}
   TextView sos=label(RahaLang.t(RahaPortal.this,11),16,dark?0xffff9999:0xffac1525,true);
   sos.setBackground(bg(dark?0xff391920:0xffffe8eb,14));
   sos.setOnClickListener(v->roadHelp());
   LinearLayout.LayoutParams helpParams=new LinearLayout.LayoutParams(-1,dp(52));
   helpParams.setMargins(dp(5),dp(5),dp(5),dp(6));wrap.addView(sos,helpParams);
   LinearLayout r=row(wrap);
   tile(r,"M4 3H20V21H4Z M2 7H6 M2 12H6 M2 17H6 M10 8H16 M10 13H16",RahaLang.t(RahaPortal.this,12),()->action("book"));
   tile(r,"M2 5L9 2L15 5L22 2V19L15 22L9 19L2 22Z M9 2V19 M15 5V22",RahaLang.t(RahaPortal.this,13),this::maps);
   r=row(wrap);
   tile(r,"M2 8H22V20H2Z M8 8V4H16V8 M6 8V20 M18 8V20",RahaLang.t(RahaPortal.this,14),()->action("trip"));
   tile(r,"M3 17V11L6 4H18L21 11V17Z M3 11H21 M6 14H8 M16 14H18 M5 17V20 M19 17V20",RahaLang.t(RahaPortal.this,15),()->action("car"));
   r=row(wrap);
   tile(r,"M3 21V3H14V21 M2 21H15 M4 10H14 M14 13Q18 11 18 16V18Q21 21 21 17V8L18 4 M21 9H19V6",RahaLang.t(RahaPortal.this,16),()->action("fuel"));
   tile(r,"M3 4H21L23 17H1Z M12 15V7L8 11 M12 7L16 11",RahaLang.t(RahaPortal.this,17),()->action("hud"));
   r=row(wrap);
   tile(r,"M12 22Q4 14 4 9A8 8 0 1 1 20 9Q20 14 12 22 M12 6A3 3 0 1 1 11.99 6",RahaLang.t(RahaPortal.this,18),()->action("share"));
   tile(r,"M4 4H20V21H4Z M8 9H16 M8 13H16 M8 17H13",RahaLang.t(RahaPortal.this,19),this::guide);
   r=row(wrap);
   tile(r,"M4 3H20V22L12 16L4 22Z",RahaLang.t(RahaPortal.this,20),()->action("saved"));
   tile(r,"M4 5H20 M4 12H20 M4 19H20 M8 3V7 M16 10V14 M10 17V21",RahaLang.t(RahaPortal.this,21),()->action("settings"));
   r=row(wrap);
   tile(r,"M12 22Q3 13 4 9A8 8 0 1 1 20 9Q20 14 12 22 M9 9H15 M12 6V12",RahaLang.t(RahaPortal.this,22),()->{
     String[] names={RahaLang.t(RahaPortal.this,23),RahaLang.t(RahaPortal.this,24),RahaLang.t(RahaPortal.this,25),RahaLang.t(RahaPortal.this,26),RahaLang.t(RahaPortal.this,27),RahaLang.t(RahaPortal.this,28),RahaLang.t(RahaPortal.this,29),RahaLang.t(RahaPortal.this,30)};
     new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,22)).setItems(names,(d,i)->searchPlace(names[i])).show();
   });
   tile(r,"M4 4H20V16H12L6 21V16H4Z M8 9H16",RahaLang.t(RahaPortal.this,31),()->action("contact"));
   updateNotice=label(RahaLang.t(RahaPortal.this,32),16,accent,true);
   updateNotice.setPadding(dp(8),dp(12),dp(8),dp(12));updateNotice.setOnClickListener(v->maps());
   wrap.addView(updateNotice,1);updateNotice.setVisibility(View.GONE);
   setContentView(scroll);
   if(b==null && getIntent().getBooleanExtra("guide",false))guide();
 }

 private void info(String title,String content){
   new AlertDialog.Builder(this).setTitle(title).setMessage(content).setPositiveButton(RahaLang.t(RahaPortal.this,33),null).show();
 }
 private void roadHelp(){
   String[][] contacts={
     {RahaLang.t(RahaPortal.this,34),"112"},
     {RahaLang.t(RahaPortal.this,35),"115"},
     {RahaLang.t(RahaPortal.this,36),"110"},
     {RahaLang.t(RahaPortal.this,37),"125"},
     {RahaLang.t(RahaPortal.this,38),"141"},
     {RahaLang.t(RahaPortal.this,39),"096440"},
     {RahaLang.t(RahaPortal.this,40),"096550"}
   };
   ScrollView sc=new ScrollView(this);sc.setLayoutDirection(RahaLang.direction(this));
   LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
   list.setPadding(dp(12),dp(10),dp(12),dp(12));sc.addView(list);
   sc.setBackgroundColor(dark?0xff0b1120:0xfff3f6fa);
   list.addView(label(RahaLang.t(RahaPortal.this,41),14,ink,false));
   for(int j=0;j<contacts.length;j++){
     if(j==0||j==4){
       TextView group=label(j==0?RahaLang.t(RahaPortal.this,42):RahaLang.t(RahaPortal.this,43),16,accent,true);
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
     TextView phone=label(RahaLang.locale(this).getLanguage().equals("en")?number:digits.toString(),21,j<4?(dark?0xffff9999:0xffac1525):accent,true);
     phone.setTextDirection(View.TEXT_DIRECTION_LTR);line.addView(phone);
     line.setFocusable(true);line.setContentDescription(name+RahaLang.t(RahaPortal.this,44)+digits+RahaLang.t(RahaPortal.this,45));
     line.setOnClickListener(v->{
       try{startActivity(new Intent(Intent.ACTION_DIAL,android.net.Uri.fromParts("tel",number,null)));}
       catch(ActivityNotFoundException|SecurityException e){
         Toast.makeText(this,RahaLang.t(RahaPortal.this,46),Toast.LENGTH_LONG).show();
       }
     });
   }
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,11)).setView(sc).setNegativeButton(RahaLang.t(RahaPortal.this,33),null).show();
 }
 private TextView updateNotice;
 private void language(){
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,47)).setItems(new String[]{"فارسی","English","العربية"},(d,i)->{
     String tag=new String[]{"fa","en","ar"}[i];
     getSharedPreferences("raha_local",0).edit().putString("ui12",tag).apply();
     if(android.os.Build.VERSION.SDK_INT>=33)
       getSystemService(android.app.LocaleManager.class).setApplicationLocales(android.os.LocaleList.forLanguageTags(tag));
     else androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(tag));
     recreate();
   }).show();
 }
 private void refreshNotice(){
   if(updateNotice==null||isFinishing()||isDestroyed())return;
   boolean available=false;
   for(String id:regions)if(CountryItem.fill(id).status==CountryItem.STATUS_UPDATABLE)available=true;
   updateNotice.setVisibility(available?View.VISIBLE:View.GONE);
 }
 @Override protected void onResume(){
   super.onResume();
   if(updateNotice==null)return;
   refreshNotice();
   MapManager.nativeSubscribeOnCheckUpdates(new MapManager.CheckUpdatesListener(){
     @Override public void onCheckUpdates(int status){runOnUiThread(RahaPortal.this::refreshNotice);}
   });
   SharedPreferences p=getSharedPreferences("raha_local",0);
   long now=System.currentTimeMillis();
   if(now-p.getLong("lastMapCheck",0)>86400000L){
     p.edit().putLong("lastMapCheck",now).apply();
     MapManager.startCheckUpdates();
   }
 }
 @Override protected void onPause(){
   if(updateNotice!=null)MapManager.nativeUnsubscribeOnCheckUpdates();
   super.onPause();
 }
 private void guide(){
   String[] subjects={RahaLang.t(RahaPortal.this,50),RahaLang.t(RahaPortal.this,51),RahaLang.t(RahaPortal.this,14),RahaLang.t(RahaPortal.this,52),RahaLang.t(RahaPortal.this,11),RahaLang.t(RahaPortal.this,13),RahaLang.t(RahaPortal.this,8),RahaLang.t(RahaPortal.this,9),RahaLang.t(RahaPortal.this,12),RahaLang.t(RahaPortal.this,20),RahaLang.t(RahaPortal.this,22),RahaLang.t(RahaPortal.this,53),RahaLang.t(RahaPortal.this,15),RahaLang.t(RahaPortal.this,16),RahaLang.t(RahaPortal.this,17),RahaLang.t(RahaPortal.this,54),RahaLang.t(RahaPortal.this,55)};
   String[] details={
    RahaLang.t(RahaPortal.this,56),
    RahaLang.t(RahaPortal.this,57),
    RahaLang.t(RahaPortal.this,58),
    RahaLang.t(RahaPortal.this,59),
    RahaLang.t(RahaPortal.this,60),
    RahaLang.t(RahaPortal.this,61),
    RahaLang.t(RahaPortal.this,62),
    RahaLang.t(RahaPortal.this,63),
    RahaLang.t(RahaPortal.this,64),
    RahaLang.t(RahaPortal.this,65),
    RahaLang.t(RahaPortal.this,66),
    RahaLang.t(RahaPortal.this,67),
    RahaLang.t(RahaPortal.this,68),
    RahaLang.t(RahaPortal.this,69),
    RahaLang.t(RahaPortal.this,70),
    RahaLang.t(RahaPortal.this,71),
    RahaLang.t(RahaPortal.this,72)
   };
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,73)).setItems(subjects,(d,i)->info(subjects[i],details[i])).setNegativeButton(RahaLang.t(RahaPortal.this,74),null).show();
 }
 private void map(){finish();}
 private static final String[] regions={"Iran_North","Iran_South","Iran_East"};
 private String size(long n){return String.format(RahaLang.locale(this),"%.1f MB",n/1048576.0);}
 private void maps(){
   long total=0;boolean ready=true;boolean update=false;
   for(String id:regions){
     CountryItem item=CountryItem.fill(id);total+=item.totalSize;
     if(item.status!=CountryItem.STATUS_DONE)ready=false;
     if(item.status==CountryItem.STATUS_UPDATABLE)update=true;
   }
   final boolean needDownload=!ready;
   String body=RahaLang.t(RahaPortal.this,75)+" • "+size(total)+"\n\n"+ RahaLang.t(RahaPortal.this,76);
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,13)).setMessage(body)
     .setPositiveButton(ready?RahaLang.t(RahaPortal.this,77):update?RahaLang.t(RahaPortal.this,78):RahaLang.t(RahaPortal.this,79),(d,i)->{if(needDownload)receive();})
     .setNeutralButton(RahaLang.t(RahaPortal.this,80),(d,i)->downloads())
     .setNegativeButton(RahaLang.t(RahaPortal.this,33),null).show();
 }
 private void receive(){
   long bytes=0;ArrayList<String> ids=new ArrayList<>();
   for(int j=0;j<3;j++){

     CountryItem item=CountryItem.fill(regions[j]);
     if(item.status==CountryItem.STATUS_UPDATABLE||item.status==CountryItem.STATUS_DOWNLOADABLE||item.status==CountryItem.STATUS_FAILED){
       ids.add(regions[j]);bytes+=item.totalSize;
     }
   }
   if(ids.isEmpty()){downloads();return;}
   final long needed=bytes;
   new AlertDialog.Builder(this).setTitle(RahaLang.t(RahaPortal.this,81)).setMessage(RahaLang.t(RahaPortal.this,82)+size(needed)+RahaLang.t(RahaPortal.this,83))
    .setPositiveButton(RahaLang.t(RahaPortal.this,84),(d,i)->{
      if(!MapManagerHelper.verifiedSpace(needed)&&!MapManager.nativeHasSpaceToDownloadAmount(needed)){
        info(RahaLang.t(RahaPortal.this,85),RahaLang.t(RahaPortal.this,86));return;
      }
      for(String id:ids){
        int state=CountryItem.fill(id).status;
        if(state==CountryItem.STATUS_UPDATABLE)MapManagerHelper.startUpdate(id);
        else if(state==CountryItem.STATUS_FAILED)MapManagerHelper.retryDownload(id);
        else if(state==CountryItem.STATUS_DOWNLOADABLE)MapManagerHelper.startDownload(id);
      }
      downloads();
    }).setNegativeButton(RahaLang.t(RahaPortal.this,4),null).show();
 }
 private void downloads(){startActivity(new Intent(this,app.organicmaps.downloader.DownloaderActivity.class));}


}

