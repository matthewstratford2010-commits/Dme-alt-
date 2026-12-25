package com.dme.aviation.instrument;

import java.io.*;
import java.net.*;
import java.time.Instant;
import java.util.*;
import java.util.regex.*;
import java.util.zip.GZIPInputStream;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Select the closest reporting station locally from the official AWC cache.
 * The request contains no GPS coordinates. No stale or missing QNH is applied. */
public final class MetarLookup {
    private MetarLookup(){}
    public static final long MAX_AGE_MS=90*60000L;
    public static final double MAX_KM=250;
    private static final Pattern PRESSURE=Pattern.compile("(?:^|\\s)([QA])(\\d{4})(?=\\s|=|$)");
    public static double qnh(String raw){
        if(raw==null)return Double.NaN;
        String body=raw.trim().split("\\s+RMK(?:\\s|$)",2)[0];
        Matcher m=PRESSURE.matcher(body);
        double result=Double.NaN;
        while(m.find()){
            double v=Double.parseDouble(m.group(2));
            if("Q".equals(m.group(1)))return validQ(v)?v:Double.NaN;
            v=v/100.0*33.8638866667;
            if(validQ(v))result=Math.round(v*10)/10.0;
        }
        return result;
    }
    public static boolean validQ(double q){return Double.isFinite(q)&&q>=850&&q<=1100;}
    public static boolean fresh(long observed,long now){return observed>0&&observed<=now&&now-observed<=MAX_AGE_MS;}
    public static final class Report {
        public final String icao,raw,temp,wind,visibility,cloud;
        public final double lat,lon,qnh,km;
        public final long observed;
        Report(String id,String r,double a,double b,long t,double q,double d,String temp,String wind,String vis,String cloud){
            icao=id;raw=r;lat=a;lon=b;observed=t;qnh=q;km=d;this.temp=temp;this.wind=wind;visibility=vis;this.cloud=cloud;
        }
    }
    private static double number(String s){try{return Double.parseDouble(s);}catch(Exception e){return Double.NaN;}}
    private static String value(Map<String,String> m,String key){String x=m.get(key);return x==null||x.trim().isEmpty()?"--":x.trim();}
    /** Stream XML to avoid building a large DOM on a watch. */
    public static Report parse(InputStream input,double lat,double lon,long now) throws Exception {
        if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)throw new IllegalArgumentException("Invalid GPS");
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(false);
        XMLReader reader=factory.newSAXParser().getXMLReader();
        for(String feature:new String[]{"http://xml.org/sax/features/external-general-entities","http://xml.org/sax/features/external-parameter-entities","http://apache.org/xml/features/nonvalidating/load-external-dtd"}){
            try{reader.setFeature(feature,false);}catch(SAXException ignored){}
        }
        reader.setEntityResolver((publicId,systemId)->{throw new SAXException("External XML entities not allowed");});
        final Report[] best={null};
        reader.setContentHandler(new DefaultHandler(){
            final Map<String,String> fields=new HashMap<>();
            StringBuilder buffer=new StringBuilder();String key=null;boolean inside=false;String clouds="--";
            @Override public void startElement(String uri,String local,String tag,Attributes attrs){
                if("METAR".equals(tag)){inside=true;fields.clear();clouds="--";}
                else if(inside){
                    key=tag;buffer.setLength(0);
                    if("sky_condition".equals(tag)&&"--".equals(clouds)){
                        String cover=attrs.getValue("sky_cover"),base=attrs.getValue("cloud_base_ft_agl");
                        if(cover!=null)clouds=cover+(base==null?"":" "+base);
                    }
                }
            }
            @Override public void characters(char[] ch,int start,int length){
                if(inside&&key!=null&&buffer.length()<8192)buffer.append(ch,start,Math.min(length,8192-buffer.length()));
            }
            @Override public void endElement(String uri,String local,String tag){
                if(!inside)return;
                if("METAR".equals(tag)){
                    inside=false;key=null;
                    try{
                        String id=value(fields,"station_id"),raw=value(fields,"raw_text");
                        double a=number(value(fields,"latitude")),b=number(value(fields,"longitude")),q=qnh(raw);
                        long t=Instant.parse(value(fields,"observation_time")).toEpochMilli();
                        if(!id.matches("[A-Z0-9]{4}")||!Double.isFinite(a)||!Double.isFinite(b)||Math.abs(a)>90||Math.abs(b)>180||!validQ(q)||!fresh(t,now))return;
                        double km=MachMath.distanceKm(lat,lon,a,b);
                        if(km>MAX_KM)return;
                        if(best[0]!=null&&(km>best[0].km+1e-6||(Math.abs(km-best[0].km)<=1e-6&&t<=best[0].observed)))return;
                        String temp=value(fields,"temp_c"),wd=value(fields,"wind_dir_degrees"),ws=value(fields,"wind_speed_kt"),vis=value(fields,"visibility_statute_mi");
                        best[0]=new Report(id,raw,a,b,t,q,km,temp+"°C",wd+"° / "+ws+" kt",vis+" SM",clouds);
                    }catch(Exception ignored){}
                }else if(tag.equals(key)){fields.put(key,buffer.toString().trim());key=null;}
            }
        });
        reader.parse(new InputSource(input));
        return best[0];
    }
    public static Report nearest(double lat,double lon) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL("https://aviationweather.gov/data/cache/metars.cache.xml.gz").openConnection();
        c.setRequestProperty("User-Agent","DME-Aviation/5.2 (personal METAR instrument)");
        c.setConnectTimeout(12000);c.setReadTimeout(15000);
        try{
            if(c.getResponseCode()!=200)throw new IOException("METAR HTTP "+c.getResponseCode());
            try(InputStream net=c.getInputStream();GZIPInputStream xml=new GZIPInputStream(net)){
                return parse(xml,lat,lon,System.currentTimeMillis());
            }
        }finally{c.disconnect();}
    }
}
