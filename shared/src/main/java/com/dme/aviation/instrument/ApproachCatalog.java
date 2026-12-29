package com.dme.aviation.instrument;
import java.io.*;
import java.util.*;
/** Runway-reference catalogue for GPS simulation, never a published ILS facility database. */
public final class ApproachCatalog {
 private ApproachCatalog(){}
 public static final class Nearby {
  public final String icao; public final double nm;
  Nearby(String i,double d){icao=i;nm=d;}
 }
 public static List<Nearby> nearest(Reader source,double lat,double lon,double accuracy,long age,int limit)throws IOException{
  Map<String,Double> closest=new HashMap<>();
  if(!Double.isFinite(DistanceMath.nm(lat,lon,lat,lon,accuracy,age))||limit<=0)return Collections.emptyList();
  BufferedReader r=new BufferedReader(source);String line;
  while((line=r.readLine())!=null){
   String[] v=line.split("\\t",-1);
   if(v.length<7)continue;
   String id=v[0].replace("\ufeff","");
   if(!id.matches("[A-Z]{4}")||!v[1].matches("[0-9]{1,2}[LRC]?"))continue;
   try{
    double la=Double.parseDouble(v[2]),lo=Double.parseDouble(v[3]),el=Double.parseDouble(v[4]),hd=Double.parseDouble(v[5]),disp=v[6].isEmpty()?0:Double.parseDouble(v[6]);
    if(!Double.isFinite(el)||el< -1500||el>30000||!Double.isFinite(hd)||hd<0||hd>360||!Double.isFinite(disp)||disp<0||disp>30000)continue;
    double d=DistanceMath.nm(lat,lon,la,lo,accuracy,age);
    if(Double.isFinite(d)&&d<closest.getOrDefault(id,Double.POSITIVE_INFINITY))closest.put(id,d);
   }catch(NumberFormatException ignored){}
  }
  List<Nearby> out=new ArrayList<>();for(Map.Entry<String,Double> e:closest.entrySet())out.add(new Nearby(e.getKey(),e.getValue()));
  out.sort((a,b)->{int cmp=Double.compare(a.nm,b.nm);return cmp!=0?cmp:a.icao.compareTo(b.icao);});
  return new ArrayList<>(out.subList(0,Math.min(limit,out.size())));
 }
 /** LED state: 0 manual/STD, 1 awaiting/stale, 2 fresh METAR applied to selected station. */
 public static int qnhLed(boolean automatic,boolean standard,String selected,String applied,long observed,long now){
  if(!automatic||standard)return 0;
  return selected!=null&&selected.equals(applied)&&MetarLookup.fresh(observed,now)?2:1;
 }
}
