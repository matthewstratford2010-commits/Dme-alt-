import com.dme.aviation.instrument.*;
public final class CduPanelTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(CduPanel.hit(30,97).equals("L0"));check(CduPanel.hit(449,272).equals("R5"));
  check(CduPanel.hit(200,538).equals("A"));check(CduPanel.hit(45,565).equals("1"));
  check(CduPanel.hit(410,477).equals("EXEC"));check(CduPanel.hit(175,700).isEmpty());
  check(CduPanel.pageCount(0)==1&&CduPanel.pageCount(6)==2&&CduPanel.pageIndex(4,6)==1);
  check(CduPanel.etaMinutes(100,200)==30&&Double.isNaN(CduPanel.etaMinutes(100,0)));
  RoutePlan plan=new RoutePlan();RoutePresets.loadReturn(plan);plan.execute();
  check(plan.insert(0,new RoutePlan.Point("EXTRA",50,15))&&plan.target()==null&&plan.legs().get(0).name.equals("EXTRA"));
  check(plan.execute()&&plan.target().name.equals("EXTRA"));
  System.out.println("CDU touch hit areas, ETA, leg pagination, insertion and EXEC passed");
 }
}
