import com.dme.aviation.instrument.*;
public final class PfdStormTest {
 public static void main(String[] args){
  PfdMath.SpeedTrend trend=new PfdMath.SpeedTrend();
  if(!Double.isNaN(trend.update(100,1000,1000)))throw new AssertionError("first sample");
  if(Math.abs(trend.update(102,2000,2000)-20)>.01)throw new AssertionError("10 second speed trend");
  if(!Double.isNaN(trend.update(102,2000,8001)))throw new AssertionError("stale speed");
  if(PfdMath.altitudeTrend(1200)!=120||PfdMath.altitudeTrend(-1200)!=-120)throw new AssertionError("altitude trend");
  if(!(StormDemoMath.height(3000,20,5)>StormDemoMath.height(3000,20,-5)))throw new AssertionError("beam height");
  int differences=0;for(int e=-30;e<=30;e++)for(int n=1;n<80;n++)
    if(StormDemoMath.color(e,n,80,3048,5)!=StormDemoMath.color(e,n,80,3048,-5))differences++;
  if(differences<100)throw new AssertionError("tilt did not affect storm slice: "+differences);
  System.out.println("PFD trends and simulated storm tilt passed: "+differences+" changed cells");
 }
}
