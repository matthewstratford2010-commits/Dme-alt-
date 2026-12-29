package com.dme.aviation.instrument;
import java.util.Locale;
/** Display-only vertical speed scale. Positive rates climb, negative rates descend. */
public final class VsiMath {
 private VsiMath(){}
 public static int range(int value){return value==6000?6000:2000;}
 public static boolean fresh(long now,long pressureTime,long rateTime,double rate){
  return Double.isFinite(rate)&&pressureTime>0&&rateTime>0&&now>=pressureTime&&now>=rateTime&&now-pressureTime<=5000&&now-rateTime<=5000;
 }
 public static double angle(double rate,int selectedRange){
  if(!Double.isFinite(rate))return Double.NaN;
  int r=range(selectedRange);double value=Math.min(Math.abs(rate),r),a=0;
  if(r==2000)a=value*165/2000;
  else{
   double[] speeds={0,500,1000,2000,4000,6000}, angles={0,32,60,96,132,165};
   for(int i=1;i<speeds.length;i++)if(value<=speeds[i]){
    a=angles[i-1]+(angles[i]-angles[i-1])*(value-speeds[i-1])/(speeds[i]-speeds[i-1]);break;
   }
  }
  return Math.copySign(a,rate);
 }
 public static boolean offScale(double rate,int r){return Double.isFinite(rate)&&Math.abs(rate)>range(r);}
 public static String digital(double rate){
  if(!Double.isFinite(rate))return "-----";
  if(Math.abs(rate)>99999)return rate>0?"+ HI":"- HI";
  long q=Math.round(Math.abs(rate)/10)*10;
  if(q==0)return "0";
  return (rate>0?"+":"−")+String.format(Locale.US,"%,d",q);
 }
}
