package com.dme.aviation.instrument;
public final class RadarMath {
 private RadarMath(){}
 public static final int GRID=160, WX_SIZE=144;
 public static final int[] RANGES={10,20,40,80,160,320};
 public static final int UNKNOWN=0xff4c5158;
 public static double[] point(double lat,double lon,double east,double north){
  double d=Math.hypot(north,east)*1852/6371008.8,b=Math.atan2(east,north),a=Math.toRadians(lat),o=Math.toRadians(lon);
  double la=Math.asin(Math.sin(a)*Math.cos(d)+Math.cos(a)*Math.sin(d)*Math.cos(b));
  double lo=o+Math.atan2(Math.sin(b)*Math.sin(d)*Math.cos(a),Math.cos(d)-Math.sin(a)*Math.sin(la));
  return new double[]{Math.toDegrees(la),((Math.toDegrees(lo)+540)%360)-180};
 }
 public static double tileX(double lon,int z){return (lon+180)/360*(1<<z);}
 public static double tileY(double lat,int z){double s=Math.sin(Math.toRadians(Math.max(-85.0511,Math.min(85.0511,lat))));return (.5-Math.log((1+s)/(1-s))/(4*Math.PI))*(1<<z);}
 public static int terrainZoom(double lat,int range){
  double local=21600*Math.cos(Math.toRadians(Math.min(80,Math.abs(lat))))/range;
  return Math.max(3,Math.min(11,(int)Math.floor(Math.log(Math.max(1,local))/Math.log(2))));
 }
 public static double terrarium(int argb){return (argb>>>24)==255?((argb>>16)&255)*256+((argb>>8)&255)+(argb&255)/256.0-32768:Double.NaN;}
 public static int shade(int col,double left,double above,double elevation){
  if(!Double.isFinite(elevation)||!Double.isFinite(left)||!Double.isFinite(above))return col;
  double factor=Math.max(.65,Math.min(1.25,1+(left+above-2*elevation)/600.0));
  return 0xff000000|(Math.min(255,(int)(((col>>16)&255)*factor))<<16)|(Math.min(255,(int)(((col>>8)&255)*factor))<<8)|Math.min(255,(int)((col&255)*factor));
 }
 public static int zoom(int range){return range<=80?7:range<=160?6:5;}
 public static double sweep(long elapsedMs){double p=Math.floorMod(elapsedMs,4200L)/4200.0;return -70+140*(p<.5?p*2:(1-p)*2);}
 public static double bearingAngle(double east,double north){return Math.toDegrees(Math.atan2(east,north));}
 public static double beamAngle(double altitude,double elevation,double distanceNm){
  if(!Double.isFinite(altitude)||!Double.isFinite(elevation)||distanceNm<.1)return Double.NaN;
  double d=distanceNm*1852;return Math.toDegrees(Math.atan2(elevation-altitude-d*d/(2*6371008.8),d));
 }
 public static int terrainColor(double elevation){if(!Double.isFinite(elevation))return UNKNOWN;if(elevation<100)return 0xff244d3b;if(elevation<500)return 0xff3a8650;if(elevation<1000)return 0xff91a65b;if(elevation<1800)return 0xffd0a568;return 0xffb67d68;}
 // Recolour the documented Universal Blue radar palette; unknown opacity/colours remain neutral.
 public static int weatherColor(int rgb){
  int alpha=rgb>>>24,r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;if(alpha==0)return 0xff071611;
  if(alpha<250)return alpha<90?0xff132b1a:0xff286a3b;
  if((r>=240&&b>=235&&g<220)||(r==255&&g==255&&b==255))return 0xffd747ba;
  if(r>=80&&g<=75&&b<40)return 0xffed4537;
  if(r>=220&&g>=75&&b<35)return 0xffebd644;
  if(b>r+20&&b>g+15)return 0xff42bd5e;
  return UNKNOWN;
 }
}
