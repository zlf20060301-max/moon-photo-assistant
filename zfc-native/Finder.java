package studio.lunafc.moon;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.location.*;
import android.hardware.*;
import android.hardware.Camera;
import java.util.*;
import java.net.*;
import org.json.JSONObject;
import static java.lang.Math.*;

public class Finder extends Activity implements LocationListener,SensorEventListener,TextureView.SurfaceTextureListener {
 static final String GPS="android.permission.ACCESS_FINE_LOCATION",NET="android.permission.ACCESS_COARSE_LOCATION",CAM="android.permission.CAMERA";
 boolean pausedCam;
 TextView cameraKey;
 TextView heightValue,visibility,pos,weather,target,state;
 LocationManager lm; SensorManager sm;
 Location fix; Camera camera; TextureView preview; Overlay overlay;
 boolean active,tracking,oriented,poor,streaming;
 float[] acc,mag,matrix=new float[9];
 double az,alt,decl,fov=48;
 int amber=0xffeacb92,request;
 Handler handler=new Handler(Looper.getMainLooper());
 String fmt(String s,Object...args){return String.format(Locale.US,s,args);}
 int dp(int a){return round(a*getResources().getDisplayMetrics().density);}
 TextView text(LinearLayout l,String s,int size,int color,int height,float weight){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(17);
  l.addView(v,new LinearLayout.LayoutParams(weight==0?-1:0,height==0?-2:dp(height),weight));return v;
 }
 boolean granted(String p){return checkSelfPermission(p)==0;}
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(128);getWindow().setStatusBarColor(0xff0b0d11);
  lm=(LocationManager)getSystemService(LOCATION_SERVICE);sm=(SensorManager)getSystemService(SENSOR_SERVICE);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff0b0d11);setContentView(root);
  root.setPadding(dp(12),0,dp(12),dp(10));getWindow().setNavigationBarColor(0xff0b0d11);
  LinearLayout bar=new LinearLayout(this);root.addView(bar);
  text(bar,"‹ 返回",15,amber,48,1).setOnClickListener(v->finish());
  text(bar,"实景寻月",19,-1,48,2).setTypeface(Typeface.DEFAULT_BOLD);
  cameraKey=text(bar,"开相机",14,amber,48,1);cameraKey.setOnClickListener(v->{if(camera!=null){pausedCam=true;preview.animate().cancel();closeCam();preview.setAlpha(0f);state.setText("预览已关闭，仍可定位与查询天气");return;}pausedCam=false;if(!granted(CAM))requestPermissions(new String[]{CAM},1);else open();});
  Ui.touch(bar.getChildAt(0));Ui.touch(bar.getChildAt(2));
  LinearLayout metrics=new LinearLayout(this);root.addView(metrics);metrics.setPadding(0,dp(2),0,dp(2));
  target=text(metrics,"",18,amber,62,1);heightValue=text(metrics,"",18,amber,62,1);visibility=text(metrics,"",14,-1,62,1);
  root.addView(new Space(this),-1,dp(8));
  FrameLayout frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  Ui.surface(frame,0xff06070a,18);frame.setClipToOutline(true);
  preview=new TextureView(this);preview.setSurfaceTextureListener(this);frame.addView(preview);
  overlay=new Overlay();frame.addView(overlay);overlay.setContentDescription("后置相机取景窗");overlay.setOnClickListener(v->{if(!streaming)bar.getChildAt(2).performClick();});
  state=text(root,"竖持手机，开启相机后跟随金色指引",13,0xffb1bac7,40,0);
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(1);root.addView(dock);Ui.surface(dock,0xff181c23,20);dock.setPadding(dp(8),dp(4),dp(8),dp(8));
  pos=text(dock,"尚未定位  ·  仅在本页使用位置",13,0xffb1bac7,40,0);
  weather=text(dock,"查天气会向 Open-Meteo 发送\n保留两位小数的经纬度",13,-1,52,0);
  LinearLayout controls=new LinearLayout(this);dock.addView(controls);
  text(controls,"手机定位",15,amber,54,1).setOnClickListener(v->{if(!granted(GPS))requestPermissions(new String[]{GPS,NET},2);else locate();});
  text(controls,"手动坐标",15,amber,54,1).setOnClickListener(v->manual());
  text(controls,"查天气",15,amber,54,1).setOnClickListener(v->fetch());
  for(int i=0;i<3;i++){
   TextView key=(TextView)controls.getChildAt(i);Ui.touch(key);key.setTextSize(14);
   LinearLayout.LayoutParams layout=(LinearLayout.LayoutParams)key.getLayoutParams();layout.height=dp(48);layout.leftMargin=i==0?0:dp(8);
   Ui.surface(key,i==0?amber:0xff282e38,13);key.setTextColor(i==0?0xff0b0d11:-1);
  }
  if(granted(CAM))state.setText("正在打开后置相机…");
 }
 public void onRequestPermissionsResult(int code,String[] p,int[] r){
  if(code==1){if(granted(CAM))open();else state.setText("相机权限未开启，请在系统设置中允许");}
  else if(granted(GPS)||granted(NET))locate();else pos.setText("未获定位权限，可手动输入坐标");
 }
 void manual(){
  Panel d=new Panel(this,"手动坐标"); EditText e=d.input("",false);
  d.ok.setOnClickListener(v->{try{
   String[] a=e.getText().toString().trim().split("[,， ]+");
   double x=Double.parseDouble(a[0]),y=Double.parseDouble(a[1]);
   if(a.length!=2||!(abs(x)<=90&&abs(y)<=180))throw new Exception();
   Location l=new Location("manual");l.setLatitude(x);l.setLongitude(y);stopFix();use(l);d.dismiss();
  }catch(Exception ex){d.error("纬度 ±90，经度 ±180");}});
 }
 final Runnable timeout=()->{stopFix();if(fix==null)pos.setText("定位超时，请到开阔处重试或手动输入");};
 void stopFix(){handler.removeCallbacks(timeout);lm.removeUpdates(this);tracking=false;}
 void locate(){
  stopFix();fix=null;request++;weather.setText("查天气会向 Open-Meteo 发送两位小数坐标");update();
  try{
   for(String p:new String[]{"gps","network"})if((!p.equals("gps")||granted(GPS))&&lm.isProviderEnabled(p)){
    lm.requestLocationUpdates(p,1500,0,this);tracking=true;
   }
   pos.setText(tracking?"正在定位，请保持在前台…":"请打开系统定位或手动输入坐标");
   if(tracking)handler.postDelayed(timeout,45000);
  }catch(Exception ex){pos.setText("定位不可用，可手动输入坐标");}
 }
 public void onLocationChanged(Location l){
  if(!tracking||SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos()>60000000000L)return;
  if(fix==null||fix.getAccuracy()<=0||(l.getAccuracy()>0&&l.getAccuracy()<fix.getAccuracy()))use(l);
  if(l.getAccuracy()>0&&l.getAccuracy()<=15)stopFix();
 }
 public void onStatusChanged(String p,int s,Bundle b){}
 public void onProviderEnabled(String p){}
 public void onProviderDisabled(String p){}
 void use(Location l){
  if(fix==null||!grid(fix).equals(grid(l))){request++;weather.setText("查天气会向 Open-Meteo 发送\n保留两位小数的经纬度");}
  fix=l;decl=new GeomagneticField((float)l.getLatitude(),(float)l.getLongitude(),(float)l.getAltitude(),System.currentTimeMillis()).getDeclination();
  String source="manual".equals(l.getProvider())?"手动":(l.isFromMockProvider()?"模拟":granted(GPS)?"手机":"粗略")+(l.getAccuracy()>=1?fmt(" ±%.0f m",l.getAccuracy()):" · 精度未知");
  pos.setText(fmt("%s   ·   %.5f, %.5f",source,l.getLatitude(),l.getLongitude()));update();
 }
 String grid(Location l){return fmt("latitude=%.2f&longitude=%.2f",l.getLatitude(),l.getLongitude());}
 void update(){
  if(fix==null){Ui.metric(target,"方位角 AZ","—");Ui.metric(heightValue,"高度角 ALT","—");visibility.setText("等待定位");}
  else{
   double[] a=Lunar.at(System.currentTimeMillis(),fix.getLatitude(),fix.getLongitude());az=a[0];alt=a[1];
   Ui.metric(target,"方位角 AZ",fmt("%.1f°",az));Ui.metric(heightValue,"高度角 ALT",fmt("%+.1f°",alt));
   String dir=new String[]{"北","东北","东","东南","南","西南","西","西北"}[(int)round(az/45)%8];
   Ui.metric(visibility,dir,alt<0?"地平线下":"地平线上");
  }overlay.invalidate();
 }
 final Runnable tick=new Runnable(){public void run(){update();handler.postDelayed(this,5000);}};
 String condition(int c){return c==0?"晴":c==1?"少云":c==2?"多云":c==3?"阴":c<=48?"雾":c<=67?"雨":c<=77?"雪":c<=82?"阵雨":c<=86?"阵雪":"雷暴";}
 void fetch(){
  if(fix==null){Toast.makeText(this,"请先定位或输入坐标",0).show();return;}
  int id=++request;String coords=grid(fix);weather.setText("正在获取当地天气…");
  new Thread(()->{
   String result;
   try{
    URL url=new URL("https://api.open-meteo.com/v1/forecast?"+coords+"&current=temperature_2m,cloud_cover,weather_code,wind_speed_10m&timeformat=unixtime");
    URLConnection conn=url.openConnection();conn.setConnectTimeout(12000);conn.setReadTimeout(12000);
    try(Scanner sc=new Scanner(conn.getInputStream(),"UTF-8")){
     JSONObject j=new JSONObject(sc.useDelimiter("\\A").next()).getJSONObject("current");
     long time=j.getLong("time")*1000L;
     result=fmt("%s  %.1f°C   云量 %d%%   风 %.1f km/h\nOpen-Meteo  %tm/%<td %<tR  %s",condition(j.getInt("weather_code")),j.getDouble("temperature_2m"),j.getInt("cloud_cover"),j.getDouble("wind_speed_10m"),time,abs(System.currentTimeMillis()-time)>3600000?"数据已过期":"模型估计");
    }
   }catch(Exception ex){result="天气获取失败，请检查网络后重试";}
   String msg=result;runOnUiThread(()->{if(id==request&&!isDestroyed())weather.setText(msg);});
  }).start();
 }

 public void finish(){super.finish();Ui.slide(this,true);}
 protected void onResume(){
  super.onResume();active=true;tick.run();
  Sensor rv=sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
  if(rv==null||!sm.registerListener(this,rv,SensorManager.SENSOR_DELAY_GAME)){
   for(int type:new int[]{1,2}){Sensor s=sm.getDefaultSensor(type);if(s!=null)sm.registerListener(this,s,SensorManager.SENSOR_DELAY_GAME);}
  }
  if(preview.isAvailable())open();
 }
 protected void onPause(){
  if(tracking&&fix==null)pos.setText("定位已暂停，点击手机定位重试");
  active=false;sm.unregisterListener(this);oriented=false;acc=mag=null;handler.removeCallbacks(tick);stopFix();closeCam();super.onPause();
 }
 public void onAccuracyChanged(Sensor s,int quality){if(s.getType()!=1)poor=quality<2;}
 public void onSensorChanged(SensorEvent event){
  int type=event.sensor.getType();
  if(type==11)SensorManager.getRotationMatrixFromVector(matrix,event.values);
  else{
   if(type==1)acc=event.values.clone();else mag=event.values.clone();
   if(acc==null||mag==null||!SensorManager.getRotationMatrix(matrix,null,acc,mag))return;
  }
  oriented=true;overlay.postInvalidateOnAnimation();
 }
 public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){open();}
 public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){closeCam();open();}
 public boolean onSurfaceTextureDestroyed(SurfaceTexture s){closeCam();return true;}
 public void onSurfaceTextureUpdated(SurfaceTexture s){if(camera!=null&&!streaming){streaming=true;preview.setAlpha(1f);if(Ui.motion()){preview.setAlpha(0f);preview.animate().alpha(1f).setDuration(200).start();}cameraKey.setText("关相机");state.setText("后置实景   ·   竖持手机，远离磁性物体");overlay.invalidate();}}
 void closeCam(){cameraKey.setText("开相机");streaming=false;if(camera!=null){camera.release();camera=null;}overlay.invalidate();}
 void open(){
  if(pausedCam||!active||!granted(CAM)||camera!=null||!preview.isAvailable())return;
  try{
   Camera.CameraInfo info=new Camera.CameraInfo();
   for(int i=0;i<Camera.getNumberOfCameras();i++){
    Camera.getCameraInfo(i,info);if(info.facing==0){camera=Camera.open(i);break;}
   }
   if(camera==null)throw new Exception();
   Camera.Parameters p=camera.getParameters();
   Camera.Size size=p.getPreviewSize();
   for(Camera.Size s:p.getSupportedPreviewSizes())if(s.width==1280&&s.height==720)size=s;
   p.setPreviewSize(size.width,size.height);camera.setParameters(p);
   int deg=(info.orientation-90*getWindowManager().getDefaultDisplay().getRotation()+360)%360;
   camera.setDisplayOrientation(deg);boolean swap=deg%180!=0;
   float ratio=swap?(float)size.height/size.width:(float)size.width/size.height;
   float width=preview.getWidth(),height=preview.getHeight(),sx=max(1f,ratio*height/width),sy=max(1f,width/height/ratio);
   Matrix transform=new Matrix();transform.setScale(sx,sy,width/2,height/2);preview.setTransform(transform);
   float angle=swap?p.getVerticalViewAngle():p.getHorizontalViewAngle();
   if(angle>1&&angle<175)fov=toDegrees(2*atan(tan(toRadians(angle/2))/sx));
   camera.setPreviewTexture(preview.getSurfaceTexture());camera.startPreview();
   state.setText("等待后置相机画面…");
   camera.setErrorCallback((error,c)->{closeCam();state.setText("相机中断，请点「开相机」重试");});
  }catch(Exception e){closeCam();state.setText("无法打开后置相机，请检查权限和占用后重试");}
 }
 class Overlay extends View{
  Paint p=new Paint(3);
  Overlay(){super(Finder.this);p.setTextAlign(Paint.Align.CENTER);p.setShadowLayer(dp(3),0,1,Color.BLACK);}
  protected void onDraw(Canvas c){
   float x=getWidth()/2f,y=getHeight()/2f;
   p.setTextSize(dp(15));p.setColor(amber);p.setStyle(Paint.Style.FILL);
   p.setStrokeWidth(dp(2));
   for(int i=0;i<4;i++){
    float u=i%2==0?dp(14):2*x-dp(14),v=i<2?dp(14):2*y-dp(14);
    c.drawLine(u,v,u+(i%2==0?1:-1)*dp(15),v,p);c.drawLine(u,v,u,v+(i<2?1:-1)*dp(15),p);
   }
   if(!streaming){
    p.setShader(new RadialGradient(x,y,Math.max(1,Math.min(x,y)),0xff222933,0xff06070a,Shader.TileMode.CLAMP));c.drawCircle(x,y,Math.min(x,y),p);p.setShader(null);
    c.save();c.translate(x,y-dp(18));p.setStrokeWidth(dp(1));
    for(int j=0;j<60;j++){p.setColor(j%5==0?amber:0xff505864);c.drawLine(0,-dp(42),0,-dp(j%5==0?36:39),p);c.rotate(6);}
    c.restore();p.setColor(amber);
    p.setStyle(Paint.Style.STROKE);c.drawCircle(x,y-dp(18),dp(22),p);c.drawCircle(x,y-dp(18),dp(9),p);
    p.setStyle(Paint.Style.FILL);c.drawText("轻触开启后置相机",x,y+dp(58),p);return;
   }
   p.setStrokeWidth(dp(2));p.setStyle(Paint.Style.STROKE);p.setColor(-1);
   p.setStrokeWidth(dp(1));c.drawCircle(x,y,dp(18),p);c.drawLine(x-10,y,x+10,y,p);c.drawLine(x,y-10,x,y+10,p);
   p.setStyle(Paint.Style.FILL);
   if(fix==null){c.drawText("点击手机定位或手动输入坐标",x,dp(29),p);return;}
   if(!oriented){c.drawText("方向传感器未就绪，请参考上方角度",x,dp(29),p);return;}
   float[] m=matrix;
   double heading=(toDegrees(atan2(-m[2],-m[5]))+decl+360)%360;
   c.drawText(fmt("朝向 %.0f°    仰角 %+.0f°    %s",heading,toDegrees(asin(max(-1,min(1,-m[8])))),poor?"请校准指南针":""),x,dp(26),p);

   if(alt<0){c.drawText("月球在地平线下，当前不可见",x,2*y-dp(18),p);return;}
   double a=toRadians(az-decl),b=toRadians(alt),east=sin(a)*cos(b),north=cos(a)*cos(b),up=sin(b);
   double dx=m[0]*east+m[3]*north+m[6]*up,dy=-(m[1]*east+m[4]*north+m[7]*up),z=-(m[2]*east+m[5]*north+m[8]*up);
   double angle=toDegrees(acos(min(1,max(-1,z)))),f=x/tan(toRadians(fov/2)),k=f/max(.001,z);
   p.setColor(amber);
   if(z>0&&abs(dx*k)<x-dp(21)&&abs(dy*k)<y-dp(45)){
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));c.drawCircle(x+(float)(dx*k),y+(float)(dy*k),dp(14),p);p.setStyle(Paint.Style.FILL);
   }else{
    c.save();c.translate(x,y);c.rotate((float)toDegrees(atan2(dy,dx)));float r=min(x,y)*.52f;
    Path path=new Path();path.moveTo(r,0);path.lineTo(r-dp(22),-dp(11));path.lineTo(r-dp(16),0);path.lineTo(r-dp(22),dp(11));path.close();c.drawPath(path,p);c.restore();
   }
   c.drawText(angle<2?"已接近目标，请目视确认":fmt("沿金色指引转动   ·   相差 %.1f°",angle),x,2*y-dp(18),p);
  }
 }
}
