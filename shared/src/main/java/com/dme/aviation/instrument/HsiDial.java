package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.Locale;
/** Original classic electromechanical-style GPS track display, not a radio instrument. */
public final class HsiDial {
 public static final float CX=240,CY=243,CRS_X=105,CRS_Y=382;
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private Canvas c;
 private static final int[] SEG={0x3f,0x06,0x5b,0x4f,0x66,0x6d,0x7d,0x07,0x7f,0x67};
 private void color(int x){p.setShader(null);p.setColor(x);p.setStyle(Paint.Style.FILL);}
 private void text(String s,float x,float y,float n,int col){color(col);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(n);c.drawText(s,x,y,p);}
 private void line(float a,float b,float x,float y,float w,int col){color(col);p.setStrokeWidth(w);c.drawLine(a,b,x,y,p);}
 private void dot(float x,float y,float r,int col){color(col);c.drawCircle(x,y,r,p);}
 private void box(float l,float t,float r,float b,float rad,int col){color(col);c.drawRoundRect(l,t,r,b,rad,rad,p);}
 private Path path(float... xy){Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();return a;}
 private void poly(int col,float... xy){color(col);c.drawPath(path(xy),p);}
 private void outline(float w,int col,float... xy){color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawPath(path(xy),p);p.setStyle(Paint.Style.FILL);}
 private void ring(float x,float y,float r,float w,int col){color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
 private void bevel(float l,float t,float r,float b,float rad,int a,int z){color(a);p.setShader(new LinearGradient(l,t,r,b,a,z,Shader.TileMode.CLAMP));c.drawRoundRect(l,t,r,b,rad,rad,p);p.setShader(null);}
 private void screw(float x,float y){dot(x,y,7,0xff293238);dot(x,y,5,0xff829094);line(x-3,y-3,x+3,y+3,1.3f,0xff20282b);line(x-3,y+3,x+3,y-3,1.3f,0xff293437);}
 private void flag(String s,float x,float y,float w){box(x-w/2-2,y-17,x+w/2+2,y+5,1,0xff1a1514);bevel(x-w/2,y-15,x+w/2,y+3,1,0xffd75242,0xff8e2522);text(s,x,y-1,12,0xff221b18);}
 private void digit(char ch,float x,float y,float scale,int lit){
  int mask=ch=='-'?0x40:ch>='0'&&ch<='9'?SEG[ch-'0']:0;
  float[][] seg={{4,1,14,1},{16,4,16,13},{16,17,16,26},{4,29,14,29},{2,17,2,26},{2,4,2,13},{4,15,14,15}};
  for(int i=0;i<7;i++){float[] q=seg[i];int col=(mask&(1<<i))!=0?lit:0xff2b2517;
   float x1=x+(q[0]+(29-q[1])*.12f)*scale,y1=y+q[1]*scale,x2=x+(q[2]+(29-q[3])*.12f)*scale,y2=y+q[3]*scale;
   line(x1,y1,x2,y2,3.0f*scale,col);
  }
 }
 private void window(double nm,int unit,int decimals,float x,float y,String title,int ink,int lit){
  bevel(x-77,y-27,x+77,y+28,7,0xffa4adb0,0xff30393b);
  box(x-70,y-22,x+70,y+22,3,0xff131617);bevel(x-67,y-19,x+67,y+19,2,0xff23231e,0xff080907);
  String s=DistanceMath.displayValue(nm,unit,decimals);float width=0;for(int i=0;i<s.length();i++)width+=s.charAt(i)=='.'?6:21;
  float scale=Math.min(1.05f,126/width),left=x-width*scale/2;
  for(int i=0;i<s.length();i++){char ch=s.charAt(i);if(ch=='.'){dot(left+2*scale,y+13*scale,1.6f*scale,lit);left+=6*scale;}else{digit(ch,left,y-14.5f*scale,scale,lit);left+=21*scale;}}
  text(title+" "+DistanceMath.unitLabel(unit),x+(x<CX?-15:15),y+39,12,ink);
 }
 public static boolean headingHit(float x,float y){return x>=210&&x<=270&&y>=48&&y<=102;}
 public static boolean knobHit(float x,float y){return Math.hypot(x-CRS_X,y-CRS_Y)<=31||(x>=240&&x<=345&&y>=394&&y<=415);}
 private void knob(boolean manual,boolean edit,double course,int ink,int amber){
  dot(CRS_X,CRS_Y,24,edit?0xffdb442b:0xff1c2429);dot(CRS_X,CRS_Y,21,edit?0xffe6ad58:0xff536168);dot(CRS_X,CRS_Y,19,edit?0xff783229:0xff15191b);
  for(int i=0;i<16;i++){double a=i*Math.PI/8;line(CRS_X+(float)Math.sin(a)*16,CRS_Y+(float)Math.cos(a)*16,CRS_X+(float)Math.sin(a)*20,CRS_Y+(float)Math.cos(a)*20,2,0xff515b5c);}
  c.save();c.rotate(Double.isFinite(course)?(float)course:0,CRS_X,CRS_Y);line(CRS_X,CRS_Y-12,CRS_X,CRS_Y-18,3,amber);c.restore();
  text("CRS",CRS_X,CRS_Y+4,11,ink);text(edit?"EDIT":manual?"MAN":"AUTO",CRS_X,CRS_Y+37,12,edit?0xffffa76a:manual?amber:ink);
 }
 public void draw(Canvas cv,TrackObservation.Result r,double track,double nm,double total,int unit,int decimals,String label,boolean night){
  draw(cv,r,track,nm,total,unit,decimals,label,night,false);
 }
 public void draw(Canvas cv,TrackObservation.Result r,double track,double nm,double total,int unit,int decimals,String label,boolean night,boolean manual){
  draw(cv,r,track,nm,total,unit,decimals,label,night,manual,false);
 }
 public void draw(Canvas cv,TrackObservation.Result r,double track,double nm,double total,int unit,int decimals,String label,boolean night,boolean manual,boolean edit){
  draw(cv,r,track,nm,total,unit,decimals,label,night,manual,edit,false,0,false,Double.NaN);
 }
 public void draw(Canvas cv,TrackObservation.Result r,double track,double nm,double total,int unit,int decimals,String label,boolean night,boolean manual,boolean edit,boolean magnetic,double variation,boolean pointer,double bearingTrue){
  double displayCourse=HeadingMath.magnetic(r.course,variation);
  double bearing=HeadingMath.magnetic(bearingTrue,variation);
  c=cv;int ink=night?0xffb9b19a:0xffe6e5db,amber=night?0xffbba44b:0xffe5b54f,lit=night?0xffbc943d:0xffffcf68;
  // Chamfered cast-metal panel; the working dial remains within the watch's circular face.
  poly(0xff171c20,20,110,110,20,370,20,460,110,460,356,370,446,110,446,20,356);
  poly(night?0xff34434a:0xff67767c,26,113,113,26,367,26,454,113,454,353,367,443,113,443,26,353);
  outline(2,0xff98a4a8,33,116,116,33,364,33,447,116,447,350,364,439,116,439,33,350);
  poly(0xff263034,48,136,82,111,398,111,432,136,432,337,360,400,120,400,48,337);
  poly(0xff0a0c0d,53,141,85,116,395,116,427,141,427,334,357,395,123,395,53,334);
  screw(118,42);screw(362,42);screw(67,335);screw(413,335);
  window(nm,unit,decimals,146,78,"NEXT",ink,lit);window(total,unit,decimals,334,78,"TOTAL",ink,lit);
  box(210,53,270,105,4,0xff172025);text(magnetic?"MAG":"TRUE",240,69,13,ink);text(pointer?"BRG "+(Double.isFinite(bearing)?String.format(Locale.US,"%03d",(int)Math.round(bearing)%360):"---"):"BRG OFF",240,83,10,0xffffdc57);
  line(CX,87,CX,CY-150,3.2f,ink);
  // Raised bezel and rotating card, with classic numeric graduations.
  dot(CX,CY,149,0xff080909);ring(CX,CY,147,2,0xff667173);dot(CX,CY,143,0xff303534);ring(CX,CY,141,1.5f,0xff0b0c0d);dot(CX,CY,137,night?0xff222725:0xff303332);
  dot(CX,CY,97,0xff262928);ring(CX,CY,97,1.4f,0xff141615);
  boolean valid=Double.isFinite(track);float tr=valid?(float)track:0;
  c.save();c.rotate(-tr,CX,CY);
  for(int i=0;i<360;i+=5){c.save();c.rotate(i,CX,CY);line(CX,CY-136,CX,CY-(i%30==0?121:i%10==0?126:131),i%30==0?2.4f:1.55f,ink);
   if(i%30==0)text(String.valueOf(i/10),CX,CY-102,23,ink);c.restore();}
  c.restore();
  // Fixed heading index and quarter markers.
  outline(2,ink,CX,CY-150,CX-10,CY-133,CX+10,CY-133);
  line(CX,CY-150,CX,CY-131,2,ink);
  poly(ink,CX-151,CY,CX-143,CY-6,CX-143,CY+6);poly(ink,CX+151,CY,CX+143,CY-6,CX+143,CY+6);
  poly(ink,CX,CY+151,CX-6,CY+143,CX+6,CY+143);
  if(Double.isFinite(displayCourse)){
   c.save();c.rotate((float)CourseTurn.needleAngle(displayCourse,track),CX,CY);
   // Three independent course-needle sections; the central bar translates laterally.
   poly(amber,CX,CY-124,CX-10,CY-104,CX-3,CY-104,CX-3,CY-83,CX+3,CY-83,CX+3,CY-104,CX+10,CY-104);
   line(CX,CY+83,CX,CY+125,4.2f,amber);
   for(int i=-2;i<=2;i++){if(i!=0)dot(CX+i*30,CY,2.9f,ink);}
   if(Double.isFinite(r.lateral)){float x=CX+(float)r.lateral*60;line(x,CY-77,x,CY+77,7.2f,0xff171713);line(x,CY-77,x,CY+77,5.2f,amber);}
   c.restore();
  }
  // Rotating mechanical TO/FROM triangle inside the selected-course assembly.
  if(Double.isFinite(displayCourse)&&!r.toFrom.isEmpty()){
   c.save();c.rotate((float)CourseTurn.needleAngle(displayCourse,track),CX,CY);
   if(r.toFrom.equals("TO"))poly(amber,CX,CY-58,CX-9,CY-45,CX+9,CY-45);
   else poly(amber,CX,CY+58,CX-9,CY+45,CX+9,CY+45);
   c.restore();
  }
  if(!r.toFrom.isEmpty()){box(57,207,82,233,2,0xff121615);text(r.toFrom,69.5f,225,10,amber);}
  // Independent live GPS bearing: thin yellow split shaft and open arrowhead
  // outside the course assembly, so it remains distinct from the CDI.
  if(pointer&&Double.isFinite(bearing)){
   c.save();c.rotate((float)CourseTurn.needleAngle(bearing,track),CX,CY);
   int brg=night?0xffc7ba46:0xffffe348;
   line(CX,CY-135,CX,CY-91,4.0f,0xff101311);line(CX,CY-135,CX,CY-91,2.1f,brg);
   line(CX,CY-135,CX-8,CY-119,2.1f,brg);line(CX,CY-135,CX+8,CY-119,2.1f,brg);
   line(CX,CY+92,CX,CY+135,2.1f,brg);line(CX-5,CY+132,CX+5,CY+132,2.1f,brg);c.restore();
  }
  // White etched aircraft silhouette fixed to the instrument.
  outline(2,ink,CX,CY-39,CX-4,CY-30,CX-5,CY-9,CX-33,CY+13,CX-33,CY+18,CX-5,CY+8,CX-4,CY+24,CX-15,CY+32,CX-15,CY+36,CX,CY+30,CX+15,CY+36,CX+15,CY+32,CX+4,CY+24,CX+5,CY+8,CX+33,CY+18,CX+33,CY+13,CX+5,CY-9,CX+4,CY-30);
  if(!valid)flag(magnetic?"HDG":"TRK",CX,CY-60,47);if(!Double.isFinite(r.lateral)||!Double.isFinite(variation))flag("LAT",CX-66,CY-54,39);
  // Recessed right-side vertical pointer and invalid red shutter.
  box(396,188,425,318,2,0xff465357);box(399,191,422,315,1,0xff080b0c);
  for(int i=-2;i<=2;i++)dot(410,CY+i*25,2.7f,ink);
  if(Double.isFinite(r.vertical)){float y=CY-(float)r.vertical*50;poly(amber,397,y,419,y-6,419,y+6);}
  else{bevel(402,211,419,296,1,0xffcb5143,0xff8b2821);c.save();c.rotate(-90,410,253);text("VERT",410,257,12,0xff231b18);c.restore();}
  knob(manual,edit,displayCourse,ink,amber);if(edit)ring(CX,CY,149,2.4f,0xffdc653c);
  String crs=Double.isFinite(displayCourse)?String.format(Locale.US,"CRS %03d° %s",(int)Math.round(displayCourse)%360,magnetic?"M":"T"):"CRS ---";
  String trk=valid?String.format(Locale.US,"%s %03d°",magnetic?"HDG":"TRK",(int)Math.round(track)%360):magnetic?"N UP / HDG ---":"N UP / TRK ---";
  text(edit?"UNLOCKED  "+crs:trk+"   "+crs,240,407,12,edit?0xffffa76a:amber);text(label.length()>24?label.substring(0,24):label,240,420,13,ink);
  text(r.status+" / NOT ILS",240,433,10,ink);
 }
}
