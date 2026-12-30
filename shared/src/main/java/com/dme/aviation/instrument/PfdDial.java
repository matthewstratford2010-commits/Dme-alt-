package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.Locale;
/** Original DME compact observer display. All dimensions in a 480 unit round watch frame. */
public final class PfdDial {
 private final Paint p=new Paint(3);private Canvas c;
 private static final int FG=0xffedf5f5, MUTE=0xff9aafb9, TEAL=0xff70e5d4, AMBER=0xffffc36a, BG=0xff0a131a;
 private void ink(int col){p.setColor(col);p.setStyle(Paint.Style.FILL);p.setShader(null);}
 private void fill(float l,float t,float r,float b,int col){ink(col);c.drawRect(l,t,r,b,p);}
 private void line(float x,float y,float a,float b,float w,int col){ink(col);p.setStrokeWidth(w);c.drawLine(x,y,a,b,p);}
 private void text(String s,float x,float y,float size,int col){ink(col);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 private String value(double v){return Double.isFinite(v)?String.format(Locale.US,"%.0f",v):"—";}
 private void drums(float l,float r,float mid,double v,boolean speed){
  if(!Double.isFinite(v)||Math.abs(v)>99999||(speed&&(v<0||v>=1000))){
   text(value(v),(l+r)/2,mid+7,18,FG);return;
  }
  float col=speed?16:12, size=speed?22:17, pitch=speed?23:19;
  int[] places=speed?new int[]{100,10,1}:new int[]{10000,1000,100,10,1};
  float x=(l+r)/2-(places.length-1)*col/2+(v<0?4:0);
  c.save();c.clipRect(l,mid-13,r,mid+13);
  if(v<0)text("−",x-col*.83f,mid+6,15,FG);
  for(int place:places){
   double pos=AirspeedMath.drumPosition(Math.abs(v),place);long n=(long)Math.floor(pos);
   float y=mid+size*.34f+(float)(pos-n)*pitch;
   if(place!=1&&pos==n)text(""+AirspeedMath.digit(n),x,y,size,FG);
   else for(int i=-1;i<=1;i++)text(""+AirspeedMath.digit(n+i),x,y-i*pitch,size,FG);
   x+=col;
  }
  c.restore();
 }
 private void trend(float x,float mid,float top,float bottom,double delta,float unitScale){
  if(!Double.isFinite(delta)||Math.abs(delta*unitScale)<=3)return;
  float y=Math.max(top+9,Math.min(bottom-9,mid-(float)delta*unitScale));
  int prediction=0xff4fe68a;line(x,mid,x,y,2.4f,prediction);float a=y<mid?6:-6;
  line(x,y,x-4,y+a,2,prediction);line(x,y,x+4,y+a,2,prediction);
 }
 private void tape(float l,float r,double v,double delta,int step,float unitScale,boolean left){
  float top=136,bottom=342,mid=239;
  ink(0xff293a44);c.drawRoundRect(l,top,r,bottom,8,8,p);
  c.save();c.clipRect(l,top,r,bottom);
  if(Double.isFinite(v)){
   int minor=step/2,base=(int)Math.floor(v/minor)*minor;
   for(int i=-24;i<=24;i++){int n=base+i*minor;if(left&&n<0)continue;float y=mid-(float)(n-v)*unitScale;
    if(y<top||y>bottom)continue;boolean major=n%step==0;float tick=major?9:4;
    line(left?r-tick:l,y,left?r:l+tick,y,major?1.8f:1,FG);
    if(major)text(""+n,(l+r)/2,y+5,14,FG);
   }
  }
  c.restore();
  ink(TEAL);c.drawRoundRect(l-3,mid-15,r+3,mid+15,4,4,p);
  ink(BG);c.drawRoundRect(l-1,mid-13,r+1,mid+13,3,3,p);
  drums(l,r,mid,v,left);
  if(Double.isFinite(v))trend(left?l-9:r+9,mid,top,bottom,delta,unitScale);
 }
 public void draw(Canvas cv,AttitudeMath.Reading a,double speed,double speedTrend,double alt,double altTrend,double vsi,double track,String headingLabel,String qnh,int led){
  c=cv; text("DME  ·  FLIGHT DISPLAY",240,68,22,FG);
  text("DEVICE / GPS OBSERVER",240,91,13,AMBER);
  text("GS • KT",91,126,14,TEAL);text("BARO • FT",389,126,14,TEAL);
  tape(52,130,speed,speedTrend,20,1.9f,true);tape(350,428,alt,altTrend,200,.15f,false);
  ink(0xff354956);c.drawRoundRect(139,121,341,349,12,12,p);
  c.save();c.clipRect(143,125,337,345);
  if(a!=null&&Double.isFinite(a.pitch)&&Double.isFinite(a.bank)){
   c.save();c.rotate((float)-a.bank,240,235);float y=235+(float)a.pitch*2.7f;
   fill(-500,-600,980,y,0xff2e7da8);fill(-500,y,980,1000,0xff956b43);line(-500,y,980,y,2,FG);
   for(int n=-80;n<=80;n+=10){if(n==0)continue;float py=y-n*2.7f;float w=n%20==0?31:17;line(240-w,py,240+w,py,2,FG);if(n%20==0){text(""+Math.abs(n),240-w-13,py+4,11,FG);text(""+Math.abs(n),240+w+13,py+4,11,FG);}}
   c.restore();
   for(int d:new int[]{-60,-30,-20,-10,0,10,20,30,60}){double r=Math.toRadians(d);line(240+(float)Math.sin(r)*83,235-(float)Math.cos(r)*83,240+(float)Math.sin(r)*91,235-(float)Math.cos(r)*91,2,FG);}
   line(240,136,234,147,2,AMBER);line(240,136,246,147,2,AMBER);
   line(185,235,222,235,4,AMBER);line(222,235,222,243,3,AMBER);line(258,235,295,235,4,AMBER);line(258,235,258,243,3,AMBER);
   ink(AMBER);c.drawCircle(240,235,3,p);
  }else{fill(143,125,337,345,BG);text("ATTITUDE",240,231,20,AMBER);text("NO LIVE SENSOR",240,252,13,MUTE);}
  c.restore();
  c.save();c.clipRect(143,350,337,379);
  fill(143,350,337,379,0xff293a44);
  if(Double.isFinite(track)){int base=(int)Math.floor(track/10)*10;for(int n=base-50;n<=base+50;n+=10){float x=240+(float)(n-track)*3;line(x,351,x,357,1,FG);text(String.format(Locale.US,"%02d",Math.floorMod(n/10,36)),x,371,12,FG);}}
  else text(headingLabel+" ---",240,372,15,MUTE);
  line(240,350,240,359,3,TEAL);c.restore();
  text(headingLabel+" "+(Double.isFinite(track)?String.format(Locale.US,"%03d°",Math.round(track)%360):"---"),240,119,13,FG);
  text("V/S "+VsiMath.digital(vsi)+" FT/MIN",240,390,16,TEAL);
  text("QNH "+qnh+" hPa",240,413,17,FG);ink(led==2?0xff39e977:led==1?AMBER:0xff54646a);c.drawCircle(323,407,4,p);
  text("10s GS / 6s ALT PREDICTION",240,435,12,MUTE);
 }
}
