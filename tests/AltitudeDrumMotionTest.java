import com.dme.aviation.instrument.AltitudeDrumMotion;
public class AltitudeDrumMotionTest {
 static void near(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>0.00001)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  near(AltitudeDrumMotion.target(999.5,1000),.5);
  near(AltitudeDrumMotion.target(999.5,100),9.5);
  near(AltitudeDrumMotion.target(999.5,10),99.5);
  near(AltitudeDrumMotion.target(999.5,1),999.5);
  near(AltitudeDrumMotion.target(9999.5,10000),.5);
  AltitudeDrumMotion m=new AltitudeDrumMotion();
  m.update(9999,.016);
  double[] old=new double[5];for(int i=0;i<5;i++)old[i]=m.position(i);
  if(!m.update(10000,.016))throw new AssertionError("Expected carry animation");
  for(int i=0;i<4;i++)if(!(m.position(i)>old[i]&&m.position(i)<old[i]+1))throw new AssertionError("Jumped on ascent "+i);
  near(m.position(4),10000);
  for(int i=0;i<100;i++)m.update(10000,.016);
  near(m.position(0),1);near(m.position(1),10);near(m.position(2),100);near(m.position(3),1000);
  m.update(9999,.016);
  for(int i=0;i<4;i++)if(!(m.position(i)>old[i]&&m.position(i)<old[i]+1))throw new AssertionError("Jumped on descent "+i);
  for(int i=0;i<100;i++)m.update(9999,.016);
  for(int i=0;i<5;i++)near(m.position(i),old[i]);
  m.update(Double.NaN,.016);if(!Double.isNaN(m.position(1)))throw new AssertionError("Missing data");
  m.update(-12.5,.016);near(m.position(4),12.5);
  m.update(1.5,.016);near(m.position(4),1.5);
  if(AltitudeDrumMotion.supported(100000)||AltitudeDrumMotion.supported(-10000))throw new AssertionError("Overflow");
  System.out.println("Altitude drum carry, skipped frames, descent, settle, sign and blank checks passed");
 }
}
