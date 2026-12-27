import com.dme.aviation.instrument.AirspeedMath;
public class AirspeedMathTest {
 static void near(double a,double b){if(Math.abs(a-b)>1e-8||!Double.isFinite(a))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  near(AirspeedMath.factor(0),1);near(AirspeedMath.factor(1)*100,115.0779448);near(AirspeedMath.factor(2)*100,185.2);
  near(AirspeedMath.angle(60),0);near(AirspeedMath.angle(120),90);near(AirspeedMath.angle(400),310);near(AirspeedMath.angle(500),310);
  for(int k=1;k<=400;k++)if(AirspeedMath.angle(k)<=AirspeedMath.angle(k-1))throw new AssertionError("nonmonotonic angle");
  near(AirspeedMath.drumPosition(279.5,1),279.5);near(AirspeedMath.drumPosition(279.5,10),27.5);near(AirspeedMath.drumPosition(279.5,100),2);
  near(AirspeedMath.drumPosition(299.5,100),2.5);near(AirspeedMath.drumPosition(299.5,10),29.5);near(AirspeedMath.drumPosition(300,100),3);
  near(AirspeedMath.drumPosition(275,10),27);near(AirspeedMath.drumPosition(275,100),2);
  near(AirspeedMath.drumPosition(79.5,10),7.5);near(AirspeedMath.drumPosition(0,1),0);
  if(AirspeedMath.digit(-1)!=9||AirspeedMath.digit(10)!=0)throw new AssertionError("wrap");
  double state=0;for(int i=0;i<200;i++)state=AirspeedMath.approach(state,200,.016,.005);near(state,200);
  double down=200;for(int i=0;i<200;i++)down=AirspeedMath.approach(down,0,.016,.005);near(down,0);
  if(!Double.isNaN(AirspeedMath.approach(100,Double.NaN,.016,.005)))throw new AssertionError("invalid input");
  near(AirspeedMath.reference737(0),340);
  near(AirspeedMath.reference737(3000),340);
  if(!(AirspeedMath.reference737(10668)<300&&AirspeedMath.reference737(10668)>250))throw new AssertionError("cruise limit");
  for(int h=1;h<=12500;h++)if(AirspeedMath.reference737(h)>AirspeedMath.reference737(h-1)+1e-8)throw new AssertionError("limit monotonicity");
  if(!Double.isNaN(AirspeedMath.reference737(Double.NaN))||!Double.isNaN(AirspeedMath.reference737(13000)))throw new AssertionError("invalid altitude");
  System.out.println("Airspeed math checks passed");
 }
}
