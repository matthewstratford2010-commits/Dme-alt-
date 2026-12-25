package com.dme.aviation.instrument;
import java.util.Locale;
/** Geometric comparison to a finite recorded/entered segment; not ILS, VNAV or guidance. */
public final class TrackObservation {
 public static final class Result {
  public final double course,lateral,vertical,crossNm;
  public final String status,toFrom;
  Result(double c,double l,double v,double x,String s){this(c,l,v,x,s,"");}
  Result(double c,double l,double v,double x,String s,String tf){course=c;lateral=l;vertical=v;crossNm=x;status=s;toFrom=tf;}
  public RunwayObservation.Reading needles(){return new RunwayObservation.Reading(lateral,vertical,status);}
 }
 public static Result unavailable(String s){return new Result(Double.NaN,Double.NaN,Double.NaN,Double.NaN,s);}
 private static double bearing(double a,double b,double c,double d){return Math.atan2(Math.sin(Math.toRadians(d-b))*Math.cos(Math.toRadians(c)),Math.cos(Math.toRadians(a))*Math.sin(Math.toRadians(c))-Math.sin(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.cos(Math.toRadians(d-b)));}
 public static double normalizeCourse(double degrees){return Double.isFinite(degrees)?((degrees%360)+360)%360:0;}
 private static String toFrom(double towardNm,double acc){
  double band=Math.max(.02,acc/1852);
  return towardNm>band?"TO":towardNm<-band?"FROM":"";
 }
 /** Selected true inbound course through the target, independent of the prior route leg.
  * This is a geometric OBS-style comparison, not a radio radial. */
 /** True inbound course at the reference, from the activation fix. */
 public static double inboundCourse(double targetLat,double targetLon,double lat,double lon,double acc,long age){
  double d=DistanceMath.nm(targetLat,targetLon,lat,lon,acc,age);
  if(!Double.isFinite(d)||d<=Math.max(.02,acc/1852)||d>2000)return Double.NaN;
  return normalizeCourse(Math.toDegrees(bearing(targetLat,targetLon,lat,lon))+180);
 }
 public static Result runway(RunwayObservation.Runway runway,RunwayObservation.Reading reading,double lat,double lon,double acc,long age){
  if(runway==null||reading==null)return unavailable("NO RUNWAY");
  Result obs=selected(runway.lat,runway.lon,runway.course,lat,lon,acc,age);
  return new Result(normalizeCourse(runway.course),reading.lateral,reading.vertical,obs.crossNm,reading.status,Double.isFinite(reading.lateral)?obs.toFrom:"");
 }
 public static Result direct(double targetLat,double targetLon,double course,double lat,double lon,double acc,long age){
  Result r=selected(targetLat,targetLon,course,lat,lon,acc,age);
  return new Result(r.course,r.lateral,r.vertical,r.crossNm,r.status.equals("GPS OBS")?"GPS DIRECT":r.status,r.toFrom);
 }
 public static Result selected(double targetLat,double targetLon,double course,double lat,double lon,double acc,long age){
  course=normalizeCourse(course);
  double dist=DistanceMath.nm(targetLat,targetLon,lat,lon,acc,age);
  if(!Double.isFinite(dist))return new Result(course,Double.NaN,Double.NaN,Double.NaN,"NO GPS");
  if(dist>2000)return new Result(course,Double.NaN,Double.NaN,Double.NaN,"OUTSIDE OBS");
  double delta=bearing(targetLat,targetLon,lat,lon)-Math.toRadians(course);
  double angle=dist*1852/6371008.8;
  double cross=Math.asin(clip(Math.sin(angle)*Math.sin(delta)))*6371008.8/1852;
  double along=Math.atan2(Math.sin(angle)*Math.cos(delta),Math.cos(angle))*6371008.8/1852;
  String flag=toFrom(-along,acc);
  return new Result(course,clip(-cross/.5),Double.NaN,cross,"GPS OBS",flag);
 }
 private static double clip(double x){return Math.max(-1,Math.min(1,x));}
 public static Result observe(double a,double b,double altA,double c,double d,double altB,double lat,double lon,double acc,long age,double msl,double mslAcc){
  double length=DistanceMath.nm(a,b,c,d,0,0),dist=DistanceMath.nm(a,b,lat,lon,acc,age);
  if(!Double.isFinite(dist))return unavailable("NO GPS");
  if(!Double.isFinite(length)||length<.02||length>2000)return unavailable("NO VALID LEG");
  double course=bearing(a,b,c,d),delta=bearing(a,b,lat,lon)-course;
  double angle=dist*1852/6371008.8;
  double cross=Math.asin(clip(Math.sin(angle)*Math.sin(delta)))*6371008.8/1852;
  double along=Math.atan2(Math.sin(angle)*Math.cos(delta),Math.cos(angle))*6371008.8/1852;
  double targetCourse=(Math.toDegrees(course)+360)%360;
  if(along<-.05||along>length+.05)return new Result(targetCourse,Double.NaN,Double.NaN,cross,"OUTSIDE LEG");
  double vertical=Double.NaN;
  if(Double.isFinite(altA)&&Double.isFinite(altB)&&Double.isFinite(msl)&&Double.isFinite(mslAcc)&&mslAcc>=0&&mslAcc<=25){
   double ref=altA+(altB-altA)*Math.max(0,Math.min(1,along/length));
   vertical=clip((ref-msl)/150);
  }
  return new Result(targetCourse,clip(-cross/.5),vertical,cross,Double.isFinite(vertical)?"GPS PROFILE":"LAT ONLY",toFrom(length-along,acc));
 }
}
