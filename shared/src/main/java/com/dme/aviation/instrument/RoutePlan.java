package com.dme.aviation.instrument;
import java.io.*;
import java.util.*;

/** Recreational, locally stored straight-line waypoint itinerary. No airway/procedure database. */
public final class RoutePlan {
 public static final int MAX_VIA=50;
 public static final class Point {
  public final String name,airway;
  public final double lat,lon;
  public Point(String n,double a,double o){this(n,a,o,"DCT");}
  public Point(String n,double a,double o,String via){
   if(n==null||n.trim().isEmpty()||!DistanceMath.position(a,o))throw new IllegalArgumentException("Invalid waypoint");
   n=n.trim().replaceAll("[\\p{Cntrl}]"," ");name=n.length()>24?n.substring(0,24):n;lat=a;lon=o;airway=via==null||via.trim().isEmpty()?"DCT":via.trim().toUpperCase(Locale.US);if(!airway.matches("[A-Z0-9]{1,10}"))throw new IllegalArgumentException("Invalid airway label");
  }
 }
 private Point origin,destination;
 private final ArrayList<Point> via=new ArrayList<>();
 private int active=-1;
 public String departureRunway="",arrivalRunway="",sid="",star="",routeText="";
 public Point origin(){return origin;}
 public Point destination(){return destination;}
 public List<Point> via(){return new ArrayList<>(via);}
 public void origin(Point p){origin=p;departureRunway=sid=routeText="";active=-1;}
 public void destination(Point p){destination=p;arrivalRunway=star=routeText="";active=-1;}
 public boolean add(Point p){if(p==null||via.size()>=MAX_VIA)return false;via.add(p);routeText="";active=-1;return true;}
 public boolean insert(int index,Point p){if(p==null||index<0||index>via.size()||via.size()>=MAX_VIA)return false;via.add(index,p);routeText="";active=-1;return true;}
 public boolean addAll(List<Point> points){if(points==null||points.isEmpty()||via.size()+points.size()>MAX_VIA||points.contains(null))return false;via.addAll(points);routeText="";active=-1;return true;}
 public static List<Point> parseVia(String content){
  ArrayList<Point> out=new ArrayList<>();for(String line:content.split("\\r?\\n")){
   if(line.trim().isEmpty())continue;
   String[] v=line.trim().split("[,;\\t]",-1);if(v.length<3||v.length>4)throw new IllegalArgumentException("Use NAME, LAT, LON, AIRWAY");
   out.add(new Point(v[0],Double.parseDouble(v[1].trim()),Double.parseDouble(v[2].trim()),v.length==4?v[3]:"DCT"));
   if(out.size()>MAX_VIA)throw new IllegalArgumentException("Maximum 50 waypoints");
  }if(out.isEmpty())throw new IllegalArgumentException("No points");return out;
 }
 public void remove(int i){if(i>=0&&i<via.size()){via.remove(i);routeText="";active=-1;}}
 public void clear(){origin=destination=null;via.clear();departureRunway=arrivalRunway=sid=star=routeText="";active=-1;}
 public List<Point> legs(){ArrayList<Point> p=new ArrayList<>(via);if(destination!=null)p.add(destination);return p;}
 public boolean ready(){return origin!=null&&destination!=null;}
 public boolean execute(){if(!ready())return false;if(active<0)active=0;return true;}
 public void deactivate(){active=-1;}
 public boolean select(int index){if(!ready()||index<0||index>=legs().size())return false;active=index;return true;}
 public int activeIndex(){return active;}
 public Point target(){List<Point> l=legs();return active>=0&&active<l.size()?l.get(active):null;}
 /** Optional observation-only sequencing by two distinct fresh fixes within 0.6 NM.
  * Never jumps past a point on stale GPS, never advances past destination. */
 public static final class Proximity {
  private long lastTime;
  private int count=0,lastIndex=-1;
  public void reset(){lastTime=0;count=0;lastIndex=-1;}
  public boolean sample(RoutePlan p,double lat,double lon,double accuracy,long age,long fixTime){
   Point target=p.target();if(target==null||p.activeIndex()>=p.legs().size()-1){reset();return false;}
   if(lastIndex!=p.activeIndex()){reset();lastIndex=p.activeIndex();}
   if(fixTime<=lastTime)return false;
   if(lastTime>0&&fixTime-lastTime>5000)count=0;
   lastTime=fixTime;
   double d=DistanceMath.nm(lat,lon,target.lat,target.lon,accuracy,age);
   if(!Double.isFinite(d)||d>.6){count=0;return false;}
   if(++count<2)return false;
   boolean changed=p.select(p.activeIndex()+1);reset();return changed;
  }
 }
 public double totalRemaining(double lat,double lon,double acc,long age){
  Point t=target();if(t==null)return Double.NaN;
  double n=DistanceMath.nm(lat,lon,t.lat,t.lon,acc,age);if(!Double.isFinite(n))return Double.NaN;
  List<Point> l=legs();for(int i=active+1;i<l.size();i++){Point a=l.get(i-1),b=l.get(i);n+=DistanceMath.nm(a.lat,a.lon,b.lat,b.lon,0,0);}return n;
 }
 public static double bearing(double lat,double lon,Point p,double acc,long age){
  if(p==null)return Double.NaN;
  double n=DistanceMath.nm(lat,lon,p.lat,p.lon,acc,age);if(!Double.isFinite(n)||n<.01)return Double.NaN;
  double a=Math.toRadians(lat),b=Math.toRadians(p.lat),d=Math.toRadians(p.lon-lon);
  double y=Math.sin(d)*Math.cos(b),x=Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(d);
  return Math.hypot(x,y)<1e-10?Double.NaN:(Math.toDegrees(Math.atan2(y,x))+360)%360;
 }
 /** airport reference TSV: ICAO, latitude, longitude. */
 public static Point airport(Reader r,String code)throws IOException{
  String line;BufferedReader b=new BufferedReader(r);Point found=null;
  while((line=b.readLine())!=null){String[] s=line.split("\\t",-1);
   if(s.length<3||!s[0].replace("\\ufeff","").equalsIgnoreCase(code))continue;
   try{Point p=new Point(code,Double.parseDouble(s[1]),Double.parseDouble(s[2]));if(found!=null&&(Math.abs(p.lat-found.lat)>.0001||Math.abs(p.lon-found.lon)>.0001))return null;found=p;}catch(IllegalArgumentException ex){}
  }return found;
 }
}
