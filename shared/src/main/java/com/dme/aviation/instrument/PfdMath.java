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
 public static double altitudeTrend(double fpm){return Double.isFinite(fpm)?fpm/10:Double.NaN;}
}
