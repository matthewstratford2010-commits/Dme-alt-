import com.dme.aviation.instrument.HeadingMath;
public class HeadingMathTest {
 static void near(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>.01)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  near(HeadingMath.magnetic(2,5),357);near(HeadingMath.trueAngle(357,5),2);
  near(HeadingMath.azimuth(1,0),90);near(HeadingMath.azimuth(0,-1),180);
  near(HeadingMath.smooth(359,1,.5),0);
  near(HeadingMath.bearing(0,0,1,0,5,0),0);near(HeadingMath.bearing(0,0,0,1,5,0),90);
  near(HeadingMath.bearing(0,179,0,-179,5,0),90);
  if(!Double.isNaN(HeadingMath.azimuth(0,0))||!Double.isNaN(HeadingMath.bearing(0,0,0,1,5,6000))||!Double.isNaN(HeadingMath.bearing(0,0,0,0,5,0))||!Double.isNaN(HeadingMath.magnetic(10,Double.NaN)))throw new AssertionError("invalid input");
  System.out.println("Magnetic variation, circular heading smoothing, bearing, stale GPS and vertical-axis checks passed");
 }
}
