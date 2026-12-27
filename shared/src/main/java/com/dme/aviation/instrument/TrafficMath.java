package com.dme.aviation.instrument;
import java.util.Locale;
public final class TrafficMath {
 private TrafficMath(){}
 public static final long MAX_AGE=90000;
 public static boolean fresh(long now,long stamp){long age=now-stamp;return stamp>0&&age>=-5000&&age<=MAX_AGE;}
 public static double relative(double bearing,double heading){return ((bearing-heading+540)%360)-180;}
 public static String altitude(double baro){return Double.isFinite(baro)&&baro>=-2000&&baro<=70000?String.format(Locale.US,"B%03d",Math.round(baro/100)):"B---";}
 public static String trend(double rate){return !Double.isFinite(rate)?"":rate>=500?"↑":rate<=-500?"↓":"";}
}
