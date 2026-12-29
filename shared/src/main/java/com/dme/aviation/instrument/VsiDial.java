package com.dme.aviation.instrument;
import android.graphics.*;
/** Original electromechanical-inspired vertical speed instrument with a separate digital readout. */
public final class VsiDial {
 private static final float X=240,Y=219,R=165;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private Canvas c;
 private void color(int n){p.setShader(null);p.setColor(n);p.setStyle(Paint.Style.FILL);}
 private void dot(float x,float y,float r,int n){color(n);c.drawCircle(x,y,r,p);}
 private void ring(float x,float y,float r,float w,int n){color(n);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
 private void line(float x,float y,float a,float b,float w,int n){color(n);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);p.setStrokeCap(Paint.Cap.BUTT);}
 private void text(String s,float x,float y,float size,int n,boolean bold){color(n);p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 private void box(float l,float t,float r,float b,float rad,int n){color(n);c.drawRoundRect(l,t,r,b,rad,rad,p);}
 private void poly(int n,float...xy){Path s=new Path();s.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)s.lineTo(xy[i],xy[i+1]);s.close();color(n);c.drawPath(s,p);}
 private float x(double a,float r){return X-r*(float)Math.cos(Math.toRadians(a));}
 private float y(double a,float r){return Y-r*(float)Math.sin(Math.toRadians(a));}
 private void tick(double a,boolean major,int ink){float end=R-5,start=major?R-24:R-15;line(x(a,start),y(a,start),x(a,end),y(a,end),major?4:1.75f,ink);}
 private void labels(int range,int ink){
  int[] rates=range==2000?new int[]{500,1000,1500,2000}:new int[]{500,1000,2000,4000,6000};
  for(int rate:rates){
   String label=range==2000?String.valueOf(rate/100):rate==500?".5":String.valueOf(rate/1000);
   for(int sign:new int[]{1,-1}){double a=VsiMath.angle(rate*sign,range);text(label,x(a,115),y(a,115)+9,rate==range?23:24,ink,true);}
  }
  text("0",x(0,115),Y+9,26,ink,true);
 }
 private void screw(float x,float y,int edge){dot(x,y,8,0xff12191e);dot(x,y,6,edge);line(x-4,y+3,x+4,y-3,1.7f,0xff20282e);}
 public void draw(Canvas cv,double rate,double needleRate,int selectedRange,boolean night){
  c=cv;int range=VsiMath.range(selectedRange);int ink=night?0xffc7ba9c:0xffe9e9df,edge=night?0xff637276:0xff89969c;
  dot(X,Y,R+23,0xff11191e);color(edge);p.setShader(new LinearGradient(70,50,403,380,night?0xff5d7077:0xff98a8af,0xff27343a,Shader.TileMode.CLAMP));c.drawCircle(X,Y,R+19,p);p.setShader(null);
  ring(X,Y,R+18,1.7f,edge);dot(X,Y,R+9,0xff080c0f);ring(X,Y,R+6,2,0xff36434a);
  color(0xff171b1b);p.setShader(new RadialGradient(X-40,Y-62,R*1.6f,new int[]{night?0xff1a201f:0xff252c2c,0xff080d0e},null,Shader.TileMode.CLAMP));c.drawCircle(X,Y,R,p);p.setShader(null);
  screw(114,83,edge);screw(366,83,edge);screw(114,355,edge);screw(366,355,edge);
  tick(0,true,ink);
  for(int rateStep=100;rateStep<=range;rateStep+=100){
   boolean use=range==2000||rateStep<=1000||(rateStep<=2000?rateStep%200==0:rateStep%500==0);
   // Above 2000 the wide range uses coarse graduations. 500/1000/2000/4000/6000 remain labelled.
   if(!use)continue;
   boolean major=range==2000?rateStep%500==0:rateStep==500||rateStep==1000||rateStep==2000||rateStep==4000||rateStep==6000;
   double a=VsiMath.angle(rateStep,range);tick(a,major,ink);tick(-a,major,ink);
  }
  labels(range,ink);
  text("VERTICAL SPEED",240,157,18,ink,true);
  text(range==2000?"100 FT / MIN":"1000 FT / MIN",240,178,13,ink,false);
  text("UP",153,199,13,ink,true);text("DOWN",153,247,13,ink,true);
  box(185,263,295,291,5,0xff151e21);
  text("±"+range+" RANGE",240,281,14,ink,true);
  if(Double.isFinite(rate)){
   c.save();c.rotate((float)VsiMath.angle(Double.isFinite(needleRate)?needleRate:rate,range),X,Y);
   poly(0xff000000,X-146,Y+3,X-124,Y-5,X-16,Y-3,X+19,Y-3,X+19,Y+9,X-16,Y+9,X-124,Y+9);
   poly(ink,X-146,Y,X-125,Y-6,X-13,Y-4,X+18,Y-4,X+18,Y+4,X-13,Y+4,X-125,Y+6);
   c.restore();
  }else{
   box(196,200,284,220,3,0xff982e2b);text("V/S INVALID",240,215,12,0xffffded2,true);
  }
  dot(X,Y,9,0xff1a2122);ring(X,Y,8,1.4f,edge);
  // Small recessed digital window; numeric value remains unclipped if the pointer is at its stop.
  box(150,397,330,439,6,0xff38464b);box(153,400,327,436,4,0xff070b0b);
  text(VsiMath.digital(rate),215,428,24,Double.isFinite(rate)?(night?0xff75b78e:0xff8df2b1):0xffbd9b86,true);
  text("FT/MIN",298,419,11,ink,true);
  if(VsiMath.offScale(rate,range))text("LIMIT",298,433,10,0xffffad55,true);
  else text("BARO",298,433,10,ink,false);
 }
}
