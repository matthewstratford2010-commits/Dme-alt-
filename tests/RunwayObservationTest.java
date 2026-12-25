import com.dme.aviation.instrument.RunwayObservation;
import java.io.StringReader;
import java.util.List;
public class RunwayObservationTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static boolean near(double a,double b){return Math.abs(a-b)<.03;}
 public static void main(String[] args)throws Exception{
  String rows="TEST\t36\t0\t0\t100\t0\t0\nTEST\t18\t0\t0\t100\t180\t50\nTEST\t01\tbad\t0\t100\t0\t0\nOTHER\t36\t0\t0\t100\t0\t0\n";
  List<RunwayObservation.Runway> list=RunwayObservation.runways(new StringReader(rows),"TEST");
  check(list.size()==2);RunwayObservation.Runway r=list.get(1);
  // Synthetic runway only: 0.045 degrees south is ~5 km.
  double dist=6371008.8*Math.toRadians(.045),alt=100*.3048+15.24+dist*Math.tan(Math.toRadians(3));
  RunwayObservation.Reading a=RunwayObservation.observe(r,-.045,0,10,alt,5,1000);
  check(near(a.lateral,0)&&near(a.vertical,0));
  check(RunwayObservation.observe(r,-.045,.001,10,alt,5,1000).lateral>0);
  check(RunwayObservation.observe(r,-.045,-.001,10,alt,5,1000).lateral<0);
  check(RunwayObservation.observe(r,-.045,0,10,alt+100,5,1000).vertical>0);
  check(Double.isNaN(RunwayObservation.observe(r,-.045,0,10,alt,Double.NaN,1000).vertical));
  check(Double.isNaN(RunwayObservation.observe(r,-.045,0,10,alt,5,6000).lateral));
  check(Double.isNaN(RunwayObservation.observe(r,-.045,0,100,alt,5,1000).lateral));
  check(Double.isNaN(RunwayObservation.observe(r,.045,0,10,alt,5,1000).lateral));
  check(Double.isNaN(RunwayObservation.observe(list.get(0),.045,0,10,alt,5,1000).vertical));
  System.out.println("Runway observation checks passed");
 }
}
