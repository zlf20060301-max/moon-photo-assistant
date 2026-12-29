package studio.lunafc.moon;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class Main extends Activity {
 final int bg=0xff0b0d11,card=0xff181c23,ink=0xfff5f4f0,muted=0xffacb4c1,gold=0xffeacb92;
 LinearLayout page;
 SharedPreferences prefs;
 int focal,ap,iso,ev,frames,offset;
 double[] apertures={2.8,4,4.5,5.6,6.3,7.1,8,9,10,11,13,16};
 int[] speeds={1,2,3,4,5,6,8,10,13,15,20,25,30,40,50,60,80,100,125,160,200,250,320,400,500,640,800,1000,1250,1600,2000,2500,3200,4000};
 String[] names={"新月","蛾眉月","上弦月","盈凸月","满月","亏凸月","下弦月","残月"};
 double phase,lit;
 int stage;
 TextView stack,compensation,phaseTitle,isoValue,date,info,shutter,warning,settings,scale,plan;
 Sky sky;
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 String fmt(String f,Object... a){return String.format(Locale.US,f,a);}
 LinearLayout box(LinearLayout parent,boolean vertical,int color,int pad,int top){
  LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?1:0);l.setGravity(Gravity.CENTER_VERTICAL);
  l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));if(color!=0)paint(l,color);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(l,p);return l;
 }
 void paint(View v,int c){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(16));v.setBackground(g);}
 TextView label(LinearLayout l,String s,int size,int c,int h,float weight){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(c);v.setGravity(Gravity.CENTER_VERTICAL);
  l.addView(v,new LinearLayout.LayoutParams(weight>0?0:-2,h==0?-2:dp(h),weight));return v;
 }
 TextView button(LinearLayout l,String s,View.OnClickListener cb){
  TextView v=label(l,s,15,gold,48,1);v.setGravity(Gravity.CENTER);Ui.touch(v);v.setOnClickListener(cb);return v;
 }
 void choose(String title,String[] items,java.util.function.IntConsumer fn){
  int current=java.util.Arrays.asList(items).indexOf(title.contains("ISO")?(""+iso):title.contains("光圈")?("f/"+num(apertures[ap])):(frames+" 张"));
  new Panel(this,title).choices(items,current,i->{fn.accept(i);refresh();});
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().setBackgroundDrawable(new ColorDrawable(bg));getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  prefs=getSharedPreferences("camera",0);focal=prefs.getInt("f",300);ap=prefs.getInt("a",6);iso=prefs.getInt("i",200);frames=prefs.getInt("n",48);ev=prefs.getInt("e",0);
  ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setBackgroundColor(bg);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(16),dp(8),dp(16),dp(28));scroll.addView(page);setContentView(scroll);
  LinearLayout row=box(page,false,0,0,0);
  TextView brand=label(row,"月迹",21,ink,48,1);brand.setTypeface(Typeface.DEFAULT_BOLD);brand.setLetterSpacing(.1f);
  TextView prev=label(row,"‹",25,muted,48,0);prev.setWidth(dp(48));prev.setGravity(17);Ui.touch(prev);prev.setOnClickListener(v->{offset--;refresh();swapDay();});prev.setContentDescription("前一天");
  date=label(row,"",13,ink,48,0);date.setGravity(17);Ui.touch(date);date.setOnClickListener(v->{offset=0;refresh();swapDay();});
  TextView next=label(row,"›",25,muted,48,0);next.setWidth(dp(48));next.setGravity(17);Ui.touch(next);next.setOnClickListener(v->{offset++;refresh();swapDay();});next.setContentDescription("后一天");
  LinearLayout hero=box(page,false,0,0,0);
  LinearLayout stats=box(hero,true,0,0,0);stats.setLayoutParams(new LinearLayout.LayoutParams(0,-2,.87f));stats.setPadding(dp(6),0,0,0);
  TextView model=label(stats,"NIKON  Z fc   /   DX",11,gold,26,0);model.setLetterSpacing(.09f);
  phaseTitle=label(stats,"",32,ink,54,0);phaseTitle.setTypeface(Typeface.DEFAULT_BOLD);
  info=label(stats,"",14,muted,0,0);info.setLineSpacing(dp(5),1);
  sky=new Sky();hero.addView(sky,new LinearLayout.LayoutParams(0,dp(174),1.13f));
  TextView find=button(box(page,false,0,0,6),"实景寻月",v->{startActivity(new Intent(this,Finder.class));Ui.slide(this,false);});
  paint(find,gold);find.setTextColor(bg);find.setTypeface(Typeface.DEFAULT_BOLD);find.setTextSize(16);
  Ui.icon(find,0,bg);find.setCompoundDrawablePadding(dp(9));find.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->{int pad=Math.max(0,(r-l-dp(31)-(int)find.getPaint().measureText("实景寻月"))/2);if(find.getPaddingLeft()!=pad)find.setPadding(pad,0,pad,0);});
  row=box(page,false,0,0,4);label(row,"手动曝光",17,ink,48,0).setTypeface(Typeface.DEFAULT_BOLD);label(row,"    M",14,gold,48,1);
  TextView reset=label(row,"重置补偿",13,gold,48,0);Ui.touch(reset);reset.setOnClickListener(v->{ev=0;refresh();});
  LinearLayout panel=box(page,true,card,12,0);paint(panel,card);
  row=box(panel,false,0,0,0);
  shutter=label(row,"",19,gold,64,1.2f);shutter.setGravity(17);
  settings=button(row,"",v->{String[] a=new String[apertures.length];for(int i=0;i<a.length;i++)a[i]="f/"+num(apertures[i]);choose("拍摄光圈",a,i->ap=i);});
  isoValue=button(row,"",v->choose("固定 ISO",new String[]{"100","200","400","800","1600","3200","6400"},i->iso=100<<i));
  for(TextView t:new TextView[]{settings,isoValue}){
   LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)t.getLayoutParams();lp.height=dp(64);lp.leftMargin=dp(8);t.setTextColor(ink);t.setTextSize(18);
  }
  row=box(panel,false,0,0,8);
  TextView down=button(row,"− ⅓",v->{ev=Math.max(-9,ev-1);refresh();});paint(down,0xff252b35);
  LinearLayout meter=box(row,true,0,0,0);meter.setLayoutParams(new LinearLayout.LayoutParams(0,dp(48),2f));
  compensation=label(meter,"",14,ink,26,0);meter.setGravity(17);
  meter.addView(new View(this){
   protected void onDraw(Canvas c){
    Paint p=new Paint(1);p.setStrokeCap(Paint.Cap.ROUND);
    for(int i=-9;i<=9;i++){float xx=getWidth()/2f+i*(getWidth()-dp(24))/18f;
     p.setColor(i==ev?gold:i%3==0?0xffb0b6bf:0xff636b78);p.setStrokeWidth(i==ev?dp(2):dp(1));c.drawLine(xx,dp(12),xx,dp(i==ev?1:i%3==0?5:8),p);}
   }
  },-1,dp(16));
  TextView up=button(row,"+ ⅓",v->{ev=Math.min(9,ev+1);refresh();});paint(up,0xff252b35);
  warning=label(box(panel,false,0,0,9),"",13,muted,0,1);warning.setGravity(17);
  row=box(page,false,0,0,12);
  scale=button(row,"",v->lensDialog());stack=button(row,"",v->timerMenu());
  for(TextView t:new TextView[]{scale,stack}){
   LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)t.getLayoutParams();params.height=dp(76);if(t==stack)params.leftMargin=dp(10);
   paint(t,card);t.setGravity(16);t.setTextColor(ink);t.setTextSize(16);t.setPadding(dp(12),0,dp(4),0);
   Ui.icon(t,t==scale?1:2,gold);t.setCompoundDrawablePadding(dp(10));
  }
  plan=label(box(page,false,0,0,0),"",12,muted,40,1);plan.setGravity(17);
  label(page,"现场检查",17,ink,54,0);
  label(page,"01   RAW 大尺寸，M 档，关闭自动 ISO。快门拨盘转到 1/3 STEP，用主指令拨盘调速。\n\n02   架稳三脚架，放大月面明暗交界处，手动对焦至环形山边缘清晰。\n\n03   先试拍并检查高光。月面过曝就按 − ⅓，再把新快门值调到相机上。\n\n04   固定机位连续拍摄，留意月球漂移。拍完挑清晰帧对齐叠加。",14,ink,0,0).setLineSpacing(dp(3),1);
  label(page,"\n月相按当地正午与平均朔望月估算，图示不含地平旋转。点日期回到今天。月面纹理来自 NASA/GSFC/Arizona State University（LRO），示意图不含天平动。曝光以满月 f/11、ISO 100、1/100 秒为基准，按月相经验修正。仅供晴空试拍，未计入薄云、低空消光或月食。",12,muted,0,0);
  refresh();if(b==null)Ui.launch(this,scroll,sky);
 }
 String num(double a){return a==(int)a?""+(int)a:""+a;}
 void swapDay(){
  if(!Ui.motion())return;
  sky.setAlpha(.65f);sky.setScaleX(.96f);sky.setScaleY(.96f);
  sky.animate().alpha(1).scaleX(1).scaleY(1).setDuration(220).start();Ui.appear(info);
 }
 void lensDialog(){
  Panel d=new Panel(this,"镜头焦距"); EditText input=d.input(""+focal,true);
  d.ok.setOnClickListener(v->{try{int f=Integer.parseInt(input.getText().toString());if(f>=8&&f<=3000){focal=f;refresh();d.dismiss();return;}}catch(Exception ignored){}d.error("请输入 8 到 3000 的整数");});
 }
 protected void onResume(){super.onResume();refresh();}
 void refresh(){
  prefs.edit().putInt("f",focal).putInt("a",ap).putInt("i",iso).putInt("n",frames).putInt("e",ev).apply();
  Calendar c=Calendar.getInstance();c.add(Calendar.DATE,offset);c.set(Calendar.HOUR_OF_DAY,12);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);
  phase=(c.getTimeInMillis()/86400000.0-10962.75972)/29.53058885;phase-=Math.floor(phase);
  lit=(1-Math.cos(phase*Math.PI*2))/2;stage=lit<.01?0:lit>.99?4:Math.abs(lit-.5)<.05?(phase<.5?2:6):lit>.5?(phase<.5?3:5):(phase<.5?1:7);
  date.setText((offset==0?"今天   ":"")+new SimpleDateFormat("yyyy.MM.dd",Locale.US).format(c.getTime()));
  phaseTitle.setText(names[stage]);info.setText(fmt("照亮    %.0f%%\n月龄    %.1f 天",lit*100,phase*29.53059));sky.invalidate();
  double raw=iso*Math.pow(11/apertures[ap],2)*Math.pow(2,-3*(1-lit)-ev/3.0);
  int speed=1;for(int s:speeds)if(Math.abs(Math.log(s/raw))<Math.abs(Math.log(speed/raw)))speed=s;
  Ui.metric(shutter,"快门",lit<.02?"—":speed==1?"1 s":"1/"+speed+" s");
  Ui.metric(settings,"光圈 ▾","f/"+num(apertures[ap]));Ui.metric(isoValue,"ISO ▾",""+iso); ((LinearLayout)compensation.getParent()).getChildAt(1).invalidate();compensation.setText(fmt("%+.1f EV",ev/3.0));
  warning.setText((lit<.02?"接近新月，月面难见，请换日期":raw>4000?"已达快门上限，请降低 ISO":speed<15?"建议提高 ISO，缩短曝光":"试拍后检查月面高光"));
  double px=focal*Math.tan(Math.toRadians(.518))*5568/23.5;
  Ui.metric(scale,"镜头焦距",focal+" mm");Ui.metric(stack,"堆栈计时",frames+" 张");
  plan.setText(fmt("月面约 %.0f px    ·    占画面 %.1f%%    ·    等效 %.0f mm",px,px/37.12,focal*1.5));
 }
 void timerMenu(){
  String[] options={"16 张","32 张","48 张","64 张","100 张"};
  choose("计划张数",options,i->{frames=new int[]{16,32,48,64,100}[i];timer();});
 }
 CountDownTimer clock;
 void timer(){
  Panel d=new Panel(this,"堆栈计时 · "+frames+" 张"); d.setMessage("在相机上设置每秒一张。倒数 3 秒后，请手动启动相机。");d.actions("关闭","开始");d.show();
  d.setOnDismissListener(x->{if(clock!=null)clock.cancel();getWindow().clearFlags(128);});
  d.ok.setOnClickListener(v->{getWindow().addFlags(128);v.setEnabled(false);
   long begin=SystemClock.elapsedRealtime()+3000;
   clock=new CountDownTimer(3000+frames*1000,100){
    public void onTick(long ms){long t=SystemClock.elapsedRealtime()-begin;d.setMessage(t<0?"准备  ·  "+((999-t)/1000)+" 秒":"计划进度    "+Math.min(frames,1+t/1000)+" / "+frames+" 张\n\n请留意取景边缘与焦点");}
    public void onFinish(){d.setMessage("计时结束，请在相机上核对实际张数。");v.setEnabled(true);getWindow().clearFlags(128);}
   }.start();
  });
 }
 protected void onDestroy(){if(clock!=null)clock.cancel();super.onDestroy();}

 class Sky extends View {
  final int n=512;
  final Bitmap globe=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);
  final int[] pixels=new int[n*n];
  final float[] albedo=new float[n*n],depth=new float[n*n];
  double drawn=-1; volatile boolean ready;
  Sky(){
   super(Main.this);setImportantForAccessibility(2);
   new Thread(()->{
   Bitmap map=BitmapFactory.decodeResource(getResources(),getResources().getIdentifier("lunar","raw",getPackageName()));
   int w=map.getWidth(),h=map.getHeight();int[] data=new int[w*h];map.getPixels(data,0,w,0,0,w,h);map.recycle();
   for(int j=0;j<n;j++){
    double y=(j+.5)*2/n-1;int v=(int)((.5+Math.asin(y)/Math.PI)*h);
    for(int i=0;i<n;i++){
     double x=(i+.5)*2/n-1,z2=1-x*x-y*y;if(z2<=0)continue;
     int k=j*n+i;depth[k]=(float)Math.sqrt(z2);
     int u=(int)((.5+Math.atan2(x,depth[k])/(2*Math.PI))*w);
     albedo[k]=Math.max(42,Math.min(248,(Color.green(data[v*w+u])-153)*2+181));
    }
   }
   ready=true;postInvalidate();
   }).start();
  }
  double current(){return phase;}
  void light(){
   float a=(float)Math.sin(phase*Math.PI*2),b=-(float)Math.cos(phase*Math.PI*2);
   for(int k=0;k<pixels.length;k++){
    float z=depth[k];if(z==0)continue;
    float l=a*((k%n+.5f)*2/n-1)+b*z;
    float f=l<=0?0:(float)Math.sqrt(Math.sqrt(l))*(.84f+.16f*z);
    int v=(int)(albedo[k]*f),q=(int)(albedo[k]*.085f*(1-f));
    pixels[k]=Color.rgb(v+q+4,v+q+7,(int)(v*.96f)+q+13);
   }
   globe.setPixels(pixels,0,n,0,0,n,n);drawn=phase;
  }
  protected void onDraw(Canvas c){
   if(!ready)return;
   if(drawn!=phase)light();
   float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.81f;
   Paint p=new Paint(3);c.translate(x,y);
   p.setShader(new RadialGradient(0,0,r*1.25f,new int[]{0x00496382,0x44496382,0x00496382},new float[]{0,.72f,1},Shader.TileMode.CLAMP));
   c.drawCircle(0,0,r*1.25f,p);p.setShader(null);
   c.drawBitmap(globe,null,new RectF(-r,-r,r,r),p);
  }
 }
}
