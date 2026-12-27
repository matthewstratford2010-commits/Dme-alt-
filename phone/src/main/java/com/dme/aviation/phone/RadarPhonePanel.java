package com.dme.aviation.phone;

import android.graphics.*;
import java.util.*;
import com.dme.aviation.instrument.*;

/** Full-height display, independent of the watch dial. All layers share a true-bearing projection. */
final class RadarPhonePanel {
 static final int WX=1,TERR=2,ORIENT=3,TFC=4,ZOOM_IN=5,ZOOM_OUT=6,PAN_UP=7,PAN_DOWN=8,CENTER=9,SETTINGS=10,BACK=11;
 private final Paint p=new Paint(3);private Canvas c;
 private static final int BG=0xff071016,FG=0xffd9e8e4,GREEN=0xff83e6b0,CYAN=0xffabd8e7,AMBER=0xfff0c46d,EDGE=0xff38505a;
 private RadarData.Frame rendered;private Bitmap terrain;private boolean lastBeam;private double lastTilt,lastMsl;
 private void ink(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);p.setShader(null);}
 private void fill(float l,float t,float r,float b,int color){ink(color);c.drawRect(l,t,r,b,p);}
 private void text(String s,float x,float y,float size,int color){ink(color);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 private void line(float x,float y,float x2,float y2,float w,int color){ink(color);p.setStrokeWidth(w);c.drawLine(x,y,x2,y2,p);}
 private void ring(float x,float y,float r,float w,int color){ink(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
 private static float mapTop(){return 114;}
 private static float mapBottom(float h){return h-178;}
 static float height(int w,int h){return w>0?Math.max(480,Math.min(1400,480f*h/w)):480;}
 private static float[] bounds(int b,float h){
  switch(b){
   case BACK:return new float[]{10,8,90,52};
   case SETTINGS:return new float[]{368,8,470,52};
   case WX:return new float[]{10,62,118,104};
   case TERR:return new float[]{124,62,232,104};
   case ORIENT:return new float[]{238,62,352,104};
   case TFC:return new float[]{358,62,470,104};
   case ZOOM_IN:return new float[]{10,h-112,156,h-65};
   case ZOOM_OUT:return new float[]{162,h-112,308,h-65};
   case CENTER:return new float[]{314,h-112,470,h-65};
   case PAN_UP:return new float[]{10,h-59,237,h-12};
   case PAN_DOWN:return new float[]{243,h-59,470,h-12};
   default:return new float[]{0,0,0,0};
  }
 }
 static int hit(float x,float y,float h){for(int i=1;i<=11;i++){float[] r=bounds(i,h);if(x>=r[0]&&x<=r[2]&&y>=r[1]&&y<=r[3])return i;}return 0;}
 private void button(int id,float h,String label,boolean selected,boolean enabled){
  float[] r=bounds(id,h);ink(selected?0xff204638:0xff15242b);c.drawRoundRect(r[0],r[1],r[2],r[3],7,7,p);
  ink(selected?GREEN:EDGE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(selected?1.8f:1);c.drawRoundRect(r[0],r[1],r[2],r[3],7,7,p);p.setStyle(Paint.Style.FILL);
  text(label,(r[0]+r[2])/2,(r[1]+r[3])/2+6,17,enabled?(selected?GREEN:FG):0xff64747a);
 }
 private Bitmap terrainImage(RadarData.Frame f,boolean beam,double tilt,double msl){
  double q=Double.isFinite(msl)?Math.round(msl/25)*25:Double.NaN;
  if(rendered==f&&lastBeam==beam&&(!beam||(lastTilt==tilt&&Double.doubleToLongBits(q)==Double.doubleToLongBits(lastMsl))))return terrain;
  if(terrain!=null)terrain.recycle();rendered=f;lastBeam=beam;lastTilt=tilt;lastMsl=q;
  int n=RadarMath.GRID;int[] pixels=new int[n*n];double[] a=f.terrain;
  for(int y=0;y<n;y++)for(int x=0;x<n;x++){
   int i=y*n+x;double e=a[i],d=Math.hypot(x-(n-1)/2.0,y-(n-1)/2.0)*2*f.range/n;
   int color=RadarMath.terrainColor(e);if(x>0&&y>0)color=RadarMath.shade(color,a[i-1],a[i-n],e);
   if(beam&&Double.isFinite(q)&&Double.isFinite(e)){double ang=RadarMath.beamAngle(q,e,d);if(!Double.isFinite(ang)||Math.abs(ang-tilt)>1.5)color=(color&0xff000000)|((color&0x00fcfcfc)>>>2);}
   pixels[i]=color;
  }
  terrain=Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888);return terrain;
 }
 private static float sx(float x,float scale,double d,double b,double h){return x+(float)(scale*RadarViewport.x(d,b,h));}
 private static float sy(float y,float scale,double d,double b,double h){return y+(float)(scale*RadarViewport.y(d,b,h));}
 void draw(Canvas cv,float h,RadarData.Frame f,boolean terr,int range,int pan,double heading,String orientation,double tilt,double msl,boolean beam,long now,boolean enabled,boolean fix,String status,double lat,double lon,double targetBearing,double targetNm,List<RadarDial.Contact> traffic,String trafficStatus,boolean trafficEnabled,int orientationMode){
  c=cv;fill(0,0,480,h,BG);
  text(terr?"TERRAIN RADAR":"WEATHER RADAR",229,29,25,GREEN);
  text(String.format(Locale.US,"%03d° %s",Math.round(heading)%360,orientation),229,49,15,FG);
  button(BACK,h,"‹ HSI",false,true);button(SETTINGS,h,"SETTINGS",false,true);
  button(WX,h,"WXR",!terr,true);button(TERR,h,"TERR",terr,true);
  button(ORIENT,h,orientationMode==RadarOrientation.HEADING?"HDG UP":orientationMode==RadarOrientation.NORTH?"NORTH":"TRK UP",true,true);button(TFC,h,trafficEnabled?"TFC ON":"TFC OFF",trafficEnabled,true);
  float top=mapTop(),bottom=mapBottom(h),left=10,right=470,x=240,cy=(top+bottom)/2,scale=220f/range,y=cy+(float)(RadarViewport.panNm(range,pan)*scale);
  c.save();c.clipRect(left,top,right,bottom);
  fill(left,top,right,bottom,RadarMath.UNKNOWN);
  if(f!=null&&f.valid>0&&fix){
   double[] offset=RadarViewport.offset(lat,lon,f.lat,f.lon,heading);
   float ox=x+(float)(offset[0]*scale),oy=y+(float)(offset[1]*scale),r=f.range*scale;
   if(Float.isFinite(ox)&&Float.isFinite(oy)){
    Bitmap b=terr&&f.terrain!=null?terrainImage(f,beam,tilt,msl):!terr?f.wx:null;
    if(b!=null){c.save();c.rotate((float)-heading,ox,oy);ink(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(b,null,new RectF(ox-r,oy-r,ox+r,oy+r),p);c.restore();}
   }
  }else{
   fill(left,top,right,bottom,0xff152127);for(float i=-h;i<480;i+=25)line(i,bottom,i+bottom-top,top,1,0xff25343b);
   text(enabled?status:"RADAR STANDBY",240,cy-8,20,AMBER);
  }
  if(fix&&enabled){
   float radius=range*scale;double a=RadarMath.sweep(now);
   ink(0x244bf19a);c.drawArc(x-radius,y-radius,x+radius,y+radius,(float)(a-98),16,true,p);
   line(x,y,sx(x,scale,range,a,0),sy(y,scale,range,a,0),1.7f,GREEN);
  }
  if(fix){
   for(int i=1;i<=4;i++){float r=range*scale*i/4;ring(x,y,r,i==4?1.8f:1,0xff829d9b);float d=range*i/4f;text(d==Math.round(d)?String.format(Locale.US,"%.0f",d):String.format(Locale.US,"%.2f",d),x-r*.707f,y-r*.707f-4,14,FG);}
   for(int a=0;a<360;a+=10){float r=range*scale;line(sx(x,1,r-5,a,0),sy(y,1,r-5,a,0),sx(x,1,r,a,0),sy(y,1,r,a,0),a%30==0?2:1,FG);if(a%30==0)text(String.format(Locale.US,"%02d",Math.round(HeadingMath.normalize(heading+a)/10)%36),sx(x,1,r-18,a,0),sy(y,1,r-18,a,0)+5,15,FG);}
   if(Double.isFinite(targetBearing)&&Double.isFinite(targetNm)&&targetNm<=RadarViewport.coverage(range)){
    float xx=sx(x,scale,targetNm,targetBearing,heading),yy=sy(y,scale,targetNm,targetBearing,heading);
    line(x,y,xx,yy,2,0xffdc86ef);ink(0xffdc86ef);c.drawCircle(xx,yy,4,p);
   }
   ArrayList<float[]> labels=new ArrayList<>();int shown=0;
   if(traffic!=null)for(RadarDial.Contact t:traffic){
    if(shown>=35||!Double.isFinite(t.distance)||!Double.isFinite(t.bearing))continue;
    float xx=sx(x,scale,t.distance,t.bearing,heading),yy=sy(y,scale,t.distance,t.bearing,heading);
    if(xx<left+6||xx>right-6||yy<top+6||yy>bottom-6)continue;shown++;
    Path d=new Path();d.moveTo(xx,yy-5);d.lineTo(xx+5,yy);d.lineTo(xx,yy+5);d.lineTo(xx-5,yy);d.close();
    ink(BG);c.drawPath(d,p);ink(CYAN);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawPath(d,p);p.setStyle(Paint.Style.FILL);
    boolean free=true;for(float[] at:labels)if(Math.abs(at[0]-xx)<53&&Math.abs(at[1]-yy)<20){free=false;break;}
    if(free){text(t.label+t.trend,Math.max(left+28,Math.min(right-28,xx)),yy<top+22?yy+17:yy-9,13,CYAN);labels.add(new float[]{xx,yy});}
   }
   // Ownship uses GPS point; pan moves it and all associated range rings together.
   Path ship=new Path();ship.moveTo(x,y-12);ship.lineTo(x-11,y+10);ship.lineTo(x,y+5);ship.lineTo(x+11,y+10);ship.close();ink(BG);c.drawPath(ship,p);ink(FG);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawPath(ship,p);p.setStyle(Paint.Style.FILL);
  }
  c.restore();
  ink(EDGE);p.setStrokeWidth(1.4f);p.setStyle(Paint.Style.STROKE);c.drawRect(left,top,right,bottom,p);p.setStyle(Paint.Style.FILL);
  fill(11,top+1,469,top+31,0xc4071016);
  text(range+" NM RANGE  •  "+(pan==0?"CENTERED":String.format(Locale.US,"PAN %s %.2f NM",pan>0?"↑":"↓",Math.abs(RadarViewport.panNm(range,pan)))),240,top+23,17,FG);
  float b=bottom; text(status,240,b+17,14,AMBER);
  text(trafficStatus,240,b+34,13,CYAN);
  text(terr?(beam?"TERR BEAM DEMO • TILT "+String.format(Locale.US,"%+.1f°",tilt):"ELEVATION • MAPZEN/AWS"):"RAINVIEWER COMPOSITE • TILT DEMO "+String.format(Locale.US,"%+.1f°",tilt),240,b+49,13,CYAN);
  text("OBSERVATION ONLY • GREY = UNKNOWN",240,b+62,11,FG);
  button(ZOOM_IN,h,"ZOOM +",false,range>RadarViewport.RANGES[0]);button(ZOOM_OUT,h,"ZOOM −",false,range<RadarViewport.RANGES[RadarViewport.RANGES.length-1]);button(CENTER,h,"RECENTER",pan==0,true);
  button(PAN_UP,h,"PAN ↑",false,pan<2);button(PAN_DOWN,h,"PAN ↓",false,pan>-2);
 }
}
