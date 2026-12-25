package com.dme.aviation.instrument;
import java.util.*;

/** Recorded GPS observations only; no routing, obstacle or terrain validation. */
public final class TripLog {
 public static final long INTERVAL_MS=300000;
 public static final double RETURN_RADIUS_NM=.5*1609.344/1852.0;
 public static final int MAX_POINTS=3000;
 public static final class Point {
  public final double lat,lon,accuracy,msl;
  public final long time;
  public Point(double lat,double lon,double accuracy,long time){
   this(lat,lon,accuracy,time,Double.NaN);
  }
  public Point(double lat,double lon,double accuracy,long time,double msl){
   if(!DistanceMath.position(lat,lon)||!Double.isFinite(accuracy)||accuracy<0||accuracy>50||time<=0)throw new IllegalArgumentException("Invalid recorded fix");
   this.lat=lat;this.lon=lon;this.accuracy=accuracy;this.time=time;this.msl=Double.isFinite(msl)?msl:Double.NaN;
  }
 }
 public static final class Trip {
  public final String id,name;
  public final long started;
  public final ArrayList<Point> points=new ArrayList<>();
  public long ended;
  public Trip(String id,String name,long started){this.id=id;this.name=name;this.started=started;}
 }
 public static boolean fresh(long age,double accuracy,double lat,double lon){
  return Double.isFinite(DistanceMath.nm(lat,lon,lat,lon,accuracy,age));
 }
 public static double distance(double lat,double lon,Point p,double accuracy,long age){
  return p==null?Double.NaN:DistanceMath.nm(lat,lon,p.lat,p.lon,accuracy,age);
 }
 public static double length(List<Point> pts){
  double n=0;for(int i=1;i<pts.size();i++){Point a=pts.get(i-1),b=pts.get(i);n+=distance(a.lat,a.lon,b,0,0);}return n;
 }
 public static boolean due(long previousElapsed,long elapsed){return elapsed>0&&(previousElapsed==0||elapsed>=previousElapsed&&elapsed-previousElapsed>=INTERVAL_MS);}
 public static String eta(double nm,double knots){
  if(!Double.isFinite(nm)||nm<0||!Double.isFinite(knots)||knots<1)return "--:--";
  double seconds=nm/knots*3600;if(!Double.isFinite(seconds)||seconds>3599999)return "--:--";
  long mins=(long)Math.ceil(seconds/60);return String.format(Locale.US,"%02d:%02d",mins/60,mins%60);
 }
 /** A return visits recorded points in reverse. Two distinct fresh fixes inside
  * the 0.5 statute-mile radius are needed before advancing one point. */
 public static final class Return {
  private final List<Point> points;
  private int index;
  private long lastFix;
  private int inside;
  public Return(List<Point> p,int index){
   points=new ArrayList<>(p);this.index=Math.max(-1,Math.min(index,points.size()-1));
  }
  public int index(){return index;}
  public int total(){return points.size();}
  public Point previous(){return index>=0&&index+1<points.size()?points.get(index+1):null;}
  public Point target(){return index>=0?points.get(index):null;}
  public void resetEvidence(){lastFix=0;inside=0;}
  public boolean next(){
   if(index<0)return false;index--;resetEvidence();return true;
  }
  public boolean sample(double lat,double lon,double accuracy,long age,long fixTime){
   if(index<0||fixTime<=0||fixTime<=lastFix)return false;
   if(lastFix>0&&fixTime-lastFix>5000)inside=0;
   lastFix=fixTime;
   double d=distance(lat,lon,target(),accuracy,age);
   // Include the device's estimated location error in proximity decision.
   if(!Double.isFinite(d)||d+accuracy/1852.0>RETURN_RADIUS_NM){inside=0;return false;}
   if(++inside<2)return false;return next();
  }
  public double remaining(double lat,double lon,double accuracy,long age){
   double d=distance(lat,lon,target(),accuracy,age);
   if(!Double.isFinite(d))return Double.NaN;
   for(int i=index;i>0;i--)d+=distance(points.get(i).lat,points.get(i).lon,points.get(i-1),0,0);
   return d;
  }
 }
}
