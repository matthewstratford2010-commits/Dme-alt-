package com.dme.aviation.instrument;
import java.util.*;
/** User-saved GPS references. Archive is reversible; no automatic deletion. */
public final class WaypointBook {
 public static final class Fix {
  public final String key,name;
  public final double lat,lon;
  public final long time;
  public final boolean archived;
  public Fix(String k,String n,double la,double lo,long t,boolean a){
   if(k==null||k.isEmpty()||n==null||n.trim().isEmpty()||!DistanceMath.position(la,lo))throw new IllegalArgumentException("Invalid waypoint");
   key=k;name=n;lat=la;lon=lo;time=t;archived=a;
  }
 }
 private final List<Fix> fixes=new ArrayList<>();
 public boolean add(Fix f){if(get(f.key)!=null)return false;fixes.add(f);return true;}
 public Fix get(String key){for(Fix f:fixes)if(f.key.equals(key))return f;return null;}
 public List<Fix> list(boolean archived){List<Fix> out=new ArrayList<>();for(Fix f:fixes)if(f.archived==archived)out.add(f);Collections.reverse(out);return out;}
 public List<Fix> all(){return new ArrayList<>(fixes);}
 public void replaceAll(List<Fix> snapshot){fixes.clear();fixes.addAll(snapshot);}
 public void archiveAll(){for(int i=0;i<fixes.size();i++){Fix f=fixes.get(i);if(!f.archived)fixes.set(i,new Fix(f.key,f.name,f.lat,f.lon,f.time,true));}}
 public boolean restore(String key){for(int i=0;i<fixes.size();i++){Fix f=fixes.get(i);if(f.key.equals(key)){fixes.set(i,new Fix(f.key,f.name,f.lat,f.lon,f.time,false));return true;}}return false;}
}
