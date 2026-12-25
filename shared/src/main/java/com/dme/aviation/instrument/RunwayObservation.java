package com.dme.aviation.instrument;

import java.io.*;
import java.util.*;

/** Recreational geometric runway observation, NOT ILS or flight guidance.
 * Reads the exact seven-column TSV format used by the earlier DME GPS monitor.
 */
public final class RunwayObservation {
    private static final double EARTH=6371008.8;
    public static final class Runway {
        public final String airport,id;
        public final double lat,lon,elevFt,course,displacedFt;
        Runway(String a,String i,double la,double lo,double el,double c,double d){
            airport=a;id=i;lat=la;lon=lo;elevFt=el;course=c;displacedFt=d;
        }
    }
    public static final class Reading {
        public final double lateral,vertical;
        public final String status;
        public Reading(double x,double y,String s){lateral=x;vertical=y;status=s;}
    }
    private static double parse(String s){try{return Double.parseDouble(s);}catch(Exception e){return Double.NaN;}}
    private static boolean range(double n,double lo,double hi){return Double.isFinite(n)&&n>=lo&&n<=hi;}
    private static double clamp(double n){return Math.max(-1,Math.min(1,n));}
    public static List<Runway> runways(Reader reader,String airport)throws IOException{
        ArrayList<Runway> out=new ArrayList<>();
        HashSet<String> seen=new HashSet<>();
        BufferedReader br=new BufferedReader(reader);String line;
        while((line=br.readLine())!=null){
            String[] v=line.split("\t",-1);
            if(v.length<7||!airport.equals(v[0].replace("\ufeff",""))||!v[1].matches("[0-9]{1,2}[LRC]?"))continue;
            double la=parse(v[2]),lo=parse(v[3]),el=parse(v[4]),c=parse(v[5]),d=v[6].isEmpty()?0:parse(v[6]);
            if(!range(la,-90,90)||!range(lo,-180,180)||!range(el,-1500,30000)||!range(c,0,360)||!range(d,0,30000)||!seen.add(v[1]))continue;
            out.add(new Runway(airport,v[1],la,lo,el,c,d));
        }
        Collections.sort(out,(a,b)->a.id.compareTo(b.id));return out;
    }
    public static Reading unavailable(String s){return new Reading(Double.NaN,Double.NaN,s);}
    public static Reading observe(Runway r,double lat,double lon,double acc,double msl,double mslAccuracy,long ageMs){
        if(r==null)return unavailable("SELECT RWY");
        if(ageMs<0||ageMs>5000||!range(lat,-90,90)||!range(lon,-180,180)||!range(acc,0,50))return unavailable("NO GPS");
        double p1=Math.toRadians(r.lat),p2=Math.toRadians(lat),dl=Math.toRadians(lon-r.lon),dp=p2-p1;
        double h=Math.pow(Math.sin(dp/2),2)+Math.cos(p1)*Math.cos(p2)*Math.pow(Math.sin(dl/2),2);
        double distance=2*EARTH*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));
        double bearing=Math.atan2(Math.sin(dl)*Math.cos(p2),Math.cos(p1)*Math.sin(p2)-Math.sin(p1)*Math.cos(p2)*Math.cos(dl));
        double relative=bearing-Math.toRadians(r.course);
        double along=-distance*Math.cos(relative)-r.displacedFt*.3048,cross=distance*Math.sin(relative);
        // Same observation region/scale as previous GPS monitor; no procedure or terrain data.
        if(along<=500||along>=37040||Math.abs(cross)>=along*.3)return unavailable("OUTSIDE AREA");
        double lateral=clamp(Math.toDegrees(Math.atan2(cross,along))/2.5);
        // MSL only; refuse ellipsoid, pressure altitude and displaced vertical threshold.
        double vertical=Double.NaN;
        if(r.displacedFt==0&&range(mslAccuracy,0,25)&&Double.isFinite(msl)){
            vertical=clamp((Math.toDegrees(Math.atan2(msl-r.elevFt*.3048-15.24,along))-3)/.7);
        }
        return new Reading(lateral,vertical,Double.isFinite(vertical)?"GPS OBS":"NO VERT");
    }
}
