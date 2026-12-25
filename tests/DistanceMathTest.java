import com.dme.aviation.instrument.DistanceMath;
import java.io.StringReader;
public class DistanceMathTest{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  check(Math.abs(DistanceMath.nm(0,0,0,1,10,1000)-60.04)<.1);
  check(DistanceMath.nm(0,0,0,0,10,1000)==0);
  check(Double.isNaN(DistanceMath.nm(0,0,0,1,10,6000)));
  check(Double.isNaN(DistanceMath.nm(0,0,0,1,51,1000)));
  check(Double.isNaN(DistanceMath.nm(0,0,91,1,10,1000)));
  check(DistanceMath.value(6.4).equals("006.4"));
  check(DistanceMath.value(0).equals("000.0"));
  check(DistanceMath.value(Double.NaN).equals("---.-"));
  check(DistanceMath.value(1000).equals("---.-"));
  check(DistanceMath.displayValue(10,DistanceMath.NM).equals("010.0"));
  check(DistanceMath.displayValue(10,DistanceMath.MI).equals("011.5"));
  check(DistanceMath.displayValue(10,DistanceMath.KM).equals("018.5"));
  check(DistanceMath.displayValue(712.8,DistanceMath.KM).equals("1320.1"));
  check(DistanceMath.displayValue(Double.NaN,DistanceMath.KM).equals("---.-"));
  check(DistanceMath.displayValue(5400,DistanceMath.KM).equals("---.-"));
  check(DistanceMath.offScale(5400,DistanceMath.KM));
  check(!DistanceMath.offScale(712.8,DistanceMath.KM));
  check(DistanceMath.distanceUnit(99)==DistanceMath.NM);
  check(DistanceMath.displayValue(6.4,DistanceMath.NM,2).equals("006.40"));
  check(DistanceMath.displayValue(10,DistanceMath.KM,2).equals("018.52"));
  check(DistanceMath.displayValue(712.8,DistanceMath.KM,2).equals("1320.11"));
  check(DistanceMath.displayValue(Double.NaN,DistanceMath.MI,2).equals("---.--"));
  check(DistanceMath.displayValue(9999.994,DistanceMath.NM,2).equals("9999.99"));
  check(DistanceMath.displayValue(9999.999,DistanceMath.NM,2).equals("---.--"));
  check(DistanceMath.decimalPlaces(0)==1);
  String rows="12\tABC\tExample\tGB\t1\t2\n13\tABC\tExample Two\tCZ\t2\t3\n14\tXYZ\tInvalid\tCZ\t91\t3\n";
  check(DistanceMath.search(new StringReader(rows),"ABC",false).size()==2);
  check(DistanceMath.search(new StringReader(rows),"12",true).get(0).name.equals("Example"));
  check(DistanceMath.search(new StringReader(rows),"XYZ",false).isEmpty());
  System.out.println("GPS distance / NDB lookup checks passed");
 }
}
