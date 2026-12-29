package studio.lunafc.moon;
import android.graphics.drawable.*;
import android.graphics.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.text.style.*;
final class Ui {
 static void icon(TextView t,int type,int color){
  int size=Math.round(22*t.getResources().getDisplayMetrics().density);
  Bitmap image=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(image);c.scale(size/24f,size/24f);
  Paint p=new Paint(3);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(color);
  if(type==0){
   c.drawCircle(12,12,5,p);
   for(int i=0;i<4;i++){c.drawLine(3,3,8,3,p);c.drawLine(3,3,3,8,p);c.rotate(90,12,12);}
  }else if(type==1){
   c.drawCircle(12,12,10,p);
   for(int i=0;i<6;i++){c.drawLine(12,2,18,12.4f,p);c.rotate(60,12,12);}
  }else{
   c.drawCircle(12,14,8,p);c.drawLine(9,2,15,2,p);c.drawLine(12,2,12,5,p);c.drawLine(12,14,15,10,p);c.drawLine(19,7,21,5,p);
  }
  BitmapDrawable d=new BitmapDrawable(t.getResources(),image);d.setBounds(0,0,size,size);
  t.setCompoundDrawables(d,null,null,null);
  if(type==0){t.setPadding(size,0,size*2,0);}
 }
 static void surface(View v,int c,int r){
  float d=v.getResources().getDisplayMetrics().density;
  GradientDrawable g=new GradientDrawable();g.setColor(c);g.setStroke(Math.round(d),0xff292f39);g.setCornerRadius(r*d);v.setBackground(g);
 }
 static void touch(View v){
  v.setFocusable(true);
  GradientDrawable mask=new GradientDrawable();mask.setColor(-1);mask.setCornerRadius(14*v.getResources().getDisplayMetrics().density);
  v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),null,mask));
 }
 static void metric(TextView t,String label,String value){
  SpannableString s=new SpannableString(label+"\n"+value);
  s.setSpan(new AbsoluteSizeSpan(12,true),0,label.length(),33);
  s.setSpan(new ForegroundColorSpan(0xffb1bac7),0,label.length(),33);
  s.setSpan(new TypefaceSpan("sans-serif-medium"),label.length()+1,s.length(),33);
  t.setText(s);
 }
}
