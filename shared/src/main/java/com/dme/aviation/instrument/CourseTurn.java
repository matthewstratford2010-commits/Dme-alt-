package com.dme.aviation.instrument;
/** Finger rotation in a dial's plane, with center dead zone and shortest-arc wrapping. */
public final class CourseTurn {
 private double last=Double.NaN;
 public void reset(){last=Double.NaN;}
 public static boolean validRadius(float x,float y,float cx,float cy){double r=Math.hypot(x-cx,y-cy);return r>=35&&r<=208;}
 public void begin(float x,float y,float cx,float cy){last=validRadius(x,y,cx,cy)?Math.atan2(x-cx,-(y-cy)):Double.NaN;}
 public double move(float x,float y,float cx,float cy){
  if(!validRadius(x,y,cx,cy)){last=Double.NaN;return 0;}
  double a=Math.atan2(x-cx,-(y-cy));
  if(!Double.isFinite(last)){last=a;return 0;}
  double delta=Math.toDegrees(Math.atan2(Math.sin(a-last),Math.cos(a-last)));last=a;return delta;
 }
 /** A north-up compass fallback is not a GPS heading; it is only a display reference. */
 public static double needleAngle(double course,double track){
  return Double.isFinite(course)?TrackObservation.normalizeCourse(course)-(Double.isFinite(track)?TrackObservation.normalizeCourse(track):0):Double.NaN;
 }
}
