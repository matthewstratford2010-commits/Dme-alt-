package com.dme.aviation.instrument;
import java.util.*;

/** Resolves only explicitly named endpoints/fixes. Airway and procedure labels
 * are retained as text; no implied segments or procedure geometry fabricated. */
public final class RouteString {
 public interface Lookup { RoutePlan.Point resolve(String id,boolean airport); }
 public static RoutePlan parse(String input,Lookup lookup){
  String raw=input.trim().toUpperCase(Locale.US);
  String[] t=raw.split("\\s+");if(t.length<2||t.length>120)throw new IllegalArgumentException("Enter ORIGIN [FIX / AIRWAY] DEST");
  String[] a=t[0].split("/",-1),b=t[t.length-1].split("/",-1);
  if(!a[0].matches("[A-Z]{4}")||!b[0].matches("[A-Z]{4}")||a.length>2||b.length>2||a.length==2&&!a[1].matches("[0-9]{2}[LRC]?")||b.length==2&&!b[1].matches("[0-9]{2}[LRC]?"))throw new IllegalArgumentException("Airport ICAO or ICAO/RWY required");
  RoutePlan plan=new RoutePlan();RoutePlan.Point origin=lookup.resolve(a[0],true),dest=lookup.resolve(b[0],true);
  if(origin==null||dest==null)throw new IllegalArgumentException("Airport reference missing: "+(origin==null?a[0]:b[0]));
  plan.origin(origin);plan.destination(dest);String airway="DCT";ArrayList<String> missing=new ArrayList<>();
  String sid="",star="";
  for(int i=1;i<t.length-1;i++){
   String token=t[i];
   if(token.equals("DCT")||token.matches("[A-Z]{1,2}[0-9]{1,4}")){airway=token;continue;}
   if((i==1||i==t.length-2)&&token.matches("[A-Z]{2,6}[0-9][A-Z]")){
    if(i==1)sid=token;else star=token;continue;
   }
   RoutePlan.Point p=lookup.resolve(token,false);
   if(p==null){missing.add(token);continue;}
   if(!plan.add(new RoutePlan.Point(p.name,p.lat,p.lon,airway)))throw new IllegalArgumentException("Maximum 50 via points");
   airway="DCT";
  }
  if(!missing.isEmpty())throw new IllegalArgumentException("Unresolved or ambiguous fixes: "+String.join(" ",missing)+". Add coordinates first.");
  if(!airway.equals("DCT"))throw new IllegalArgumentException("Airway needs an exit fix");
  plan.departureRunway=a.length==2?a[1]:"";plan.arrivalRunway=b.length==2?b[1]:"";plan.sid=sid;plan.star=star;plan.routeText=raw;
  return plan;
 }
}
