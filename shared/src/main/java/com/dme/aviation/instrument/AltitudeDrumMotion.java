package com.dme.aviation.instrument;

import java.util.Arrays;

/** Unwrapped decimal roller positions. The units barrel follows the smoothed
 * altitude directly; the remaining barrels ease through mechanical carry.
 * All positions are in digit steps, not modulo ten, so 9-to-0 rolls naturally. */
public final class AltitudeDrumMotion {
    private static final int[] PLACES={10000,1000,100,10,1};
    private final double[] positions=new double[5];
    private boolean ready=false,negative=false;
    public static boolean supported(double feet){return Double.isFinite(feet)&&feet>=-9999&&feet<100000;}
    public static double target(double feet,int place){
        return AirspeedMath.drumPosition(Math.abs(feet),place);
    }
    public void reset(){ready=false;Arrays.fill(positions,Double.NaN);}
    public double position(int column){return positions[column];}
    /** Returns true while a higher drum needs further frame updates. */
    public boolean update(double feet,double dt){
        if(!supported(feet)){reset();return false;}
        boolean sign=feet<0;
        boolean snap=!ready||negative!=sign||!Double.isFinite(dt)||dt>0.5||dt<0;
        boolean moving=false;
        for(int i=0;i<5;i++){
            double t=target(feet,PLACES[i]);
            if(snap||i==4||Math.abs(t-positions[i])<0.003)positions[i]=t;
            else{
                // Short extra easing avoids skipped carry frames even when the
                // input crosses an entire integer boundary between samples.
                double step=(t-positions[i])*(-Math.expm1(-Math.min(.1,dt)/.075));
                positions[i]+=step;
                if(Math.abs(t-positions[i])<.003)positions[i]=t;
                else moving=true;
            }
        }
        ready=true;negative=sign;return moving;
    }
}
