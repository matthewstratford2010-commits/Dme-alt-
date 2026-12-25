package com.dme.aviation.instrument;
import java.util.Locale;

/** GNSS status report separate from the GPS position validity used by DME. */
public final class GnssQuality {
 private int used,reported;
 private double strength=Double.NaN;
 private boolean fromUsed;
 private long sampleTime=Long.MIN_VALUE;
 public static final long STATUS_MAX_AGE=5000;
 public static final class Reading {
  public final String status,detail;
  public final boolean locked;
  public final int bars,used,reported;
  public final double cn0;
  public final boolean fromUsed;
  Reading(String status,boolean locked,int used,int reported,double cn0,boolean fromUsed){
   this.status=status;this.locked=locked;this.used=used;this.reported=reported;this.cn0=cn0;this.fromUsed=fromUsed;
   bars=bars(cn0);
   detail=reported<0?"SAT -- / --   C/N0 --":String.format(Locale.US,"SAT %d/%d   %s",used,reported,Double.isFinite(cn0)?String.format(Locale.US,"%.0f dB-Hz%s",cn0,fromUsed?"":" VIEW"):"C/N0 --");
  }
 }
 public void clear(){sampleTime=Long.MIN_VALUE;strength=Double.NaN;used=reported=0;fromUsed=false;}
 public void update(long now,float[] cn0,boolean[] inFix){
  if(now<0||cn0==null||inFix==null||cn0.length!=inFix.length)return;
  reported=cn0.length;used=0;double sum=0,all=0;int n=0,na=0;
  for(int i=0;i<reported;i++){
   if(inFix[i])used++;
   if(!Float.isFinite(cn0[i])||cn0[i]<=0||cn0[i]>100)continue;
   all+=cn0[i];na++;
   if(inFix[i]){sum+=cn0[i];n++;}
  }
  fromUsed=n>0;strength=n>0?sum/n:na>0?all/na:Double.NaN;sampleTime=now;
 }
 /** Bars are visual signal-level bins, not a navigation-integrity rating. */
 public static int bars(double cn0){
  if(!Double.isFinite(cn0)||cn0<=0)return 0;
  if(cn0<20)return 1;if(cn0<30)return 2;if(cn0<40)return 3;return 4;
 }
 public Reading reading(long now,boolean permission,boolean enabled,long fixTime,double accuracy,boolean coordinatesValid){
  boolean fresh=fixTime>0&&now>=fixTime&&now-fixTime<=5000;
  boolean lock=permission&&enabled&&fresh&&coordinatesValid&&Double.isFinite(accuracy)&&accuracy>=0&&accuracy<=50;
  boolean stats=permission&&enabled&&sampleTime!=Long.MIN_VALUE&&now>=sampleTime&&now-sampleTime<=STATUS_MAX_AGE;
  String status=!permission?"GPS PERMISSION":!enabled?"GPS OFF":lock?String.format(Locale.US,"GPS LOCK ±%.0f m",accuracy):fresh?"GPS LOW ACC / NO FIX":fixTime>0?"GPS FIX STALE":"GPS SEARCHING";
  return new Reading(status,lock,stats?used:-1,stats?reported:-1,stats?strength:Double.NaN,stats&&fromUsed);
 }
}
