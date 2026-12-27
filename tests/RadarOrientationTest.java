import com.dme.aviation.instrument.RadarOrientation;
public class RadarOrientationTest {
 static void check(boolean cond){if(!cond)throw new AssertionError();}
 static boolean near(double a,double b){return Math.abs(Math.IEEEremainder(a-b,360))<.1;}
 public static void main(String[] args){
  RadarOrientation r=new RadarOrientation();
  check(near(r.update(0,0,Double.NaN,false,Double.NaN),0)&&r.label.contains("WAIT"));
  r.observeTrack(350,true);
  check(near(r.update(0,100,Double.NaN,false,Double.NaN),350)||r.label.equals("TRK HOLD"));
  double x=r.update(0,500,350,true,Double.NaN);
  for(int t=600;t<2500;t+=65)x=r.update(0,t,350,true,Double.NaN);
  check(near(x,350));
  x=r.update(0,2500,10,true,Double.NaN);
  check(Math.abs(Math.IEEEremainder(x-350,360))<15);
  for(int t=2565;t<5000;t+=65)x=r.update(0,t,10,true,Double.NaN);
  check(near(x,10));
  check(near(r.update(0,5000,190,false,Double.NaN),10)&&r.label.equals("TRK HOLD"));
  check(near(r.update(1,5100,190,false,93),93)&&r.label.equals("HDG TRUE"));
  check(near(r.update(1,5200,190,false,Double.NaN),0)&&r.label.contains("HDG WAIT"));
  check(near(r.update(2,5300,190,true,93),0)&&r.label.equals("NORTH UP"));
  check(near(r.update(0,5400,Double.NaN,false,Double.NaN),190)&&r.label.equals("TRK HOLD"));
  System.out.println("Radar orientation: wraparound, smoothing, hold, compass fallback and fixed north passed");
 }
}
