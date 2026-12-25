package com.dme.aviation.instrument;

import android.graphics.*;

/** Original old-style DME-inspired seven-segment face, GPS observation only. */
public final class DistanceDial {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private Canvas c;
 private static final int[] SEG={0x3f,0x06,0x5b,0x4f,0x66,0x6d,0x7d,0x07,0x7f,0x67};
 private void fill(int v){p.setShader(null);p.setColor(v);p.setStyle(Paint.Style.FILL);}
 private void rect(float l,float t,float r,float b,float rad,int color){fill(color);c.drawRoundRect(l,t,r,b,rad,rad,p);}
 private void text(String s,float x,float y,float n,int col,boolean bold){
  fill(col);p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(n);c.drawText(s,x,y,p);
 }
 private void line(float x,float y,float a,float b,float w,int col){fill(col);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);p.setStrokeCap(Paint.Cap.BUTT);}
 private void circle(float x,float y,float r,int col){fill(col);c.drawCircle(x,y,r,p);}
 private void screw(float x,float y){circle(x,y,10,0xff121b20);circle(x,y,7,0xff7d8c90);line(x-4,y-3,x+4,y+3,2,0xff2b353a);}
 private void digit(char ch,float x,float y,int lit){
  int mask=ch=='-'?0x40:ch>='0'&&ch<='9'?SEG[ch-'0']:0;
  float[][] seg={{5,0,31,0},{35,5,35,29},{35,36,35,61},{5,66,31,66},{1,36,1,61},{1,5,1,29},{5,33,31,33}};
  for(int i=0;i<7;i++){float[] q=seg[i];line(x+q[0],y+q[1],x+q[2],y+q[3],5.8f,(mask&(1<<i))!=0?lit:0xff2a1b16);}
 }
 public void draw(Canvas canvas,double distance,String source,String target,String detail,boolean night){
  draw(canvas,distance,source,target,detail,night,null);
 }
 public void draw(Canvas canvas,double distance,String source,String target,String detail,boolean night,GnssQuality.Reading gps){
  draw(canvas,distance,source,target,detail,night,gps,DistanceMath.NM);
 }
 public static boolean unitHit(float x,float y){return x>=76&&x<=404&&y>=180&&y<=291;}
 public static boolean precisionHit(float x,float y){return x>=81&&x<=146&&y>=267&&y<=291;}
 public void draw(Canvas canvas,double distance,String source,String target,String detail,boolean night,GnssQuality.Reading gps,int unit){
  draw(canvas,distance,source,target,detail,night,gps,unit,1);
 }
 public void draw(Canvas canvas,double distance,String source,String target,String detail,boolean night,GnssQuality.Reading gps,int unit,int precision){
  c=canvas;int ink=night?0xffb7ac8e:0xffece6d8,lit=night?0xffbd923f:0xffffd477;
  if(gps!=null){
   int statusColor=gps.locked?(night?0xff7ca785:0xff9eedad):(night?0xffbe985d:0xffffbd62);
   text(gps.status,224,53,16,statusColor,true);
   text(gps.detail,240,77,13,ink,false);
   for(int i=0;i<4;i++){float x=315+i*9,h=4+i*4;rect(x,54-h,x+6,54,1,gps.bars>i?statusColor:0xff344345);}
  }
  rect(41,99,439,372,31,0xff11191d);
  fill(0xff6d8189);p.setShader(new LinearGradient(45,99,430,370,night?0xff3d5057:0xff879aa1,night?0xff27383d:0xff435963,Shader.TileMode.CLAMP));c.drawRoundRect(45,103,435,368,27,27,p);
  screw(72,129);screw(408,129);screw(72,342);screw(408,342);
  text("DME STYLE",240,132,17,ink,true);
  rect(102,143,378,171,4,0xff151e21);text(target,240,163,17,ink,true);
  rect(76,180,404,291,13,0xff253035);rect(80,184,400,287,8,0xff080805);
  String value=DistanceMath.displayValue(distance,unit,precision);float x=(480-((value.length()-1)*45+14))/2f;
  for(int i=0;i<value.length();i++){char ch=value.charAt(i);if(ch=='.'){circle(x+2,259,3.8f,lit);x+=14;}else{digit(ch,x,197,lit);x+=45;}}
  rect(88,268,140,285,3,0xff29332f);text(precision==2?"0.00":"0.0",114,281,12,ink,true);text(DistanceMath.unitName(unit),240,283,15,ink,true);text(DistanceMath.unitLabel(unit),373,282,11,ink,true);
  text("GPS DIST / NOT RADIO DME",240,309,15,ink,true);
  text(detail,240,325,12,ink,false);
  rect(126,332,354,360,5,0xff142026);text("SELECT TARGET",240,352,15,ink,true);
  text(source,240,400,15,ink,true);
 }
}
