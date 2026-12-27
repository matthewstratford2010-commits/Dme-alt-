package com.dme.aviation.instrument;

/** True-bearing display orientation for all radar layers. Session-only track hold. */
public final class RadarOrientation {
 public static final int TRACK=0, HEADING=1, NORTH=2;
 public static final String[] MODES={"TRK UP (GPS travel direction)","HDG UP (device compass)","NORTH UP (fixed)"};
 private double lastTrack=Double.NaN,display=Double.NaN;
 private long previous=-1;
 private int lastMode=-1;
 public String label="NORTH / TRK WAIT";
 public static int mode(int n){return Math.max(TRACK,Math.min(NORTH,n));}
 public double heldTrack(){return lastTrack;}
 public void observeTrack(double track,boolean valid){
  if(valid&&Double.isFinite(track))lastTrack=HeadingMath.normalize(track);
 }
 public double update(int mode,long now,double track,boolean trackValid,double compassTrue){
  mode=mode(mode);observeTrack(track,trackValid);
  double target; boolean fallback=false;
  if(mode==NORTH){target=0;label="NORTH UP";}
  else if(mode==HEADING){
   if(Double.isFinite(compassTrue)){target=HeadingMath.normalize(compassTrue);label="HDG TRUE";}
   else{target=0;label="NORTH / HDG WAIT";fallback=true;}
  }else if(Double.isFinite(lastTrack)){
   target=lastTrack;label=trackValid&&Double.isFinite(track)?"TRK TRUE":"TRK HOLD";
  }else{target=0;label="NORTH / TRK WAIT";fallback=true;}
  if(mode!=lastMode||previous<0||now<previous||now-previous>2000||fallback||mode==NORTH||!Double.isFinite(display))display=target;
  else{double dt=(now-previous)/1000.0;display=HeadingMath.smooth(display,target,-Math.expm1(-dt/.35));if(Math.abs(Math.IEEEremainder(target-display,360))<.05)display=target;}
  previous=now;lastMode=mode;return display;
 }
}
