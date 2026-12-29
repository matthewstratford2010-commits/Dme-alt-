package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.Locale;
/** Original RMI-style GPS observation instrument. Bearings point at reference locations, not radio signals. */
public final class RmiDial {
 private final Paint p=new Paint(3);private Canvas c;
 private static final float X=240,Y=237;
 private void color(int n){p.setColor(n);p.setStyle(Paint.Style.FILL);p.setShader(null);}
 private void dot(float x,float y,float r,int n){color(n);c.drawCircle(x,y,r,p);}
 private void ring(float x,float y,float r,float w,int n){color(n);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
 private void line(float x,float y,float a,float b,float w,int n){color(n);p.setStrokeWidth(w);c.drawLine(x,y,a,b,p);}
 private void text(String s,float x,float y,float size,int n){color(n);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
 private void needle(double bearing,double heading,int color,int kind){
  if(!Double.isFinite(bearing)||!Double.isFinite(heading))return;
  c.save();c.rotate((float)(bearing-heading),X,Y);
  float tip=kind==2?112:kind==1?124:138;
  if(kind==1){for(float dx:new float[]{-3,3})line(X+dx,Y-tip+14,X+dx,Y+tip,2.4f,color);}
  else line(X,Y-tip+14,X,Y+tip,kind==2?5:3,color);
  line(X,Y-tip,X-9,Y-tip+16,3,color);line(X,Y-tip,X+9,Y-tip+16,3,color);
  if(kind==2){line(X-7,Y+tip-10,X+7,Y+tip-10,3,color);}
  c.restore();
 }
 private String brg(double b){return Double.isFinite(b)?String.format(Locale.US,"%03d°",(int)Math.round(b)%360):"---";}
 public void draw(Canvas cv,double reference,double vor,double ndb,double approach,String apt,String vorName,String ndbName,boolean magnetic,boolean night){
  c=cv;int ink=night?0xffb7b2a1:0xffe6e5d6,green=0xff62e1a1,cyan=0xff66c6ec,yellow=0xffffe348;
  dot(X,Y,182,0xff121a1e);ring(X,Y,180,4,0xff556970);dot(X,Y,165,0xff080c0e);ring(X,Y,162,2,0xff344247);
  text("RMI  •  GPS OBS",240,49,20,ink);
  text((magnetic?"MAG HDG ":"TRUE TRK ")+brg(reference),240,76,15,ink);
  c.save();c.rotate(Double.isFinite(reference)?(float)-reference:0,X,Y);
  for(int d=0;d<360;d+=5){c.save();c.rotate(d,X,Y);line(X,Y-156,X,Y-(d%30==0?141:d%10==0?146:151),d%30==0?2.7f:1.5f,ink);
   if(d%30==0)text(d==0?"N":d==90?"E":d==180?"S":d==270?"W":String.valueOf(d/10),X,Y-120,22,ink);c.restore();}
  c.restore();line(X,Y-174,X,Y-159,4,ink);line(X-7,Y-168,X,Y-178,2,ink);line(X+7,Y-168,X,Y-178,2,ink);
  needle(vor,reference,green,0);needle(ndb,reference,cyan,1);needle(approach,reference,yellow,2);
  dot(X,Y,8,0xff13191a);ring(X,Y,7,2,ink);
  if(!Double.isFinite(reference))text("NO HDG / TRK",240,252,16,0xffff8068);
  text("VOR "+vorName+"  "+brg(vor),123,404,13,green);text("ADF "+ndbName+"  "+brg(ndb),357,404,13,cyan);
  text(apt.isEmpty()?"ILS SIM • TAP TO SELECT":"ILS SIM "+apt+"  "+brg(approach),240,426,15,yellow);
  text("GPS BEARING • NOT RADIO ILS",240,440,10,ink);
 }
}
