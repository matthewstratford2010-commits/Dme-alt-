import com.dme.aviation.instrument.RadarMath;
public final class RadarMathTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  double[] p=RadarMath.point(0,0,60,0);check(Math.abs(p[0])<1e-8&&Math.abs(p[1]-1)<.01);
  p=RadarMath.point(0,179.5,60,0);check(p[1]<-179);
  check(Math.abs(RadarMath.tileX(0,7)-64)<1e-8&&Math.abs(RadarMath.tileY(0,7)-64)<1e-8);
  check(RadarMath.sweep(0)==-70&&RadarMath.sweep(2100)==70&&RadarMath.sweep(4200)==-70);
  check(RadarMath.beamAngle(1000,0,10)<0&&Double.isNaN(RadarMath.beamAngle(Double.NaN,200,10)));
  check(RadarMath.weatherColor(0x00000000)==0xff071611);
  check(RadarMath.weatherColor(0xff00a3e0)==0xff42bd5e);
  check(RadarMath.weatherColor(0xffffaa00)==0xffebd644);
  check(RadarMath.weatherColor(0xffc10000)==0xffed4537);
  check(RadarMath.terrainColor(Double.NaN)==RadarMath.UNKNOWN);
  System.out.println("Radar geometry, palette, missing values and sweep passed");
 }
}
