import com.dme.aviation.instrument.*;
public final class TrafficMathTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(TrafficMath.fresh(100000,50000)&&!TrafficMath.fresh(150000,50000)&&!TrafficMath.fresh(100000,106000));
  check(TrafficMath.relative(10,350)==20&&TrafficMath.relative(350,10)==-20);
  check(TrafficMath.altitude(35000).equals("B350")&&TrafficMath.altitude(Double.NaN).equals("B---"));
  check(TrafficMath.trend(1000).equals("↑")&&TrafficMath.trend(-1000).equals("↓")&&TrafficMath.trend(0).isEmpty());
  check(RadarMath.terrarium(0xff800000)==0&&RadarMath.terrarium(0xff806480)==100.5);
  check(Double.isNaN(RadarMath.terrarium(0x00000000)));
  check(RadarMath.terrainZoom(50,10)>RadarMath.terrainZoom(50,320));
  System.out.println("Traffic age, bearing, altitude, vertical trend and terrain decode passed");
 }
}
