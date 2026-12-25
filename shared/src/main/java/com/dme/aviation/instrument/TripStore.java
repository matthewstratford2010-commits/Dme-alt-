package com.dme.aviation.instrument;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** App-private durable archive; one independent JSON entry per trip. */
public final class TripStore {
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("dme_trip_archive",Context.MODE_PRIVATE);}
 public static synchronized TripLog.Trip create(Context c,String name){
  TripLog.Trip t=new TripLog.Trip(UUID.randomUUID().toString(),name,System.currentTimeMillis());
  return write(c,t)?t:null;
 }
 private static boolean write(Context c,TripLog.Trip t){
  try{JSONObject j=new JSONObject().put("id",t.id).put("name",t.name).put("started",t.started).put("ended",t.ended);
   JSONArray a=new JSONArray();for(TripLog.Point p:t.points){JSONObject q=new JSONObject().put("lat",p.lat).put("lon",p.lon).put("acc",p.accuracy).put("time",p.time);if(Double.isFinite(p.msl))q.put("msl",p.msl);a.put(q);}
   j.put("points",a);return prefs(c).edit().putString("trip_"+t.id,j.toString()).commit();
  }catch(Exception e){return false;}
 }
 private static TripLog.Trip decode(String raw){
  try{JSONObject j=new JSONObject(raw);TripLog.Trip t=new TripLog.Trip(j.getString("id"),j.getString("name"),j.getLong("started"));
   t.ended=j.optLong("ended",0);JSONArray a=j.getJSONArray("points");
   for(int i=0;i<a.length()&&i<TripLog.MAX_POINTS;i++){JSONObject p=a.getJSONObject(i);t.points.add(new TripLog.Point(p.getDouble("lat"),p.getDouble("lon"),p.getDouble("acc"),p.getLong("time"),p.optDouble("msl",Double.NaN)));}
   return t;
  }catch(Exception e){return null;}
 }
 public static synchronized TripLog.Trip get(Context c,String id){if(id==null||id.isEmpty())return null;return decode(prefs(c).getString("trip_"+id,""));}
 public static synchronized ArrayList<TripLog.Trip> list(Context c){
  ArrayList<TripLog.Trip> rows=new ArrayList<>();for(Map.Entry<String,?> entry:prefs(c).getAll().entrySet())if(entry.getKey().startsWith("trip_")&&entry.getValue() instanceof String){TripLog.Trip t=decode((String)entry.getValue());if(t!=null)rows.add(t);}
  rows.sort((a,b)->Long.compare(b.started,a.started));return rows;
 }
 public static synchronized boolean append(Context c,String id,TripLog.Point p){
  TripLog.Trip t=get(c,id);if(t==null||t.ended!=0||t.points.size()>=TripLog.MAX_POINTS)return false;t.points.add(p);return write(c,t);
 }
 public static synchronized boolean end(Context c,String id){
  TripLog.Trip t=get(c,id);if(t==null)return false;if(t.ended!=0)return true;t.ended=System.currentTimeMillis();return write(c,t);
 }
 public static synchronized boolean delete(Context c,String id){return prefs(c).edit().remove("trip_"+id).commit();}
}
