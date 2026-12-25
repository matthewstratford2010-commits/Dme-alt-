import com.dme.aviation.instrument.*;
public final class SlipBallMathTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static void near(double a,double b){check(Double.isFinite(a)&&Math.abs(a-b)<.001);}
 public static void main(String[] args){
  SlipBallMath ball=new SlipBallMath();AttitudeMath attitude=new AttitudeMath();
  long t=1_000_000_000L;double[] m=attitude.mount();
  check(Double.isNaN(ball.reading(t,m)));
  ball.update(0,0,9.81,t);near(ball.reading(t,m),0);
  ball.update(-9.81*Math.sin(Math.toRadians(7.5)),0,9.81*Math.cos(Math.toRadians(7.5)),t+=2_000_000_000L);
  near(ball.reading(t,m),.5);
  ball.update(9.81,0,9.81,t+=2_000_000_000L);near(ball.reading(t,m),-1);
  // Damping: one near-instant change cannot jump directly to the opposite stop.
  ball.update(-9.81,0,9.81,t+=20_000_000L);check(ball.reading(t,m)<-.5);
  check(Double.isNaN(ball.reading(t+2_000_000_000L,m)));
  // A vertically mounted phone is centred following CAGE calibration.
  ball.clear();attitude.update(0,9.81,0,t);check(attitude.level(t));
  ball.update(0,9.81,0,t);near(ball.reading(t,attitude.mount()),0);
  ball.update(0,0,0,t+=20_000_000L);check(Double.isNaN(ball.reading(t,attitude.mount())));
  ball.update(0,0,-9.81,t+=20_000_000L);check(Double.isNaN(ball.reading(t,m)));
  System.out.println("Slip ball: neutral, both directions, damping, calibration and invalid samples passed");
 }
}
