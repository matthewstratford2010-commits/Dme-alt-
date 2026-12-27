import com.dme.aviation.instrument.*;
public final class RadarViewportTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static boolean near(double a,double b){return Math.abs(a-b)<.002;}
 public static void main(String[] args){
  check(RadarViewport.range(0)==1&&RadarViewport.range(8)==320);
  check(RadarViewport.range(RadarViewport.index(40))==40);
  check(RadarViewport.step(0,-1)==0&&RadarViewport.step(8,1)==8);
  check(RadarViewport.pan(2,1)==2&&RadarViewport.pan(-2,-1)==-2);
  check(near(RadarViewport.panNm(1,1),.25)&&near(RadarViewport.panNm(1,-2),-.5));
  check(RadarViewport.coverage(1)==2&&RadarViewport.coverage(160)==184&&RadarViewport.coverage(320)==368);
  check(!RadarViewport.covers(160,60,0)&&RadarViewport.covers(160,184,10)&&!RadarViewport.covers(160,184,25));
  check(RadarViewport.inSector(80,350,10,160)&&RadarViewport.inSector(160,90,10,160));
  check(!RadarViewport.inSector(10,91,10,160)&&!RadarViewport.inSector(161,10,10,160)&&!RadarViewport.inSector(10,190,10,160));
  check(RadarViewport.sweep(0)==-80&&RadarViewport.sweep(2100)==80&&RadarViewport.sweep(4200)==-80);
  RadarTilePlan plan=RadarTilePlan.create(49,18,184,160,RadarMath.terrainZoom(49,184),16);
  check(plan.keys.size()<=16&&plan.expected>19000);int covered=0;for(int t:plan.tile)if(t>=0)covered++;check(covered==plan.expected);
  RadarTilePlan hard=RadarTilePlan.create(75,179,368,160,11,16);check(hard.keys.size()<=16&&hard.zoom<11);
  check(near(RadarViewport.x(1,90,90),0)&&near(RadarViewport.y(1,90,90),-1));
  check(near(RadarViewport.x(1,90,0),1)&&near(RadarViewport.y(1,90,0),0));
  double[] point=RadarMath.point(49,18,1,0),offset=RadarViewport.offset(49,18,point[0],point[1],0);
  check(near(offset[0],1)&&near(offset[1],0));
  offset=RadarViewport.offset(49,18,point[0],point[1],90);
  check(near(offset[0],0)&&near(offset[1],-1));
  check(RadarViewport.movedLimit(1)<.1);
  System.out.println("Radar range, pan, georeferenced raster and heading rotation passed");
 }
}
