import com.dme.aviation.instrument.*;
import java.util.*;
public class TripLogTest {
 static void check(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  check(TripLog.due(0,1000));check(!TripLog.due(1000,300999));check(TripLog.due(1000,301000));
  TripLog.Point a=new TripLog.Point(50,14,5,1000,100),b=new TripLog.Point(50,14.1,5,2000,200);
  TripLog.Return r=new TripLog.Return(Arrays.asList(a,b),1);
  check(r.previous()==null);check(!r.sample(50,14.1,5,0,1000));check(!r.sample(50,14.1,5,0,1000));check(r.sample(50,14.1,5,0,2000));check(r.target()==a&&r.previous()==b);
  check(!r.sample(50,14,5,6000,3000));check(!r.sample(50,14,5,0,4000));check(r.sample(50,14,5,0,5000));check(r.target()==null);
  check(TripLog.eta(60,120).equals("00:30"));check(TripLog.eta(60,0).equals("--:--"));
  TrackObservation.Result x=TrackObservation.observe(0,0,100,0,1,200,.002,.5,5,0,100,5);
  check(x.course>89&&x.course<91&&x.lateral>0&&x.vertical>0);
  check(Double.isNaN(TrackObservation.observe(0,0,Double.NaN,0,1,200,0,.5,5,0,100,5).vertical));
  check(Double.isNaN(TrackObservation.observe(0,0,100,0,1,200,0,2,5,0,100,5).lateral));
  check(Double.isNaN(TrackObservation.observe(0,0,100,0,1,200,0,.5,5,6000,100,5).lateral));
  System.out.println("Trip cadence, reverse sequence, ETA, lateral and altitude profile tests passed");
 }
}
