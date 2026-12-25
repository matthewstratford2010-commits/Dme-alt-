import com.dme.aviation.instrument.*;
public final class RoutePlanTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  RoutePlan plan=new RoutePlan();RoutePresets.load(plan,false);check(plan.ready());check(plan.target()==null);check(plan.execute());check(plan.target().name.equals("SODRO"));check(plan.select(1));check(plan.target().name.equals("TABAT"));check(plan.target().airway.equals("UL602"));
  check(Double.isFinite(plan.totalRemaining(50,14,10,0)));check(Double.isNaN(plan.totalRemaining(50,14,10,6000)));
  plan.add(new RoutePlan.Point("EXTRA",50,15));check(plan.target()==null);
  RoutePlan parsed=RouteString.parse(RoutePresets.USER_EXAMPLE,(id,apt)->apt?RoutePresets.airport(id):RoutePresets.fix(id));
  check(parsed.via().size()==11);check(parsed.departureRunway.equals("22"));check(parsed.arrivalRunway.equals("04"));check(parsed.sid.equals("CLN2E"));check(parsed.star.equals("UPLAV2W"));check(parsed.via().get(1).airway.equals("M84"));
  check(RoutePlan.parseVia("POINT, 51, 14, L984\nSECOND,50,12").size()==2);
  try{RouteString.parse("EGSS UNKNOWN LKMT",(id,apt)->apt?RoutePresets.airport(id):RoutePresets.fix(id));throw new AssertionError();}catch(IllegalArgumentException expected){}
  RoutePresets.load(plan,true);check(plan.via().size()==7);RoutePresets.loadReturn(plan);check(plan.via().size()==11);check(plan.execute());check(plan.target().name.equals("CLN"));
  check(Math.abs(RoutePlan.bearing(0,0,new RoutePlan.Point("EAST",0,1),10,0)-90)<.01);
  RoutePlan.Proximity prox=new RoutePlan.Proximity();
  RoutePlan.Point first=plan.target();check(!prox.sample(plan,first.lat,first.lon,10,0,1000));check(!prox.sample(plan,first.lat,first.lon,10,0,1000));
  check(prox.sample(plan,first.lat,first.lon,10,0,2000));check(plan.target().name.equals("KONAN"));
  check(!prox.sample(plan,plan.target().lat,plan.target().lon,10,6000,3000));
  System.out.println("FMC route, presets, exact route import, waypoint parsing, distance/bearing, invalid GPS passed");
 }
}
