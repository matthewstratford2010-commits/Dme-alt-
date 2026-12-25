import com.dme.aviation.instrument.*;
public class CourseTurnTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(CourseTurn.needleAngle(90,Double.NaN)==90);
  check(CourseTurn.needleAngle(90,45)==45);
  check(CourseTurn.needleAngle(0,359)==-359);
  CourseTurn g=new CourseTurn();g.begin(240,100,240,243);check(Math.abs(g.move(383,243,240,243)-90)<1e-8);
  check(Math.abs(g.move(240,386,240,243)-90)<1e-8);
  check(g.move(240,243,240,243)==0);check(g.move(97,243,240,243)==0);
  check(Math.abs(g.move(240,100,240,243)-90)<1e-8);
  g.begin(237,100,240,243);check(Math.abs(g.move(243,100,240,243))<5);
  System.out.println("HSI north-up needle rotation and finger course wrap/dead-zone tests passed");
 }
}
