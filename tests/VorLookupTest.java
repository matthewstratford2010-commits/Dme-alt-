import java.io.StringReader;
import java.util.List;
import com.dme.aviation.instrument.VorLookup;
import com.dme.aviation.instrument.DistanceMath;
public class VorLookupTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String data="\ufeff12\tFAR\tFar name\tGB\t0\t5\tVOR-DME\t115300\n13\tABC\tNear name\tCZ\t0\t1\tVORTAC\t110200\n14\tNDB\tNot VOR\tCZ\t0\t0\tNDB\t300\n15\tBAD\tInvalid\tCZ\t92\t1\tVOR\t113300\n16\tABC\tAnother\tGB\t0\t3\tVOR\t\n";
  List<VorLookup> a=VorLookup.search(new StringReader(data),"",false,true,0,0,10,100);
  check(a.size()==3&&a.get(0).key.equals("13")&&a.get(2).key.equals("12"));
  check(a.get(0).frequency.equals("110.20 MHz"));
  check(VorLookup.search(new StringReader(data),"ABC",false,false,0,0,0,0).size()==2);
  check(VorLookup.search(new StringReader(data),"12",true,false,0,0,0,0).size()==1);
  check(VorLookup.search(new StringReader(data),"",false,true,0,0,10,6000).isEmpty());
  check(VorLookup.search(new StringReader(data),"",false,true,0,0,51,100).isEmpty());
  double home=DistanceMath.nm(49.868928611111,17.874533333333,51.428008,-0.739025,10,0);
  check(home>650&&home<800);
  System.out.println("VOR search, ranking, frequency, GPS validity and home waypoints passed; home-to-home NM="+home);
 }
}
