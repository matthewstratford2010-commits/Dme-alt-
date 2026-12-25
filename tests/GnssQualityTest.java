import com.dme.aviation.instrument.*;
public final class GnssQualityTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  GnssQuality q=new GnssQuality();
  GnssQuality.Reading a=q.reading(1000,true,true,0,Double.NaN,false);
  check(!a.locked&&a.reported==-1&&a.bars==0);
  q.update(1000,new float[]{42,30,18,0,Float.NaN},new boolean[]{true,true,false,false,false});
  a=q.reading(1000,true,true,999,10,true);check(a.locked&&a.used==2&&a.reported==5&&a.cn0==36&&a.bars==3&&a.fromUsed);
  check(!q.reading(1000,true,true,999,51,true).locked);
  check(!q.reading(1000,true,false,999,10,true).locked);
  check(q.reading(1000,false,true,999,10,true).reported==-1);
  a=q.reading(7000,true,true,999,10,true);check(!a.locked&&a.reported==-1&&a.bars==0);
  q.update(7100,new float[]{20,30,0},new boolean[]{false,false,false});
  a=q.reading(7100,true,true,0,Float.NaN,false);check(a.used==0&&a.reported==3&&a.cn0==25&&!a.fromUsed&&a.bars==2&&!a.locked);
  q.clear();a=q.reading(7200,true,true,7100,5,true);check(a.locked&&a.reported==-1&&a.bars==0);
  check(GnssQuality.bars(45)==4&&GnssQuality.bars(5)==1);
  System.out.println("GNSS status: lock, accuracy, C/N0, used count, stale and unavailable telemetry passed");
 }
}
