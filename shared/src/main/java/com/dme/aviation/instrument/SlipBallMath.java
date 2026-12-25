package com.dme.aviation.instrument;

/** Recreational device inclinometer. Raw accelerometer measures apparent gravity,
 * including acceleration, unlike attitude/rotation-vector bank. Not aircraft avionics. */
public final class SlipBallMath {
    private double x,y,z;
    private long time;
    public void clear(){time=0;}
    public boolean update(double ax,double ay,double az,long t){
        if(t<=0||t<=time||!Double.isFinite(ax)||!Double.isFinite(ay)||!Double.isFinite(az))return false;
        double n=Math.hypot(Math.hypot(ax,ay),az);
        // No reliable apparent-down direction in near freefall or extreme sensor readings.
        if(n<1.5||n>40){clear();return true;}
        double blend=time==0||t-time>AttitudeMath.MAX_AGE_NS?1:-Math.expm1(-(t-time)*1e-9/.38);
        x+=blend*(ax-x);y+=blend*(ay-y);z+=blend*(az-z);time=t;
        return true;
    }
    /** Signed level-relative travel: +1 is right-hand end stop. */
    public double reading(long now,double[] mount){
        if(time==0||now<time||now-time>AttitudeMath.MAX_AGE_NS||mount==null||mount.length!=9)return Double.NaN;
        double r=x*mount[0]+y*mount[1]+z*mount[2];
        double u=x*mount[6]+y*mount[7]+z*mount[8];
        if(!Double.isFinite(r)||!Double.isFinite(u)||u<1.5)return Double.NaN;
        return Math.max(-1,Math.min(1,Math.atan2(-r,u)/Math.toRadians(15)));
    }
    public static double demo(double seconds){
        return Double.isFinite(seconds)?.76*Math.sin(seconds*.60+.7):Double.NaN;
    }
}
