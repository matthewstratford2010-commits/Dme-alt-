import com.dme.aviation.instrument.TrackObservation;
public class HsiCourseTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  var to=TrackObservation.selected(0,0,90,0,-.01,5,0);
  var from=TrackObservation.selected(0,0,270,0,-.01,5,0);
  check(to.toFrom.equals("TO")&&from.toFrom.equals("FROM"));
  check(Math.abs(to.lateral)<.00001&&Math.abs(from.lateral)<.00001);
  var north=TrackObservation.selected(0,0,90,.002,-.01,5,0);
  check(north.lateral>0&&north.toFrom.equals("TO"));
  var rotated=TrackObservation.selected(0,0,270,.002,-.01,5,0);
  check(rotated.lateral<0&&rotated.toFrom.equals("FROM"));
  var perpendicular=TrackObservation.selected(0,0,0,0,-.01,5,0);
  check(perpendicular.toFrom.isEmpty()&&Math.abs(perpendicular.lateral)>0.99);
  check(TrackObservation.selected(0,0,90,0,0,5,0).toFrom.isEmpty());
  check(Double.isNaN(TrackObservation.selected(0,0,90,0,0,5,5001).lateral));
  check(Double.isNaN(to.vertical));
  check(TrackObservation.normalizeCourse(-1)==359&&TrackObservation.normalizeCourse(361)==1);
  System.out.println("HSI selected course, reciprocal TO/FROM, lateral sign, GPS flag and wrap tests passed");
 }
}
