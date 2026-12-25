package com.dme.aviation.instrument;
/** Screen-space geometry for independent mechanical cross pointers. */
public final class CrossNeedleGeometry {
    private CrossNeedleGeometry(){}
    public static float offset(double deflection){
        if(!Double.isFinite(deflection))return Float.NaN;
        return (float)(Math.max(-1,Math.min(1,deflection))*82);
    }
    public static float halfSpan(float offset,float radius){
        return (float)Math.sqrt(Math.max(0,radius*radius-offset*offset));
    }
}
