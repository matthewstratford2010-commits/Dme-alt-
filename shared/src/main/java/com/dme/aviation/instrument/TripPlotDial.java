package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.*;

/** Offline relative breadcrumb plot, not a road map or aviation chart. */
public final class TripPlotDial {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private Canvas c;
 private void fill(int col){p.setShader(null);p.setColor(col);p.setStyle(Paint.Style.FILL);}
 private void rect(float l,float t,float r,float b,float rad,int col){fill(col);c.drawRoundRect(l,t,r,b,rad,rad,p);}
 private void text(String s,float x,float y,float n,int col){fill(col);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(n);c.drawText(s,x,y,p);}
 private void line(float x,float y,float a,float b,float width,int col){fill(col);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);}
 private void dot(float x,float y,float r,int col){fill(col);c.drawCircle(x,y,r,p);}
 private void button(String s,float l,float t,float r,float b,boolean active){rect(l,t,r,b,5,active?0xff285e42:0xff35454c);text(s,(l+r)/2,(t+b)/2+5,16,0xffedf0e3);}
 private static double wrap(double v){return Math.IEEEremainder(v,360);}
 public void draw(Canvas cv,TripLog.Trip trip,boolean recording,TripLog.Return back,double gpsLat,double gpsLon,boolean fresh,String eta,boolean night){
  c=cv;int ink=night?0xffb6b9a2:0xffece9d9,green=night?0xff80a88c:0xff9eedad,amber=0xffefb75f;
  text("TRIP PLOTTER",240,58,22,ink);text(recording?"● RECORDING • 5 MIN":back!=null?(back.target()==null?"RETURN COMPLETE":"RETURN TRACK"):"GPS BREADCRUMB LOGGER",240,82,15,recording?green:amber);
  rect(57,94,423,340,13,0xff283a41);rect(63,100,417,334,9,0xff0a171c);
  if(trip==null||trip.points.isEmpty()){text(recording?"WAITING FOR GPS":"NO RECORDED TRIP",240,218,19,ink);text("Offline plot • north up",240,241,13,0xff90a5a9);}
  else{
   List<TripLog.Point> pts=trip.points;TripLog.Point first=pts.get(0);
   double cos=Math.max(.02,Math.cos(Math.toRadians(first.lat)));
   double minX=0,maxX=0,minY=0,maxY=0;double[] xs=new double[pts.size()],ys=new double[pts.size()];
   for(int i=0;i<pts.size();i++){TripLog.Point q=pts.get(i);xs[i]=wrap(q.lon-first.lon)*cos;ys[i]=q.lat-first.lat;minX=Math.min(minX,xs[i]);maxX=Math.max(maxX,xs[i]);minY=Math.min(minY,ys[i]);maxY=Math.max(maxY,ys[i]);}
   double centerX=(minX+maxX)/2,centerY=(minY+maxY)/2,scale=Math.min(292/Math.max(.0005,maxX-minX),174/Math.max(.0005,maxY-minY));
   float[] px=new float[pts.size()],py=new float[pts.size()];
   for(int i=0;i<pts.size();i++){px[i]=(float)(240+(xs[i]-centerX)*scale);py[i]=(float)(218-(ys[i]-centerY)*scale);}
   c.save();c.clipRect(69,106,411,328);
   for(int x=90;x<=390;x+=50)line(x,108,x,326,1,0xff14272e);
   for(int y=118;y<=318;y+=40)line(71,y,409,y,1,0xff14272e);
   for(int i=1;i<px.length;i++)line(px[i-1],py[i-1],px[i],py[i],2.2f,0xff70bcdf);
   int step=Math.max(1,pts.size()/60);for(int i=0;i<px.length;i+=step)dot(px[i],py[i],2.5f,0xff95cfe5);
   dot(px[0],py[0],6,green);dot(px[px.length-1],py[py.length-1],5,amber);
   if(back!=null&&back.target()!=null&&back.index()<px.length){int i=back.index();dot(px[i],py[i],7,0xffefb75f);dot(px[i],py[i],3,0xff10191a);}
   if(fresh){float x=(float)(240+(wrap(gpsLon-first.lon)*cos-centerX)*scale),y=(float)(218-(gpsLat-first.lat-centerY)*scale);if(x>=70&&x<=410&&y>=108&&y<=326){dot(x,y,7,0xff10212a);dot(x,y,4,0xffc7ff9f);}else text("GPS OUTSIDE PLOT",240,319,11,amber);}
   c.restore();
   String name=trip.name.length()>26?trip.name.substring(0,26):trip.name;
   text(name,240,119,13,ink);text("N ↑",388,137,13,ink);
   text(pts.size()+" fixes  •  "+String.format(Locale.US,"%.1f NM",TripLog.length(pts)),240,330,13,ink);
  }
  button(recording?"STOP":"REC",69,348,173,383,recording);button("TRIPS",184,348,296,383,false);button("RETURN",307,348,411,383,back!=null&&back.target()!=null);
  text(back==null?"TAP PLOT FOR DETAILS":back.target()==null?"TRIP RETURN COMPLETE":"NEXT "+(back.index()+1)+"/"+back.total()+"  •  ETA "+eta,240,410,15,ink);
  text("GPS TRACK • NOT NAVIGATION",240,434,12,amber);
 }
 public static int hit(float x,float y){
  if(y>=348&&y<=383){if(x>=69&&x<=173)return 0;if(x>=184&&x<=296)return 1;if(x>=307&&x<=411)return 2;}
  return 3;
 }
}
