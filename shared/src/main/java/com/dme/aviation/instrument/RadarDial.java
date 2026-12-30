package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.*;
public final class RadarDial {
 private final Paint p=new Paint(3);private Canvas c;
 private static final float X=240,Y=345,R=205;
 private RadarData.Frame renderedTerrain;
 private Bitmap terrainBitmap;
 private boolean renderedBeam;
 private double renderedTilt,renderedMsl=Double.NaN;
 private Bitmap terrainImage(RadarData.Frame f,int range,boolean beam,double tilt,double msl){
  double q=Double.isFinite(msl)?Math.round(msl/25)*25:Double.NaN;
  if(renderedTerrain==f&&renderedBeam==beam&&(!beam||(renderedTilt==tilt&&Double.doubleToLongBits(q)==Double.doubleToLongBits(renderedMsl))))return terrainBitmap;
  if(terrainBitmap!=null)terrainBitmap.recycle();
  renderedTerrain=f;renderedBeam=beam;renderedTilt=tilt;renderedMsl=q;
  int n=RadarMath.GRID;int[] pixels=new int[n*n];double[] h=f.terrain;
  for(int y=0;y<n;y++)for(int x=0;x<n;x++){
   int i=y*n+x;double e=h[i],d=Math.hypot(x-(n-1)/2.0,y-(n-1)/2.0)*2*range/n;
   int col=RadarMath.terrainColor(e);if(x>0&&y>0)col=RadarMath.shade(col,h[i-1],h[i-n],e);
   if(beam&&Double.isFinite(msl)&&Double.isFinite(e)){double a=RadarMath.beamAngle(q,e,d);if(!Double.isFinite(a)||Math.abs(a-tilt)>1.5)col=(col&0xff000000)|((col&0x00fcfcfc)>>>2);}
   pixels[i]=col;
  }
  terrainBitmap=Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888);return terrainBitmap;
 }
 public static final class Contact{
  public final double distance,bearing;public final String label,trend;
  public Contact(double d,double b,String l,String t){distance=d;bearing=b;label=l;trend=t;}
 }
 private void contacts(List<Contact> ac,double hd,int range){
  ArrayList<float[]> occupied=new ArrayList<>();int shown=0;int ink=0xffd5efff;
  for(Contact t:ac){if(shown>=25||!Double.isFinite(t.distance)||!Double.isFinite(t.bearing)||t.distance>range||t.distance<.05)continue;double a=TrafficMath.relative(t.bearing,hd);if(Math.abs(a)>70)continue;float r=(float)(t.distance/range*R),x=px(a,r),y=py(a,r);shown++;
   Path diamond=new Path();diamond.moveTo(x,y-5);diamond.lineTo(x+5,y);diamond.lineTo(x,y+5);diamond.lineTo(x-5,y);diamond.close();color(0xff081016);c.drawPath(diamond,p);color(ink);p.setStrokeWidth(1.7f);p.setStyle(Paint.Style.STROKE);c.drawPath(diamond,p);p.setStyle(Paint.Style.FILL);
   boolean space=true;for(float[] pt:occupied)if(Math.abs(x-pt[0])<47&&Math.abs(y-pt[1])<23){space=false;break;}if(space){float yy=y<Y-R+25?y+18:y-9;float xx=Math.max(68,Math.min(412,x));text(t.label+t.trend,xx,yy,12,ink);occupied.add(new float[]{x,y});}
  }
 }

 private void color(int co){p.setColor(co);p.setShader(null);p.setStyle(Paint.Style.FILL);}
 private void text(String s,float x,float y,float size,int co){color(co);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);}
 private void line(float a,float b,float x,float y,float w,int co){color(co);p.setStrokeWidth(w);c.drawLine(a,b,x,y,p);}
 private void arc(float rad,float st,float sweep,float w,int co){color(co);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawArc(X-rad,Y-rad,X+rad,Y+rad,st,sweep,false,p);p.setStyle(Paint.Style.FILL);}
 private float px(double angle,float r){return X+(float)Math.sin(Math.toRadians(angle))*r;}
 private float py(double angle,float r){return Y-(float)Math.cos(Math.toRadians(angle))*r;}
 private void radial(double a,float r1,float r2,float w,int co){line(px(a,r1),py(a,r1),px(a,r2),py(a,r2),w,co);}
 private String age(long stamp){if(stamp<=0)return "--";long t=System.currentTimeMillis()-stamp;return t<0?"TIME?":(t/60000)+"m";}
 public void draw(Canvas cv,RadarData.Frame f,boolean terr,int range,double heading,String orientationLabel,double tilt,double msl,boolean beam,long sweepTime,boolean enabled,boolean busy,String status,double targetBearing,double targetNm,List<Contact> traffic,String trafficStatus){
  c=cv;int white=0xffd4e4df,green=0xff74e5aa,cyan=0xff8fc7da,amber=0xfff0c66c;
  color(0xff081016);c.drawCircle(240,240,235,p);color(0xff36454a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawCircle(240,240,230,p);p.setStyle(Paint.Style.FILL);
  boolean demo=f!=null&&"SIMULATED".equals(f.error);
  text(demo?"STORM SIMULATION":terr?"TERRAIN / DEM":"WXR / COMPOSITE",240,58,21,demo?amber:green);
  text(String.format(Locale.US,"%03d° %s",Double.isFinite(heading)?Math.round(heading)%360:0,orientationLabel),240,83,17,white);
  text(terr||demo?String.format(Locale.US,"TILT %+.1f°",tilt):"TILT N/A",240,105,16,cyan);
  text("− TILT",123,115,14,terr||demo?cyan:amber);text("TILT +",357,115,14,terr||demo?cyan:amber);
  text(trafficStatus,240,124,11,cyan);
  double hd=Double.isFinite(heading)?heading:0;
  Path sector=new Path();sector.moveTo(X,Y);sector.arcTo(X-R,Y-R,X+R,Y+R,-160,140,false);sector.close();
  c.save();c.clipPath(sector);color(0xff071611);c.drawRect(X-R,Y-R,X+R,Y+R,p);
  if(f!=null&&f.valid>0){
   c.save();c.rotate((float)-hd,X,Y);
   if(!terr&&f.wx!=null){color(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(f.wx,null,new RectF(X-R,Y-R,X+R,Y+R),p);}
   if(terr&&f.terrain!=null){color(Color.WHITE);p.setFilterBitmap(false);c.drawBitmap(terrainImage(f,range,beam,tilt,msl),null,new RectF(X-R,Y-R,X+R,Y+R),p);}
   c.restore();
  }else{color(0xff343b40);for(int i=-200;i<400;i+=18)line(X-R+i,Y-R,X-R+i-205,Y,1,0xff343b40);}
  if(enabled){double a=RadarMath.sweep(sweepTime);color(0x244bf19a);c.drawArc(X-R,Y-R,X+R,Y+R,(float)(a-90-8),16,true,p);radial(a,0,R,1.8f,0xff80ebbd);}
  c.restore();
  for(int i=1;i<=4;i++){float r=R*i/4;arc(r,-160,140,i==4?2:1,0xffa4beb7);text((range*i%4==0?Integer.toString(range*i/4):String.format(Locale.US,"%.1f",range*i/4.0)),px(-40,r-8),py(-40,r-8)+4,13,white);}
  for(int a=-60;a<=60;a+=10){radial(a,R-4,R,a%30==0?2:1,white);if(a%30==0)text(String.format(Locale.US,"%02d",Math.round((hd+a+360)%360/10)%36),px(a,R-17),py(a,R-17)+5,15,white);}
  if(Double.isFinite(targetBearing)&&Double.isFinite(targetNm)&&targetNm<=range){double a=((targetBearing-hd+540)%360)-180;if(Math.abs(a)<=70){float r=(float)(targetNm/range*R);radial(a,6,r,2,0xffdb82ed);color(0xffdb82ed);c.drawCircle(px(a,r),py(a,r),4,p);}}
  if(traffic!=null){c.save();c.clipPath(sector);contacts(traffic,hd,range);c.restore();}
  line(X-11,Y+8,X,Y-10,2,white);line(X,Y-10,X+11,Y+8,2,white);line(X-11,Y+8,X+11,Y+8,2,white);
  text(range+" NM  •  "+(terr?"HEIGHT":"REFLECTIVITY"),240,370,15,white);
  text(terr?(beam?(Double.isFinite(msl)?"BEAM DEMO ±1.5°":"BEAM NO MSL ALT"):"REAL DEM / ELEVATION"):demo?"FICTIONAL 3D STORM":"WX 2D • TILT UNAVAILABLE",240,391,14,amber);
  text(status,240,411,13,amber);
  text(demo?"SIMULATION • NOT LIVE":terr?"Mapzen / AWS Terrain Tiles":"RainViewer.com • "+(f==null?"--":age(f.dataTime)),240,430,12,cyan);
  text("TAP SETTINGS • OBSERVATION ONLY",240,447,11,white);
 }
}
