package com.dme.aviation.instrument;
import java.io.*;
import java.util.*;

/** GPS horizontal distance observation only. Not radio DME or navigation guidance. */
public final class DistanceMath {
 public static final class Ndb {
  public final String key,ident,name,country;
  public final double lat,lon;
  Ndb(String k,String i,String n,String c,double la,double lo){key=k;ident=i;name=n;country=c;lat=la;lon=lo;}
 }
 public static boolean position(double la,double lo){return Double.isFinite(la)&&Double.isFinite(lo)&&Math.abs(la)<=90&&Math.abs(lo)<=180;}
 public static double nm(double lat,double lon,double targetLat,double targetLon,double accuracy,long age){
  if(age<0||age>5000||!Double.isFinite(accuracy)||accuracy<0||accuracy>50||!position(lat,lon)||!position(targetLat,targetLon))return Double.NaN;
  double a=Math.toRadians(targetLat),b=Math.toRadians(lat),d=Math.toRadians(lon-targetLon),p=b-a;
  double h=Math.pow(Math.sin(p/2),2)+Math.cos(a)*Math.cos(b)*Math.pow(Math.sin(d/2),2);
  return 2*6371008.8*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))))/1852;
 }
 public static List<Ndb> search(Reader source,String query,boolean exactKey)throws IOException{
  String q=query.trim().toUpperCase(Locale.US);
  List<Ndb> out=new ArrayList<>();String line;BufferedReader r=new BufferedReader(source);
  if(q.isEmpty())return out;
  while((line=r.readLine())!=null){
   String[] v=line.split("\t",-1);
   if(v.length<6)continue;
   String k=v[0].replace("\ufeff","");if(!k.matches("[0-9]+")||!v[1].matches("[A-Z0-9]{1,6}"))continue;
   if(exactKey?!k.equals(q):!v[1].equalsIgnoreCase(q)&&!v[2].toUpperCase(Locale.US).contains(q))continue;
   try{double la=Double.parseDouble(v[4]),lo=Double.parseDouble(v[5]);if(position(la,lo)){out.add(new Ndb(k,v[1],v[2],v[3],la,lo));if(exactKey)break;}}catch(NumberFormatException ignored){}
  }
  out.sort((a,b)->{int x=Boolean.compare(!a.ident.equalsIgnoreCase(q),!b.ident.equalsIgnoreCase(q));return x!=0?x:(a.ident+" "+a.name+" "+a.country).compareTo(b.ident+" "+b.name+" "+b.country);});
  return out;
 }
 /** DME keeps nautical miles as its internal unit. Convert only on display. */
 public static final int NM=0,MI=1,KM=2;
 public static int distanceUnit(int unit){return unit>=NM&&unit<=KM?unit:NM;}
 public static double converted(double nm,int unit){
  if(!Double.isFinite(nm)||nm<0)return Double.NaN;
  switch(distanceUnit(unit)){case MI:return nm*1852.0/1609.344;case KM:return nm*1.852;default:return nm;}
 }
 public static String unitLabel(int unit){return distanceUnit(unit)==MI?"MI":distanceUnit(unit)==KM?"KM":"NM";}
 public static String unitName(int unit){return distanceUnit(unit)==MI?"STATUTE MILES":distanceUnit(unit)==KM?"KILOMETRES":"NAUTICAL MILES";}
 public static int decimalPlaces(int digits){return digits==2?2:1;}
 public static boolean offScale(double nm,int unit){return offScale(nm,unit,1);}
 public static boolean offScale(double nm,int unit,int digits){double v=converted(nm,unit);return Double.isFinite(v)&&v>=(decimalPlaces(digits)==2?9999.995:9999.95);}
 /** Four integer places when needed for long-distance converted readings. */
 public static String displayValue(double nm,int unit){return displayValue(nm,unit,1);}
 public static String displayValue(double nm,int unit,int digits){
  double v=converted(nm,unit);int places=decimalPlaces(digits);
  if(!Double.isFinite(v)||offScale(nm,unit,places))return places==2?"---.--":"---.-";
  return String.format(Locale.US,places==2?"%06.2f":"%05.1f",v);
 }
 public static String value(double nm){
  if(!Double.isFinite(nm)||nm<0||nm>=999.95)return "---.-";
  return String.format(Locale.US,"%05.1f",nm);
 }
}
