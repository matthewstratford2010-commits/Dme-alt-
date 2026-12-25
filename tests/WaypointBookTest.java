import com.dme.aviation.instrument.WaypointBook;
public class WaypointBookTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  WaypointBook b=new WaypointBook();WaypointBook.Fix a=new WaypointBook.Fix("1","First",1,2,10,false);
  check(b.add(a));check(!b.add(a));check(b.add(new WaypointBook.Fix("2","Second",3,4,20,false)));
  check(b.list(false).get(0).key.equals("2"));b.archiveAll();
  check(b.list(false).isEmpty()&&b.list(true).size()==2&&b.get("1").lat==1);
  check(b.restore("1"));check(b.list(false).size()==1&&b.list(true).size()==1);check(!b.restore("3"));
  b.archiveAll();check(b.all().size()==2);System.out.println("GPS fix archive, restore, preservation checks passed");
 }
}
