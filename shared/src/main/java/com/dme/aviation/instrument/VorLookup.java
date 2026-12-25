package com.dme.aviation.instrument;
import java.io.*;
import java.util.*;
/** Offline reference database; no detection of radio signals or service status. */
public final class VorLookup {
 public final String key,ident,name,country,type,frequency;
 public final double lat,lon;
 private VorLookup(String[] v,double la,double lo){
  key=v[0];ident=v[1];name=v[2];country=v[3];lat=la;lon=lo;type=v[6];
  String f="";
  try{double hz=Double.parseDouble(v[7]);if(hz>=108000&&hz<=117950)f=String.format(Locale.US,"%.2f MHz",hz/1000);}catch(NumberFormatException ignored){}
  frequency=f;
 }
 public static List<VorLookup> search(Reader source,String query,boolean exactKey,boolean nearest,double lat,double lon,double accuracy,long age)throws IOException{
  String q=query.toUpperCase(Locale.US).trim();
  List<VorLookup> out=new ArrayList<>();
  if(nearest&&!Double.isFinite(DistanceMath.nm(lat,lon,lat,lon,accuracy,age)))return out;
  if(!nearest&&q.isEmpty())return out;
  try(BufferedReader r=new BufferedReader(source)){String line;while((line=r.readLine())!=null){
   String[] v=line.split("\\t",-1);if(v.length<8)continue;
   v[0]=v[0].replace("\ufeff","");
   if(!v[0].matches("[0-9]+")||!v[1].matches("[A-Z0-9]{1,6}")||!Arrays.asList("VOR","VOR-DME","VORTAC").contains(v[6]))continue;
   if(!nearest&&(exactKey?!v[0].equals(q):!v[1].equalsIgnoreCase(q)&&!v[2].toUpperCase(Locale.US).contains(q)))continue;
   try{double la=Double.parseDouble(v[4]),lo=Double.parseDouble(v[5]);if(DistanceMath.position(la,lo)){out.add(new VorLookup(v,la,lo));if(exactKey)break;}}catch(NumberFormatException ignored){}
  }}
  if(nearest)out.sort(Comparator.comparingDouble(v->DistanceMath.nm(lat,lon,v.lat,v.lon,accuracy,age)));
  else out.sort(Comparator.comparing((VorLookup v)->!v.ident.equalsIgnoreCase(q)).thenComparing(v->v.ident+" "+v.name+" "+v.country));
  return nearest&&out.size()>10?new ArrayList<>(out.subList(0,10)):out;
 }
}
