package com.dme.aviation.instrument;

/** Pure instrument geometry and animation math; speed is stored in knots. */
public final class AirspeedMath {
    private AirspeedMath() {}
    public static final double[] SPEEDS = {0,60,80,100,120,140,160,180,200,250,300,350,400};
    public static final double[] ANGLES = {-22,0,29,57,90,119,145,165,187,228,258,282,310};
    public static double factor(int unit) { return unit==1?1.150779448:unit==2?1.852:1; }
    public static String unit(int unit) { return unit==1?"MPH":unit==2?"KM/H":"KNOTS"; }
    public static double angle(double knots) {
        if(knots<=0) return ANGLES[0];
        for(int i=1;i<SPEEDS.length;i++) if(knots<=SPEEDS[i])
            return ANGLES[i-1]+(knots-SPEEDS[i-1])*(ANGLES[i]-ANGLES[i-1])/(SPEEDS[i]-SPEEDS[i-1]);
        return ANGLES[ANGLES.length-1];
    }
    public static double clamp(double v,double lo,double hi){return Math.max(lo,Math.min(hi,v));}
    public static double approach(double shown,double target,double dt,double epsilon) {
        if(!Double.isFinite(target)||!Double.isFinite(shown)||Math.abs(shown-target)<epsilon) return target;
        return shown+(target-shown)*(-Math.expm1(-clamp(dt,0,.1)/.23));
    }
    /** Position on each digit's virtual cylinder. Higher barrels carry only during
      * the final unit of their own rollover, e.g. 279.5 => tens position 7.5. */
    public static double drumPosition(double value,int place){
        value=Math.max(0,value);
        double base=Math.floor(value/place), remainder=value-base*place;
        return base+clamp(remainder-(place-1),0,1);
    }
    public static int digit(long position){ return (int)Math.floorMod(position,10L); }
}
