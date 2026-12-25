package com.dme.aviation.instrument;

/** Recreational horizontal-speed estimate; not an air-data computer. */
public final class MachMath {
    private MachMath() {}
    public static final double KT_TO_MS=1852.0/3600.0;
    public static double isaKelvin(double metres) {
        if(!Double.isFinite(metres)||metres < -500||metres>20000)return Double.NaN;
        return 288.15-0.0065*Math.min(metres,11000);
    }
    public static double soundSpeed(double kelvin) {
        return kelvin>=150&&kelvin<=350?Math.sqrt(1.4*287.05287*kelvin):Double.NaN;
    }
    public static double mach(double speedMs,double kelvin) {
        return speedMs>=0&&Double.isFinite(speedMs)?speedMs/soundSpeed(kelvin):Double.NaN;
    }
    // Meteorological directions indicate where wind comes FROM.
    public static double eastWind(double speedMs,double fromDeg){
        return -speedMs*Math.sin(Math.toRadians(fromDeg));
    }
    public static double northWind(double speedMs,double fromDeg){
        return -speedMs*Math.cos(Math.toRadians(fromDeg));
    }
    public static double horizontalAirSpeed(double groundMs,double trackDeg,double windEast,double windNorth){
        if(!Double.isFinite(groundMs)||groundMs<0||!Double.isFinite(trackDeg)||!Double.isFinite(windEast)||!Double.isFinite(windNorth))return Double.NaN;
        double rad=Math.toRadians(trackDeg);
        return Math.hypot(groundMs*Math.sin(rad)-windEast,groundMs*Math.cos(rad)-windNorth);
    }
    public static double distanceKm(double lat1,double lon1,double lat2,double lon2){
        double lat=Math.toRadians(lat2-lat1),lon=Math.toRadians(lon2-lon1);
        double h=Math.pow(Math.sin(lat/2),2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.pow(Math.sin(lon/2),2);
        return 6371*2*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));
    }
    public static final class Air {
        public final double heightM,kelvin,eastMs,northMs;
        public Air(double h,double k,double e,double n){heightM=h;kelvin=k;eastMs=e;northMs=n;}
        public boolean valid(){return Double.isFinite(heightM)&&Double.isFinite(soundSpeed(kelvin))&&Double.isFinite(eastMs)&&Double.isFinite(northMs)&&Math.hypot(eastMs,northMs)<=180;}
    }
    /** Interpolate components, not wind direction angles; refuse extrapolation. */
    public static Air atHeight(Air[] samples,double heightM){
        if(!Double.isFinite(heightM))return null;
        Air lo=null,hi=null;
        for(Air a:samples)if(a!=null&&a.valid()){
            if(a.heightM<=heightM&&(lo==null||a.heightM>lo.heightM))lo=a;
            if(a.heightM>=heightM&&(hi==null||a.heightM<hi.heightM))hi=a;
        }
        if(lo==null||hi==null)return null;
        if(lo==hi||lo.heightM==hi.heightM)return lo;
        if(hi.heightM-lo.heightM>4500)return null;
        double f=(heightM-lo.heightM)/(hi.heightM-lo.heightM);
        return new Air(heightM,lo.kelvin+(hi.kelvin-lo.kelvin)*f,lo.eastMs+(hi.eastMs-lo.eastMs)*f,lo.northMs+(hi.northMs-lo.northMs)*f);
    }
}
