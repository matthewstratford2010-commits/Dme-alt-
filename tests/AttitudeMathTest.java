import com.dme.aviation.instrument.AttitudeMath;
public class AttitudeMathTest {
 static void near(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>.05)throw new AssertionError(a+" != "+b);}
 static void check(boolean b){if(!b)throw new AssertionError();}
 static long t=2_000_000_000L;
 static AttitudeMath.Reading pose(AttitudeMath m,double pitch,double bank){
  m.clearSample();double p=Math.toRadians(pitch),b=Math.toRadians(bank);
  check(m.update(-Math.sin(b)*Math.cos(p),Math.sin(p),Math.cos(b)*Math.cos(p),t));return m.reading(t);
 }
 public static void main(String[] args){
  AttitudeMath m=new AttitudeMath();check(m.reading(t)==null);
  for(double p:new double[]{-70,-20,0,15,65})for(double b:new double[]{-170,-45,0,30,170}){
   AttitudeMath.Reading r=pose(m,p,b);near(r.pitch,p);near(r.bank,b);
  }
  check(Double.isNaN(pose(m,90,0).bank));
  check(m.reading(t+AttitudeMath.MAX_AGE_NS+1)==null);
  m.clearSample();check(!m.update(0,0,0,t));check(!m.update(Double.NaN,0,1,t));
  check(m.update(0,1,0,t));check(m.level(t));near(m.reading(t).pitch,0);near(m.reading(t).bank,0);
  m.clearSample();check(m.update(-.5,Math.sqrt(.75),0,t));near(m.reading(t).bank,30);
  m.resetMount();near(pose(m,0,179).bank,179);
  double b=Math.toRadians(-179);check(m.update(-Math.sin(b),0,Math.cos(b),t+50_000_000));
  check(Math.abs(m.reading(t+50_000_000).bank)>175);
  m.clearSample();check(m.update(1,0,0,t));check(m.level(t));near(m.reading(t).pitch,0);near(m.reading(t).bank,0);
  m.clearSample();check(m.update(-1,0,0,t));check(m.level(t));near(m.reading(t).pitch,0);near(m.reading(t).bank,0);
  m.clearSample();check(m.update(0,0,-1,t));check(m.level(t));near(m.reading(t).pitch,0);near(m.reading(t).bank,0);
  check(!m.level(t+AttitudeMath.MAX_AGE_NS+1));
  m.resetMount();pose(m,0,0);check(m.update(0,.5,Math.sqrt(.75),t+50_000_000));
  check(m.level(t+50_000_000));near(m.reading(t+50_000_000).pitch,0);near(m.reading(t+50_000_000).bank,0);
  check(m.update(0,.5,Math.sqrt(.75),t+100_000_000));near(m.reading(t+100_000_000).pitch,0);near(m.reading(t+100_000_000).bank,0);
  m.resetMount();pose(m,0,0);check(m.update(0,.5,Math.sqrt(.75),t+50_000_000));check(m.reading(t+50_000_000).pitch>0&&m.reading(t+50_000_000).pitch<30);
  check(!m.update(0,0,1,t));check(!m.update(0,0,1,t-1));
  near(AttitudeMath.demo(0).pitch,0);
  AttitudeMath.Reading target=new AttitudeMath.Reading(14,-27);
  AttitudeMath.Reading start=AttitudeMath.spinUp(0,target);
  check(Math.abs(start.pitch-target.pitch)>5);
  AttitudeMath.Reading settled=AttitudeMath.spinUp(AttitudeMath.STARTUP_SECONDS,target);
  near(settled.pitch,target.pitch);near(settled.bank,target.bank);
  near(AttitudeMath.spinUp(40,null).pitch,0);
  AttitudeMath.Reading before=new AttitudeMath.Reading(17,35),level=new AttitudeMath.Reading(0,0);
  near(AttitudeMath.cageMotion(0,before,level).pitch,17);
  near(AttitudeMath.cageMotion(0,before,level).bank,35);
  AttitudeMath.Reading moving=AttitudeMath.cageMotion(.2,level,level);check(Math.abs(moving.bank)>2);
  near(AttitudeMath.cageMotion(AttitudeMath.CAGE_SECONDS,before,level).pitch,0);
  near(AttitudeMath.cageMotion(AttitudeMath.CAGE_SECONDS,before,level).bank,0);
  near(AttitudeMath.cageMotion(AttitudeMath.CAGE_SECONDS,before,target).pitch,14);
  near(AttitudeMath.cageMotion(AttitudeMath.CAGE_SECONDS,before,target).bank,-27);
  for(int i=0;i<1000;i++){check(Math.abs(AttitudeMath.demoLoc(i))<=1);check(Math.abs(AttitudeMath.demoGs(i))<=1);}
  for(double duration:new double[]{AttitudeMath.CAGE_SECONDS,AttitudeMath.STARTUP_SECONDS}){
   near(AttitudeMath.needleSweep(0,duration),0);
   near(AttitudeMath.needleSweep(duration*.25,duration),1);
   near(AttitudeMath.needleSweep(duration*.5,duration),0);
   near(AttitudeMath.needleSweep(duration*.75,duration),-1);
   near(AttitudeMath.needleSweep(duration,duration),0);
   near(AttitudeMath.needleSweep(duration+1,duration),0);
   for(int i=0;i<100;i++)check(Math.abs(AttitudeMath.needleSweep(duration*i/100,duration))<=1);
  }
  near(AttitudeMath.needleSweep(Double.NaN,1),0);
  m.clearSample();check(m.update(0,1,0,t));check(m.level(t));
  AttitudeMath restored=new AttitudeMath();check(restored.restoreMount(m.mount()));check(restored.update(0,1,0,t));near(restored.reading(t).pitch,0);near(restored.reading(t).bank,0);
  check(!restored.restoreMount(new double[9]));
  near(AttitudeMath.rundown(0,before).pitch,before.pitch);
  near(AttitudeMath.rundown(3,before).bank,before.bank);
  near(AttitudeMath.rundown(120,before).pitch,-68);
  near(AttitudeMath.rundown(150,before).bank,136);
  for(int duration:new int[]{60,120}){
   near(AttitudeMath.rundown(duration/4,before,duration).bank,before.bank);
   near(AttitudeMath.rundown(duration,before,duration).pitch,-68);
   near(AttitudeMath.rundown(duration,before,duration).bank,136);
   check(Math.abs(AttitudeMath.rundown(duration*.6,before,duration).pitch-before.pitch)>5);
  }
  check(AttitudeMath.demoNeedle(5,false,true).valid);
  check(!AttitudeMath.demoNeedle(5.95,false,true).valid);
  near(AttitudeMath.demoNeedle(5.95,false,true).deflection,1);
  check(AttitudeMath.demoNeedle(5.95,true,true).valid);
  check(AttitudeMath.demoNeedle(6.4,false,true).valid);
  check(!AttitudeMath.demoNeedle(11.4,true,true).valid);
  near(AttitudeMath.demoNeedle(11.4,true,true).deflection,-1);
  check(AttitudeMath.demoNeedle(5.95,false,false).valid);
  near(AttitudeMath.demoNeedle(5.95,false,false).deflection,AttitudeMath.demoLoc(5.95));
  for(int j=0;j<6000;j++)for(boolean v:new boolean[]{false,true})check(Math.abs(AttitudeMath.demoNeedle(j*.025,v,true).deflection)<=1.000001);
  check(!AttitudeMath.demoDh(0));check(!AttitudeMath.demoDh(7.99));check(AttitudeMath.demoDh(8));check(AttitudeMath.demoDh(15.99));check(!AttitudeMath.demoDh(16));check(!AttitudeMath.demoDh(24));check(AttitudeMath.demoDh(32));check(!AttitudeMath.demoDh(Double.NaN));
  // Verify a continuous speed ramp for both spin-up and CAGE.
  for(boolean cage:new boolean[]{false,true}){
   double duration=cage?AttitudeMath.CAGE_SECONDS:AttitudeMath.STARTUP_SECONDS;
   double last=AttitudeMath.wobbleHz(0,duration,cage);
   for(int i=1;i<=100;i++){
    double hz=AttitudeMath.wobbleHz(duration*i/100,duration,cage);
    check(hz>last);last=hz;
   }
   check(last>=8);
   check(AttitudeMath.wobbleHz(duration*.8,duration,cage)>3*AttitudeMath.wobbleHz(duration*.1,duration,cage));
  }
  // Video-inspired: large first excursion, rapid recovery and bounded late drift.
  check(AttitudeMath.spinUp(0,level).pitch>70);
  check(Math.abs(AttitudeMath.spinUp(2.5,level).bank)>55);
  for(int j=80;j<300;j++){AttitudeMath.Reading q=AttitudeMath.spinUp(j/10.0,level);check(Math.abs(q.pitch)<9&&Math.abs(q.bank)<10);}
  near(AttitudeMath.flagDeployment(28,true,true,true,true),0);
  AttitudeMath.Reading almostSettled=AttitudeMath.spinUp(29.95,level);
  check(Math.abs(almostSettled.pitch)<.1&&Math.abs(almostSettled.bank)<.1);
  almostSettled=AttitudeMath.cageMotion(2.995,level,level);
  check(Math.abs(almostSettled.pitch)<.1&&Math.abs(almostSettled.bank)<.1);
  for(int i=0;i<3000;i++){
   AttitudeMath.Reading q=AttitudeMath.spinUp(i*.01,target);
   check(Double.isFinite(q.pitch)&&Math.abs(q.pitch)<=90&&Double.isFinite(q.bank)&&Math.abs(q.bank)<=180);
  }
  near(AttitudeMath.CAGE_SECONDS,3);
  near(AttitudeMath.STARTUP_SECONDS,30);
  near(AttitudeMath.STARTUP_NEEDLE_TEST_SECONDS,6);
  near(AttitudeMath.flagDeployment(0,false,false,true,false),0);
  check(AttitudeMath.flagDeployment(.7,false,false,true,false)>AttitudeMath.flagDeployment(.7,false,false,true,true));
  near(AttitudeMath.flagDeployment(2,false,false,true,true),1);
  near(AttitudeMath.flagDeployment(24,true,true,true,false),1);
  check(AttitudeMath.flagDeployment(26.5,true,true,true,false)<AttitudeMath.flagDeployment(26.5,true,true,true,true));
  near(AttitudeMath.flagDeployment(30,true,true,true,true),0);
  near(AttitudeMath.flagDeployment(30,true,true,false,false),1);
  System.out.println("AttitudeMathTest passed");
 }
}
