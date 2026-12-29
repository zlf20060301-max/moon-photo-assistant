package studio.lunafc.moon;
import android.graphics.drawable.*;
import android.graphics.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import android.text.style.*;
final class Ui {
 static int resource(android.content.Context c,String type,String name){
  return c.getResources().getIdentifier(name,type,c.getPackageName());
 }
 static boolean motion(){return android.animation.ValueAnimator.areAnimatorsEnabled();}
 static void slide(android.app.Activity a,boolean back){
  a.overridePendingTransition(motion()?resource(a,"anim",back?"reveal":"enter"):0,motion()?resource(a,"anim",back?"back":"leave"):0);
 }
 static void appear(View v){
  if(!motion())return;
  v.setAlpha(0);v.setTranslationY(12*v.getResources().getDisplayMetrics().density);
  v.animate().alpha(1).translationY(0).setDuration(205).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 static void launch(android.app.Activity a,View content,View moon){
  if(!motion())return;
  if(android.os.Build.VERSION.SDK_INT>=31){Modern.attach(a,content,moon);return;}
  FrameLayout curtain=new FrameLayout(a);curtain.setBackgroundColor(0xff0b0d11);
  ImageView mark=new ImageView(a);mark.setImageResource(resource(a,"drawable","mark"));
  int size=Math.round(156*a.getResources().getDisplayMetrics().density);
  curtain.addView(mark,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
  a.addContentView(curtain,new ViewGroup.LayoutParams(-1,-1));
  curtain.post(()->exit(curtain,mark,content,moon,()->((ViewGroup)curtain.getParent()).removeView(curtain)));
 }
 static class Modern {
  static void attach(android.app.Activity a,View content,View moon){
   a.getSplashScreen().setOnExitAnimationListener(s->{
    View icon=s.getIconView();
    if(icon==null||!motion()){s.remove();return;}
    exit(s,icon,content,moon,s::remove);
   });
  }
 }
 static float ease(float t){
  t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);
 }
 static void exit(View curtain,View icon,View content,View moon,Runnable done){
  Main.Sky sky=(Main.Sky)moon;
  int[] dest=new int[2],src=new int[2],origin=new int[2];
  moon.getLocationOnScreen(dest);icon.getLocationOnScreen(src);content.getLocationOnScreen(origin);
  float x0=src[0]+icon.getWidth()/2f-origin[0],y0=src[1]+icon.getHeight()/2f-origin[1];
  float x1=dest[0]+moon.getWidth()/2f-origin[0],y1=dest[1]+moon.getHeight()/2f-origin[1];
  // Android 12+ scales a standalone splash vector to the adaptive foreground safe area.
  float r0=icon.getWidth()*28f/108f*(android.os.Build.VERSION.SDK_INT>=31?1.5f:1f),r1=Math.min(moon.getWidth(),moon.getHeight())*.405f;
  if(r0<1||r1<1){done.run();return;}
  // The application overlay and the Android launch surface share one optical centre.
  class Reveal extends Drawable {
   final Paint paint=new Paint(3);
   float time;
   public void setAlpha(int a){}
   public void setColorFilter(ColorFilter f){}
   public int getOpacity(){return PixelFormat.TRANSLUCENT;}
   public void draw(Canvas c){
    float t=ease((time-.31f)/.69f),mix=ease((time-.53f)/.42f);
    float x=x0+(x1-x0)*t*(.62f+.38f*t),y=y0+(y1-y0)*t;
    float r=r0+(r1-r0)*t+r0*.025f*(float)Math.sin(Math.PI*t);
    c.drawColor(Color.argb(Math.round(255*(1-mix)),11,13,17));
    if(!sky.ready)return;
    if(sky.drawn!=sky.current())sky.light();
    paint.setAlpha(255);
    c.drawBitmap(sky.globe,null,new RectF(x-r,y-r,x+r,y+r),paint);
    // Match the launcher's companion point and trim the trailing arc as it settles.
    float travel=ease((time-.045f)/.54f),fade=1-ease((time-.39f)/.21f);
    if(fade>0){
     float angle=-34+139*travel,sweep=134*(1-travel);
     paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
     paint.setStrokeWidth(r*.026f);
     paint.setColor(Color.argb((int)(fade*188),234,195,139));
     c.drawArc(x-r,y-r,x+r,y+r,angle-sweep,sweep,false,paint);
     paint.setStyle(Paint.Style.FILL);
     double theta=Math.toRadians(angle);
     float px=x+r*(float)Math.cos(theta),py=y+r*(float)Math.sin(theta);
     paint.setColor(Color.argb((int)(fade*255),255,227,174));
     c.drawCircle(px,py,r*(.14f-.115f*travel),paint);
    }

   }
  }
  Reveal layer=new Reveal();layer.setBounds(0,0,content.getWidth(),content.getHeight());
  content.getOverlay().add(layer);moon.setAlpha(0);
  android.animation.ValueAnimator anim=android.animation.ValueAnimator.ofFloat(0,1);
  anim.setDuration(1100);anim.setInterpolator(new android.view.animation.LinearInterpolator());
  anim.addUpdateListener(val->{
   float t=(Float)val.getAnimatedValue();
   layer.time=t;layer.invalidateSelf();
   curtain.setAlpha(1-ease(t/.25f));
   moon.setAlpha(ease((t-.93f)/.07f));
  });
  anim.addListener(new android.animation.AnimatorListenerAdapter(){
   public void onAnimationEnd(android.animation.Animator a){
    content.getOverlay().remove(layer);moon.setAlpha(1);done.run();
   }
  });
  long deadline=android.os.SystemClock.uptimeMillis()+450;
  content.postOnAnimation(new Runnable(){
   public void run(){
    if(!content.isAttachedToWindow()){content.getOverlay().remove(layer);moon.setAlpha(1);done.run();return;}
    if(!sky.ready&&android.os.SystemClock.uptimeMillis()<deadline){content.postOnAnimation(this);return;}
    if(sky.ready&&sky.drawn!=sky.current())sky.light();
    anim.start();
   }
  });
 }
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
