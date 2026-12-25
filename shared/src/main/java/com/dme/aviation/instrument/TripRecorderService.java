package com.dme.aviation.instrument;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import java.util.Locale;

/** Explicitly started, visible foreground location service; no background restart. */
public final class TripRecorderService extends Service implements LocationListener {
 public static final String STOP="com.dme.aviation.TRIP_STOP";
 public static String runningId="",lastError="";
 private static final String CHANNEL="trip_recorder";
 private static final int NOTIFICATION=520;
 private LocationManager lm;
 private String id="";
 private long lastRecordedElapsed,lastFixElapsed;
 private TripLog.Point lastFix,lastStored;
 private int count=0;
 private boolean closing=false;
 @Override public IBinder onBind(Intent intent){return null;}
 private Notification notification(String status){
  Intent stop=new Intent(this,TripRecorderService.class).setAction(STOP);
  PendingIntent stopIntent=PendingIntent.getService(this,520,stop,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Intent open=getPackageManager().getLaunchIntentForPackage(getPackageName());
  Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("DME trip recording").setContentText(status).setOngoing(true).setOnlyAlertOnce(true).addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,"STOP",stopIntent).build());
  if(open!=null)b.setContentIntent(PendingIntent.getActivity(this,521,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  return b.build();
 }
 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent==null){stopSelf();return START_NOT_STICKY;}
  if(STOP.equals(intent.getAction())){finish(true);return START_NOT_STICKY;}
  if(!id.isEmpty())return START_NOT_STICKY;
  String key=intent.getStringExtra("tripId");TripLog.Trip trip=TripStore.get(this,key);
  if(trip==null||trip.ended!=0){runningId="";stopSelf();return START_NOT_STICKY;}
  id=trip.id;runningId=id;lastError="";count=trip.points.size();
  try{
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel(CHANNEL,"GPS trip recording",NotificationManager.IMPORTANCE_LOW));
   if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification("Waiting for fresh GPS position"),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
   else startForeground(NOTIFICATION,notification("Waiting for fresh GPS position"));
   if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException("Precise location not granted");
   lm=(LocationManager)getSystemService(LOCATION_SERVICE);
   if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER))throw new IllegalStateException("GPS disabled");
   lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,5000,0,this);
  }catch(Exception e){lastError="Recorder stopped: "+e.getMessage();finish(false);}
  return START_NOT_STICKY;
 }
 private void updateNotification(String s){try{getSystemService(NotificationManager.class).notify(NOTIFICATION,notification(s));}catch(Exception ignored){}}
 @Override public void onLocationChanged(Location location){
  if(closing||id.isEmpty())return;
  long now=SystemClock.elapsedRealtime(),fix=location.getElapsedRealtimeNanos()/1000000,age=now-fix;
  double acc=location.hasAccuracy()?location.getAccuracy():Double.NaN;
  if(!TripLog.fresh(age,acc,location.getLatitude(),location.getLongitude()))return;
  if(fix<=lastFixElapsed)return;
  double msl=Double.NaN;if(Build.VERSION.SDK_INT>=34&&location.hasMslAltitude()&&location.hasMslAltitudeAccuracy()&&location.getMslAltitudeAccuracyMeters()>=0&&location.getMslAltitudeAccuracyMeters()<=25)msl=location.getMslAltitudeMeters();
  lastFixElapsed=fix;lastFix=new TripLog.Point(location.getLatitude(),location.getLongitude(),acc,System.currentTimeMillis(),msl);
  if(TripLog.due(lastRecordedElapsed,fix)){
   if(!TripStore.append(this,id,lastFix)){lastError="Recorder stopped: trip storage full or write failed";finish(false);return;}
   count++;lastStored=lastFix;lastRecordedElapsed=fix;updateNotification(count+" points saved • every 5 min");
   if(count>=TripLog.MAX_POINTS){lastError="Recorder stopped: trip reached 3000 recorded points";finish(false);}
  }
 }
 @Override public void onProviderDisabled(String provider){updateNotification("GPS unavailable • recording waits");}
 @Override public void onProviderEnabled(String provider){updateNotification("Waiting for GPS");}
 @Override public void onStatusChanged(String p,int s,Bundle b){}
 private void finish(boolean captureEnd){
  if(closing)return;closing=true;
  if(captureEnd&&!id.isEmpty()&&count<TripLog.MAX_POINTS&&lastFix!=null&&SystemClock.elapsedRealtime()-lastFixElapsed<=5000&&lastStored!=null&&TripLog.distance(lastFix.lat,lastFix.lon,lastStored,0,0)>.005){
   if(!TripStore.append(this,id,lastFix))lastError="Could not save final point";
  }
  if(!id.isEmpty()&&!TripStore.end(this,id))lastError="Could not mark trip stopped; recorded points remain";
  runningId="";if(lm!=null)try{lm.removeUpdates(this);}catch(Exception ignored){}
  stopForeground(true);stopSelf();
 }
 @Override public void onDestroy(){if(!closing)finish(false);super.onDestroy();}
}
