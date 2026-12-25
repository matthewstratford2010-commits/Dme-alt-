import com.dme.aviation.instrument.MetarLookup;
import java.io.*;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
public class MetarLookupTest {
 static void near(double a,double b){if(!Double.isFinite(a)||Math.abs(a-b)>.1)throw new AssertionError(a+" != "+b);}
 static String r(String icao,double lat,double lon,String time,String q){
  return "<METAR><raw_text>"+icao+" 251200Z "+q+"</raw_text><station_id>"+icao+"</station_id><observation_time>"+time+"</observation_time><latitude>"+lat+"</latitude><longitude>"+lon+"</longitude></METAR>";
 }
 public static void main(String[] args)throws Exception{
  near(MetarLookup.qnh("METAR LKMT 251200Z Q1008 NOSIG"),1008);
  near(MetarLookup.qnh("KJFK 251200Z A2992"),1013.2);
  if(!Double.isNaN(MetarLookup.qnh("LKMT 251200Z Q//// RMK Q1015")))throw new AssertionError("Remarks must not set QNH");
  long now=Instant.parse("2026-12-25T12:15:00Z").toEpochMilli();
  String t="2026-12-25T12:00:00Z";
  String xml="<response><data>"+r("TEST",49.0,18.001,"2026-12-25T09:00:00Z","Q1001")+r("NONE",49,18.005,t,"Q////")+r("FAR1",50,18,t,"Q1020")+r("NEAR",49,18.1,t,"Q1014")+r("NEAR",49,18.1,"2026-12-25T12:10:00Z","Q1016")+"</data></response>";
  MetarLookup.Report a=MetarLookup.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),49,18,now);
  if(a==null||!"NEAR".equals(a.icao))throw new AssertionError("Wrong nearby result");near(a.qnh,1016);
  if(MetarLookup.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)),0,0,now)!=null)throw new AssertionError("Selected distant station");
  if(MetarLookup.fresh(now+1,now)||MetarLookup.fresh(now-91*60000L,now))throw new AssertionError("Invalid freshness");
  System.out.println("METAR Q/A pressure, nearest station, stale/future/missing QNH rejection and distance checks passed");
 }
}
