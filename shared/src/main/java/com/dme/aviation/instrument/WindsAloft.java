package com.dme.aviation.instrument;

import org.json.*;
import java.net.*;
import java.io.*;
import java.util.Locale;
import java.util.Scanner;

/** Optional Open-Meteo forecast profile. Input location is deliberately rounded. */
public final class WindsAloft {
    private static final int[] LEVELS={1000,975,950,925,900,850,800,700,600,500,400,300,250,200,150,100,70,50};
    public static final class Profile {
        public final double latitude,longitude;
        public final long fetchedMs,validMs;
        private final MachMath.Air[] samples;
        Profile(double lat,double lon,long fetched,long valid,MachMath.Air[] s){latitude=lat;longitude=lon;fetchedMs=fetched;validMs=valid;samples=s.clone();}
        public boolean usable(double lat,double lon,long now){
            return now>=fetchedMs&&now-fetchedMs<=30*60000L&&Math.abs(now-validMs)<=75*60000L&&MachMath.distanceKm(lat,lon,latitude,longitude)<=60;
        }
        public MachMath.Air airAt(double heightM){return MachMath.atHeight(samples,heightM);}
    }

    private static double value(JSONObject hourly,String key,int i){
        JSONArray a=hourly.optJSONArray(key);
        return a==null||a.isNull(i)?Double.NaN:a.optDouble(i,Double.NaN);
    }
    public static Profile parse(String body,double lat,double lon,long now) throws JSONException {
        JSONObject root=new JSONObject(body),hour=root.getJSONObject("hourly"),units=root.getJSONObject("hourly_units");
        JSONArray time=hour.getJSONArray("time");int best=-1;long delta=Long.MAX_VALUE,valid=0;
        for(int i=0;i<time.length();i++){
            long sec=time.optLong(i,0);if(sec<1000000000L||sec>4000000000L)continue;
            long ms=sec*1000L,d=Math.abs(now-ms);
            if(d<delta){best=i;delta=d;valid=ms;}
        }
        if(best<0||delta>75*60000L)throw new JSONException("No current forecast hour");
        MachMath.Air[] samples=new MachMath.Air[LEVELS.length];
        int n=0;
        for(int i=0;i<LEVELS.length;i++){
            String level="_"+LEVELS[i]+"hPa";
            if(!"°C".equals(units.optString("temperature"+level))||
               !"m/s".equals(units.optString("wind_speed"+level))||
               !"m".equals(units.optString("geopotential_height"+level)))continue;
            double h=value(hour,"geopotential_height"+level,best),temp=value(hour,"temperature"+level,best),
                    speed=value(hour,"wind_speed"+level,best),dir=value(hour,"wind_direction"+level,best);
            if(speed<0||speed>180||dir<0||dir>360)continue;
            MachMath.Air a=new MachMath.Air(h,temp+273.15,MachMath.eastWind(speed,dir),MachMath.northWind(speed,dir));
            if(a.valid()){samples[i]=a;n++;}
        }
        if(n<2)throw new JSONException("Incomplete weather profile");
        return new Profile(lat,lon,now,valid,samples);
    }
    public static Profile fetch(double latitude,double longitude) throws Exception {
        double lat=Math.round(latitude*10)/10.0,lon=Math.round(longitude*10)/10.0;
        StringBuilder fields=new StringBuilder();
        for(int l:LEVELS)for(String key:new String[]{"temperature","wind_speed","wind_direction","geopotential_height"}){
            if(fields.length()>0)fields.append(',');fields.append(key).append('_').append(l).append("hPa");
        }
        String url=String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&hourly=%s&temperature_unit=celsius&wind_speed_unit=ms&timeformat=unixtime&timezone=GMT&past_hours=1&forecast_hours=3&cell_selection=nearest&elevation=nan",lat,lon,fields);
        HttpURLConnection connection=(HttpURLConnection)new URL(url).openConnection();
        connection.setConnectTimeout(12000);connection.setReadTimeout(12000);
        try{
            if(connection.getResponseCode()!=200)throw new IOException("Weather HTTP "+connection.getResponseCode());
            try(InputStream in=connection.getInputStream();Scanner scanner=new Scanner(in,"UTF-8")){
                scanner.useDelimiter("\\A");String body=scanner.hasNext()?scanner.next():"";
                return parse(body,lat,lon,System.currentTimeMillis());
            }
        }finally{connection.disconnect();}
    }
}
