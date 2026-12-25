package com.dme.aviation.instrument;
import java.util.*;

/** Historical simulator reference examples. Not verified current airway connectivity.
 * Prague: flightplandatabase.com/plan/143996; Ostrava: abbreviated route from
 * flightplandatabase.com/u/icetigerCZ/plans?page=6; Czech points: Czech AIP,
 * OpenNav; Ostrava ARP: Czech AIP AD 2 LKMT. */
public final class RoutePresets {
 private static RoutePlan.Point pt(String n,double lat,double lon,String airway){return new RoutePlan.Point(n,lat,lon,airway);}
 private static RoutePlan.Point[] prague(){
  return new RoutePlan.Point[]{
   pt("SODRO",50.46472,11.82722,"DCT"),pt("TABAT",50.55861,11.53139,"UL602"),
   pt("BAMKI",50.71806,11.02028,"UL602"),pt("TAMEB",50.80778,10.73000,"UL602"),
   pt("ROBEL",50.89753,10.43367,"UL602"),pt("KEMAD",51.12361,9.67500,"UL602"),
   pt("HMM",51.85687,7.70829,"UL602"),pt("RELBI",52.11833,6.81361,"UL602"),
   pt("RKN",52.13320,6.76388,"UB5"),pt("RENDI",52.06167,5.67750,"UL480"),
   pt("GORLO",51.92407,3.17184,"UL480"),pt("PEVAD",51.91540,2.66691,"UP20")};
 }
 private static RoutePlan.Point[] ostrava(){
  return new RoutePlan.Point[]{
   pt("DOBIL",50+2/60.0+19.28/3600,15+56/60.0+14.61/3600,"DCT"),
   pt("LEMBI",50+33/60.0+2.86/3600,14+52/60.0+52.61/3600,"L624"),
   pt("ODLIV",50+40/60.0+13.39/3600,14+27/60.0+52.41/3600,"DCT"),
   pt("OMELO",50+50/60.0+16.49/3600,14+2.73/3600,"DCT"),
   pt("HMM",51.85687,7.70829,"UL620"),pt("GORLO",51.92407,3.17184,"UZ302"),
   pt("PEVAD",51.91540,2.66691,"UM20")};
 }
 public static final String USER_EXAMPLE="EGSS/22 CLN2E CLN M84 KONAN UL607 FERDI DCT MATUG DCT GUBAX DCT KOMIB L984 LONLI DCT ABERU L984 OKG DCT BNO DCT UPLAV UPLAV2W LKMT/04";
 private static RoutePlan.Point[] returnFixes(){
  return new RoutePlan.Point[]{
   pt("CLN",51.8484,1.14761,"DCT"),pt("KONAN",51.13080,2,"M84"),pt("FERDI",50.91260,3.63697,"UL607"),
   pt("MATUG",50.41670,6.36972,"DCT"),pt("GUBAX",50.29030,7.91120,"DCT"),pt("KOMIB",50.07340,10.24270,"DCT"),
   pt("LONLI",50.07470,11.22640,"L984"),pt("ABERU",50+4/60.0+9.10/3600,12+5/60.0+37.39/3600,"DCT"),
   pt("OKG",50.06510,12.40570,"L984"),pt("BNO",49+9/60.0+.23/3600,16+41/60.0+33.29/3600,"DCT"),
   pt("UPLAV",49+19/60.0+22.27/3600,17+31/60.0+42.23/3600,"DCT")};
 }
 public static void loadReturn(RoutePlan plan){
  plan.clear();plan.origin(airport("EGSS"));plan.destination(airport("LKMT"));plan.addAll(Arrays.asList(returnFixes()));
  plan.departureRunway="22";plan.arrivalRunway="04";plan.sid="CLN2E";plan.star="UPLAV2W";plan.routeText=USER_EXAMPLE;
 }
 public static RoutePlan.Point airport(String code){
  if("LKMT".equals(code))return pt("LKMT",49+41/60.0+46/3600,18+6/60.0+39/3600,"DCT");
  if("LKPR".equals(code))return pt("LKPR",50.104100,14.256700,"DCT");
  if("EGSS".equals(code))return pt("EGSS",51.885100,.234989,"DCT");return null;
 }
 public static void load(RoutePlan plan,boolean fromOstrava){
  plan.clear();plan.origin(airport(fromOstrava?"LKMT":"LKPR"));plan.destination(airport("EGSS"));
  plan.addAll(Arrays.asList(fromOstrava?ostrava():prague()));
 }
 public static RoutePlan.Point fix(String code){
  for(RoutePlan.Point[] group:new RoutePlan.Point[][]{prague(),ostrava(),returnFixes()})for(RoutePlan.Point p:group)if(p.name.equalsIgnoreCase(code))return new RoutePlan.Point(p.name,p.lat,p.lon);
  return null;
 }
}
