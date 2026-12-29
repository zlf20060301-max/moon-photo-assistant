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
 final int bg=0xff09111d,card=0xff142235,ink=0xffedf4ff,muted=0xffa4b7cf,gold=0xffffce88;
 LinearLayout page;
 SharedPreferences prefs;
 int focal,ap,iso,ev,frames,offset;
 double[] apertures={2.8,4,4.5,5.6,6.3,7.1,8,9,10,11,13,16};
 int[] speeds={1,2,3,4,5,6,8,10,13,15,20,25,30,40,50,60,80,100,125,160,200,250,320,400,500,640,800,1000,1250,1600,2000,2500,3200,4000};
 String[] names={"新月","蛾眉月","上弦月","盈凸月","满月","亏凸月","下弦月","残月"};
 double phase,lit;
 int stage;
 TextView date,info,shutter,warning,settings,scale,plan;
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
  TextView v=label(l,s,15,gold,46,1);v.setGravity(Gravity.CENTER);v.setOnClickListener(cb);return v;
 }
 void choose(String title,String[] items,java.util.function.IntConsumer fn){
  new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,i)->{fn.accept(i);refresh();}).show();
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
  prefs=getSharedPreferences("camera",0);focal=prefs.getInt("f",300);ap=prefs.getInt("a",6);iso=prefs.getInt("i",200);frames=prefs.getInt("n",48);ev=prefs.getInt("e",0);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(16),dp(8),dp(16),dp(28));scroll.addView(page);setContentView(scroll);
  LinearLayout row=box(page,false,0,0,0);
  label(row,"月迹",23,ink,44,1).setTypeface(Typeface.DEFAULT_BOLD);
  label(row,"NIKON   Z fc    /    DX",12,gold,44,0);
  TextView find=button(box(page,false,card,0,4),"定位与天气     ·     相机实景寻月    →",v->startActivity(new Intent(this,Finder.class)));
  LinearLayout hero=box(page,true,card,8,6);
  row=box(hero,false,0,0,0);
  button(row,"‹",v->{offset--;refresh();}).setTextSize(26);
  date=label(row,"",14,ink,44,4);date.setGravity(Gravity.CENTER);date.setOnClickListener(v->{offset=0;refresh();});
  button(row,"›",v->{offset++;refresh();}).setTextSize(26);
  sky=new Sky();hero.addView(sky,new LinearLayout.LayoutParams(-1,dp(117)));
  info=label(hero,"",14,ink,36,0);info.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(36)));info.setGravity(Gravity.CENTER);
  row=box(page,false,0,0,8);label(row,"手动曝光  ·  M",16,ink,38,1);
  TextView reset=label(row,"重置补偿",13,gold,44,0);reset.setOnClickListener(v->{ev=0;refresh();});
  LinearLayout panel=box(page,true,card,12,0);
  row=box(panel,false,0,0,0);
  shutter=label(row,"",25,gold,44,1);
  settings=label(row,"",17,ink,44,0);
  row=box(panel,false,0,0,2);
  button(row,"光圈 ▾",v->{String[] a=new String[apertures.length];for(int i=0;i<a.length;i++)a[i]="f/"+num(apertures[i]);choose("拍摄光圈",a,i->ap=i);});
  button(row,"ISO ▾",v->choose("固定 ISO",new String[]{"100","200","400","800","1600","3200","6400"},i->iso=100<<i));
  button(row,"− ⅓",v->{ev=Math.max(-9,ev-1);refresh();});
  button(row,"+ ⅓",v->{ev=Math.min(9,ev+1);refresh();});
  warning=label(panel,"",13,muted,0,0);
  LinearLayout lens=box(page,true,card,14,12);
  scale=label(lens,"",16,ink,32,0);plan=label(lens,"",13,muted,0,0);lens.setOnClickListener(v->lensDialog());
  row=box(page,false,0,0,12);TextView start=button(row,"堆栈拍摄计时   →",v->timerMenu());paint(start,gold);start.setTextColor(bg);
  label(page,"现场检查",17,ink,54,0);
  label(page,"01   RAW 大尺寸，M 档，关闭自动 ISO。快门拨盘转到 1/3 STEP，用主指令拨盘调速。\n\n02   架稳三脚架，放大月面明暗交界处，手动对焦至环形山边缘清晰。\n\n03   先试拍并检查高光。月面过曝就按 − ⅓，再把新快门值调到相机上。\n\n04   固定机位连续拍摄，留意月球漂移。拍完挑清晰帧对齐叠加。",14,ink,0,0).setLineSpacing(dp(3),1);
  label(page,"\n月相按当地正午与平均朔望月估算，图示不含地平旋转。点日期回到今天。曝光以满月 f/11、ISO 100、1/100 秒为基准，按月相经验修正。仅供晴空试拍，未计入薄云、低空消光或月食。",12,muted,0,0);
  refresh();
 }
 String num(double a){return a==(int)a?""+(int)a:""+a;}
 void lensDialog(){
  EditText input=new EditText(this);input.setInputType(2);input.setText(""+focal);input.selectAll();
  AlertDialog d=new AlertDialog.Builder(this).setTitle("实际焦距（含增倍镜）· mm").setView(input).setNegativeButton("取消",null).setPositiveButton("确定",null).show();
  d.getButton(-1).setOnClickListener(v->{try{int f=Integer.parseInt(input.getText().toString());if(f>=8&&f<=3000){focal=f;refresh();d.dismiss();return;}}catch(Exception ignored){}input.setError("请输入 8 至 3000");});
 }
 protected void onResume(){super.onResume();refresh();}
 void refresh(){
  prefs.edit().putInt("f",focal).putInt("a",ap).putInt("i",iso).putInt("n",frames).putInt("e",ev).apply();
  Calendar c=Calendar.getInstance();c.add(Calendar.DATE,offset);c.set(Calendar.HOUR_OF_DAY,12);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);
  phase=(c.getTimeInMillis()/86400000.0-10962.75972)/29.53058885;phase-=Math.floor(phase);
  lit=(1-Math.cos(phase*Math.PI*2))/2;stage=(int)Math.round(phase*8)%8;
  date.setText((offset==0?"今天   ":"")+new SimpleDateFormat("yyyy.MM.dd",Locale.US).format(c.getTime()));
  info.setText(fmt("%s    ·    照亮 %.0f%%    ·    月龄 %.1f 天",names[stage],lit*100,phase*29.53059));sky.invalidate();
  double raw=iso*Math.pow(11/apertures[ap],2)*Math.pow(2,-3*(1-lit)-ev/3.0);
  int speed=1;for(int s:speeds)if(Math.abs(Math.log(s/raw))<Math.abs(Math.log(speed/raw)))speed=s;
  shutter.setText(lit<.02?"—":speed==1?"1 s":"1/"+speed+" s");
  settings.setText("f/"+num(apertures[ap])+"    ISO "+iso);
  warning.setText(fmt("%+.1f EV   ·   ",ev/3.0)+(lit<.02?"接近新月，月面难见，请换日期":raw>4000?"已达快门上限，请降低 ISO":speed<15?"建议提高 ISO，缩短曝光":"试拍后检查月面高光"));
  double px=focal*Math.tan(Math.toRadians(.518))*5568/23.5;
  scale.setText(fmt("%d mm   ▾      月面直径约 %.0f px",focal,px));
  plan.setText(fmt("占画面高度 %.1f%%   ·   等效约 %.0f mm",px/37.12,focal*1.5));
 }
 void timerMenu(){
  String[] options={"16 张","32 张","48 张","64 张","100 张"};
  choose("计划张数 · 每秒一次提示",options,i->{frames=new int[]{16,32,48,64,100}[i];timer();});
 }
 CountDownTimer clock;
 void timer(){
  AlertDialog d=new AlertDialog.Builder(this).setTitle("堆栈计时  /  "+frames+" 张").setMessage("在相机上设置每秒一张的间隔拍摄。点击开始，倒数 3 秒后同步启动相机。\n\n仅显示计划进度，不触发快门。").setNegativeButton("关闭",null).setPositiveButton("开始",null).show();
  d.setOnDismissListener(x->{if(clock!=null)clock.cancel();getWindow().clearFlags(128);});
  d.getButton(-1).setOnClickListener(v->{getWindow().addFlags(128);v.setEnabled(false);
   long begin=SystemClock.elapsedRealtime()+3000;
   clock=new CountDownTimer(3000+frames*1000,100){
    public void onTick(long ms){long t=SystemClock.elapsedRealtime()-begin;d.setMessage(t<0?"准备  ·  "+((999-t)/1000)+" 秒":"计划进度    "+Math.min(frames,1+t/1000)+" / "+frames+" 张\n\n请留意取景边缘与焦点");}
    public void onFinish(){d.setMessage("计时结束，请在相机上核对实际张数。");v.setEnabled(true);getWindow().clearFlags(128);}
   }.start();
  });
 }
 protected void onDestroy(){if(clock!=null)clock.cancel();super.onDestroy();}
 class Sky extends View {
  Sky(){super(Main.this);setImportantForAccessibility(2);}
  protected void onDraw(Canvas c){
   Paint p=new Paint(3);float w=getWidth(),h=getHeight(),r=h*.426f;c.translate(w/2,h/2);
   Random rand=new Random(87);
   for(int i=0;i<92;i++){p.setColor(0xffaccfff);p.setAlpha(40+rand.nextInt(160));c.drawCircle((rand.nextFloat()-.5f)*w,(rand.nextFloat()-.5f)*h,rand.nextFloat()*dp(1),p);}
   p.setShader(new RadialGradient(0,0,r*1.65f,0x556da6e2,0x006da6e2,Shader.TileMode.CLAMP));c.drawCircle(0,0,r*1.65f,p);p.setShader(null);
   c.scale(r,r);p.setColor(0xff26374c);c.drawCircle(0,0,1,p);
   Path path=new Path();double k=Math.cos(phase*2*Math.PI);int sign=phase<.5?1:-1;
   for(int i=0;i<=360;i++){double t=Math.PI*i/180;float x=(float)(sign*Math.sin(t)*(i>180?-k:1)),y=(float)Math.cos(t);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
   path.close();c.clipPath(path);p.setShader(new RadialGradient(-.2f,-.3f,1.4f,0xfffff3d7,0xffaba396,Shader.TileMode.CLAMP));c.drawCircle(0,0,1,p);p.setShader(null);
   for(int i=0;i<550;i++){float x=rand.nextFloat()*2-1,y=rand.nextFloat()*2-1,s=rand.nextFloat()*(i<24?.21f:.045f);p.setColor(i<24?0x23534338:0x26433831);c.drawCircle(x,y,s,p);p.setColor(0x30ffffff);c.drawCircle(x+s*.18f,y+s*.21f,s*.8f,p);}
  }
 }
}
