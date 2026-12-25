import com.dme.aviation.instrument.MachMath;
public class MachMathTest {
 static void near(double actual,double expected,double tolerance){
  if(!Double.isFinite(actual)||Math.abs(actual-expected)>tolerance)throw new AssertionError(actual+" != "+expected);
 }
 public static void main(String[] args){
  near(MachMath.isaKelvin(0),288.15,1e-8);
  near(MachMath.isaKelvin(35000*.3048),218.808,1e-6);
  near(MachMath.isaKelvin(15000),216.65,1e-6);
  near(MachMath.mach(450*MachMath.KT_TO_MS,MachMath.isaKelvin(35000*.3048)),.78,.005);
  near(MachMath.soundSpeed(288.15),340.294,0.01);
  double ground=200;
  near(MachMath.horizontalAirSpeed(ground,90,MachMath.eastWind(30,90),MachMath.northWind(30,90)),230,1e-8);
  near(MachMath.horizontalAirSpeed(ground,90,MachMath.eastWind(30,270),MachMath.northWind(30,270)),170,1e-8);
  near(MachMath.horizontalAirSpeed(ground,90,MachMath.eastWind(30,0),MachMath.northWind(30,0)),Math.hypot(200,30),1e-8);
  MachMath.Air a=new MachMath.Air(1000,280,MachMath.eastWind(20,350),MachMath.northWind(20,350));
  MachMath.Air b=new MachMath.Air(2000,270,MachMath.eastWind(20,10),MachMath.northWind(20,10));
  MachMath.Air m=MachMath.atHeight(new MachMath.Air[]{b,a},1500);
  near(m.kelvin,275,1e-8);near(m.eastMs,0,1e-8);near(m.northMs,-20*Math.cos(Math.toRadians(10)),1e-8);
  if(MachMath.atHeight(new MachMath.Air[]{a,b},3000)!=null)throw new AssertionError("extrapolated wind");
  if(!Double.isNaN(MachMath.mach(200,Double.NaN)))throw new AssertionError("invalid temperature");
  if(!Double.isNaN(MachMath.isaKelvin(Double.NaN)))throw new AssertionError("invalid altitude");
  near(MachMath.distanceKm(0,179.5,0,-179.5),111.195,0.01);
  System.out.println("Mach math: ISA, Mach, headwind, tailwind, crosswind, vertical interpolation and invalid-input checks passed.");
 }
}
