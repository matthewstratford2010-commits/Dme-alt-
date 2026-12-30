package com.dme.aviation.instrument;

/** Gravity-referenced device tilt, not an aircraft attitude reference. */
public final class AttitudeMath {
    private double[] up, rawUp, right={1,0,0}, forward={0,1,0}, neutral={0,0,1};
    private long sampleTime;
    public static final long MAX_AGE_NS=1_000_000_000L;
    public static final class Reading {
        public final double pitch, bank;
        public Reading(double pitch,double bank){this.pitch=pitch;this.bank=bank;}
    }
    private static double dot(double[] a,double[] b){return a[0]*b[0]+a[1]*b[1]+a[2]*b[2];}
    private static double[] unit(double[] a){
        double n=Math.sqrt(dot(a,a));
        if(!Double.isFinite(n)||n<1e-6)return null;
        return new double[]{a[0]/n,a[1]/n,a[2]/n};
    }
    private static double[] cross(double[] a,double[] b){
        return new double[]{a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]};
    }
    public void clearSample(){up=null;rawUp=null;sampleTime=0;}
    public void resetMount(){right=new double[]{1,0,0};forward=new double[]{0,1,0};neutral=new double[]{0,0,1};}
    /** Orthogonal mounting basis, persisted separately from transient sensor samples. */
    public double[] mount(){return new double[]{right[0],right[1],right[2],forward[0],forward[1],forward[2],neutral[0],neutral[1],neutral[2]};}
    public boolean restoreMount(double[] m){
        if(m==null||m.length!=9)return false;
        for(double v:m)if(!Double.isFinite(v))return false;
        double[] r={m[0],m[1],m[2]},f={m[3],m[4],m[5]},n={m[6],m[7],m[8]};
        if(Math.abs(dot(r,r)-1)>.001||Math.abs(dot(f,f)-1)>.001||Math.abs(dot(n,n)-1)>.001||Math.abs(dot(r,f))>.001||Math.abs(dot(r,n))>.001||Math.abs(dot(f,n))>.001||dot(cross(r,f),n)<.999)return false;
        right=r;forward=f;neutral=n;return true;
    }
    public static final int RUNDOWN_SECONDS=120;
    public static int rundownDuration(int seconds){return seconds==60?60:120;}
    /** Decorative loss of gyro rigidity: briefly retain pose, drift, then settle toppled. */
    public static Reading rundown(double seconds,Reading prior){return rundown(seconds,prior,RUNDOWN_SECONDS);}
    public static Reading rundown(double seconds,Reading prior,int duration){
        // Scale the original decorative motion across the chosen 60/120 s cycle.
        double t=12*Math.max(0,Math.min(rundownDuration(duration),seconds))/rundownDuration(duration);
        double p=prior==null||!Double.isFinite(prior.pitch)?0:prior.pitch,b=prior==null||!Double.isFinite(prior.bank)?0:prior.bank;
        if(t<=3)return new Reading(p,b);
        double u=(t-3)/9,settle=u*u*(3-2*u),w=Math.sin(Math.PI*u);
        return new Reading(Math.max(-85,Math.min(85,p+(-68-p)*settle+12*w*Math.sin(t*2.7))),wrap(b+wrap(136-b)*settle+30*w*Math.sin(t*2.1)));
    }
    public boolean fresh(long now){return up!=null&&now>=sampleTime&&now-sampleTime<=MAX_AGE_NS;}
    public boolean update(double x,double y,double z,long timestamp){
        if(timestamp<=0||timestamp<=sampleTime)return false;
        double[] next=unit(new double[]{x,y,z});if(next==null)return false;
        rawUp=next.clone();
        if(up!=null&&timestamp-sampleTime<=MAX_AGE_NS){
            double dt=(timestamp-sampleTime)*1e-9;
            double f=-Math.expm1(-dt/.10);
            double[] v=unit(new double[]{up[0]+f*(next[0]-up[0]),up[1]+f*(next[1]-up[1]),up[2]+f*(next[2]-up[2])});
            // Do not get stuck on exactly opposite vectors after a sudden inversion.
            if(v!=null&&dot(up,next)>-.98)next=v;
        }
        up=next;sampleTime=timestamp;return true;
    }
    public boolean level(long now){
        if(!fresh(now))return false;
        // Capture the most recent valid sample, not the lagging display filter.
        // Project device right onto the neutral plane. If the device is held
        // sideways with its right edge vertical, project device forward instead.
        double[] n=rawUp.clone();
        double[] r={1-n[0]*n[0],-n[0]*n[1],-n[0]*n[2]};
        double[] f;
        if(dot(r,r)>=.04){
            r=unit(r);f=unit(cross(n,r));
        }else{
            f=unit(new double[]{-n[1]*n[0],1-n[1]*n[1],-n[1]*n[2]});
            r=f==null?null:unit(cross(f,n));
        }
        if(r==null||f==null)return false;
        right=r;neutral=n;forward=f;up=n.clone();
        return true;
    }
    public Reading reading(long now){
        if(!fresh(now))return null;
        double x=dot(up,right),y=dot(up,forward),z=dot(up,neutral);
        double p=Math.toDegrees(Math.atan2(y,Math.hypot(x,z)));
        // A bank angle is undefined at vertical pitch.
        double b=Math.hypot(x,z)<.017?Double.NaN:Math.toDegrees(Math.atan2(-x,z));
        return new Reading(p,b);
    }
    public static final double STARTUP_SECONDS=30;
    public static final double STARTUP_NEEDLE_TEST_SECONDS=6;
    private static double ease(double v){v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);}
    /** Mechanical flag visibility only. Invalid-status annunciation is immediate and independent. */
    public static double flagDeployment(double seconds,boolean powered,boolean starting,boolean ready,boolean secondary){
        if(!Double.isFinite(seconds))return 1;
        if(!powered){
            double delay=secondary?.65:.20;
            return ease((seconds-delay)/(secondary?1.35:1.10));
        }
        if(!starting||!ready)return 1;
        double begin=secondary?26.4:25.5;
        double end=secondary?27.7:26.8;
        return 1-ease((seconds-begin)/(end-begin));
    }
    /** Frequency in Hz of the visible simulation, NOT the physical gyro rotor RPM. */
    public static double wobbleHz(double seconds,double duration,boolean cage){
        if(!Double.isFinite(seconds)||!Double.isFinite(duration)||duration<=0)return 0;
        double u=Math.max(0,Math.min(1,seconds/duration));
        double low=cage?.65:.16,high=cage?8.5:9.0;
        return low+(high-low)*u*u;
    }
    /** Integrated frequency: continuous phase, without resetting on animation frames. */
    private static double wobblePhase(double seconds,double duration,boolean cage){
        double t=Math.max(0,Math.min(duration,seconds)),u=t/duration;
        double low=wobbleHz(0,duration,cage),high=wobbleHz(duration,duration,cage);
        return 2*Math.PI*duration*(low*u+(high-low)*u*u*u/3);
    }
    /** Decorative spin-up only. The caller must display warning flags throughout. */
    public static Reading spinUp(double seconds,Reading live){
        double t=Math.max(0,Math.min(STARTUP_SECONDS,Double.isFinite(seconds)?seconds:0));
        // Reference-inspired mechanical erection: one large tumble, quick recovery,
        // low-amplitude irregular settling, then a late correction. NOT live attitude.
        double p=live==null||!Double.isFinite(live.pitch)?0:live.pitch,b=live==null||!Double.isFinite(live.bank)?0:live.bank;
        double acquire=ease(t/7.0);
        double initialPitch=82*(1-ease(t/5.6));
        double swing=67*Math.sin(Math.PI*Math.min(1,t/5.8))*(1-ease((t-3.2)/2.6));
        double ringIn=ease((t-3.8)/.8);
        double ringOut=1-ease((t-5.0)/4.0);
        double ring=ringIn*ringOut;
        double wobblePhase=2*Math.PI*(.38*t+.035*t*t);
        double correction=1-ease((t-24.8)/5.2);
        double small=acquire*correction;
        double pitch=p*acquire+initialPitch+7*ring*Math.sin(wobblePhase)+small*(2.2+.65*Math.sin(t*1.3));
        double bank=b*acquire+swing+9*ring*Math.cos(wobblePhase+.7)+small*(-5.5+.7*Math.sin(t*.85)+.3*Math.sin(t*4.8));
        return new Reading(Math.max(-90,Math.min(90,pitch)),wrap(bank));
    }
    public static final double CAGE_SECONDS=3.0;
    private static double wrap(double a){return Math.IEEEremainder(a,360);}
    /** Decorative reset motion. Never reporting live attitude while caging. */
    public static Reading cageMotion(double seconds,Reading prior,Reading live){
        double t=Math.max(0,Math.min(CAGE_SECONDS,seconds)),u=t/CAGE_SECONDS;
        double settle=ease(u),w=ease(u/.09)*(1-ease((u-.25)/.75));
        double phase=wobblePhase(t,CAGE_SECONDS,true);
        double p=live==null||!Double.isFinite(live.pitch)?0:live.pitch,b=live==null||!Double.isFinite(live.bank)?0:live.bank;
        double pp=prior==null||!Double.isFinite(prior.pitch)?p:prior.pitch;
        double pb=prior==null||!Double.isFinite(prior.bank)?b:prior.bank;
        double pitch=Math.max(-90,Math.min(90,pp+(p-pp)*settle+10*Math.sin(phase*1.09)*w));
        double bank=wrap(pb+wrap(b-pb)*settle+18*Math.sin(phase)*w);
        return new Reading(pitch,bank);
    }
    /** Simulated needle movement test: centre, full deflection both ways, centre. */
    public static double needleSweep(double seconds,double duration){
        if(!Double.isFinite(seconds)||!Double.isFinite(duration)||duration<=0||seconds<=0||seconds>=duration)return 0;
        return Math.sin(2*Math.PI*seconds/duration);
    }
    /** Synthetic normalized localizer and glide-slope deviations, never radio data. */
    public static double demoLoc(double seconds){return .91*Math.sin(seconds*.42+1.4);}
    public static double demoGs(double seconds){return .84*Math.sin(seconds*.31-.7);}
    /** Synthetic demo-only mechanical needle motion. The flag is active for the whole invalid interval. */
    public static final class DemoNeedle {
        public final double deflection;
        public final boolean valid;
        DemoNeedle(double deflection,boolean valid){this.deflection=deflection;this.valid=valid;}
    }
    public static DemoNeedle demoNeedle(double t,boolean vertical,boolean flicker){
        if(!Double.isFinite(t)||t<0)return new DemoNeedle(0,false);
        double value=vertical?demoGs(t):demoLoc(t);
        if(!flicker)return new DemoNeedle(value,true);
        // Independent, repeatable brief outages, intentionally distinct from GPS observation.
        double interval=vertical?13.7:8.9,first=vertical?11.2:5.8;
        if(t<first)return new DemoNeedle(value,true);
        double cycle=Math.floor((t-first)/interval),elapsed=(t-first)-cycle*interval;
        double duration=vertical?.62:.48;
        if(elapsed>=duration)return new DemoNeedle(value,true);
        double park=(cycle%2==0?1:-1)*(vertical?-1:1);
        // Rapid departure to the stop, then brief hold and return. Red flag until reacquired.
        double u=elapsed<.10?elapsed/.10:elapsed>duration-.16?(duration-elapsed)/.16:1;
        u=Math.max(0,Math.min(1,u));u=u*u*(3-2*u);
        return new DemoNeedle(value+(park-value)*u,false);
    }
    /** Demo-only decision-height lamp cue. Never derived from measured height or GPS. */
    public static boolean demoDh(double seconds){
        if(!Double.isFinite(seconds)||seconds<0)return false;
        double phase=seconds%24;
        return phase>=8&&phase<16;
    }
    public static Reading demo(double seconds){
        return new Reading(18*Math.sin(seconds*.65),38*Math.sin(seconds*.39));
    }
}
