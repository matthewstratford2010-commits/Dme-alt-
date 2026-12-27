package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.Locale;
public final class RadarDial {
 private final Paint p=new Paint(3);private Canvas c;
 private static final float X=240,Y=345,R=205;
 private void color(int co){p.setColor(co);p.setShader(null);p.setStyle(Paint.Style.FILL);}
 private void text(String s,float x,float y,float size,int co){color(co);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 private void line(float a,float b,float x,float y,float w,int co){color(co);p.setStrokeWidth(w);c.drawLine(a,b,x,y,p);}
 private void arc(float rad,float st,float sweep,float w,int co){color(co);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawArc(X-rad,Y-rad,X+rad,Y+rad,st,sweep,false,p);p.setStyle(Paint.Style.FILL);}
 private float px(double angle,float r){return X+(float)Math.sin(Math.toRadians(angle))*r;}
 private float py(double angle,float r){return Y-(float)Math.cos(Math.toRadians(angle))*r;}
 private void radial(double a,float r1,float r2,float w,int co){line(px(a,r1),py(a,r1),px(a,r2),py(a,r2),w,co);}
 private String age(long stamp){if(stamp<=0)return "--";long t=System.currentTimeMillis()-stamp;return t<0?"TIME?":(t/60000)+"m";}
 public void draw(Canvas cv,RadarData.Frame f,boolean terr,int range,double heading,double tilt,double msl,boolean beam,long sweepTime,boolean enabled,boolean busy,String status,double targetBearing,double targetNm){
  c=cv;int white=0xffd4e4df,green=0xff74e5aa,cyan=0xff8fc7da,amber=0xfff0c66c;
  color(0xff081016);c.drawCircle(240,240,235,p);color(0xff36454a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawCircle(240,240,230,p);p.setStyle(Paint.Style.FILL);
  text(terr?"TERRAIN / DEM":"WXR / COMPOSITE",240,58,21,green);
  text(String.format(Locale.US,"%03d° %s",Double.isFinite(heading)?Math.round(heading)%360:0,Double.isFinite(heading)?"TRK TRUE":"NORTH UP"),240,83,17,white);
  text(String.format(Locale.US,"TILT %+.1f°",tilt),240,108,16,cyan);
  double hd=Double.isFinite(heading)?heading:0;
  Path sector=new Path();sector.moveTo(X,Y);sector.arcTo(X-R,Y-R,X+R,Y+R,-160,140,false);sector.close();
  c.save();c.clipPath(sector);color(0xff071611);c.drawRect(X-R,Y-R,X+R,Y+R,p);
  if(f!=null&&f.valid>0){
   c.save();c.rotate((float)-hd,X,Y);
   if(!terr&&f.wx!=null){color(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(f.wx,null,new RectF(X-R,Y-R,X+R,Y+R),p);}
   if(terr&&f.terrain!=null){int n=RadarMath.GRID;float step=2*R/n;for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    double h=f.terrain[y*n+x],d=Math.hypot(x-(n-1)/2.0,y-(n-1)/2.0)*2*range/n;int col=RadarMath.terrainColor(h);
    if(beam&&Double.isFinite(msl)&&Double.isFinite(h)){double angle=RadarMath.beamAngle(msl,h,d);if(!Double.isFinite(angle)||Math.abs(angle-tilt)>1.5)col=(col&0xff000000)|((col&0x00fcfcfc)>>>2);}
    color(col);float l=X-R+x*step,t=Y-R+y*step;c.drawRect(l,t,l+step-1,t+step-1,p);
   }}
   c.restore();
  }else{color(0xff343b40);for(int i=-200;i<400;i+=18)line(X-R+i,Y-R,X-R+i-205,Y,1,0xff343b40);}
  if(enabled){double a=RadarMath.sweep(sweepTime);color(0x244bf19a);c.drawArc(X-R,Y-R,X+R,Y+R,(float)(a-90-8),16,true,p);radial(a,0,R,1.8f,0xff80ebbd);}
  c.restore();
  for(int i=1;i<=4;i++){float r=R*i/4;arc(r,-160,140,i==4?2:1,0xffa4beb7);text((range*i%4==0?Integer.toString(range*i/4):String.format(Locale.US,"%.1f",range*i/4.0)),px(-53,r),py(-53,r)+4,13,white);}
  for(int a=-60;a<=60;a+=10){radial(a,R-4,R,a%30==0?2:1,white);if(a%30==0)text(String.format(Locale.US,"%02d",Math.round((hd+a+360)%360/10)%36),px(a,R-17),py(a,R-17)+5,15,white);}
  if(Double.isFinite(targetBearing)&&Double.isFinite(targetNm)&&targetNm<=range){double a=((targetBearing-hd+540)%360)-180;if(Math.abs(a)<=70){float r=(float)(targetNm/range*R);radial(a,6,r,2,0xffdb82ed);color(0xffdb82ed);c.drawCircle(px(a,r),py(a,r),4,p);}}
  line(X-11,Y+8,X,Y-10,2,white);line(X,Y-10,X+11,Y+8,2,white);line(X-11,Y+8,X+11,Y+8,2,white);
  text(range+" NM  •  "+(terr?"HEIGHT":"REFLECTIVITY"),240,370,15,white);
  text(terr?(beam?(Double.isFinite(msl)?"BEAM DEMO ±1.5°":"BEAM NO MSL ALT"):"ELEVATION SAMPLES"):"WX 2D • TILT DEMO ONLY",240,391,14,amber);
  text(status,240,411,13,amber);
  text(terr?"OpenTopoData / EU-DEM, Mapzen":"RainViewer.com • "+(f==null?"--":age(f.dataTime)),240,430,12,cyan);
  text("TAP SETTINGS • OBSERVATION ONLY",240,447,11,white);
 }
}
