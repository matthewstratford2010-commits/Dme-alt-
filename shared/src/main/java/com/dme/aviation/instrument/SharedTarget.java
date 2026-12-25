package com.dme.aviation.instrument;
import java.util.Objects;
/** Shared GPS reference for the distance and course displays; not radio navigation. */
public final class SharedTarget {
 public final String key,label,source,detail;
 public final double lat,lon;
 public final int mode;
 public SharedTarget(int mode,String id,String name,String source,String detail,double lat,double lon){
  if(!DistanceMath.position(lat,lon))throw new IllegalArgumentException("Invalid reference");
  this.mode=mode;this.lat=lat;this.lon=lon;this.label=name;this.source=source;this.detail=detail;
  // Include exact coordinates so a refined Home or replacement fix cannot keep
  // a course anchored to an older location with the same identifier.
  this.key=mode+":"+Objects.requireNonNull(id)+":"+Long.toHexString(Double.doubleToLongBits(lat))+":"+Long.toHexString(Double.doubleToLongBits(lon));
 }
 public double distance(double lat,double lon,double accuracy,long age){return DistanceMath.nm(lat,lon,this.lat,this.lon,accuracy,age);}
 public boolean route(){return mode==6||mode==7;}
 /** A direct course is established ONCE for a target, not continuously slewed to GPS.
  * Store the inbound course at the target, so the line passes through the reference. */
 public double initialCourse(double lat,double lon,double accuracy,long age){
  return TrackObservation.inboundCourse(this.lat,this.lon,lat,lon,accuracy,age);
 }
}
