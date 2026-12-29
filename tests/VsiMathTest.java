import com.dme.aviation.instrument.VsiMath;
public class VsiMathTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static void near(double a,double b){check(Math.abs(a-b)<1e-8);}
 public static void main(String[] args){
  near(VsiMath.angle(0,2000),0);near(VsiMath.angle(1000,2000),82.5);
  near(VsiMath.angle(-2000,2000),-165);near(VsiMath.angle(9999,2000),165);
  near(VsiMath.angle(500,6000),32);near(VsiMath.angle(-1000,6000),-60);
  near(VsiMath.angle(2000,6000),96);near(VsiMath.angle(4000,6000),132);near(VsiMath.angle(-6000,6000),-165);
  double prev=-166;
  for(int f=-6500;f<=6500;f++){double a=VsiMath.angle(f,6000);check(a>=prev);prev=a;}
  check(VsiMath.offScale(3000,2000)&&!VsiMath.offScale(3000,6000));
  check(Double.isNaN(VsiMath.angle(Double.NaN,2000)));
  check(VsiMath.fresh(10000,9999,9000,0)&&!VsiMath.fresh(15001,9999,9000,0));
  check(!VsiMath.fresh(10000,9999,9000,Double.NaN)&&!VsiMath.fresh(10000,0,9000,5));
  check(VsiMath.digital(1256).equals("+1,260")&&VsiMath.digital(-1256).equals("−1,260")&&VsiMath.digital(-3).equals("0"));
  check(VsiMath.digital(Double.NaN).equals("-----"));check(VsiMath.range(6000)==6000&&VsiMath.range(1999)==2000);
  System.out.println("VSI range, scale direction, saturation, freshness and signed digital display checks passed");
 }
}
