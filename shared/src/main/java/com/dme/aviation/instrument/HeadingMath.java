package com.dme.aviation.instrument;
/** Screen-top magnetic azimuth and GPS reference bearings; not certified heading. */
public final class HeadingMath {
 private HeadingMath(){}
 public static double normalize(double d){return Double.isFinite(d)?((d%360)+360)%360:Double.NaN;}
 public static double magnetic(double trueAngle,double declination){return normalize(trueAngle-declination);}
 public static double trueAngle(double mag,double declination){return normalize(mag+declination);}
 public static double azimuth(float east,float north){
  if(!Float.isFinite(east)||!Float.isFinite(north)||Math.hypot(east,north)<.20)return Double.NaN;
  return normalize(Math.toDegrees(Math.atan2(east,north)));
 }
 public static double smooth(double old,double sample,double fraction){
  if(!Double.isFinite(sample))return Double.NaN;
  if(!Double.isFinite(old))return normalize(sample);
  return normalize(old+Math.IEEEremainder(sample-old,360)*Math.max(0,Math.min(1,fraction)));
 }
 public static double bearing(double lat,double lon,double targetLat,double targetLon,double accuracy,long age){
  double nm=DistanceMath.nm(lat,lon,targetLat,targetLon,accuracy,age);
  if(!Double.isFinite(nm)||nm<=Math.max(.02,accuracy/1852))return Double.NaN;
  double a=Math.toRadians(lat),b=Math.toRadians(targetLat),d=Math.toRadians(targetLon-lon);
  double y=Math.sin(d)*Math.cos(b),x=Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(d);
  return Math.hypot(x,y)<1e-10?Double.NaN:normalize(Math.toDegrees(Math.atan2(y,x)));
 }
}
