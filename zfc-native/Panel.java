package studio.lunafc.moon;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.util.function.IntConsumer;

final class Panel extends Dialog {
 final Activity a;
 final LinearLayout body;
 final int gold=0xffeacb92,white=0xfff2f6fc,soft=0xffa8bad1,light=0xff282e38,base=0xff181c23;
 TextView ok,note;
 int dp(int x){return Math.round(x*a.getResources().getDisplayMetrics().density);}
 GradientDrawable shape(int c,int r,int edge){
  GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));
  if(edge!=0)g.setStroke(dp(1),edge);return g;
 }
 Panel(Activity a,String title){
  super(a,android.R.style.Theme_Material_Dialog_NoActionBar);this.a=a;
  Window w=getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setDimAmount(.72f);
  w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  setCanceledOnTouchOutside(true);
  ScrollView scroll=new ScrollView(a);scroll.setBackground(shape(base,24,0xff2b3d54));
  body=new LinearLayout(a);body.setOrientation(1);body.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(body);setContentView(scroll);
  LinearLayout head=row(0);TextView h=text(head,title,21,white,40,1);h.setTypeface(Typeface.DEFAULT_BOLD);
  TextView close=text(head,"×",23,soft,48,0);close.setWidth(dp(48));close.setGravity(17);feedback(close);close.setContentDescription("关闭");close.setOnClickListener(v->dismiss());
 }
 public void show(){super.show();Ui.appear(getWindow().getDecorView());getWindow().setLayout(Math.min(dp(410),a.getResources().getDisplayMetrics().widthPixels-dp(32)),-2);}
 LinearLayout row(int top){
  LinearLayout l=new LinearLayout(a);l.setGravity(17);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
  p.topMargin=dp(top);body.addView(l,p);return l;
 }
 TextView text(LinearLayout l,String s,int size,int color,int height,float wt){
  TextView t=new TextView(a);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setGravity(16);
  l.addView(t,new LinearLayout.LayoutParams(wt>0?0:-2,height==0?-2:dp(height),wt));return t;
 }
 void feedback(TextView t){
  t.setFocusable(true);
  t.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x45ffffff),null,shape(0xffffffff,14,0)));
 }
 TextView chip(LinearLayout l,String name,boolean selected){
  if(l.getChildCount()>0)l.addView(new Space(a),dp(8),1);
  TextView t=text(l,name,15,selected?base:white,48,1);t.setGravity(17);
  feedback(t);t.setBackground(shape(selected?gold:light,14,0));return t;
 }
 void actions(String cancel,String action){
  LinearLayout l=row(20);chip(l,cancel,false).setOnClickListener(v->dismiss());ok=chip(l,action,true);ok.setTypeface(Typeface.DEFAULT_BOLD);
 }
 void setMessage(String s){
  if(note==null){note=text(row(8),s,15,soft,0,1);note.setLineSpacing(dp(4),1);}
  note.setAccessibilityLiveRegion(1);note.setText(s);
 }
 void error(String s){note.setTextColor(0xffffa291);note.setAccessibilityLiveRegion(1);note.setText(s);}
 class Framing extends View {
  int focal;Paint pen=new Paint(3);
  Framing(){super(a);}
  protected void onDraw(Canvas c){
   if(focal<8||focal>3000)return;
   float w=getWidth(),x=w/2,y=dp(23),h=dp(38);
   pen.setColor(0xff07111e);c.drawRoundRect(0,y-h/2,h*1.5f,y+h/2,dp(5),dp(5),pen);
   pen.setColor(0xff556d88);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(1));c.drawRoundRect(0,y-h/2,h*1.5f,y+h/2,dp(5),dp(5),pen);
   pen.setStyle(Paint.Style.FILL);pen.setColor(gold);
   float fraction=(float)(focal*Math.tan(Math.toRadians(.518))*1.5/23.5);
   c.save();c.clipRect(0,y-h/2,h*1.5f,y+h/2);c.drawCircle(h*.75f,y,h*fraction/2,pen);c.restore();
   float left=dp(74),right=w-dp(4);
   for(int i=0;i<=30;i++){
    float xx=left+(right-left)*i/30;
    pen.setColor(i%5==0?0xff8ca2be:0xff435972);
    c.drawLine(xx,dp(18),xx,dp(i%5==0?6:12),pen);
   }
   float mark=left+(right-left)*(float)(Math.log(focal/8.0)/Math.log(375));
   pen.setColor(gold);pen.setStrokeWidth(dp(2));c.drawLine(mark,dp(2),mark,dp(20),pen);
   pen.setColor(soft);pen.setTextSize(dp(13));c.drawText("月面占画面高度约 "+Math.round(fraction*100)+"%",left,dp(40),pen);
  }
 }
 EditText input(String initial,boolean lens){
  String help=lens?"使用增倍镜时，请输入增倍后的焦距":"WGS84 坐标，先纬度后经度";
  setMessage(help);
  LinearLayout field=row(16);field.setBackground(shape(0xff0b0d11,16,0xff415775));
  EditText e=new EditText(a);e.setSingleLine();e.setBackground(null);e.setTextColor(white);e.setHintTextColor(soft);e.setHighlightColor(0x665a93b9);
  e.setContentDescription(lens?"实际焦距，毫米":"纬度和经度");e.setTextSize(lens?32:16);e.setGravity(lens?17:16);e.setPadding(dp(lens?2:12),0,dp(lens?2:12),0);
  e.setOnFocusChangeListener((v,focus)->field.setBackground(shape(0xff0b0d11,16,focus?gold:0xff415775)));
  field.addView(e,new LinearLayout.LayoutParams(0,dp(66),1));
  TextView[] chips=new TextView[4];
  TextView equivalent=lens?text(row(6),"",13,soft,26,1):null;
  Framing framing=new Framing();
  if(lens){
   body.addView(framing,new LinearLayout.LayoutParams(-1,dp(48)));
   e.setTypeface(Typeface.MONOSPACE);e.setTextSize(30);
   equivalent.setGravity(17);
   e.setInputType(2);
   TextView minus=text(field,"−",25,gold,54,0);field.removeView(minus);field.addView(minus,0);minus.setWidth(dp(48));minus.setGravity(17);
   minus.setContentDescription("减少 10 毫米");feedback(minus);
   field.removeView(e);
   LinearLayout readout=new LinearLayout(a);readout.setGravity(17);
   field.addView(readout,new LinearLayout.LayoutParams(0,dp(66),1));
   e.setMinWidth(dp(38));e.setMaxWidth(dp(100));
   readout.addView(e,new LinearLayout.LayoutParams(-2,dp(66)));
   text(readout,"mm",15,soft,54,0).setPadding(dp(4),0,0,0);
   readout.setOnClickListener(v->{e.requestFocus();((android.view.inputmethod.InputMethodManager)a.getSystemService("input_method")).showSoftInput(e,0);});
   TextView plus=text(field,"+",25,gold,54,0);plus.setWidth(dp(48));plus.setGravity(17);plus.setContentDescription("增加 10 毫米");feedback(plus);
   minus.setText("−10");plus.setText("+10");minus.setTextSize(16);plus.setTextSize(16);
   minus.setWidth(dp(54));plus.setWidth(dp(54));
   minus.setOnClickListener(v->adjust(e,-10));plus.setOnClickListener(v->adjust(e,10));
   LinearLayout presets=row(12);
   String[] values={"200","300","400","600"};
   for(int i=0;i<4;i++){chips[i]=chip(presets,values[i],false);chips[i].setOnClickListener(v->{e.setText(((TextView)v).getText());e.setSelection(e.length());});}
  }else e.setHint("例：39.90, 116.40");
  e.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int i,int j,int k){}
   public void onTextChanged(CharSequence s,int i,int j,int k){}
   public void afterTextChanged(Editable s){
    note.setText(help);note.setTextColor(soft);
    if(lens){
     int f=0;try{f=Integer.parseInt(s.toString());}catch(Exception ignored){}
     framing.focal=f;framing.invalidate();
     equivalent.setText(f>=8&&f<=3000?"DX 画幅    ·    等效 "+Math.round(f*1.5)+" mm":"可输入 8 至 3000 mm");
    }
    if(lens)for(TextView t:chips){boolean match=t.getText().toString().contentEquals(s);t.setSelected(match);t.setTypeface(match?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);t.setTextColor(match?gold:white);t.setBackground(shape(match?0xff363333:light,14,match?gold:0));}
   }
  });
  e.setText(initial);e.setSelectAllOnFocus(true);e.setImeOptions(6);
  actions("取消",lens?"应用焦距":"使用坐标");
  e.setOnEditorActionListener((v,id,key)->{if(id==6){ok.performClick();return true;}return false;});
  body.setFocusableInTouchMode(true);body.requestFocus();show();return e;
 }
 void adjust(EditText e,int n){
  try{long f=Long.parseLong(e.getText().toString());e.setText(""+Math.max(8,Math.min(3000,f+n)));e.setSelection(e.length());}catch(Exception ex){error("请输入 8 到 3000 的整数");}
 }
 void choices(String[] items,int current,IntConsumer fn){
  LinearLayout l=null;
  for(int i=0;i<items.length;i++){
   if(i%3==0)l=row(10);
   final int j=i;TextView choice=chip(l,items[i],i==current);choice.setSelected(i==current);choice.setOnClickListener(v->{dismiss();fn.accept(j);});
  }
  for(int i=items.length;i%3!=0;i++){
   l.addView(new Space(a),dp(8),1);
   l.addView(new Space(a),new LinearLayout.LayoutParams(0,1,1));
  }
  show();
 }
}
