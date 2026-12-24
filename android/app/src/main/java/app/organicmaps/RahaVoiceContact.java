package app.organicmaps;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.widget.*;
import java.util.*;

public final class RahaVoiceContact extends Activity {
  private boolean sms;
  private EditText who, body;
  private TextView status;
  private static final int LISTEN=402, CONTACT=403, CONTACTS=404;
  @Override public void onCreate(Bundle saved) {
    super.onCreate(saved);
    sms=getIntent().getBooleanExtra("sms",false);
    setTitle(sms?"پیامک صوتی":"تماس صوتی");
    ScrollView scroll=new ScrollView(this);
    LinearLayout form=new LinearLayout(this);
    form.setOrientation(LinearLayout.VERTICAL);
    form.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    int pad=(int)(20*getResources().getDisplayMetrics().density);
    form.setPadding(pad,pad,pad,pad);
    scroll.addView(form);
    TextView hint=new TextView(this);
    hint.setText(sms?"نام یا شماره را بگویید، سپس متن پیامک را دیکته کنید. پیش از ارسال، گیرنده و متن را در برنامهٔ پیامک بررسی کنید.":"نام مخاطب یا شماره را بگویید. تماس را در شماره‌گیر تأیید کنید.");
    hint.setTextSize(18);
    form.addView(hint);
    who=new EditText(this); who.setHint("نام یا شماره");who.setSingleLine();form.addView(who);
    add(form,"گفتن نام یا شماره",()->listen(0));
    add(form,"انتخاب از مخاطبان",()->{
      try {startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),CONTACT);}
      catch(Exception ex){status.setText("فهرست مخاطبان باز نشد. شماره را وارد کنید.");}
    });
    body=new EditText(this);
    if(sms){
      body.setHint("متن پیامک");body.setMinLines(3);form.addView(body);
      add(form,"گفتن متن پیامک",()->listen(1));
    }
    status=new TextView(this);
    status.setText("تشخیص گفتار به پشتیبانی فارسی گوشی وابسته است. ممکن است سرویس گفتار برای پردازش صدا از اینترنت استفاده کند.");
    form.addView(status);
    add(form,sms?"بررسی و ادامه در پیامک":"ادامه در شماره‌گیر",this::resolve);
    add(form,"بازگشت به نقشه",this::finish);
    if(android.os.Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets x=in.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(x.left,x.top,x.right,x.bottom);return in;});
    setContentView(scroll);
    if(saved!=null){who.setText(saved.getString("who"));body.setText(saved.getString("body"));}
  }
  private void add(LinearLayout parent,String title,Runnable action){
    Button b=new Button(this);b.setText(title);b.setOnClickListener(v->action.run());parent.addView(b);
  }
  @Override protected void onSaveInstanceState(Bundle b){
    b.putString("who",who.getText().toString());b.putString("body",body.getText().toString());super.onSaveInstanceState(b);
  }
  private void listen(int mode){
    Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
      .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"fa-IR")
      .putExtra(RecognizerIntent.EXTRA_PROMPT,mode==0?"نام یا شماره را بگویید":"متن پیامک را بگویید")
      .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
    try{startActivityForResult(i,LISTEN+mode*10);}
    catch(Exception e){status.setText("تشخیص گفتار روی این گوشی در دسترس نیست. از صفحه‌کلید استفاده کنید.");}
  }
  @Override protected void onActivityResult(int request,int result,Intent data){
    super.onActivityResult(request,result,data);
    if(result!=RESULT_OK||data==null){status.setText("ورودی دریافت نشد. دوباره امتحان کنید.");return;}
    if(request==CONTACT){
      if(data.getData()==null)return;
      try(Cursor c=getContentResolver().query(data.getData(),new String[]{Phone.NUMBER},null,null,null)){
        if(c!=null&&c.moveToFirst())who.setText(c.getString(0));
      }catch(Exception e){status.setText("خواندن شماره ممکن نیست.");}
    }else{
      ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      if(words==null||words.isEmpty()){status.setText("گفتار شناسایی نشد.");return;}
      (request==LISTEN?who:body).setText(words.get(0));
    }
  }
  private static String digits(String text){
    StringBuilder b=new StringBuilder();
    for(char c:text.toCharArray()){int d=Character.digit(c,10);b.append(d<0?c:(char)('0'+d));}
    return b.toString().replaceAll("[ ()-]","");
  }
  private void resolve(){
    String name=who.getText().toString().trim();
    if(name.isEmpty()||(sms&&body.getText().toString().trim().isEmpty())){status.setText("اطلاعات را کامل کنید.");return;}
    String number=digits(name);
    if(number.matches("[+]?[0-9]{3,15}")){open(number);return;}
    if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.READ_CONTACTS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
      requestPermissions(new String[]{android.Manifest.permission.READ_CONTACTS},CONTACTS);return;
    }
    Set<String> numbers=new LinkedHashSet<>();
    try(Cursor c=getContentResolver().query(Phone.CONTENT_URI,new String[]{Phone.NUMBER},Phone.DISPLAY_NAME+" = ?",new String[]{name},null)){
      while(c!=null&&c.moveToNext()){String s=c.getString(0);if(s!=null&&digits(s).matches("[+]?[0-9]{3,15}"))numbers.add(digits(s));}
    }catch(Exception e){status.setText("از دکمهٔ انتخاب مخاطب استفاده کنید.");return;}
    if(numbers.isEmpty()){status.setText("این نام پیدا نشد. از فهرست مخاطبان انتخاب کنید.");return;}
    String[] a=numbers.toArray(new String[0]);
    new AlertDialog.Builder(this).setTitle("شمارهٔ "+name+" را انتخاب کنید").setItems(a,(d,k)->open(a[k])).show();
  }
  @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){
    super.onRequestPermissionsResult(code,p,g);
    if(code==CONTACTS&&g.length>0&&g[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)resolve();else status.setText("بدون مجوز هم می‌توانید شماره را وارد کنید.");
  }
  private void open(String n){
    Intent i=new Intent(sms?Intent.ACTION_SENDTO:Intent.ACTION_DIAL,Uri.fromParts(sms?"smsto":"tel",n,null));
    if(sms)i.putExtra("sms_body",body.getText().toString());
    try{startActivity(i);}catch(Exception e){status.setText("برنامهٔ مناسب روی گوشی پیدا نشد.");}
  }
}

