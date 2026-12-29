package studio.lunafc.moon;
import android.graphics.drawable.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.text.style.*;
final class Ui {
 static void surface(View v,int c,int r){
  float d=v.getResources().getDisplayMetrics().density;
  GradientDrawable g=new GradientDrawable();g.setColor(c);g.setStroke(Math.round(d),0xff2b4059);g.setCornerRadius(r*d);v.setBackground(g);
 }
 static void touch(View v){
  v.setFocusable(true);
  GradientDrawable mask=new GradientDrawable();mask.setColor(-1);mask.setCornerRadius(14*v.getResources().getDisplayMetrics().density);
  v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),null,mask));
 }
 static void metric(TextView t,String label,String value){
  SpannableString s=new SpannableString(label+"\n"+value);
  s.setSpan(new AbsoluteSizeSpan(12,true),0,label.length(),33);
  s.setSpan(new ForegroundColorSpan(0xffafc3da),0,label.length(),33);
  s.setSpan(new TypefaceSpan("monospace"),label.length()+1,s.length(),33);
  t.setText(s);
 }
}
