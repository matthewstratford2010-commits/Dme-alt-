package com.dme.aviation.instrument;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
/** Internet aircraft reports, NOT airborne TCAS, no avoidance logic. */
public final class TrafficData {
 public static final class Aircraft {
  public final String flight;public final double lat,lon,baro,rate;public final long stamp;
  Aircraft(String f,double a,double o,double b,double r,long t){flight=f;lat=a;lon=o;baro=b;rate=r;stamp=t;}
 }
 public static final class Frame {
  public final double lat,lon;public final int radius;public final long stamp;public final List<Aircraft> aircraft;public final String error;public final long retryMs;
  Frame(double a,double o,int r,long t,List<Aircraft> ac,String e,long retry){lat=a;lon=o;radius=r;stamp=t;aircraft=ac;error=e;retryMs=retry;}
 }
 public static Frame fetch(double lat,double lon,int radius){
  radius=Math.max(10,Math.min(250,radius));HttpURLConnection conn=null;
  try{
   URL u=new URL(String.format(Locale.US,"https://api.adsb.lol/v2/point/%.4f/%.4f/%d",lat,lon,radius));
   conn=(HttpURLConnection)u.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(8000);conn.setReadTimeout(10000);conn.setRequestProperty("User-Agent","DME Aviation personal observer");
   int code=conn.getResponseCode();
   if(code==429){long retry=3600000;try{retry=Math.max(60000,Math.min(86400000,Long.parseLong(conn.getHeaderField("Retry-After"))*1000));}catch(Exception ignored){}return new Frame(lat,lon,radius,0,Collections.emptyList(),"TFC RATE LIMIT",retry);}
   if(code!=200)throw new IOException("HTTP "+code);
   byte[] b=new byte[4096];ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){int n;while((n=in.read(b))!=-1){if(out.size()+n>4000000)throw new IOException("oversize");out.write(b,0,n);}}
   return parse(new JSONObject(new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8)),lat,lon,radius,System.currentTimeMillis());
  }catch(Exception e){return new Frame(lat,lon,radius,0,Collections.emptyList(),"TFC UNAVAILABLE",0);}finally{if(conn!=null)conn.disconnect();}
 }
 public static Frame parse(JSONObject root,double lat,double lon,int radius,long now)throws JSONException{
  long source=root.optLong("now",0);if(source>0&&source<100000000000L)source*=1000;
  if(!TrafficMath.fresh(now,source))return new Frame(lat,lon,radius,0,Collections.emptyList(),"TFC STALE FEED",0);
  JSONArray ac=root.getJSONArray("ac");ArrayList<Aircraft> list=new ArrayList<>();
  for(int i=0;i<ac.length();i++){
   JSONObject a=ac.optJSONObject(i);if(a==null||"ground".equalsIgnoreCase(a.optString("alt_baro")))continue;
   double la=a.optDouble("lat",Double.NaN),lo=a.optDouble("lon",Double.NaN),seen=a.optDouble("seen_pos",Double.NaN);
   if(!DistanceMath.position(la,lo)||!Double.isFinite(seen)||seen<0||seen>60)continue;
   long stamp=source-Math.round(seen*1000);if(!TrafficMath.fresh(now,stamp))continue;
   double dist=DistanceMath.nm(lat,lon,la,lo,0,0);if(!Double.isFinite(dist)||dist>radius)continue;
   String f=a.optString("flight","").trim().replaceAll("[^A-Za-z0-9 -]","");if(f.length()>9)f=f.substring(0,9);
   list.add(new Aircraft(f,la,lo,a.optDouble("alt_baro",Double.NaN),a.optDouble("baro_rate",a.optDouble("geom_rate",Double.NaN)),stamp));
  }
  return new Frame(lat,lon,radius,source,Collections.unmodifiableList(list),"",0);
 }
}
