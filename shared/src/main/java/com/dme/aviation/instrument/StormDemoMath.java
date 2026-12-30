package com.dme.aviation.instrument;
/** Fictional volumetric storm scenario; never used to modify live radar imagery. */
public final class StormDemoMath {
 public static double height(double altitudeM,double distanceNm,double tilt){double d=distanceNm*1852;return altitudeM+d*Math.tan(Math.toRadians(tilt))+d*d/(2*6371008.8);}
 private static double cell(double x,double y,double z,double cx,double cy,double wx,double wy,double cz,double wz,double strength){
  double a=(x-cx)/wx,b=(y-cy)/wy,h=(z-cz)/wz;
  return strength*Math.exp(-.5*(a*a+b*b+h*h));
 }
 public static int color(double east,double north,int range,double altitudeM,double tilt){
  double d=Math.hypot(east,north),z=height(altitudeM,d,tilt);
  if(z<0||z>14500)return 0xff071016;
  double x=east/range,y=north/range;
  double v=Math.max(cell(x,y,z,-.30,.53,.105,.17,3200,2900,1.3),
        Math.max(cell(x,y,z,.22,.68,.16,.12,5200,3100,1.45),cell(x,y,z,.43,.33,.13,.14,1800,1500,.92)));
  v*=1+.17*Math.sin(x*92+y*61)*Math.cos(y*78-x*31)+.08*Math.sin(x*190-y*167);
  if(v>1.18)return 0xffc64bbd;if(v>.84)return 0xffee3934;if(v>.48)return 0xffe6d636;if(v>.20)return 0xff35c65a;if(v>.10)return 0xff166333;return 0xff071016;
 }
}
