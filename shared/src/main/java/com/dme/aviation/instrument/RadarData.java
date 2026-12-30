package com.dme.aviation.instrument;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;

/** Requests only while explicitly enabled, from published personal-use data endpoints. */
public final class RadarData {
 public static final class Frame {
  public final double lat,lon;public final int range;public final long dataTime;
  public final Bitmap wx;public final double[] terrain;public final int valid;public final String error;
  Frame(double a,double o,int r,long t,Bitmap w,double[] e,int v,String err){lat=a;lon=o;range=r;dataTime=t;wx=w;terrain=e;valid=v;error=err;}
 }
 private static byte[] read(String url,int max)throws Exception{
  if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("cancelled");
  URL u=new URL(url);if(!u.getProtocol().equals("https"))throw new IOException("HTTPS required");
  HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(10000);c.setRequestProperty("User-Agent","DME Aviation personal observer");
  try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("response too large");out.write(b,0,n);}return out.toByteArray();}}finally{c.disconnect();}
 }
 private static JSONObject json(String url)throws Exception{return new JSONObject(new String(read(url,1000000),java.nio.charset.StandardCharsets.UTF_8));}
 private static Bitmap tile(String url)throws Exception{byte[] b=read(url,1500000);Bitmap p=BitmapFactory.decodeByteArray(b,0,b.length);if(p==null||p.getWidth()!=256||p.getHeight()!=256)throw new IOException("bad radar tile");return p;}
 private static final class Pair {Bitmap weather,coverage;}
 public static Frame stormDemo(int range,double altitude,double tilt){
  int n=RadarMath.WX_SIZE;int[] pixels=new int[n*n];for(int y=0;y<n;y++)for(int x=0;x<n;x++){
   double e=(x+.5-n/2.0)*2*range/n,no=(n/2.0-y-.5)*2*range/n;
   pixels[y*n+x]=StormDemoMath.color(e,no,range,altitude,tilt);
  }return new Frame(0,0,range,0,Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888),null,n*n,"SIMULATED");
 }
 public static Frame weather(double lat,double lon,int range){
  long time=0;
  try{
   JSONObject root=json("https://api.rainviewer.com/public/weather-maps.json");String host=root.getString("host");URL u=new URL(host);if(!u.getProtocol().equals("https")||!("tilecache.rainviewer.com".equals(u.getHost())||"tilecache.rainviewer.com".equalsIgnoreCase(u.getHost())))throw new IOException("unknown tile host");
   JSONArray past=root.getJSONObject("radar").getJSONArray("past");JSONObject newest=null;
   for(int i=0;i<past.length();i++){JSONObject j=past.getJSONObject(i);if(newest==null||j.getLong("time")>newest.getLong("time"))newest=j;}
   if(newest==null)throw new IOException("no radar frames");time=newest.getLong("time")*1000L;String path=newest.getString("path");if(!path.matches("/v2/radar/[A-Za-z0-9_/-]+"))throw new IOException("bad radar path");
   int n=RadarMath.WX_SIZE,valid=0;RadarTilePlan plan=RadarTilePlan.create(lat,lon,range,n,RadarMath.zoom(range),16);int z=plan.zoom;int[] pixels=new int[n*n];Arrays.fill(pixels,RadarMath.UNKNOWN);Map<String,Pair> cache=new HashMap<>();
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("cancelled");
    double east=(x+.5-n/2.0)*2*range/n,north=(n/2.0-y-.5)*2*range/n;if(Math.hypot(east,north)>range)continue;
    double[] ll=RadarMath.point(lat,lon,east,north);double tx=RadarMath.tileX(ll[1],z),ty=RadarMath.tileY(ll[0],z);int ix=(int)Math.floor(tx),iy=(int)Math.floor(ty),px=Math.min(255,(int)((tx-ix)*256)),py=Math.min(255,(int)((ty-iy)*256));int wrap=Math.floorMod(ix,1<<z);String key=wrap+"/"+iy;Pair p=cache.get(key);
    if(p==null){p=new Pair();cache.put(key,p);if(cache.size()<=16&&iy>=0&&iy<(1<<z))try{p.coverage=tile(host+"/v2/coverage/0/256/"+z+"/"+key+"/0/0_0.png");p.weather=tile(host+path+"/256/"+z+"/"+key+"/2/0_0.png");}catch(Exception ignored){}}
    if(p.weather==null||p.coverage==null||(p.coverage.getPixel(px,py)>>>24)>100)continue;
    pixels[y*n+x]=RadarMath.weatherColor(p.weather.getPixel(px,py));if(pixels[y*n+x]!=RadarMath.UNKNOWN)valid++;
   }
   for(Pair p:cache.values()){if(p.weather!=null)p.weather.recycle();if(p.coverage!=null)p.coverage.recycle();}
   if(valid==0)throw new IOException("no covered radar pixels");Bitmap b=Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888);
   return new Frame(lat,lon,range,time,b,null,valid,"");
  }catch(Exception e){return new Frame(lat,lon,range,time,null,null,0,"WX UNAVAILABLE");}
 }
 public static Frame terrain(double lat,double lon,int range){
  int n=RadarMath.GRID,v=0,z=RadarMath.terrainZoom(lat,range);double[] h=new double[n*n];Arrays.fill(h,Double.NaN);
  Map<String,Bitmap> tiles=new HashMap<>();
  try{
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    double east=(x+.5-n/2.0)*2*range/n,north=(n/2.0-y-.5)*2*range/n;if(Math.hypot(east,north)>range)continue;
    double[] ll=RadarMath.point(lat,lon,east,north);if(Math.abs(ll[0])>85)continue;
    double tx=RadarMath.tileX(ll[1],z),ty=RadarMath.tileY(ll[0],z);int ix=(int)Math.floor(tx),iy=(int)Math.floor(ty),px=Math.min(255,(int)((tx-ix)*256)),py=Math.min(255,(int)((ty-iy)*256));
    String key=Math.floorMod(ix,1<<z)+"/"+iy;
    if(!tiles.containsKey(key)){Bitmap b=null;if(tiles.size()<16&&iy>=0&&iy<(1<<z))try{b=tile("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/"+z+"/"+key+".png");}catch(Exception ignored){}tiles.put(key,b);}
    Bitmap b=tiles.get(key);if(b==null)continue;double e=RadarMath.terrarium(b.getPixel(px,py));if(Double.isFinite(e)&&e>=-12000&&e<=10000){h[y*n+x]=e;v++;}
   }
   return new Frame(lat,lon,range,System.currentTimeMillis(),null,h,v,v==0?"TERRAIN UNAVAILABLE":"");
  }catch(Exception e){return new Frame(lat,lon,range,0,null,null,0,"TERRAIN UNAVAILABLE");}
  finally{for(Bitmap b:tiles.values())if(b!=null)b.recycle();}
 }
 /** Phone-specific full footprint: adaptive zoom avoids silently dropping tiles after the cap. */
 public static Frame terrainViewport(double lat,double lon,int range){
  int n=RadarMath.GRID,v=0;double[] h=new double[n*n];Arrays.fill(h,Double.NaN);
  ExecutorService pool=Executors.newFixedThreadPool(4);
  try{
   RadarTilePlan plan=RadarTilePlan.create(lat,lon,range,n,RadarMath.terrainZoom(lat,range),16);
   List<Future<int[]>> jobs=new ArrayList<>();
   for(String key:plan.keys)jobs.add(pool.submit(()->{
    Bitmap b=null;try{b=tile("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/"+plan.zoom+"/"+key+".png");int[] data=new int[256*256];b.getPixels(data,0,256,0,0,256,256);return data;}catch(Exception ignored){return null;}finally{if(b!=null)b.recycle();}
   }));
   int[][] data=new int[plan.keys.size()][];long limit=System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
   for(int i=0;i<jobs.size();i++){long remaining=limit-System.nanoTime();try{data[i]=jobs.get(i).get(Math.max(0,remaining),TimeUnit.NANOSECONDS);}catch(ExecutionException|TimeoutException ignored){}}
   for(int i=0;i<h.length;i++){
    int t=plan.tile[i];if(t<0||data[t]==null)continue;double e=RadarMath.terrarium(data[t][plan.pixel[i]]);
    if(Double.isFinite(e)&&e>=-12000&&e<=10000){h[i]=e;v++;}
   }
   String status=v==0?"TERRAIN UNAVAILABLE":v<plan.expected*.98?"TERRAIN PARTIAL / GREY UNKNOWN":"";
   return new Frame(lat,lon,range,System.currentTimeMillis(),null,h,v,status);
  }catch(InterruptedException e){Thread.currentThread().interrupt();return new Frame(lat,lon,range,0,null,null,0,"TERRAIN CANCELLED");}
  catch(Exception e){return new Frame(lat,lon,range,0,null,null,0,"TERRAIN UNAVAILABLE");}
  finally{pool.shutdownNow();}
 }

}
