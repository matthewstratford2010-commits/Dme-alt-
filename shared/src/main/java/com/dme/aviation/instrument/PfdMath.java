package com.dme.aviation.instrument;
/** Observer trends; not certified flight instruments. */
public final class PfdMath {
 public static final class SpeedTrend {
  private long t;private double last,rate=Double.NaN;
  public double update(double speed,long sample,long now){
   if(!Double.isFinite(speed)||sample<=0||now<sample||now-sample>5000){t=0;rate=Double.NaN;return rate;}
   if(sample!=t){long dt=sample-t;
    if(t==0||dt<250||dt>5000)rate=Double.NaN;
    else {double r=(speed-last)*1000/dt;rate=Double.isFinite(rate)?rate*.65+r*.35:r;}
    t=sample;last=speed;
   }
   return rate*10;
  }
 }
 /** Damped indication only; invalid/stale data blanks immediately. */
 public static final class DisplayMotion {
  private long lastTime;
  private double speed=Double.NaN,alt=Double.NaN;
  public boolean update(double gs,double feet,long now){
   long dt=now-lastTime;
   boolean snap=lastTime==0||dt<0||dt>500;
   speed=step(speed,gs,dt,snap);
   alt=step(alt,feet,dt,snap);
   lastTime=now;
   return moving(speed,gs)||moving(alt,feet);
  }
  private static double step(double current,double target,long dt,boolean snap){
   if(snap||!Double.isFinite(current)||!Double.isFinite(target)||Math.abs(current-target)<.05)return target;
   return current+(target-current)*(-Math.expm1(-dt/180.0));
  }
  private static boolean moving(double a,double b){return Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)>=.05;}
  public double speed(){return speed;}
  public double altitude(){return alt;}
 }
 public static double altitudeTrend(double fpm){return Double.isFinite(fpm)?fpm/10:Double.NaN;}
}
