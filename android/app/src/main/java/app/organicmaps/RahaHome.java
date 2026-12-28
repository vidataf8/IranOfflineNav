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
    body.setOrientation(LinearLayout.VERTICAL);body.setLayoutDirection(RahaLang.direction(a));body.setPadding(dp(12),dp(12),dp(12),dp(20));scroll.addView(body);
    a.getLayoutInflater().inflate(R.layout.raha_menu_header,body,true);
    go(RahaLang.t(a,8),a::rahaMapSearch);go(RahaLang.t(a,87),a::rahaMaps);go(RahaLang.t(a,88),()->a.startActivity(new Intent(a,RahaPortal.class).putExtra("guide",true)));
    section(RahaLang.t(a,89));button(body,RahaLang.t(a,90),this::vehicle);button(body,RahaLang.t(a,91),this::fuel);button(body,RahaLang.t(a,92),this::parking);
    go(RahaLang.t(a,93),a::rahaBookmarks);go(RahaLang.t(a,94),a::rahaTracks);go(RahaLang.t(a,95),a::rahaShare);
    section(RahaLang.t(a,96));go(RahaLang.t(a,21),a::rahaSettings);
    go(RahaLang.t(a,97),()->a.startActivity(new Intent(a,RahaPortal.class).putExtra("guide",true)));
    go(RahaLang.t(a,98),a::rahaOriginalMenu);go(RahaLang.t(a,31),a::rahaContact);
    home.setContentView(scroll);home.show();if(home.getWindow()!=null)home.getWindow().setLayout(-1,-1);
    String due=dueText();if(!due.isEmpty())info(RahaLang.t(a,99),due);
  }
  private void info(String title,String msg){new MaterialAlertDialogBuilder(a).setTitle(title).setMessage(msg).setPositiveButton(RahaLang.t(a,100),null).show();}
  private LinearLayout form(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);l.setLayoutDirection(RahaLang.direction(a));l.setPadding(dp(20),dp(8),dp(20),dp(8));return l;}
  private EditText field(LinearLayout l,String hint,String value,int type){EditText e=new EditText(a);e.setHint(hint);e.setText(value);e.setInputType(type);l.addView(e);return e;}
  private String text(EditText e){return e.getText().toString().trim();}
  private String dueText(){StringBuilder b=new StringBuilder();String today=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());String[] keys={"service","insurance","inspection"};String[] labels={RahaLang.t(a,101),RahaLang.t(a,102),RahaLang.t(a,103)};for(int i=0;i<keys.length;i++){String v=prefs.getString(keys[i],"");if(!v.isEmpty()&&v.compareTo(today)<=0)b.append(labels[i]).append(": ").append(v).append("\n");}return b.toString();}
  private boolean date(String s){if(s.isEmpty())return true;try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);return s.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")&&f.parse(s)!=null;}catch(Exception e){return false;}}
  void vehicle(){LinearLayout l=form();EditText name=field(l,RahaLang.t(a,104),prefs.getString("car",""),1);EditText km=field(l,RahaLang.t(a,105),prefs.getString("km",""),2);EditText service=field(l,RahaLang.t(a,106),prefs.getString("service",""),1);EditText insurance=field(l,RahaLang.t(a,107),prefs.getString("insurance",""),1);EditText inspection=field(l,RahaLang.t(a,108),prefs.getString("inspection",""),1);EditText notes=field(l,RahaLang.t(a,109),prefs.getString("notes",""),131073);ScrollView sc=new ScrollView(a);sc.addView(l);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,110)).setView(sc).setPositiveButton(RahaLang.t(a,111),null).setNegativeButton(RahaLang.t(a,4),null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{if(!date(text(service))||!date(text(insurance))||!date(text(inspection))){info(RahaLang.t(a,112),RahaLang.t(a,113));return;}prefs.edit().putString("car",text(name)).putString("km",text(km)).putString("service",text(service)).putString("insurance",text(insurance)).putString("inspection",text(inspection)).putString("notes",text(notes)).apply();d.dismiss();}));d.show();}
  private double num(EditText e){String s=text(e).replace('٫','.');StringBuilder b=new StringBuilder();for(char c:s.toCharArray()){int n=Character.digit(c,10);b.append(n>=0?(char)('0'+n):c);}double x=Double.parseDouble(b.toString());if(!Double.isFinite(x)||x<0)throw new IllegalArgumentException();return x;}
  void fuel(){
    new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,114)).setItems(new String[]{RahaLang.t(a,115),RahaLang.t(a,116)},(dlg,index)->{
      if(index==0){estimate();return;}
      LinearLayout box=form();EditText km=field(box,RahaLang.t(a,117),"",8194),liters=field(box,RahaLang.t(a,118),"",8194);
      new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,119)).setView(box).setPositiveButton(RahaLang.t(a,120),(d,i)->{
        try{double value=100*num(liters)/num(km);if(!Double.isFinite(value))throw new IllegalArgumentException();info(RahaLang.t(a,121),String.format(RahaLang.locale(a),RahaLang.t(a,122),value));}catch(Exception e){info(RahaLang.t(a,123),RahaLang.t(a,124));}
      }).show();
    }).show();
  }
  private void estimate(){LinearLayout l=form();EditText km=field(l,RahaLang.t(a,125),"",8194);EditText rate=field(l,RahaLang.t(a,126),"",8194);EditText price=field(l,RahaLang.t(a,127),"",8194);androidx.appcompat.app.AlertDialog d=new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,128)).setView(l).setPositiveButton(RahaLang.t(a,120),null).setNegativeButton(RahaLang.t(a,33),null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{double liters=num(km)*num(rate)/100;if(text(price).isEmpty()){info(RahaLang.t(a,129),String.format(RahaLang.locale(a),RahaLang.t(a,122),liters));return;}double cost=liters*num(price);if(!Double.isFinite(cost)||!Double.isFinite(liters))throw new IllegalArgumentException();info(RahaLang.t(a,130),String.format(RahaLang.locale(a),RahaLang.t(a,131),liters,cost));}catch(Exception e){info(RahaLang.t(a,132),RahaLang.t(a,133));}}));d.show();}
  void parking(){new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,134)).setItems(new String[]{RahaLang.t(a,135),RahaLang.t(a,136),RahaLang.t(a,137)},(d,w)->{if(w==0){android.location.Location loc=a.rahaLocation();if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>120000000000L){info(RahaLang.t(a,138),RahaLang.t(a,139));return;}prefs.edit().putString("park",loc.getLatitude()+","+loc.getLongitude()).apply();info(RahaLang.t(a,134),RahaLang.t(a,140));}else if(w==1){String p=prefs.getString("park","");if(p.isEmpty()){info(RahaLang.t(a,134),RahaLang.t(a,141));return;}if(home!=null)home.dismiss();Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+p));i.setClass(a,SplashActivity.class);a.startActivity(i);}else{prefs.edit().remove("park").apply();}}).show();}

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
      name,RahaLang.t(a,142),Double.parseDouble(point[0]),Double.parseDouble(point[1])));
  }
  void book(){
    java.util.ArrayList<String> options=new java.util.ArrayList<>(places().getAll().keySet());
    java.util.Collections.sort(options);options.add(0,RahaLang.t(a,143));
    new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,12)).setItems(options.toArray(new String[0]),(dlg,index)->{
      String name=options.get(index);
      if(index>0){
        new MaterialAlertDialogBuilder(a).setTitle(name).setMessage(places().getString(name,"")).setPositiveButton(RahaLang.t(a,144),(d,i)->route(name))
        .setNeutralButton(RahaLang.t(a,145),(d,i)->new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,146)+name+RahaLang.t(a,147)).setPositiveButton(RahaLang.t(a,145),(v,j)->{places().edit().remove(name).apply();book();}).setNegativeButton(RahaLang.t(a,4),null).show()).setNegativeButton(RahaLang.t(a,74),(d,i)->book()).show();return;
      }
      android.location.Location loc=a.rahaLocation();
      if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>60000000000L){
        info(RahaLang.t(a,148),RahaLang.t(a,149));return;}
      LinearLayout l=form();EditText entry=field(l,RahaLang.t(a,150),"",1);
      String point=loc.getLatitude()+","+loc.getLongitude();
      new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,151)).setMessage(point+RahaLang.t(a,152)+Math.round(loc.getAccuracy())+RahaLang.t(a,153)).setView(l).setPositiveButton(RahaLang.t(a,111),(d,i)->{
        String key=text(entry);if(norm(key).isEmpty()){info(RahaLang.t(a,154),RahaLang.t(a,155));return;}
        for(String old:places().getAll().keySet())if(norm(key).equals(norm(old))){
          new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,156)+old+RahaLang.t(a,147)).setPositiveButton(RahaLang.t(a,157),(v,j)->{places().edit().remove(old).putString(key,point).apply();book();}).setNegativeButton(RahaLang.t(a,4),null).show();return;
        }
        places().edit().putString(key,point).apply();book();
      }).setNegativeButton(RahaLang.t(a,4),null).show();
    }).setNegativeButton(RahaLang.t(a,33),null).show();
  }

  void trip(){
    new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,14)).setItems(new String[]{RahaLang.t(a,158),RahaLang.t(a,159),RahaLang.t(a,160),RahaLang.t(a,18),RahaLang.t(a,92),RahaLang.t(a,161)},(d,i)->{
      switch(i){
        case 0 -> plan();
        case 1 -> a.rahaTracks();
        case 2 -> a.rahaBookmarks();
        case 3 -> sendPosition();
        case 4 -> parking();
        case 5 -> fuel();
      }
    }).setNegativeButton(RahaLang.t(a,33),null).show();
  }
  void plan(){
    LinearLayout l=form();
    EditText to=field(l,RahaLang.t(a,162),prefs.getString("tripTo",""),1);
    EditText stops=field(l,RahaLang.t(a,163),prefs.getString("tripNote",""),131073);
    Runnable save=()->prefs.edit().putString("tripTo",text(to)).putString("tripNote",text(stops)).apply();
    new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,164)).setView(l).setPositiveButton(RahaLang.t(a,111),(d,i)->save.run())
      .setNeutralButton(RahaLang.t(a,165),(d,i)->{save.run();if(!text(to).isEmpty())lookup(text(to));}).setNegativeButton(RahaLang.t(a,33),null).show();
  }
  void sendPosition(){
    android.location.Location loc=a.rahaLocation();
    if(loc==null||Math.abs(android.os.SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos())>60000000000L){
      info(RahaLang.t(a,166),RahaLang.t(a,167));return;
    }
    String xy=String.format(Locale.US,"%.6f,%.6f",loc.getLatitude(),loc.getLongitude());
    String bodyText=RahaLang.t(a,168)+xy+"\nhttps://maps.google.com/?q="+xy;
    new MaterialAlertDialogBuilder(a).setTitle(RahaLang.t(a,169)).setMessage(bodyText+RahaLang.t(a,170))
      .setPositiveButton(RahaLang.t(a,171),(d,i)->{
        try{a.startActivity(new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:")).putExtra("sms_body",bodyText));}
        catch(android.content.ActivityNotFoundException|SecurityException ex){info(RahaLang.t(a,172),RahaLang.t(a,173));}
      }).setNeutralButton(RahaLang.t(a,174),(d,i)->{
        try{a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,bodyText),RahaLang.t(a,18)));}
        catch(android.content.ActivityNotFoundException|SecurityException ex){info(RahaLang.t(a,175),RahaLang.t(a,176));}
      }).setNegativeButton(RahaLang.t(a,4),null).show();
  }
}
