import com.dme.aviation.instrument.*;
public class SharedTargetTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  SharedTarget home=new SharedTarget(3,"HOME0","HOME UK","SAVED WAYPOINT","",51.428008,-.739025);
  SharedTarget cz=new SharedTarget(4,"HOME1","CZ HOME","SAVED WAYPOINT","",49.8689286,17.8745333);
  SharedTarget refined=new SharedTarget(3,"HOME0","HOME UK","SAVED WAYPOINT","",51.429,-.739);
  check(!home.key.equals(cz.key)&&!home.key.equals(refined.key));
  check(home.key.equals(new SharedTarget(3,"HOME0","Renamed","SAVED WAYPOINT","",51.428008,-.739025).key));
  double distance=home.distance(cz.lat,cz.lon,5,0);
  check(distance>700&&distance<730);
  double course=home.initialCourse(cz.lat,cz.lon,5,0);
  var aligned=TrackObservation.direct(home.lat,home.lon,course,cz.lat,cz.lon,5,0);
  check(Double.isFinite(course)&&Math.abs(aligned.lateral)<1e-8&&aligned.toFrom.equals("TO"));
  var displaced=TrackObservation.direct(home.lat,home.lon,course,cz.lat+.1,cz.lon,5,0);
  check(Math.abs(displaced.lateral)>.1);
  check(TrackObservation.direct(home.lat,home.lon,course+180,cz.lat,cz.lon,5,0).toFrom.equals("FROM"));
  check(Double.isNaN(home.initialCourse(home.lat,home.lon,5,0)));
  check(Double.isNaN(home.initialCourse(cz.lat,cz.lon,5,5001)));
  check(Double.isNaN(TrackObservation.direct(home.lat,home.lon,course,cz.lat,cz.lon,5,6000).lateral));
  check(Double.isNaN(aligned.vertical));
  int[] modes={0,1,2,3,4,5,6,7};for(int mode:modes){var t=new SharedTarget(mode,"fix","fix","source","detail",50,14);check(t.distance(50,14,5,0)==0);check(t.route()==(mode>=6));}
  System.out.println("Shared DME target identity, refined home reset, UK-CZ long range, fixed direct course, TO/FROM and GPS flags passed");
 }
}
