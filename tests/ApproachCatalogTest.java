import com.dme.aviation.instrument.ApproachCatalog;
import java.io.StringReader;
import java.util.List;
public class ApproachCatalogTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String db="AAAA\t09\t0\t0.1\t10\t90\t\nAAAA\t27\t0\t0.2\t10\t270\t\nBBBB\t18\t0\t0.02\t10\t180\t0\nCCCC\t04\tBAD\t0\t0\t40\t\n";
  List<ApproachCatalog.Nearby> rows=ApproachCatalog.nearest(new StringReader(db),0,0,10,1000,10);
  check(rows.size()==2&&rows.get(0).icao.equals("BBBB")&&rows.get(1).icao.equals("AAAA"));
  check(ApproachCatalog.nearest(new StringReader(db),0,0,10,6000,10).isEmpty());
  long now=100000000;
  check(ApproachCatalog.qnhLed(true,false,"AAAA","AAAA",now-1000,now)==2);
  check(ApproachCatalog.qnhLed(true,false,"BBBB","AAAA",now-1000,now)==1);
  check(ApproachCatalog.qnhLed(true,false,"AAAA","AAAA",now-5500000,now)==1);
  check(ApproachCatalog.qnhLed(false,false,"AAAA","AAAA",now-1000,now)==0);
  check(ApproachCatalog.qnhLed(false,true,"AAAA","AAAA",now-1000,now)==0);
  System.out.println("Approach catalogue and METAR LED checks passed");
 }
}
