package com.dme.aviation.instrument;

/** Phone radar viewport. All distances in nautical miles; all bearings true. */
public final class RadarViewport {
 private RadarViewport(){}
 public static final int[] RANGES={1,2,5,10,20,40,80,160,320};
 public static int index(int range){for(int i=0;i<RANGES.length;i++)if(RANGES[i]==range)return i;return 5;}
 public static int range(int index){return RANGES[Math.max(0,Math.min(RANGES.length-1,index))];}
 public static int step(int idx,int delta){return Math.max(0,Math.min(RANGES.length-1,idx+delta));}
 public static int pan(int step,int delta){return Math.max(-2,Math.min(2,step+delta));}
 public static double panNm(int range,int step){return range*.25*pan(step,0);}
 /** Buffer around ownship supports panning without requesting new data for every tap. */
 public static int coverage(int range){return (int)Math.ceil(range*1.15);}
 /** The whole selected circle fits inside the downloaded footprint. */
 public static boolean covers(int viewRange,int frameRange,double moved){return Double.isFinite(moved)&&moved>=0&&frameRange+1e-6>=viewRange+moved;}
 public static final double HALF_SECTOR=80;
 public static boolean inSector(double distance,double bearing,double forward,int range){
  return Double.isFinite(distance)&&distance>=0&&distance<=range&&Double.isFinite(bearing)&&Double.isFinite(forward)&&Math.abs(Math.IEEEremainder(bearing-forward,360))<=HALF_SECTOR;
 }
 public static double sweep(long elapsedMs){double p=Math.floorMod(elapsedMs,4200L)/4200.0;return -HALF_SECTOR+2*HALF_SECTOR*(p<.5?p*2:(1-p)*2);}

 public static double movedLimit(int range){return Math.max(.03,range*.05);}
 public static double x(double distance,double bearing,double heading){return distance*Math.sin(Math.toRadians(bearing-heading));}
 public static double y(double distance,double bearing,double heading){return -distance*Math.cos(Math.toRadians(bearing-heading));}
 public static double[] offset(double lat,double lon,double toLat,double toLon,double heading){
  double d=DistanceMath.nm(lat,lon,toLat,toLon,0,0);
  if(!Double.isFinite(d))return new double[]{Double.NaN,Double.NaN};
  if(d<1e-8)return new double[]{0,0};
  double a=Math.toRadians(lat),b=Math.toRadians(toLat),dl=Math.toRadians(toLon-lon);
  double bearing=Math.toDegrees(Math.atan2(Math.sin(dl)*Math.cos(b),Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(dl)));
  return new double[]{x(d,bearing,heading),y(d,bearing,heading)};
 }
}
