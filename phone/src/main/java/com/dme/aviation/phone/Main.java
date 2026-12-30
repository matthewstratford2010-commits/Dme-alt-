package com.dme.aviation.phone;
import com.dme.aviation.instrument.CduPanel;import com.dme.aviation.instrument.TrafficData;import com.dme.aviation.instrument.TrafficMath;import com.dme.aviation.instrument.RadarViewport;import com.dme.aviation.instrument.RadarOrientation;import com.dme.aviation.instrument.RadarMath;import com.dme.aviation.instrument.RadarData;import com.dme.aviation.instrument.RadarDial;import com.dme.aviation.instrument.HeadingMath;import com.dme.aviation.instrument.CourseTurn;import com.dme.aviation.instrument.SharedTarget;import com.dme.aviation.instrument.TrackObservation;import com.dme.aviation.instrument.HsiDial;import com.dme.aviation.instrument.TripLog;import com.dme.aviation.instrument.TripStore;import com.dme.aviation.instrument.TripRecorderService;import com.dme.aviation.instrument.TripPlotDial;import com.dme.aviation.instrument.GnssQuality;import com.dme.aviation.instrument.RoutePlan;import com.dme.aviation.instrument.RoutePresets;import com.dme.aviation.instrument.RouteString;import com.dme.aviation.instrument.RouteDial;import com.dme.aviation.instrument.WaypointBook;import com.dme.aviation.instrument.VorLookup;import com.dme.aviation.instrument.DistanceMath;import com.dme.aviation.instrument.DistanceDial;import com.dme.aviation.instrument.RunwayObservation;import com.dme.aviation.instrument.AttitudeMath;import com.dme.aviation.instrument.AttitudeDial;
import com.dme.aviation.instrument.AltitudeDrumMotion;import com.dme.aviation.instrument.MetarLookup;
import com.dme.aviation.instrument.MachMath;import com.dme.aviation.instrument.WindsAloft;
import com.dme.aviation.instrument.AirspeedMath;import com.dme.aviation.instrument.AirspeedDial;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.*;import android.hardware.*;import android.location.*;import android.view.*;import android.widget.*;import org.json.*;import java.net.*;import java.util.*;
public class Main extends Activity implements SensorEventListener, LocationListener {
 final AirspeedDial asiDial=new AirspeedDial();
 final AttitudeMath attitude=new AttitudeMath();
 final AttitudeDial attitudeDial=new AttitudeDial();
 Sensor attitudeSensor,slipSensor;
 final com.dme.aviation.instrument.SlipBallMath slipBall=new com.dme.aviation.instrument.SlipBallMath();
 void startSlip(){
  if(!active||slipSensor!=null)return;
  Sensor candidate=sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
  if(candidate!=null&&sm.registerListener(this,candidate,SensorManager.SENSOR_DELAY_GAME))slipSensor=candidate;
 }
 void suspendSlip(){
  if(slipSensor!=null){sm.unregisterListener(this,slipSensor);slipSensor=null;}
  slipBall.clear();
 }
 boolean attitudeNight=false,attitudeDemo=false,attitudeIls=true,ilsFlicker=true;
 long attitudeDemoStart,attitudeStart,cageStart;
 AttitudeMath.Reading cagePrior;
 String attitudeSource="NO SENSOR";
 final float[] attitudeMatrix=new float[9];
 boolean attitudePowered=true;
 int gyroRundownSeconds=120,gyroActiveRundown=120;
 long gyroOffAt=0;
 long dhTestUntil=0;
 AttitudeMath.Reading gyroOffPose,lastAttitudeDisplay;
 void toggleGyroPower(){
  if(attitudePowered){
   dhTestUntil=0;gyroOffPose=lastAttitudeDisplay;gyroOffAt=SystemClock.elapsedRealtime();gyroActiveRundown=gyroRundownSeconds;
   attitudePowered=false;stopAttitude();
  }else{
   attitudePowered=true;gyroOffAt=0;gyroOffPose=null;startAttitude();
  }
  save();face.invalidate();
 }
 void restoreAttitudePrefs(android.content.SharedPreferences prefs){
  attitudePowered=prefs.getBoolean("attitudePowered",true);gyroRundownSeconds=AttitudeMath.rundownDuration(prefs.getInt("gyroRundownSeconds",120));gyroActiveRundown=gyroRundownSeconds;
  double[] mount=attitude.mount();for(int i=0;i<mount.length;i++)mount[i]=Double.longBitsToDouble(prefs.getLong("attMount"+i,Double.doubleToLongBits(mount[i])));
  attitude.restoreMount(mount);
 }
 void startAttitude(){
  if(!active||!attitudePowered||attitudeSensor!=null)return;
  if(attitudeStart<=0)attitudeStart=SystemClock.elapsedRealtime();
  attitude.clearSample();attitudeSource="NO SENSOR";
  for(int type:new int[]{Sensor.TYPE_GAME_ROTATION_VECTOR,Sensor.TYPE_ROTATION_VECTOR,Sensor.TYPE_GRAVITY}){
   Sensor candidate=sm.getDefaultSensor(type);
   if(candidate!=null&&sm.registerListener(this,candidate,SensorManager.SENSOR_DELAY_GAME)){
    attitudeSensor=candidate;attitudeSource=type==Sensor.TYPE_GRAVITY?"GRAVITY":"DEVICE GYRO";break;
   }
  }
 }
 void suspendAttitude(){
  if(attitudeSensor!=null){sm.unregisterListener(this,attitudeSensor);attitudeSensor=null;}
  attitude.clearSample();
 }
 void stopAttitude(){
  dhTestUntil=0;suspendAttitude();attitudeDemo=false;attitudeStart=0;cageStart=0;cagePrior=null;
 }
 final RadarPhonePanel radarPhonePanel=new RadarPhonePanel();
 boolean trafficEnabled=false,trafficBusy=false;
 TrafficData.Frame trafficFrame;
 int trafficToken=0;
 long trafficLastRequest=0,trafficBackoffUntil=0,trafficDay=-1;
 int trafficCount=0;
 String trafficError="";
 void loadTraffic(android.content.SharedPreferences p){trafficEnabled=p.getBoolean("trafficEnabled",false);trafficDay=p.getLong("trafficDay",-1);trafficCount=p.getInt("trafficCount",0);trafficBackoffUntil=p.getLong("trafficBackoffUntil",0);}
 void saveTraffic(){getPreferences(0).edit().putBoolean("trafficEnabled",trafficEnabled).putLong("trafficDay",trafficDay).putInt("trafficCount",trafficCount).putLong("trafficBackoffUntil",trafficBackoffUntil).apply();}
 void toggleTraffic(){
  if(trafficEnabled){trafficEnabled=false;trafficFrame=null;trafficToken++;saveTraffic();face.invalidate();return;}
  new AlertDialog.Builder(this).setTitle("Enable online traffic overlay?").setMessage("Uses your approximate GPS area for an adsb.lol aircraft report query. Refresh at most once per minute; 200 requests/day per app. Delayed or missing reports possible. Not TCAS, no collision avoidance or alerts.").setPositiveButton("ENABLE",(d,w)->{trafficEnabled=true;trafficFrame=null;trafficToken++;saveTraffic();face.invalidate();}).setNegativeButton("Cancel",null).show();
 }
 void trafficDetails(){
  long now=System.currentTimeMillis();if(!radarEnabled||!trafficEnabled||!freshDistanceFix()||trafficFrame==null||!TrafficMath.fresh(now,trafficFrame.stamp)||!trafficError.isEmpty()){notice("No fresh traffic feed");return;}
  ArrayList<TrafficData.Aircraft> list=new ArrayList<>(trafficFrame.aircraft);list.sort((a,b)->Double.compare(DistanceMath.nm(machLat,machLon,a.lat,a.lon,0,0),DistanceMath.nm(machLat,machLon,b.lat,b.lon,0,0)));
  ArrayList<String> rows=new ArrayList<>();int range=RadarViewport.range(radarRangeIndex);for(TrafficData.Aircraft a:list){double d=DistanceMath.nm(machLat,machLon,a.lat,a.lon,0,0);if(rows.size()>=50||!TrafficMath.fresh(now,a.stamp)||!Double.isFinite(d)||d>range)continue;rows.add(String.format(Locale.US,"%s • %s%s • %.1f NM • %ds",a.flight.isEmpty()?"UNKNOWN":a.flight,TrafficMath.altitude(a.baro),TrafficMath.trend(a.rate),d,Math.max(0,(now-a.stamp)/1000)));}
  if(rows.isEmpty())rows.add("No fresh aircraft reports in range (coverage not guaranteed)");
  new AlertDialog.Builder(this).setTitle("ADS-B reports / observation only").setItems(rows.toArray(new String[0]),null).setPositiveButton("Close",null).show();
 }
 void refreshTraffic(long elapsed){
  if(radarStormDemo||!active||page!=10||!radarEnabled||!trafficEnabled||trafficBusy||!freshDistanceFix())return;
  long now=System.currentTimeMillis(),day=now/86400000L;
  if(day!=trafficDay){trafficDay=day;trafficCount=0;saveTraffic();}
  if(now<trafficBackoffUntil||trafficCount>=200||trafficLastRequest>0&&elapsed-trafficLastRequest<60000)return;
  trafficLastRequest=elapsed;trafficBusy=true;trafficCount++;saveTraffic();
  final int token=trafficToken,radius=Math.min(250,RadarViewport.coverage(RadarViewport.range(radarRangeIndex)));final double lat=machLat,lon=machLon;
  new Thread(()->{TrafficData.Frame f=TrafficData.fetch(lat,lon,radius);runOnUiThread(()->{
   trafficBusy=false;if(isFinishing()||isDestroyed())return;if(f.retryMs>0){trafficBackoffUntil=System.currentTimeMillis()+f.retryMs;saveTraffic();}
   if(token==trafficToken&&trafficEnabled){trafficFrame=f;trafficError=f.error;}face.invalidate();
  });},"DME Traffic").start();
 }
 String trafficLabel(long now,boolean fix,int range,int count){
  if(!trafficEnabled)return "TFC OFF";if(!radarEnabled)return "TFC STANDBY";if(!fix)return "TFC NO GPS";
  if(trafficBusy&&trafficFrame==null)return "TFC FETCHING";
  if(now<trafficBackoffUntil)return "TFC API LIMIT";
  if(trafficDay==now/86400000L&&trafficCount>=200&&(trafficFrame==null||!TrafficMath.fresh(now,trafficFrame.stamp)))return "TFC DAILY LIMIT";
  if(trafficFrame==null)return "TFC WAIT";
  if(!trafficError.isEmpty())return trafficError;
  if(!TrafficMath.fresh(now,trafficFrame.stamp))return "TFC STALE";
  double moved=DistanceMath.nm(machLat,machLon,trafficFrame.lat,trafficFrame.lon,0,0);if(!Double.isFinite(moved)||moved>Math.max(1,range*.1))return "TFC POSITION CHANGED";
  return "TFC "+count+" reports • adsb.lol • "+Math.max(0,(now-trafficFrame.stamp)/1000)+"s"+(range>250?" / 250NM MAX":"");
 }
 ArrayList<RadarDial.Contact> trafficContacts(long now,boolean fix,int range){
  ArrayList<RadarDial.Contact> out=new ArrayList<>();if(!radarEnabled||!trafficEnabled||!fix||trafficFrame==null||!trafficError.isEmpty()||!TrafficMath.fresh(now,trafficFrame.stamp))return out;
  double moved=DistanceMath.nm(machLat,machLon,trafficFrame.lat,trafficFrame.lon,0,0);if(!Double.isFinite(moved)||moved>Math.max(1,range*.1))return out;
  for(TrafficData.Aircraft a:trafficFrame.aircraft){if(!TrafficMath.fresh(now,a.stamp))continue;double d=DistanceMath.nm(machLat,machLon,a.lat,a.lon,0,0),b=HeadingMath.bearing(machLat,machLon,a.lat,a.lon,0,0);if(Double.isFinite(d)&&d<=range&&Double.isFinite(b))out.add(new RadarDial.Contact(d,b,TrafficMath.altitude(a.baro),TrafficMath.trend(a.rate)));}
  out.sort((a,b)->Double.compare(a.distance,b.distance));return out;
 }

 boolean radarStormDemo=false;
 RadarData.Frame stormFrame;double stormTilt=Double.NaN,stormAlt=Double.NaN;
 RadarData.Frame stormFrame(int range,double msl){
  if(stormFrame==null||stormFrame.range!=range||stormTilt!=radarTilt||stormAlt!=msl){
   if(stormFrame!=null)stormFrame.wx.recycle();stormFrame=RadarData.stormDemo(range,msl,radarTilt);stormTilt=radarTilt;stormAlt=msl;
  }return stormFrame;
 }
 void adjustRadarTilt(double step){
  if(!radarTerrain&&!radarStormDemo){notice("Live composite has no vertical data. Select terrain or storm demo to change tilt.");return;}
  radarTilt=Math.max(-15,Math.min(15,radarTilt+step));if(radarTerrain)radarBeam=true;saveRadar();face.invalidate();
 }
 RadarData.Frame radarFrame;
 boolean radarEnabled=false,radarTerrain=false,radarBeam=false,radarBusy=false;
 int radarRangeIndex=5,radarToken=0,radarOrientationMode=RadarOrientation.TRACK,radarPan=0;
 RadarData.Frame radarWeatherCache,radarTerrainCache;
 final RadarOrientation radarOrientation=new RadarOrientation();
 double radarTilt=0;
 long radarLastTerrain=0,radarLastWeather=0,radarFrameReceived=0,radarNotBefore=0;
 Thread radarWorker;boolean radarFailed=false;
 String radarStatus="TAP TO ENABLE";
 void loadRadar(android.content.SharedPreferences p){radarOrientationMode=RadarOrientation.mode(p.getInt("radarOrientationMode",RadarOrientation.TRACK));radarEnabled=p.getBoolean("radarEnabled",false);radarTerrain=p.getBoolean("radarTerrain",false);radarBeam=p.getBoolean("radarBeam",false);radarRangeIndex=RadarViewport.index(p.getInt("radarPhoneRange",RadarMath.RANGES[Math.max(0,Math.min(RadarMath.RANGES.length-1,p.getInt("radarRange",2)))]));radarTilt=Math.max(-15,Math.min(15,p.getFloat("radarTilt",0)));}
 void saveRadar(){getPreferences(0).edit().putInt("radarOrientationMode",radarOrientationMode).putBoolean("radarEnabled",radarEnabled).putBoolean("radarTerrain",radarTerrain).putBoolean("radarBeam",radarBeam).putInt("radarPhoneRange",RadarViewport.range(radarRangeIndex)).putFloat("radarTilt",(float)radarTilt).apply();}
 void cancelRadarFetch(){
  radarToken++;if(radarWorker!=null)radarWorker.interrupt();radarWorker=null;radarBusy=false;radarFailed=false;radarNotBefore=SystemClock.elapsedRealtime()+450;
 }
 void clearRadar(){cancelRadarFetch();trafficFrame=null;trafficToken++;radarFrame=null;radarWeatherCache=null;radarTerrainCache=null;radarFrameReceived=0;radarStatus="WAITING";saveRadar();face.invalidate();}
 void setRadarLayer(boolean terrain){
  if(radarTerrain==terrain)return;radarTerrain=terrain;cancelRadarFetch();
  radarFrame=terrain?radarTerrainCache:radarWeatherCache;radarFrameReceived=0;radarStatus="LAYER CHANGED";saveRadar();face.invalidate();
 }
 void setRadarRange(int index){
  index=RadarViewport.step(index,0);if(index==radarRangeIndex)return;
  radarRangeIndex=index;cancelRadarFetch();radarStatus="RANGE CHANGED";saveRadar();face.invalidate();
 }
 void radarTap(int id){
  switch(id){
   case RadarPhonePanel.WX:radarStormDemo=false;setRadarLayer(false);face.invalidate();break;
   case RadarPhonePanel.TERR:radarStormDemo=false;setRadarLayer(true);face.invalidate();break;
   case RadarPhonePanel.ORIENT:chooseRadarOrientation();break;
   case RadarPhonePanel.TFC:toggleTraffic();break;
   case RadarPhonePanel.ZOOM_IN:setRadarRange(RadarViewport.step(radarRangeIndex,-1));break;
   case RadarPhonePanel.ZOOM_OUT:setRadarRange(RadarViewport.step(radarRangeIndex,1));break;
   case RadarPhonePanel.PAN_UP:radarPan=RadarViewport.pan(radarPan,1);face.invalidate();break;
   case RadarPhonePanel.PAN_DOWN:radarPan=RadarViewport.pan(radarPan,-1);face.invalidate();break;
   case RadarPhonePanel.CENTER:radarPan=0;face.invalidate();break;
   case RadarPhonePanel.TILT_UP:adjustRadarTilt(1);break;
   case RadarPhonePanel.TILT_DOWN:adjustRadarTilt(-1);break;
   case RadarPhonePanel.BACK:nextPage(false);break;
   default:radarOptions();
  }
 }
 void radarOptions(){
  String[] rows={radarEnabled?"Standby / stop online radar":"Enable online radar",radarTerrain?"Weather composite":"Terrain elevation", "Range: "+RadarViewport.range(radarRangeIndex)+" NM","Tilt: "+String.format(Locale.US,"%+.1f°",radarTilt),radarBeam?"Terrain beam simulation ON":"Terrain beam simulation OFF","Refresh data",trafficEnabled?"Traffic overlay ON":"Traffic overlay OFF","Aircraft report list","Orientation: "+RadarOrientation.MODES[radarOrientationMode],"Data sources and limitations",radarStormDemo?"Exit simulated storm":"Simulated storm (3D tilt test)","Tilt +1°","Tilt −1°"};
  new AlertDialog.Builder(this).setTitle("DME radar").setItems(rows,(d,i)->{
   if(i==0){if(radarEnabled){radarEnabled=false;clearRadar();}else new AlertDialog.Builder(this).setTitle("Enable online radar?").setMessage("Uses GPS area requests to RainViewer for ground weather radar and Mapzen AWS elevation tiles for terrain elevation. Internet required. Not for flight navigation or terrain avoidance.").setPositiveButton("ENABLE",(x,w)->{radarEnabled=true;clearRadar();}).setNegativeButton("Cancel",null).show();}
   else if(i==1){radarStormDemo=false;setRadarLayer(!radarTerrain);face.invalidate();}
   else if(i==2){String[] labels=new String[RadarViewport.RANGES.length];for(int j=0;j<labels.length;j++)labels[j]=RadarViewport.RANGES[j]+" NM";new AlertDialog.Builder(this).setTitle("Radar range").setSingleChoiceItems(labels,radarRangeIndex,(x,j)->{setRadarRange(j);x.dismiss();}).setNegativeButton("Cancel",null).show();}
   else if(i==3){if(!radarTerrain&&!radarStormDemo){notice("Live composite has no vertical data. Select terrain or storm demo.");return;}asiAdjust("Simulated antenna tilt (degrees)",radarTilt,-15,15,2,v->{radarTilt=v;if(radarTerrain)radarBeam=true;saveRadar();face.invalidate();});}
   else if(i==4){radarBeam=!radarBeam;saveRadar();face.invalidate();}
   else if(i==5){if(!radarEnabled){notice("Enable radar first");return;}clearRadar();notice("Refresh queued; requests are rate limited");}
   else if(i==6)toggleTraffic();
   else if(i==7)trafficDetails();
   else if(i==8)chooseRadarOrientation();
   else if(i==10){radarStormDemo=!radarStormDemo;face.invalidate();}
   else if(i==11)adjustRadarTilt(1);
   else if(i==12)adjustRadarTilt(-1);
   else new AlertDialog.Builder(this).setTitle("Radar sources").setMessage("Weather: RainViewer.com, ground radar composite with approximate green/yellow/red remapping, grey means unknown. No storm-height information; tilt does not change weather returns.\n\nTerrain: Mapzen/AWS Terrarium elevation tiles, includes Copernicus EU-DEM, NOAA ETOPO and other regional sources; see full attribution. Display grid is downsampled and not obstacle data. Colour represents absolute elevation (green below 500 m, olive 500–1000 m, tan 1000–1800 m, brown above 1800 m), not clearance. Optional tilt demonstration needs GPS MSL altitude; no obstacle or shadow model.\n\nTraffic: adsb.lol (ODbL 1.0; internet ADS-B reports). B350 means reported pressure altitude 35,000 ft, arrows indicate vertical trend. No relative clearance or avoidance commands. Reports can be delayed or incomplete.\n\nSweep is animated, not an actual radar transmission. Never use as weather, terrain or collision avoidance.").setPositiveButton("RainViewer",(x,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.rainviewer.com/")));}catch(Exception ignored){}}).setNeutralButton("Terrain credits",(x,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/tilezen/joerd/blob/master/docs/attribution.md")));}catch(Exception ignored){}}).setNegativeButton("Close",null).show();
  }).setNegativeButton("Close",null).show();
 }
 void chooseRadarOrientation(){
  new AlertDialog.Builder(this).setTitle("Radar orientation").setSingleChoiceItems(RadarOrientation.MODES,radarOrientationMode,(d,i)->{
   radarOrientationMode=i;saveRadar();updateHeadingSensor();face.invalidate();d.dismiss();
   if(i==RadarOrientation.HEADING&&headingSensor==null)notice("Device compass unavailable; north-up fallback");
  }).setNegativeButton("Cancel",null).show();
 }
 boolean radarTrackValid(){return freshDistanceFix()&&machSpeedReliable&&gs>=3&&Double.isFinite(machTrack);}
 void refreshRadar(long now){
  if(radarStormDemo||!active||page!=10||!radarEnabled||radarBusy||!freshDistanceFix()||now<radarNotBefore)return;
  int viewRange=RadarViewport.range(radarRangeIndex),r=RadarViewport.coverage(viewRange);boolean terr=radarTerrain;
  double moved=radarFrame==null?Double.POSITIVE_INFINITY:DistanceMath.nm(machLat,machLon,radarFrame.lat,radarFrame.lon,0,0);
  boolean covers=radarFrame!=null&&radarFrame.valid>0&&RadarViewport.covers(viewRange,radarFrame.range,moved);
  boolean needed=!covers||radarFrame.range!=r||moved>RadarViewport.movedLimit(viewRange)||now-radarFrameReceived>300000;
  long last=terr?radarLastTerrain:radarLastWeather;
  long minimum=terr?(radarFailed?15000:!covers||radarFrame.range!=r?1800:60000):(!covers||radarFrame.range!=r?30000:60000);
  if(!needed||last>0&&now-last<minimum)return;
  if(terr)radarLastTerrain=now;else radarLastWeather=now;
  radarBusy=true;radarStatus="FETCHING "+viewRange+" NM";final int token=radarToken;final double lat=machLat,lon=machLon;
  radarWorker=new Thread(()->{
   RadarData.Frame f=terr?RadarData.terrainViewport(lat,lon,r):RadarData.weather(lat,lon,r);
   runOnUiThread(()->{
    if(token!=radarToken||isFinishing()||isDestroyed())return;
    radarWorker=null;radarBusy=false;if(!radarEnabled)return;
    radarFailed=f.valid==0;
    if(f.valid>0||radarFrame==null){radarFrame=f;radarFrameReceived=SystemClock.elapsedRealtime();if(f.valid>0){if(terr)radarTerrainCache=f;else radarWeatherCache=f;}}
    radarStatus=f.valid>0?(f.error.isEmpty()?"":f.error):f.error;face.invalidate();
   });
  },"DME Radar");radarWorker.start();
 }
 void nextPage(boolean forward){
  if(hsiEdit)lockHsi();
  do{page=(page+(forward?1:12))%13;}while(page==2);face.editQ=false;face.resetAsi();
  save();startAttitude();updateHeadingSensor();face.invalidate();
 }
 boolean caging(long now){return cageStart>0&&now>=cageStart&&now-cageStart<AttitudeMath.CAGE_SECONDS*1000;}
 void calibrateAttitude(){
  long now=SystemClock.elapsedRealtime(),nanos=SystemClock.elapsedRealtimeNanos();
  if(!attitudePowered){notice("Switch gyro ON first");return;}
  if(!active||page!=5||attitudeStart<=0||now-attitudeStart<AttitudeMath.STARTUP_SECONDS*1000){notice("Wait for gyro spin-up");return;}
  if(caging(now)){return;}
  AttitudeMath.Reading before=attitudeDemo?AttitudeMath.demo((now-attitudeDemoStart)/1000.0):attitude.reading(nanos);
  if(!attitude.level(nanos)){notice("No fresh tilt data. Hold still and try CAGE again.");return;}
  cagePrior=before;attitudeDemo=false;cageStart=now;save();face.invalidate();
 }
 RunwayObservation.Runway observedRunway;
 String observedAirport="",observedId="";
 boolean runwayObserver=false;
 double observerMsl=Double.NaN,observerMslAcc=Double.NaN;
 int runwayLookupToken=0;
 boolean approachSimActive=false;
 int vsiRange=2000;
 final com.dme.aviation.instrument.VsiDial vsiDial=new com.dme.aviation.instrument.VsiDial();
 void vsiOptions(){
  String[] rows={"±2000 ft/min","±6000 ft/min",attitudeNight?"Day illumination":"Night illumination"};
  new AlertDialog.Builder(this).setTitle("Vertical speed / BARO").setItems(rows,(d,i)->{if(i==2)attitudeNight=!attitudeNight;else vsiRange=i==0?2000:6000;save();face.invalidate();}).setNegativeButton("Close",null).show();
 }
 final com.dme.aviation.instrument.RmiDial rmiDial=new com.dme.aviation.instrument.RmiDial();
 String appliedMetarStation="";
 long appliedMetarTime=0;
 void applyMetarQ(double value,String station,long observed){
  appliedMetarStation=station;appliedMetarTime=observed;changeQ(value);
 }
 int metarLed(){return com.dme.aviation.instrument.ApproachCatalog.qnhLed(auto,std,airport,appliedMetarStation,appliedMetarTime,System.currentTimeMillis());}
 void approachMenu(){
  String selected=observedAirport.isEmpty()?"None":observedAirport+" "+observedId;
  new AlertDialog.Builder(this).setTitle("ILS SIM • approach reference").setItems(
    new String[]{"Enter airport ICAO","Nearest airfields • GPS","Current: "+selected+(approachSimActive?" • ACTIVE":""),approachSimActive?"Deactivate approach":"Activate saved approach"},(d,i)->{
     if(i==0){chooseObservedAirport();return;}
     if(i==1){nearestApproaches();return;}
     if(i==2){if(!observedAirport.isEmpty())loadObservedRunways(observedAirport,true);return;}
     if(approachSimActive){approachSimActive=false;runwayObserver=false;autoHsi();save();face.invalidate();}
     else if(observedRunway!=null){approachSimActive=true;selectDistance(0);}else chooseObservedAirport();
    }).setNegativeButton("Close",null).show();
 }
 void nearestApproaches(){
  if(!freshDistanceFix()){notice("Waiting for fresh GPS position");startGps();return;}
  final double lat=machLat,lon=machLon,accuracy=gpsAccuracy;final long age=SystemClock.elapsedRealtime()-gpsT;
  final int token=++runwayLookupToken;
  new Thread(()->{
   java.util.List<com.dme.aviation.instrument.ApproachCatalog.Nearby> found;
   try(java.io.Reader rd=new java.io.InputStreamReader(getAssets().open("nav-runways.tsv"),"UTF-8")){found=com.dme.aviation.instrument.ApproachCatalog.nearest(rd,lat,lon,accuracy,age,12);}
   catch(Exception e){found=java.util.Collections.emptyList();}
   final java.util.List<com.dme.aviation.instrument.ApproachCatalog.Nearby> rows=found;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed()||token!=runwayLookupToken)return;
    if(rows.isEmpty()){notice("No runway reference data");return;}
    String[] labels=new String[rows.size()];
    for(int i=0;i<rows.size();i++){com.dme.aviation.instrument.ApproachCatalog.Nearby n=rows.get(i);labels[i]=String.format(Locale.US,"%s  •  %.1f NM%s",n.icao,n.nm,i==0?"  NEAREST":"");}
    new AlertDialog.Builder(this).setTitle("Nearest airfields • GPS only").setItems(labels,(d,i)->loadObservedRunways(rows.get(i).icao,true)).setNegativeButton("Close",null).show();
   });
  },"NearestApproaches").start();
 }

 void chooseObservedAirport(){
  EditText input=new EditText(this);input.setSingleLine(true);input.setHint("ICAO");
  input.setText(observedAirport.isEmpty()?airport:observedAirport);
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  new AlertDialog.Builder(this).setTitle("ILS SIM • airport ICAO").setMessage("Simulated runway approach from GPS geometry; not radio ILS or verified procedures. Not for flight navigation.").setView(input)
   .setPositiveButton("RUNWAYS",(d,w)->{
     String key=input.getText().toString().trim().toUpperCase(Locale.US);
     if(!key.matches("[A-Z]{4}")){notice("Enter four-letter ICAO");return;}
     loadObservedRunways(key,true);
   }).setNegativeButton("Cancel",null).show();
 }
 void loadObservedRunways(String key,boolean choose){
  int token=++runwayLookupToken;
  new Thread(()->{
   java.util.List<RunwayObservation.Runway> list;
   try(java.io.Reader rd=new java.io.InputStreamReader(getAssets().open("nav-runways.tsv"),"UTF-8")){list=RunwayObservation.runways(rd,key);}
   catch(Exception e){list=java.util.Collections.emptyList();}
   final java.util.List<RunwayObservation.Runway> rows=list;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed()||token!=runwayLookupToken)return;
    if(!choose){for(RunwayObservation.Runway r:rows)if(r.id.equals(observedId)){observedRunway=r;break;}face.invalidate();return;}
    if(page!=5&&page!=6&&page!=7&&page!=9&&page!=11)return;
    if(rows.isEmpty()){notice("No runway data for "+key+". Check build database.");return;}
    String[] labels=new String[rows.size()];for(int i=0;i<rows.size();i++)labels[i]=key+" RWY "+rows.get(i).id+" • GPS SIM";
    new AlertDialog.Builder(this).setTitle("Select simulated approach").setItems(labels,(d,i)->{
     if(token!=runwayLookupToken||(page!=5&&page!=6&&page!=7&&page!=9&&page!=11))return;
     observedRunway=rows.get(i);observedAirport=key;observedId=observedRunway.id;approachSimActive=true;if(page==7){route.arrivalRunway=observedId;saveRoute();}selectDistance(0);
    }).show();
   });
  },"RunwayLookup").start();
 }
 RunwayObservation.Reading runwayReading(long now){
  if(gpsT<=0)return RunwayObservation.unavailable("NO GPS");
  return RunwayObservation.observe(observedRunway,machLat,machLon,gpsAccuracy,observerMsl,observerMslAcc,now-gpsT);
 }
 final TripPlotDial tripDial=new TripPlotDial();
 String plotTripId="",returnTripId="";
 TripLog.Trip plotTrip;
 TripLog.Return returnNav;
 long plotRefreshed;
 String plotObservedRunning="";
 final HsiDial hsiDial=new HsiDial();
 boolean hsiMag=false,hsiBearing=true;
 Sensor headingSensor;double magHeading=Double.NaN,magDeclination=Double.NaN;long headingNanos=0;
 final float[] headingMatrix=new float[9];
 final SensorEventListener headingListener=new SensorEventListener(){
  public void onAccuracyChanged(Sensor s,int accuracy){if(accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){magHeading=Double.NaN;headingNanos=0;if(face!=null)face.invalidate();}}
  public void onSensorChanged(SensorEvent e){
   if(!active||!needsHeadingSensor()||e.sensor!=headingSensor)return;
   if(e.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){magHeading=Double.NaN;headingNanos=0;}
   else{
    SensorManager.getRotationMatrixFromVector(headingMatrix,e.values);
    double a=HeadingMath.azimuth(headingMatrix[1],headingMatrix[4]);
    double dt=headingNanos==0?1:Math.max(0,(e.timestamp-headingNanos)*1e-9);
    magHeading=HeadingMath.smooth(magHeading,a,1-Math.exp(-dt/.16));headingNanos=e.timestamp;
   }
   if(face!=null)face.postInvalidateOnAnimation();
  }
 };
 boolean needsHeadingSensor(){return page==3||page==11||(page==9&&hsiMag)||(page==10&&radarOrientationMode!=RadarOrientation.TRACK);}
 void updateHeadingSensor(){
  if(!active||!needsHeadingSensor()){stopHeadingSensor();return;}
  if(headingSensor!=null)return;
  for(int type:new int[]{Sensor.TYPE_ROTATION_VECTOR,Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR}){
   Sensor candidate=sm.getDefaultSensor(type);
   if(candidate!=null&&sm.registerListener(headingListener,candidate,SensorManager.SENSOR_DELAY_GAME)){headingSensor=candidate;break;}
  }
 }
 void stopHeadingSensor(){if(headingSensor!=null){sm.unregisterListener(headingListener,headingSensor);headingSensor=null;}magHeading=Double.NaN;headingNanos=0;}
 double currentMagHeading(){long age=SystemClock.elapsedRealtimeNanos()-headingNanos;return headingNanos>0&&age>=0&&age<1500000000L?magHeading:Double.NaN;}
 void chooseHeadingMode(){
  new AlertDialog.Builder(this).setTitle("HSI heading reference").setSingleChoiceItems(new String[]{"True GPS track (moving)","Magnetic device heading"},hsiMag?1:0,(d,i)->{
   hsiMag=i==1;saveHsi();updateHeadingSensor();face.invalidate();d.dismiss();
   if(hsiMag&&headingSensor==null)notice("Magnetic heading sensor unavailable");
  }).setNegativeButton("Cancel",null).show();
 }
 void toggleBearing(){hsiBearing=!hsiBearing;saveHsi();face.invalidate();}

 boolean hsiManual=false,hsiTurning=false,hsiEdit=false,hsiGesture=false,hsiControlDown=false;
 final CourseTurn hsiTurn=new CourseTurn();
 int hsiManualMode=-1;double hsiCourse=0,hsiAngle=0,directCourse=Double.NaN;
 String hsiManualKey="",directKey="";
 SharedTarget dmeTarget(){
  if(distanceMode==0&&observedRunway!=null)return new SharedTarget(0,observedAirport+"/"+observedId,observedAirport+" RWY "+observedId,"RUNWAY REFERENCE","RUNWAY END / HORIZONTAL",observedRunway.lat,observedRunway.lon);
  if(distanceMode==1&&ndbTarget!=null)return new SharedTarget(1,ndbTarget.key,"NDB "+ndbTarget.ident+" "+ndbTarget.country,"NDB REFERENCE",ndbTarget.name,ndbTarget.lat,ndbTarget.lon);
  if(distanceMode==2&&vorTarget!=null)return new SharedTarget(2,vorTarget.key,vorTarget.type+" "+vorTarget.ident+" "+vorTarget.country,"VOR REFERENCE",vorTarget.frequency.isEmpty()?vorTarget.name:vorTarget.frequency,vorTarget.lat,vorTarget.lon);
  if(distanceMode==3||distanceMode==4){int i=distanceMode-3;return new SharedTarget(distanceMode,"HOME"+i,waypointLabels[i],"SAVED WAYPOINT",waypointAdjusted[i]?"SAVED GPS POSITION":waypointDetails[i],waypointLat[i],waypointLon[i]);}
  if(distanceMode==5){WaypointBook.Fix f=waypointBook.get(fixKey);if(f!=null)return new SharedTarget(5,f.key,f.name,f.archived?"ARCHIVED GPS FIX":"SAVED GPS FIX",fixDate(f.time),f.lat,f.lon);}
  if(distanceMode==6){RoutePlan.Point t=route.target();if(t!=null)return new SharedTarget(6,route.activeIndex()+":"+t.name,"FMC "+t.name,"FMC ACTIVE LEG","LEG "+(route.activeIndex()+1)+"/"+route.legs().size(),t.lat,t.lon);}
  if(distanceMode==7&&returnNav!=null&&returnNav.target()!=null){TripLog.Point t=returnNav.target();return new SharedTarget(7,returnTripId+":"+returnNav.index(),"RETURN FIX "+(returnNav.index()+1)+"/"+returnNav.total(),"TRIP RETURN","",t.lat,t.lon);}
  return null;
 }
 boolean manualHsi(){SharedTarget t=dmeTarget();return hsiManual&&t!=null&&t.key.equals(hsiManualKey);}
 boolean hsiTarget(){return dmeTarget()!=null;}
 boolean runwayLinked(){return distanceMode==0&&runwayObserver&&observedRunway!=null&&!manualHsi();}
 void saveHsi(){getPreferences(0).edit().putBoolean("hsiMag",hsiMag).putBoolean("hsiBearing",hsiBearing).putBoolean("hsiManual",hsiManual).putInt("hsiManualMode",hsiManualMode).putString("hsiManualKey",hsiManualKey).putFloat("hsiCourse",(float)hsiCourse).putString("directKey",directKey).putLong("directCourse",Double.doubleToLongBits(directCourse)).apply();}
 void autoHsi(){hsiEdit=false;hsiTurning=false;hsiGesture=false;hsiTurn.reset();hsiManual=false;hsiManualMode=-1;hsiManualKey="";directKey="";directCourse=Double.NaN;saveHsi();if(returnNav!=null)returnNav.resetEvidence();routeProximity.reset();if(face!=null)face.invalidate();}
 void setHsiCourse(double course){SharedTarget t=dmeTarget();if(t==null)return;hsiManual=true;hsiManualMode=distanceMode;hsiManualKey=t.key;runwayObserver=false;attitudeDemo=false;attitudeIls=true;hsiCourse=TrackObservation.normalizeCourse(course);if(returnNav!=null)returnNav.resetEvidence();routeProximity.reset();face.invalidate();}
 void restoreAutoCourse(){autoHsi();runwayObserver=distanceMode==0&&observedRunway!=null;attitudeDemo=false;attitudeIls=true;save();trackReading(SystemClock.elapsedRealtime());face.invalidate();}
 void lockHsi(){hsiEdit=false;hsiTurning=false;hsiGesture=false;hsiTurn.reset();saveHsi();save();if(face!=null)face.invalidate();}
 void toggleHsiEdit(){
  if(hsiEdit){lockHsi();return;}
  if(!hsiTarget()){notice("Select a DME target first");page=6;save();face.invalidate();distanceOptions();return;}
  double initial=manualHsi()?hsiCourse:trackReading(SystemClock.elapsedRealtime()).course;
  setHsiCourse(Double.isFinite(initial)?initial:0);hsiEdit=true;hsiTurning=false;hsiTurn.reset();saveHsi();save();face.invalidate();
  notice("CRS unlocked: rotate around the compass card, tap CRS to lock");
 }
 void chooseCourse(){
  if(hsiEdit)lockHsi();
  if(!hsiTarget()){notice("Select a DME target first");page=6;save();face.invalidate();distanceOptions();return;}
  double initial=manualHsi()?hsiCourse:trackReading(SystemClock.elapsedRealtime()).course;
  EditText field=new EditText(this);field.setSingleLine(true);field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  final double variation=hsiMag&&freshDistanceFix()&&Double.isFinite(magDeclination)?magDeclination:0;
  final boolean magnetic=hsiMag&&freshDistanceFix()&&Double.isFinite(magDeclination);
  field.setText(""+(Double.isFinite(initial)?(int)Math.round(HeadingMath.magnetic(initial,variation))%360:0));field.selectAll();
  new AlertDialog.Builder(this).setTitle(magnetic?"Selected magnetic course":"Selected true course").setMessage("Enter 000–359°. MAN course passes through the selected DME reference; automatic route advance pauses until AUTO is restored.").setView(field)
   .setPositiveButton("SET MAN",(d,w)->{try{int n=Integer.parseInt(field.getText().toString());if(n<0||n>359)throw new IllegalArgumentException();setHsiCourse(HeadingMath.trueAngle(n,variation));saveHsi();save();}catch(Exception e){notice("Enter a course from 000 to 359");}})
   .setNeutralButton("AUTO",(d,w)->restoreAutoCourse()).setNegativeButton("Cancel",null).show();
 }
 TrackObservation.Result directReading(SharedTarget t,long now){
  long age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  if(!t.key.equals(directKey)||!Double.isFinite(directCourse)){
   double course=t.initialCourse(machLat,machLon,gpsAccuracy,age);
   if(!Double.isFinite(course))return TrackObservation.unavailable(freshDistanceFix()?"DIRECT COURSE WAIT":"NO GPS");
   directKey=t.key;directCourse=course;saveHsi();
  }
  return TrackObservation.direct(t.lat,t.lon,directCourse,machLat,machLon,gpsAccuracy,age);
 }
 TrackObservation.Result trackReading(long now){
  long age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  SharedTarget t=dmeTarget();if(t==null)return TrackObservation.unavailable(distanceMode==7?"RETURN / NO TARGET":"SELECT DME TARGET");
  if(manualHsi())return TrackObservation.selected(t.lat,t.lon,hsiCourse,machLat,machLon,gpsAccuracy,age);
  if(runwayLinked())return TrackObservation.runway(observedRunway,runwayReading(now),machLat,machLon,gpsAccuracy,age);
  if(distanceMode==7){
   TripLog.Point a=returnNav.previous(),b=returnNav.target();
   if(a==null)return directReading(t,now);
   return TrackObservation.observe(a.lat,a.lon,a.msl,b.lat,b.lon,b.msl,machLat,machLon,gpsAccuracy,age,observerMsl,observerMslAcc);
  }
  if(distanceMode==6){
   RoutePlan.Point b=route.target();int i=route.activeIndex();RoutePlan.Point a=i==0?route.origin():i>0?route.legs().get(i-1):null;
   if(a==null)return directReading(t,now);
   return TrackObservation.observe(a.lat,a.lon,Double.NaN,b.lat,b.lon,Double.NaN,machLat,machLon,gpsAccuracy,age,observerMsl,observerMslAcc);
  }
  return directReading(t,now);
 }
 void trackOptions(){
  SharedTarget t=dmeTarget();
  new AlertDialog.Builder(this).setTitle("HSI / DME shared target").setItems(new String[]{"Current: "+(t==null?"NO TARGET":t.label),"Choose DME target","FMC active leg","Trip return leg","ILS SIM / runway selection","Set manual course","Restore AUTO / direct course","Heading reference: "+(hsiMag?"MAG":"TRUE GPS"),"Bearing pointer: "+(hsiBearing?"ON":"OFF")},(d,i)->{
   if(i==0){if(t==null){page=6;save();face.invalidate();distanceOptions();}return;}
   if(i==1){page=6;save();face.invalidate();distanceOptions();return;}
   if(i==2){if(route.target()==null){notice("Execute the FMC route first");return;}selectDistance(6);return;}
   if(i==3){if(returnNav==null||returnNav.target()==null){notice("Start a saved trip return first");return;}selectDistance(7);return;}
   if(i==4){page=5;save();face.invalidate();approachMenu();return;}
   if(i==5){chooseCourse();return;}if(i==6)restoreAutoCourse();if(i==7)chooseHeadingMode();if(i==8)toggleBearing();
  }).setNegativeButton("Close",null).show();
 }
 void restoreTripPrefs(android.content.SharedPreferences prefs){
  hsiMag=prefs.getBoolean("hsiMag",false);hsiBearing=prefs.getBoolean("hsiBearing",true);
  hsiManualKey=prefs.getString("hsiManualKey","");hsiManual=prefs.getBoolean("hsiManual",false)&&!hsiManualKey.isEmpty();hsiManualMode=prefs.getInt("hsiManualMode",-1);hsiCourse=TrackObservation.normalizeCourse(prefs.getFloat("hsiCourse",0));directKey=prefs.getString("directKey","");directCourse=Double.longBitsToDouble(prefs.getLong("directCourse",Double.doubleToLongBits(Double.NaN)));
  plotTripId=prefs.getString("plotTripId","");returnTripId=prefs.getString("returnTripId","");
  TripLog.Trip t=TripStore.get(this,returnTripId);int index=prefs.getInt("returnIndex",-2);
  if(t!=null&&index>=-1&&index<t.points.size()&&!t.points.isEmpty())returnNav=new TripLog.Return(t.points,index);
 }
 void saveTripPrefs(){
  getPreferences(0).edit().putString("plotTripId",plotTripId).putString("returnTripId",returnTripId).putInt("returnIndex",returnNav==null?-2:returnNav.index()).putInt("distanceMode",distanceMode).apply();
 }
 boolean tripRecording(){return !TripRecorderService.runningId.isEmpty();}
 TripLog.Trip refreshPlot(long now){
  String running=TripRecorderService.runningId;
  if(!running.isEmpty()&&!running.equals(plotObservedRunning)){plotTripId=running;plotRefreshed=0;}
  if(!running.equals(plotObservedRunning))plotRefreshed=0;
  plotObservedRunning=running;
  if(plotRefreshed==0||now-plotRefreshed>=5000){plotTrip=TripStore.get(this,plotTripId);plotRefreshed=now;}
  return plotTrip;
 }
 void startTrip(){
  if(tripRecording()){notice("A trip is already recording");return;}
  if(returnNav!=null&&returnNav.target()!=null){notice("Cancel or finish the active return first");return;}
  if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0){
   requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},1);notice("Allow precise GPS, then tap REC again");return;
  }
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0&&!getPreferences(0).getBoolean("tripNotificationAsked",false)){
   getPreferences(0).edit().putBoolean("tripNotificationAsked",true).apply();
   requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},520);notice("Allow recording notification, then tap REC again");return;
  }
  if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){notice("Turn on GPS location first");return;}
  EditText e=new EditText(this);e.setSingleLine(true);e.setText("Trip "+new java.text.SimpleDateFormat("dd MMM HH:mm",Locale.US).format(new java.util.Date()));e.selectAll();
  e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(48)});
  new AlertDialog.Builder(this).setTitle("Start GPS trip recording").setMessage("Save a fresh GPS fix now and every 5 minutes while recording, including when the screen is off. Location data stays on this device. Stop explicitly when finished.").setView(e).setPositiveButton("RECORD",(dialog,w)->{
   if(!active||tripRecording())return;
   String name=e.getText().toString().trim();if(name.isEmpty())name="GPS trip";
   TripLog.Trip t=TripStore.create(this,name);
   if(t==null){notice("Could not create trip archive");return;}
   plotTripId=t.id;plotTrip=t;plotRefreshed=0;
   try{Intent intent=new Intent(this,TripRecorderService.class);intent.putExtra("tripId",t.id);TripRecorderService.runningId=t.id;startForegroundService(intent);saveTripPrefs();notice("Starting GPS trip recorder");}
   catch(Exception ex){TripRecorderService.runningId="";TripStore.end(this,t.id);notice("Recorder could not start: "+ex.getMessage());}
   face.invalidate();
  }).setNegativeButton("Cancel",null).show();
 }
 void stopTrip(){
  if(!tripRecording())return;
  Intent intent=new Intent(this,TripRecorderService.class).setAction(TripRecorderService.STOP);
  try{startService(intent);}catch(Exception ex){notice("Use the recorder notification STOP button");}
  plotRefreshed=0;face.invalidate();
 }
 void chooseTrip(){
  ArrayList<TripLog.Trip> rows=TripStore.list(this);if(rows.isEmpty()){notice("No saved trips. Tap REC first.");return;}
  if(tripRecording()){notice("Stop recording before browsing other trips");return;}
  String[] labels=new String[rows.size()];for(int i=0;i<rows.size();i++){TripLog.Trip t=rows.get(i);labels[i]=t.name+" • "+t.points.size()+" fixes"+(t.ended==0?" • interrupted":"");}
  new AlertDialog.Builder(this).setTitle("Saved trips on this device").setItems(labels,(d,i)->{
   TripLog.Trip t=rows.get(i);if(returnNav!=null&&returnNav.target()!=null&&!returnTripId.equals(t.id)){notice("Cancel the active return in plot details first");return;}
   plotTripId=t.id;plotTrip=t;plotRefreshed=0;saveTripPrefs();face.invalidate();
  }).setNegativeButton("Close",null).show();
 }
 void beginReturn(){
  if(tripRecording()){notice("Stop and save the recorded trip first");return;}
  TripLog.Trip t=refreshPlot(SystemClock.elapsedRealtime());if(t==null||t.points.size()<2){notice("Choose a saved trip with at least two GPS points");return;}
  if(returnNav!=null&&returnNav.target()!=null){distanceMode=7;runwayObserver=false;attitudeDemo=false;attitudeIls=true;page=6;saveTripPrefs();save();face.invalidate();return;}
  new AlertDialog.Builder(this).setTitle("Return via recorded GPS points").setMessage("Reverse "+t.points.size()+" recorded points. Advance after two fresh fixes within 0.5 statute miles, allowing for GPS accuracy. This is a breadcrumb observation, not road or flight guidance.").setPositiveButton("RETURN",(d,w)->{
   autoHsi();returnTripId=t.id;returnNav=new TripLog.Return(t.points,t.points.size()-1);
   plotTripId=t.id;distanceMode=7;runwayObserver=false;attitudeDemo=false;attitudeIls=true;page=6;saveTripPrefs();save();face.invalidate();
  }).setNegativeButton("Cancel",null).show();
 }
 void returnNext(){
  if(returnNav==null||returnNav.target()==null)return;
  autoHsi();returnNav.next();saveTripPrefs();face.invalidate();if(returnNav.target()==null)notice("Return waypoint list complete");
 }
 void cancelReturn(){
  autoHsi();returnNav=null;returnTripId="";if(distanceMode==7){distanceMode=0;runwayObserver=observedRunway!=null;}saveTripPrefs();save();face.invalidate();
 }
 String tripEta(double nm,long now){
  if(gpsT<=0||now<gpsT||now-gpsT>5000||!machSpeedReliable)return "--:--";
  return TripLog.eta(nm,gs);
 }
 void tripDetails(){
  TripLog.Trip t=refreshPlot(SystemClock.elapsedRealtime());
  String label=t==null?"No trip selected":t.name+"\n"+t.points.size()+" recorded points\n"+String.format(Locale.US,"Recorded path %.1f NM",TripLog.length(t.points))+(t.ended==0&&!tripRecording()?"\nRecording interrupted; saved points retained.":"");
  if(!TripRecorderService.lastError.isEmpty())label+="\n"+TripRecorderService.lastError;
  if(returnNav!=null&&returnNav.target()!=null){
   double nm=returnNav.remaining(machLat,machLon,gpsAccuracy,gpsT<=0?Long.MAX_VALUE:SystemClock.elapsedRealtime()-gpsT);
   label+="\nEstimated remaining time "+tripEta(nm,SystemClock.elapsedRealtime())+" (HH:MM)";
  }
  new AlertDialog.Builder(this).setTitle("Trip plot details").setMessage(label).setPositiveButton("CLOSE",null)
  .setNeutralButton("RETURN OPTIONS",(d,w)->returnOptions()).show();
 }
 void returnOptions(){
  new AlertDialog.Builder(this).setTitle("Return breadcrumb options").setItems(new String[]{"Show return DME","Skip to next point","Cancel return"},(d,i)->{
   if(i==0){if(returnNav==null){beginReturn();return;}distanceMode=7;runwayObserver=false;attitudeDemo=false;attitudeIls=true;page=6;saveTripPrefs();save();face.invalidate();}
   else if(i==1){if(returnNav==null||returnNav.target()==null){notice("No active return");return;}new AlertDialog.Builder(this).setTitle("Skip current recorded point?").setPositiveButton("SKIP",(x,w)->returnNext()).setNegativeButton("Cancel",null).show();}
   else if(returnNav!=null)new AlertDialog.Builder(this).setTitle("Cancel return? Saved trip is retained.").setPositiveButton("CANCEL RETURN",(x,w)->cancelReturn()).setNegativeButton("Keep return",null).show();
  }).setNegativeButton("Close",null).show();
 }
 final DistanceDial distanceDial=new DistanceDial();
 final GnssQuality gnssQuality=new GnssQuality();
 boolean gnssRegistered=false;
 final GnssStatus.Callback gnssCallback=new GnssStatus.Callback(){
  @Override public void onSatelliteStatusChanged(GnssStatus status){
   if(!active||!gnssRegistered)return;
   int count=status.getSatelliteCount();float[] cn=new float[count];boolean[] used=new boolean[count];
   for(int i=0;i<count;i++){cn[i]=status.getCn0DbHz(i);used[i]=status.usedInFix(i);}
   gnssQuality.update(SystemClock.elapsedRealtime(),cn,used);
   if(page==6)face.invalidate();
  }
  @Override public void onStopped(){gnssQuality.clear();if(active&&page==6)face.invalidate();}
 };
 void startGnss(){
  if(!active||gnssRegistered||checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0)return;
  try{gnssRegistered=lm.registerGnssStatusCallback(gnssCallback,h);}catch(Exception ignored){gnssRegistered=false;}
 }
 void stopGnss(){
  if(gnssRegistered){try{lm.unregisterGnssStatusCallback(gnssCallback);}catch(Exception ignored){}}
  gnssRegistered=false;gnssQuality.clear();
 }
 GnssQuality.Reading satelliteStatus(long now){
  boolean p=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0,enabled=false;
  try{enabled=lm.isProviderEnabled(LocationManager.GPS_PROVIDER);}catch(Exception ignored){}
  return gnssQuality.reading(now,p,enabled,gpsT,gpsAccuracy,DistanceMath.position(machLat,machLon));
 }
 void satelliteDetails(){
  GnssQuality.Reading q=satelliteStatus(SystemClock.elapsedRealtime());
  String counts=q.reported<0?"Satellite telemetry unavailable":q.used+" used in position fix / "+q.reported+" reported";
  String strength=Double.isFinite(q.cn0)?String.format(Locale.US,"Mean C/N0 %.1f dB-Hz (%s)",q.cn0,q.fromUsed?"used satellites":"reported satellites"):"Signal strength unavailable";
  new AlertDialog.Builder(this).setTitle("GNSS satellite status").setMessage(q.status+"\n"+counts+"\n"+strength+"\nBars represent signal level only, not navigation integrity.").setPositiveButton("OK",null).show();
 }
 int distanceMode=0;
 int dmeUnit=DistanceMath.NM,dmeDecimals=1;
 void toggleDmeDecimals(){dmeDecimals=dmeDecimals==2?1:2;save();face.invalidate();}
 void setDmeUnit(int chosen){dmeUnit=DistanceMath.distanceUnit(chosen);save();face.invalidate();}
 void chooseDmeUnit(){
  new AlertDialog.Builder(this).setTitle("DME distance units").setSingleChoiceItems(new String[]{"Nautical miles (NM)","Statute miles (MI)","Kilometres (KM)"},dmeUnit,(d,i)->{setDmeUnit(i);d.dismiss();}).setNegativeButton("Cancel",null).show();
 }
 String vorKey="";
 VorLookup vorTarget;
 int vorToken;
 final double[] waypointLat={51.428008,49.868928611111},waypointLon={-0.739025,17.874533333333};
 final boolean[] waypointAdjusted={false,false};
 final String[] waypointLabels={"HOME UK","CZ HOME"};
 final String[] waypointDetails={"RG42 2FE / POSTCODE","KOLONIE 417"};
 void selectDistance(int mode){distanceMode=mode;autoHsi();runwayObserver=mode==0&&observedRunway!=null;attitudeDemo=false;attitudeIls=true;save();trackReading(SystemClock.elapsedRealtime());face.invalidate();}
 boolean freshDistanceFix(){return Double.isFinite(distanceTo(machLat,machLon,SystemClock.elapsedRealtime()));}
 void editWaypoint(int i){
  new AlertDialog.Builder(this).setTitle(waypointLabels[i]).setMessage("Replace the saved waypoint with your present GPS position? Only do this while at that location. A fresh GPS fix is required.")
   .setPositiveButton("SAVE GPS",(d,w)->{
    if(!freshDistanceFix()){notice("Wait for a fresh accurate GPS fix");return;}
    waypointLat[i]=machLat;waypointLon[i]=machLon;waypointAdjusted[i]=true;selectDistance(i+3);
   }).setNegativeButton("Cancel",null).show();
 }
 final RoutePlan route=new RoutePlan();
 final RouteDial routeDial=new RouteDial();
 String routeScratch="";
 final CduPanel cduPanel=new CduPanel();
 String cduPage="INIT",cduFlight="";
 int cduLegPage=0,cduBrightness=1;
 double cduAltitude=Double.NaN;
 boolean cduResolving=false;
 String cduName(RoutePlan.Point p){return p==null?"----":p.name;}
 String cduN(double x){return Double.isFinite(x)?String.format(Locale.US,"%.0f",x):"---";}
 String cduTime(double distance,double speed){double m=CduPanel.etaMinutes(distance,speed);if(!Double.isFinite(m)||m>5999)return "--:--";long n=Math.round(m);return String.format(Locale.US,"%02d:%02d",n/60,n%60);}
 CduPanel.Screen cduScreen(){
  long now=SystemClock.elapsedRealtime(),age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  RoutePlan.Point t=route.target();double nm=t==null?Double.NaN:distanceTo(t.lat,t.lon,now),remaining=route.totalRemaining(machLat,machLon,gpsAccuracy,age),speed=speedValid()?gs:Double.NaN;
  String active=route.target()!=null?"ACT":route.ready()?"READY":"EDIT";
  CduPanel.Screen s=new CduPanel.Screen(active+" / "+cduPage);s.status=cduResolving?"LOOKING UP IDENTIFIER":route.ready()&&route.target()==null?"ROUTE READY - PRESS EXEC":"GPS OBSERVATION ONLY";
  switch(cduPage){
   case "INIT":
    s.row(0,"< ORIGIN / "+cduName(route.origin()),"ORIGIN","DEST / "+cduName(route.destination())+" >","DEST");
    s.row(1,"< ROUTE SETUP","RTE","PRESET ROUTES >","PRESETS");
    s.row(2,"< GPS STATUS","GPS","ROUTE IMPORT >","IMPORT");
    s.row(3,"< FLT "+(cduFlight.isEmpty()?"----":cduFlight),"FLIGHT","REF ALT >","ALT");
    s.row(4,"< METAR / QNH","ARRIVAL","LEGS >","LEGS");
    s.row(5,"< MENU","MENU","PROGRESS >","PROG");break;
   case "RTE":
    s.row(0,"< ORG "+cduName(route.origin()),"ORIGIN","DST "+cduName(route.destination())+" >","DEST");
    s.row(1,"< ADD FIX","ADD","PASTE ROUTE >","IMPORT");
    s.row(2,"< PRESET ROUTE","PRESETS","VIA "+route.via().size()+"","");
    s.row(3,"< VIEW LEGS","LEGS","DEP / ARR >","DEP ARR");
    s.row(4,"< ROUTE OPTIONS","OPTIONS","CLEAR ROUTE >","CLEAR");
    s.row(5,"< INIT","INIT","PROGRESS >","PROG");break;
   case "LEGS":
    List<RoutePlan.Point> ls=route.legs();cduLegPage=CduPanel.pageIndex(cduLegPage,ls.size());
    s.title=active+" LEGS "+(cduLegPage+1)+"/"+CduPanel.pageCount(ls.size());
    for(int i=0;i<5;i++){int j=cduLegPage*5+i;if(j<ls.size()){RoutePlan.Point pt=ls.get(j);s.row(i,(j==route.activeIndex()?"▶ ":"< ")+pt.name,"LEG"+j,pt.airway+(j<route.via().size()?" / DEL >":""),j<route.via().size()?"REMOVE"+j:"");}}
    s.row(5,"< ADD FIX","ADD","NEXT TARGET >","ADVANCE");if(!routeScratch.trim().isEmpty())s.status="SELECT LEG TO INSERT FIX";break;
   case "DEP ARR":
    s.row(0,"DEPART "+cduName(route.origin()),"","ARRIVE "+cduName(route.destination()),"");
    s.row(1,"< RWY "+(route.departureRunway.isEmpty()?"----":route.departureRunway),"DEP_RWY","ARR RWY >","ARRIVAL");
    s.row(2,"< SID "+(route.sid.isEmpty()?"----":route.sid),"SID","STAR "+(route.star.isEmpty()?"----":route.star)+" >","STAR");
    s.row(3,"< DEP METAR","DEP_WX","ARR METAR >","ARR_WX");s.row(4,"< ARRIVAL OPTIONS","ARRIVAL","RTE >","RTE");
    s.status="PROCEDURE LABELS / NOT VALIDATED";break;
   case "PROG":
    s.row(0,"TO "+cduName(t),"",cduN(nm)+" NM","");
    s.row(1,"DEST "+cduName(route.destination()),"",cduN(remaining)+" NM","");
    s.row(2,"GPS GS "+cduN(speed),"","LEG ETE "+cduTime(nm,speed),"");
    s.row(3,"TRUE "+cduN(RoutePlan.bearing(machLat,machLon,t,gpsAccuracy,age))+" DEG","","DEST ETE "+cduTime(remaining,speed),"");
    s.row(4,"< GPS STATUS","GPS","NEXT LEG >","ADVANCE");
    s.row(5,"< LEGS","LEGS","RTE >","RTE");s.status="ETE AT CURRENT GROUND SPEED";break;
   case "FIX":
    s.row(0,"< FIND / ADD FIX","ADD","GPS FIX >","MARK");
    s.row(1,"< SAVED FIXES","SAVED","ARCHIVE >","ARCHIVE");
    s.row(2,"< HOME UK","HOME","CZ HOME >","CZ");
    s.row(3,"< CURRENT GPS","GPSADD","IMPORT POINTS >","POINTS");
    s.row(5,"< LEGS","LEGS","RTE >","RTE");break;
   case "CLB":case "CRZ":case "DES":
    double a=age>=0&&age<=5000&&Double.isFinite(machHeight)?machHeight*3.280839895:Double.NaN;
    s.row(0,"GPS ALT "+cduN(a),"","GS "+cduN(speed)+" KT","");
    s.row(1,"< REF ALT "+cduN(cduAltitude),"ALT","DELTA "+cduN(Double.isFinite(a)?cduAltitude-a:Double.NaN)+" FT","");
    s.row(2,"GPS ETE "+cduTime(remaining,speed),"","ROUTE "+cduN(remaining)+" NM","");
    s.row(3,"< CLB","CLB","CRZ >","CRZ");s.row(4,"< DES","DES","PROG >","PROG");
    s.status="REFERENCE ONLY / NO VNAV OR THRUST";break;
   default:
    s.row(0,"< INIT","INIT","RTE >","RTE");s.row(1,"< LEGS","LEGS","DEP ARR >","DEP ARR");s.row(2,"< FIX","FIX","PROG >","PROG");
    s.row(3,"< CLB","CLB","CRZ >","CRZ");s.row(4,"< DES","DES","ROUTE OPTIONS >","OPTIONS");
    s.row(5,"< GPS STATUS","GPS",routeAutoNext?"AUTO NEXT ON":"AUTO NEXT OFF","HOLD");break;
  }return s;
 }
 void cduPage(String key){cduPage=key;if(key.equals("LEGS"))cduLegPage=route.activeIndex()<0?0:route.activeIndex()/5;face.invalidate();}
 void cduPoint(boolean airport,PointAction result){
  String input=routeScratch.trim().toUpperCase(Locale.US);
  if(input.isEmpty()){routeLookup(airport,result);return;}
  if(!input.matches(airport?"[A-Z]{4}":"[A-Z0-9]{2,8}")){notice("Enter one "+(airport?"ICAO airport":"fix identifier")+" in scratchpad");return;}
  if(cduResolving)return;cduResolving=true;face.invalidate();ArrayList<RoutePlan.Point> custom=new ArrayList<>(routeFixCatalog);
  new Thread(()->{RoutePlan.Point p=resolveRoutePoint(input,airport,custom);runOnUiThread(()->{
   cduResolving=false;if(isFinishing()||isDestroyed()||page!=7)return;face.invalidate();
   if(p==null){notice("Unknown or ambiguous identifier");routeCoordinate(input,airport,q->{result.take(q);if(routeScratch.trim().equalsIgnoreCase(input))routeScratch="";face.invalidate();});}
   else{result.take(p);if(routeScratch.trim().equalsIgnoreCase(input))routeScratch="";face.invalidate();}
  });},"CDU lookup").start();
 }
 void cduTextField(String key){
  String input=routeScratch.trim().toUpperCase(Locale.US);
  if(input.isEmpty()){notice("Type the reference in the scratchpad, then press the line key");return;}
  if(key.equals("FLIGHT")){if(!input.matches("[A-Z0-9]{1,8}")){notice("Enter flight identifier");return;}cduFlight=input;getPreferences(0).edit().putString("cduFlight",input).apply();}
  else if(key.equals("ALT")){try{double val=Double.parseDouble(input);if(!Double.isFinite(val)||val<-2000||val>45000)throw new IllegalArgumentException();cduAltitude=val;getPreferences(0).edit().putFloat("cduAltitude",(float)val).apply();}catch(Exception e){notice("Enter reference altitude in feet");return;}}
  else {if(!input.matches(key.equals("DEP_RWY")?"(0[1-9]|[12][0-9]|3[0-6])[LRC]?":"[A-Z0-9]{1,10}")){notice("Invalid reference label");return;}if(key.equals("DEP_RWY"))route.departureRunway=input;else if(key.equals("SID"))route.sid=input;else route.star=input;saveRoute();}
  routeScratch="";face.invalidate();
 }
 void cduAction(String key){
  if(key.isEmpty())return;
  if(Arrays.asList(CduPanel.PAGES).contains(key)){cduPage(key);return;}
  if(key.equals("ORIGIN")||key.equals("DEST")){cduPoint(true,p->{if(key.equals("ORIGIN"))route.origin(p);else route.destination(p);routeEditDone();});}
  else if(key.equals("ADD"))cduPoint(false,this::addRoutePoint);
  else if(key.equals("IMPORT"))routeImportString();
  else if(key.equals("PRESETS"))routePresets();
  else if(key.equals("OPTIONS"))routeOptions();
  else if(key.equals("CLEAR"))new AlertDialog.Builder(this).setTitle("Clear current route?").setPositiveButton("CLEAR",(d,w)->{route.clear();routeEditDone();}).setNegativeButton("Cancel",null).show();
  else if(key.equals("ARRIVAL"))routeArrival();
  else if(key.equals("DEP_WX")||key.equals("ARR_WX")){RoutePlan.Point p=key.equals("DEP_WX")?route.origin():route.destination();if(p==null){notice("Set airport first");return;}new AlertDialog.Builder(this).setTitle("METAR "+p.name).setMessage("Select station for weather and auto QNH?").setPositiveButton("SELECT",(d,w)->{cancelNearest();airport=p.name;metT=0;temp=cloud=wind=vis="--";raw="No METAR";save();fetch();}).setNegativeButton("Cancel",null).show();}
  else if(key.equals("GPS"))satelliteDetails();
  else if(key.equals("GPSADD")){if(freshDistanceFix())addRoutePoint(new RoutePlan.Point("GPS FIX",machLat,machLon));else notice("Wait for fresh GPS");}
  else if(key.equals("MARK"))markFix();else if(key.equals("SAVED"))savedFixes(false);else if(key.equals("ARCHIVE"))savedFixes(true);
  else if(key.equals("HOME")||key.equals("CZ")){int i=key.equals("HOME")?0:1;addRoutePoint(new RoutePlan.Point(waypointLabels[i],waypointLat[i],waypointLon[i]));}
  else if(key.equals("POINTS"))routeImportPoints();
  else if(key.equals("EXEC")){executeRoute();if(route.target()!=null)cduPage("LEGS");}
  else if(key.equals("ADVANCE")){nextRouteLeg();cduPage("LEGS");}
  else if(key.equals("HOLD")){routeAutoNext=!routeAutoNext;routeProximity.reset();saveRoute();notice(routeAutoNext?"GPS auto sequencing ON":"GPS auto sequencing held");}
  else if(key.equals("BRT")){cduBrightness=(cduBrightness+1)%3;getPreferences(0).edit().putInt("cduBrightness",cduBrightness).apply();}
  else if(key.equals("PREV")||key.equals("NEXT")){int inc=key.equals("NEXT")?1:-1;if(cduPage.equals("LEGS"))cduLegPage=CduPanel.pageIndex(cduLegPage+inc,route.legs().size());else {int at=Arrays.asList(CduPanel.PAGES).indexOf(cduPage);cduPage(CduPanel.PAGES[Math.floorMod(at+inc,CduPanel.PAGES.length)]);}}
  else if(key.equals("DEP_RWY")||key.equals("SID")||key.equals("STAR")||key.equals("ALT")||key.equals("FLIGHT"))cduTextField(key);
  else if(key.startsWith("LEG")&&key.length()>3){int i=Integer.parseInt(key.substring(3));List<RoutePlan.Point> legs=route.legs();if(i<legs.size()&&!routeScratch.trim().isEmpty()){cduPoint(false,p->{if(route.insert(i,p))routeEditDone();else notice("Unable to insert waypoint");});}else if(i<legs.size())new AlertDialog.Builder(this).setTitle("Activate "+legs.get(i).name+"?").setMessage("GPS observation target").setPositiveButton("SELECT",(d,w)->{if(!route.select(i)){notice("Set origin and destination first");return;}autoHsi();routeProximity.reset();distanceMode=6;runwayObserver=false;attitudeDemo=false;attitudeIls=true;saveRoute();save();}).setNegativeButton("Cancel",null).show();}
  else if(key.startsWith("REMOVE")){int i=Integer.parseInt(key.substring(6));List<RoutePlan.Point> v=route.via();if(i<v.size())new AlertDialog.Builder(this).setTitle("Remove "+v.get(i).name+"?").setPositiveButton("REMOVE",(d,w)->{route.remove(i);routeEditDone();}).setNegativeButton("Cancel",null).show();}
  face.invalidate();
 }
 void cduTap(String key){
  if(key.matches("[LR][0-5]")){CduPanel.Screen s=cduScreen();int i=key.charAt(1)-'0';cduAction(key.charAt(0)=='L'?s.la[i]:s.ra[i]);return;}
  if(key.equals("CLR"))routeScratch="";
  else if(key.equals("DEL")){if(!routeScratch.isEmpty())routeScratch=routeScratch.substring(0,routeScratch.length()-1);}
  else if(key.equals("+/-")){if(routeScratch.startsWith("-"))routeScratch=routeScratch.substring(1);else if(routeScratch.length()<600)routeScratch="-"+routeScratch;}
  else if(key.equals("SP")||key.matches("[A-Z0-9./]")){if(routeScratch.length()<600)routeScratch+=key.equals("SP")?" ":key;}
  else cduAction(key);
  face.invalidate();
 }

 final RoutePlan.Proximity routeProximity=new RoutePlan.Proximity();
 boolean routeAutoNext=false;
 final ArrayList<RoutePlan.Point> routeFixCatalog=new ArrayList<>();
 JSONObject routePoint(RoutePlan.Point p)throws JSONException{return new JSONObject().put("name",p.name).put("lat",p.lat).put("lon",p.lon).put("via",p.airway);}
 RoutePlan.Point readRoutePoint(JSONObject j)throws JSONException{return new RoutePlan.Point(j.getString("name"),j.getDouble("lat"),j.getDouble("lon"),j.optString("via","DCT"));}
 void copyRoute(RoutePlan from){route.clear();route.origin(from.origin());route.destination(from.destination());if(!from.via().isEmpty())route.addAll(from.via());route.departureRunway=from.departureRunway;route.arrivalRunway=from.arrivalRunway;route.sid=from.sid;route.star=from.star;route.routeText=from.routeText;if(from.activeIndex()>=0)route.select(from.activeIndex());}
 void loadRoute(android.content.SharedPreferences prefs){
  try{routeAutoNext=prefs.getBoolean("routeAutoNext",false);cduBrightness=Math.max(0,Math.min(2,prefs.getInt("cduBrightness",1)));cduAltitude=prefs.getFloat("cduAltitude",Float.NaN);cduFlight=prefs.getString("cduFlight","");JSONObject j=new JSONObject(prefs.getString("fmcRoute","{}"));if(j.has("origin"))route.origin(readRoutePoint(j.getJSONObject("origin")));if(j.has("destination"))route.destination(readRoutePoint(j.getJSONObject("destination")));
   JSONArray a=j.optJSONArray("via");if(a!=null)for(int i=0;i<a.length();i++)route.add(readRoutePoint(a.getJSONObject(i)));
   route.departureRunway=j.optString("departureRunway");route.arrivalRunway=j.optString("arrivalRunway");route.sid=j.optString("sid");route.star=j.optString("star");route.routeText=j.optString("routeText");route.select(j.optInt("active",-1));
   JSONArray catalog=j.optJSONArray("catalog");if(catalog!=null)for(int i=0;i<catalog.length()&&i<500;i++)routeFixCatalog.add(readRoutePoint(catalog.getJSONObject(i)));
  }catch(Exception e){route.clear();routeFixCatalog.clear();}
 }
 void saveRoute(){
  try{JSONObject j=new JSONObject();if(route.origin()!=null)j.put("origin",routePoint(route.origin()));if(route.destination()!=null)j.put("destination",routePoint(route.destination()));
   JSONArray a=new JSONArray();for(RoutePlan.Point p:route.via())a.put(routePoint(p));JSONArray catalog=new JSONArray();for(RoutePlan.Point p:routeFixCatalog)catalog.put(routePoint(p));
   j.put("via",a).put("active",route.activeIndex()).put("departureRunway",route.departureRunway).put("arrivalRunway",route.arrivalRunway).put("sid",route.sid).put("star",route.star).put("routeText",route.routeText).put("catalog",catalog);
   getPreferences(0).edit().putString("fmcRoute",j.toString()).putBoolean("routeAutoNext",routeAutoNext).putInt("distanceMode",distanceMode).apply();
  }catch(Exception e){notice("Route could not be saved");}face.invalidate();
 }
 void routeEditDone(){autoHsi();routeProximity.reset();route.deactivate();runwayObserver=false;runwayLookupToken++;saveRoute();}
 void executeRoute(){if(!route.execute()){notice("Set origin and destination first");return;}autoHsi();routeProximity.reset();distanceMode=6;runwayObserver=false;attitudeDemo=false;attitudeIls=true;saveRoute();save();notice("Route active • GPS distance linked");}
 void nextRouteLeg(){if(route.target()==null){notice("EXEC route first");return;}if(!route.select(route.activeIndex()+1)){notice("Last waypoint • destination");return;}autoHsi();routeProximity.reset();distanceMode=6;runwayObserver=false;attitudeDemo=false;attitudeIls=true;saveRoute();save();}
 RoutePlan.Point resolveRoutePoint(String code,boolean apt,ArrayList<RoutePlan.Point> custom){
  if(apt){
   RoutePlan.Point p=RoutePresets.airport(code);if(p!=null)return p;
   try(java.io.Reader r=new java.io.InputStreamReader(getAssets().open("nav-airports.tsv"),"UTF-8")){return RoutePlan.airport(r,code);}catch(Exception e){return null;}
  }
  RoutePlan.Point p=null;for(RoutePlan.Point f:custom)if(f.name.equalsIgnoreCase(code)){if(p!=null&&(p.lat!=f.lat||p.lon!=f.lon))return null;p=f;}if(p!=null)return p;
  p=RoutePresets.fix(code);if(p!=null)return p;
  try(java.io.Reader r=new java.io.InputStreamReader(getAssets().open("nav-fixes.tsv"),"UTF-8")){p=RoutePlan.airport(r,code);if(p!=null)return p;}catch(Exception ignored){}
  // Exact identifiers only. Ambiguous VOR/NDB names require coordinates.
  ArrayList<RoutePlan.Point> matches=new ArrayList<>();
  try(java.io.Reader r=new java.io.InputStreamReader(getAssets().open("nav-vor.tsv"),"UTF-8")){for(VorLookup v:VorLookup.search(r,code,false,false,0,0,0,0))if(v.ident.equalsIgnoreCase(code))matches.add(new RoutePlan.Point(v.ident,v.lat,v.lon));}catch(Exception ignored){}
  try(java.io.Reader r=new java.io.InputStreamReader(getAssets().open("nav-ndb.tsv"),"UTF-8")){for(DistanceMath.Ndb n:DistanceMath.search(r,code,false))if(n.ident.equalsIgnoreCase(code))matches.add(new RoutePlan.Point(n.ident,n.lat,n.lon));}catch(Exception ignored){}
  return matches.size()==1?matches.get(0):null;
 }
 interface PointAction{void take(RoutePlan.Point p);}
 void routeLookup(boolean apt,PointAction action){
  EditText e=new EditText(this);e.setSingleLine(true);e.setHint(apt?"ICAO (e.g. LKMT)":"FIX / VOR / NDB ident");e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
  new AlertDialog.Builder(this).setTitle(apt?"Airport reference":"Waypoint ident").setView(e).setPositiveButton("FIND",(d,w)->{
   String code=e.getText().toString().trim().toUpperCase(Locale.US);if(!code.matches(apt?"[A-Z]{4}":"[A-Z0-9]{2,8}")){notice("Invalid identifier");return;}
   ArrayList<RoutePlan.Point> custom=new ArrayList<>(routeFixCatalog);
   new Thread(()->{RoutePlan.Point found=resolveRoutePoint(code,apt,custom);runOnUiThread(()->{if(isFinishing()||isDestroyed()||page!=7)return;if(found!=null)action.take(found);else routeCoordinate(code,apt,action);});},"RouteLookup").start();
  }).setNegativeButton("Cancel",null).show();
 }
 void routeCoordinate(String code,boolean apt,PointAction action){
  EditText e=new EditText(this);e.setSingleLine(false);e.setHint("NAME, LATITUDE, LONGITUDE, AIRWAY");if(!code.isEmpty())e.setText(code+", ");
  AlertDialog d=new AlertDialog.Builder(this).setTitle(apt?"Enter airport reference coordinates":"Enter reference waypoint").setMessage("Decimal degrees. Optional airway label; not validated airway geometry.").setView(e).setPositiveButton("ADD",null).setNegativeButton("Cancel",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{try{List<RoutePlan.Point> points=RoutePlan.parseVia(e.getText().toString());if(points.size()!=1||apt&&!points.get(0).name.matches("[A-Z]{4}"))throw new IllegalArgumentException("Enter one point");RoutePlan.Point p=points.get(0);if(!apt)rememberRouteFix(p);action.take(p);d.dismiss();}catch(Exception ex){e.setError("NAME, decimal latitude, decimal longitude, optional airway");}}));d.show();
 }
 void rememberRouteFix(RoutePlan.Point p){for(int i=routeFixCatalog.size()-1;i>=0;i--)if(routeFixCatalog.get(i).name.equalsIgnoreCase(p.name))routeFixCatalog.remove(i);if(routeFixCatalog.size()<500)routeFixCatalog.add(p);}
 void addRoutePoint(RoutePlan.Point p){if(!route.add(p)){notice("Route limit: 50 via points");return;}routeEditDone();}
 void routeImportPoints(){
  EditText e=new EditText(this);e.setMinLines(3);e.setHint("FIX1, 50.1, 14.2, DCT\nFIX2, 51.2, 12.3, L984");
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Import waypoint / airway points").setMessage("One point per line. Paste a known ordered list with coordinates; airway labels are informational.").setView(e).setPositiveButton("ADD",null).setNegativeButton("Cancel",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{try{List<RoutePlan.Point> rows=RoutePlan.parseVia(e.getText().toString());if(!route.addAll(rows))throw new IllegalArgumentException("Route limit");for(RoutePlan.Point p:rows)rememberRouteFix(p);routeEditDone();d.dismiss();}catch(Exception ex){e.setError(ex.getMessage());}}));d.show();
 }
 void routeImportString(){
  EditText e=new EditText(this);e.setMinLines(3);e.setText(!routeScratch.isEmpty()?routeScratch:route.routeText.isEmpty()?RoutePresets.USER_EXAMPLE:route.routeText);e.selectAll();
  new AlertDialog.Builder(this).setTitle("Import route string").setMessage("Explicit fixes only. Airways, SID and STAR retained as labels; no automatic procedure expansion. Replaces current route only if every named fix resolves.").setView(e).setPositiveButton("RESOLVE",(d,w)->{
   String input=e.getText().toString();ArrayList<RoutePlan.Point> custom=new ArrayList<>(routeFixCatalog);
   new Thread(()->{try{RoutePlan parsed=RouteString.parse(input,(id,apt)->resolveRoutePoint(id,apt,custom));runOnUiThread(()->{if(isFinishing()||isDestroyed()||page!=7)return;copyRoute(parsed);routeScratch="";routeEditDone();notice("Route imported. Check LEGS then EXEC.");});}
   catch(Exception ex){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&page==7)new AlertDialog.Builder(this).setTitle("Route not changed").setMessage(ex.getMessage()).setPositiveButton("OK",null).show();});}},"RouteImport").start();
  }).setNegativeButton("Cancel",null).show();
 }
 void routeAddMenu(){
  new AlertDialog.Builder(this).setTitle("Add route waypoint").setItems(new String[]{"Search fix / VOR / NDB","Enter coordinates + airway","Saved GPS fix / archive","Home UK","CZ Home","Current GPS position","Paste waypoint / airway rows"},(d,i)->{
   if(i==0)routeLookup(false,this::addRoutePoint);else if(i==1)routeCoordinate("",false,this::addRoutePoint);
   else if(i==2){List<WaypointBook.Fix> rows=waypointBook.all();if(rows.isEmpty()){notice("No saved fixes");return;}String[] labels=new String[rows.size()];for(int k=0;k<rows.size();k++)labels[k]=rows.get(k).name;new AlertDialog.Builder(this).setItems(labels,(x,k)->{WaypointBook.Fix f=rows.get(k);addRoutePoint(new RoutePlan.Point(f.name,f.lat,f.lon));}).show();}
   else if(i==3||i==4)addRoutePoint(new RoutePlan.Point(waypointLabels[i-3],waypointLat[i-3],waypointLon[i-3]));
   else if(i==5){if(!freshDistanceFix()){notice("Wait for fresh GPS");return;}addRoutePoint(new RoutePlan.Point("GPS FIX",machLat,machLon));}
   else routeImportPoints();
  }).setNegativeButton("Cancel",null).show();
 }
 void routePresets(){
  new AlertDialog.Builder(this).setTitle("Load observation route").setMessage("Historical or supplied routes, not validated current routes. Replaces current route.").setPositiveButton("CHOOSE",(d,w)->new AlertDialog.Builder(this).setItems(new String[]{"LKMT → EGSS (historical abbreviated)","LKPR → EGSS (historical)","EGSS → LKMT (your route string)"},(x,i)->{if(i==2)RoutePresets.loadReturn(route);else RoutePresets.load(route,i==0);routeEditDone();}).show()).setNegativeButton("Cancel",null).show();
 }
 void compactProgress(boolean phase){
  long now=SystemClock.elapsedRealtime(),age=gpsT<=0?Long.MAX_VALUE:now-gpsT;RoutePlan.Point target=route.target();double nm=target==null?Double.NaN:distanceTo(target.lat,target.lon,now),left=route.totalRemaining(machLat,machLon,gpsAccuracy,age),speed=speedValid()?gs:Double.NaN;
  String m=String.format(Locale.US,"GPS ground speed: %s kt\nCurrent target: %s\nDistance: %s NM\nRoute remaining: %s NM\nETE to target: %s\nETE to destination: %s",compactNum(speed),target==null?"----":target.name,compactNum(nm),compactNum(left),compactEta(nm,speed),compactEta(left,speed));
  if(phase)m=String.format(Locale.US,"GPS altitude: %s ft\n",compactNum(age>=0&&age<=5000?machHeight*3.280839895:Double.NaN))+m;
  new AlertDialog.Builder(this).setTitle(phase?"GPS phase reference":"Route progress").setMessage(m+"\n\nObservation only; no VNAV or flight control.").setPositiveButton("OK",null).show();
 }
 String compactNum(double n){return Double.isFinite(n)?String.format(Locale.US,"%.1f",n):"---";}
 String compactEta(double nm,double kt){double m=Double.isFinite(nm)&&Double.isFinite(kt)&&kt>=5?60*nm/kt:Double.NaN;if(!Double.isFinite(m)||m>5999)return "--:--";long n=Math.round(m);return String.format(Locale.US,"%02d:%02d",n/60,n%60);}
 void routeOptions(){
  new AlertDialog.Builder(this).setTitle("Flight computer / ROUTE").setItems(new String[]{"Set origin airport","Set destination airport","Add waypoint / airway","Import route string","Load preset route","View / edit legs","Show route string",routeAutoNext?"GPS auto next: ON":"GPS auto next: OFF","Clear route", "GPS progress / ETE","GPS altitude / phase reference"},(d,i)->{
   if(i==0||i==1)routeLookup(true,p->{if(i==0)route.origin(p);else route.destination(p);routeEditDone();});
   else if(i==2)routeAddMenu();else if(i==3)routeImportString();else if(i==4)routePresets();else if(i==5)routeLegs();else if(i==6)new AlertDialog.Builder(this).setTitle("Route text / reference only").setMessage(route.routeText.isEmpty()?"Imported text not available for edited route. See LEGS.":route.routeText).setPositiveButton("OK",null).show();
   else if(i==7){routeAutoNext=!routeAutoNext;routeProximity.reset();saveRoute();notice(routeAutoNext?"Auto next enabled: observation within 0.6 NM only":"Manual leg sequencing");}
   else if(i==9)compactProgress(false);else if(i==10)compactProgress(true);
   else new AlertDialog.Builder(this).setTitle("Clear current route?").setMessage("Stored GPS fixes and imported fix catalogue remain.").setPositiveButton("CLEAR",(x,w)->{route.clear();routeEditDone();}).setNegativeButton("Cancel",null).show();
  }).setNegativeButton("Close",null).show();
 }
 void routeLegs(){
  List<RoutePlan.Point> legs=route.legs();if(legs.isEmpty()){routeAddMenu();return;}
  String[] rows=new String[legs.size()];for(int i=0;i<rows.length;i++){RoutePlan.Point p=legs.get(i);rows[i]=(i==route.activeIndex()?"▶ ":"")+p.name+"  /  "+p.airway;}
  new AlertDialog.Builder(this).setTitle("LEGS • named points only").setItems(rows,(d,i)->{RoutePlan.Point p=legs.get(i);new AlertDialog.Builder(this).setTitle(p.name+" / "+p.airway).setMessage(String.format(Locale.US,"Reference %.5f, %.5f",p.lat,p.lon)).setPositiveButton("SELECT LEG",(x,w)->{if(!route.select(i)){notice("Set origin and destination");return;}autoHsi();routeProximity.reset();distanceMode=6;runwayObserver=false;attitudeDemo=false;attitudeIls=true;saveRoute();save();}).setNeutralButton(i<route.via().size()?"REMOVE":"CLOSE",(x,w)->{if(i<route.via().size()){route.remove(i);routeEditDone();}}).setNegativeButton("Cancel",null).show();}).setNegativeButton("Close",null).show();
 }
 void routeArrival(){
  if(route.destination()==null){notice("Set destination first");return;}
  String code=route.destination().name;
  new AlertDialog.Builder(this).setTitle("Arrival "+code+(route.arrivalRunway.isEmpty()?"":" / "+route.arrivalRunway)+" • GPS only").setItems(new String[]{"Select arrival runway for ADI (not ILS)","Load destination METAR / QNH","Load departure METAR / QNH","SID / STAR reference labels"},(d,i)->{
   if(i==0)loadObservedRunways(code,true);else if(i==3){new AlertDialog.Builder(this).setTitle("Procedure labels only").setMessage("Departure runway "+route.departureRunway+" / SID "+route.sid+"\nArrival runway "+route.arrivalRunway+" / STAR "+route.star).setPositiveButton("OK",null).show();}else{
    RoutePlan.Point p=i==1?route.destination():route.origin();if(p==null)return;
    new AlertDialog.Builder(this).setTitle("METAR "+p.name).setMessage("Select this station? AUTO QNH may update the altimeter when a fresh report is available.").setPositiveButton("SELECT",(x,w)->{cancelNearest();airport=p.name;metT=0;temp=cloud=wind=vis="--";raw="No METAR";save();fetch();}).setNegativeButton("Cancel",null).show();
   }
  }).setNegativeButton("Close",null).show();
 }
 final WaypointBook waypointBook=new WaypointBook();
 String fixKey="";
 void loadFixes(android.content.SharedPreferences prefs){
  fixKey=prefs.getString("fixKey","");
  try{JSONArray a=new JSONArray(prefs.getString("waypointBook","[]"));
   for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);
    try{waypointBook.add(new WaypointBook.Fix(j.getString("key"),j.getString("name"),j.getDouble("lat"),j.getDouble("lon"),j.getLong("time"),j.getBoolean("archived")));}catch(Exception ignored){}
   }
  }catch(Exception e){notice("Saved GPS fixes could not be read");}
 }
 boolean saveFixes(){
  try{JSONArray a=new JSONArray();for(WaypointBook.Fix f:waypointBook.all()){JSONObject j=new JSONObject();j.put("key",f.key).put("name",f.name).put("lat",f.lat).put("lon",f.lon).put("time",f.time).put("archived",f.archived);a.put(j);}
   if(getPreferences(0).edit().putString("waypointBook",a.toString()).commit())return true;notice("Could not save waypoint storage");
  }catch(Exception e){notice("Could not save waypoint storage");}
  return false;
 }
 String fixDate(long millis){return new java.text.SimpleDateFormat("dd MMM HH:mm",Locale.US).format(new java.util.Date(millis));}
 void markFix(){
  if(!freshDistanceFix()){notice("Wait for a fresh accurate GPS fix");return;}
  final double lat=machLat,lon=machLon;final long time=System.currentTimeMillis();
  String suggested="FIX "+fixDate(time);
  EditText e=new EditText(this);e.setSingleLine(true);e.setText(suggested);e.selectAll();
  e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
  new AlertDialog.Builder(this).setTitle("Mark GPS fix").setMessage(String.format(Locale.US,"Captured %.5f, %.5f",lat,lon)).setView(e)
   .setPositiveButton("SAVE",(d,w)->{
     String n=e.getText().toString().trim();if(n.isEmpty())n=suggested;
     WaypointBook.Fix f=new WaypointBook.Fix(java.util.UUID.randomUUID().toString(),n,lat,lon,time,false);
     java.util.List<WaypointBook.Fix> before=waypointBook.all();waypointBook.add(f);if(!saveFixes()){waypointBook.replaceAll(before);return;}fixKey=f.key;selectDistance(5);
   }).setNegativeButton("Cancel",null).show();
 }
 void savedFixes(boolean archived){
  java.util.List<WaypointBook.Fix> rows=waypointBook.list(archived);
  if(rows.isEmpty()){notice(archived?"No archived fixes":"No active fixes. Mark GPS fix first.");return;}
  String[] labels=new String[rows.size()];
  for(int i=0;i<rows.size();i++){WaypointBook.Fix f=rows.get(i);double nm=distanceTo(f.lat,f.lon,SystemClock.elapsedRealtime());labels[i]=f.name+" / "+fixDate(f.time)+(Double.isFinite(nm)?String.format(Locale.US," / %.1f NM",nm):"");}
  new AlertDialog.Builder(this).setTitle(archived?"Archived GPS fixes":"Active GPS fixes").setItems(labels,(d,i)->{
   WaypointBook.Fix f=rows.get(i);
   if(!archived){fixKey=f.key;selectDistance(5);return;}
   new AlertDialog.Builder(this).setTitle(f.name).setItems(new String[]{"Use as DME target","Restore to active list"},(x,j)->{
    if(j==1){java.util.List<WaypointBook.Fix> before=waypointBook.all();waypointBook.restore(f.key);if(!saveFixes()){waypointBook.replaceAll(before);return;}}
    fixKey=f.key;selectDistance(5);
   }).setNegativeButton("Cancel",null).show();
  }).setNegativeButton("Close",null).show();
 }
 void clearActiveFixes(){
  int count=waypointBook.list(false).size();if(count==0){notice("No active fixes to archive");return;}
  new AlertDialog.Builder(this).setTitle("Clear active fixes?").setMessage("Move "+count+" fixes to archive. Nothing is deleted. Home, CZ home and radio reference selections are unchanged.")
   .setPositiveButton("ARCHIVE",(d,w)->{WaypointBook.Fix old=waypointBook.get(fixKey);java.util.List<WaypointBook.Fix> before=waypointBook.all();waypointBook.archiveAll();if(!saveFixes()){waypointBook.replaceAll(before);return;}if(distanceMode==5&&old!=null&&!old.archived){fixKey="";selectDistance(0);}else{save();face.invalidate();}notice("Active list cleared. All fixes retained in archive.");})
   .setNegativeButton("Cancel",null).show();
 }
 void chooseVor(){
  EditText e=new EditText(this);e.setSingleLine(true);e.setHint("VOR ident or name");
  new AlertDialog.Builder(this).setTitle("GPS VOR reference").setView(e)
   .setPositiveButton("SEARCH",(d,w)->{String q=e.getText().toString().trim();if(q.isEmpty()){notice("Enter VOR ident or name");return;}loadVor(q,false,false);})
   .setNegativeButton("Cancel",null).show();
 }
 void loadVor(String query,boolean restore,boolean nearest){
  if(nearest&&!freshDistanceFix()){notice("Wait for a fresh accurate GPS fix");return;}
  int token=++vorToken;
  final double lat=machLat,lon=machLon,acc=gpsAccuracy;
  final long age=SystemClock.elapsedRealtime()-gpsT;
  new Thread(()->{
   java.util.List<VorLookup> found;
   try(java.io.Reader rd=new java.io.InputStreamReader(getAssets().open("nav-vor.tsv"),"UTF-8")){found=VorLookup.search(rd,query,restore,nearest,lat,lon,acc,age);}
   catch(Exception e){found=java.util.Collections.emptyList();}
   final java.util.List<VorLookup> rows=found;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed()||token!=vorToken)return;
    if(restore){if(!rows.isEmpty())vorTarget=rows.get(0);face.invalidate();return;}
    if(page!=6)return;
    if(rows.isEmpty()){notice("VOR not found / database unavailable");return;}
    if(rows.size()>50){notice("Enter a more specific VOR name or ident");return;}
    String[] labels=new String[rows.size()];
    for(int i=0;i<rows.size();i++){VorLookup v=rows.get(i);labels[i]=v.ident+" "+v.type+" "+v.country+" "+v.frequency+" "+v.name+(nearest?String.format(Locale.US," / %.1f NM",DistanceMath.nm(lat,lon,v.lat,v.lon,acc,age)):"");}
    new AlertDialog.Builder(this).setTitle(nearest?"Nearest VOR references":"Select VOR reference").setItems(labels,(d,i)->{
     if(token!=vorToken||page!=6)return;
     vorTarget=rows.get(i);vorKey=vorTarget.key;selectDistance(2);
    }).show();
   });
  },"VorLookup").start();
 }
 String ndbKey="";
 DistanceMath.Ndb ndbTarget;
 int ndbToken;
 double distanceTo(double targetLat,double targetLon,long now){
  return gpsT<=0?Double.NaN:DistanceMath.nm(machLat,machLon,targetLat,targetLon,gpsAccuracy,now-gpsT);
 }
 String runwayDistance(long now){
  if(observedRunway==null)return "";
  double nm=distanceTo(observedRunway.lat,observedRunway.lon,now);
  return Double.isFinite(nm)&&nm<999.95?String.format(Locale.US,"%.1f NM",nm):"";
 }
 void chooseNdb(){
  EditText e=new EditText(this);e.setSingleLine(true);e.setHint("NDB ident or name");
  new AlertDialog.Builder(this).setTitle("GPS NDB distance").setMessage("Select a beacon by reference data, not radio reception.").setView(e)
   .setPositiveButton("SEARCH",(d,w)->{String q=e.getText().toString().trim();if(q.isEmpty()){notice("Enter an NDB ident or name");return;}loadNdb(q,false);}).setNegativeButton("Cancel",null).show();
 }
 void loadNdb(String query,boolean restore){
  int token=++ndbToken;
  new Thread(()->{
   java.util.List<DistanceMath.Ndb> found;
   try(java.io.Reader rd=new java.io.InputStreamReader(getAssets().open("nav-ndb.tsv"),"UTF-8")){found=DistanceMath.search(rd,query,restore);}
   catch(Exception e){found=java.util.Collections.emptyList();}
   final java.util.List<DistanceMath.Ndb> rows=found;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed()||token!=ndbToken)return;
    if(restore){if(!rows.isEmpty())ndbTarget=rows.get(0);face.invalidate();return;}
    if(page!=6)return;
    if(rows.isEmpty()){notice("NDB not found / database unavailable");return;}
    if(rows.size()>50){notice("Too many results; enter a more specific name or ident");return;}
    String[] labels=new String[rows.size()];for(int i=0;i<rows.size();i++){DistanceMath.Ndb r=rows.get(i);labels[i]=r.ident+" "+r.name+" ("+r.country+")";}
    new AlertDialog.Builder(this).setTitle("Select NDB reference").setItems(labels,(d,i)->{
     if(token!=ndbToken||page!=6)return;
     ndbTarget=rows.get(i);ndbKey=ndbTarget.key;selectDistance(1);
    }).show();
   });
  },"NdbLookup").start();
 }
 void distanceOptions(){
  String[] items={"Nearest VOR","Search VOR","Home UK (Bracknell)","CZ home (Kolonie)","Use selected runway","Choose airport / runway","Choose NDB","Mark GPS fix","Active GPS fixes","Archived GPS fixes","Clear active fixes","Refine home GPS","Refine CZ home GPS",attitudeNight?"Day illumination":"Night illumination","Active FMC waypoint","GPS satellite status","Distance unit: "+DistanceMath.unitLabel(dmeUnit),"Decimal places: "+dmeDecimals,"Trip return DME / options"};
  new AlertDialog.Builder(this).setTitle("GPS distance / not radio DME").setItems(items,(d,i)->{
   switch(i){
    case 0:loadVor("",false,true);break;
    case 1:chooseVor();break;
    case 2:selectDistance(3);break;
    case 3:selectDistance(4);break;
    case 4:if(observedRunway==null){chooseObservedAirport();return;}selectDistance(0);break;
    case 5:approachMenu();break;
    case 6:chooseNdb();break;
    case 7:markFix();break;
    case 8:savedFixes(false);break;
    case 9:savedFixes(true);break;
    case 10:clearActiveFixes();break;
    case 11:editWaypoint(0);break;
    case 12:editWaypoint(1);break;
    case 13:attitudeNight=!attitudeNight;save();face.invalidate();break;
    case 14:if(route.target()==null){notice("Execute route first");return;}selectDistance(6);break;
    case 15:satelliteDetails();break;
    case 16:chooseDmeUnit();break;
    case 17:toggleDmeDecimals();break;
    case 18:returnOptions();break;
   }
  }).setNegativeButton("Close",null).show();
 }
 void attitudeOptions(){
  String[] items={"Set current position as level","Reset to screen-up level",attitudeDemo?"Stop demonstration / live tilt":"Start pitch and bank demonstration",attitudeNight?"Day illumination":"Night illumination",attitudeIls?"Hide ILS needles":"Show ILS needles","ILS SIM / ICAO & nearest airfields",approachSimActive?"Deactivate selected ILS SIM":"Activate selected ILS SIM",attitudePowered?"Switch gyro OFF":"Switch gyro ON","Gyro rundown: "+(gyroRundownSeconds/60)+" min",ilsFlicker?"Demo needle flicker: ON":"Demo needle flicker: OFF","Test DH lamp","Shared DME / HSI needles"};
  new AlertDialog.Builder(this).setTitle("Classic attitude indicator").setItems(items,(d,i)->{
   if(i==0){calibrateAttitude();return;}
   if(i==1){attitude.resetMount();cageStart=0;cagePrior=null;save();notice("Screen-up reference restored");}
   if(i==2){if(!attitudePowered){notice("Switch gyro ON first");return;}attitudeDemo=!attitudeDemo;attitudeDemoStart=SystemClock.elapsedRealtime();cageStart=0;cagePrior=null;}
   if(i==3){attitudeNight=!attitudeNight;save();}
   if(i==4){attitudeIls=!attitudeIls;save();}
   if(i==5){approachMenu();return;}
   if(i==7){toggleGyroPower();return;}
   if(i==8){new AlertDialog.Builder(this).setTitle("Simulated gyro rundown").setSingleChoiceItems(new String[]{"1 minute (60 seconds)","2 minutes (120 seconds)"},gyroRundownSeconds==60?0:1,(choice,j)->{gyroRundownSeconds=j==0?60:120;save();choice.dismiss();notice("Rundown set to "+(gyroRundownSeconds/60)+" min for next power-off");}).setNegativeButton("Cancel",null).show();return;}
   if(i==9){ilsFlicker=!ilsFlicker;save();notice(ilsFlicker?"Demo signal-loss flicker enabled":"Demo signal-loss flicker disabled");}
   if(i==11){trackOptions();return;}
   if(i==10){if(!attitudePowered){notice("Switch gyro ON first");return;}dhTestUntil=SystemClock.elapsedRealtime()+3000;face.invalidate();return;}
   if(i==6){if(!approachSimActive){if(observedRunway==null){approachMenu();return;}approachSimActive=true;selectDistance(0);}else{runwayObserver=false;approachSimActive=false;autoHsi();save();trackReading(SystemClock.elapsedRealtime());}}
   face.invalidate();
  }).setNegativeButton("Close",null).show();
 }
 void attitudeSample(SensorEvent event){
  if(!active||!attitudePowered||attitudeSensor==null||event.sensor!=attitudeSensor)return;
  if(event.sensor.getType()==Sensor.TYPE_GRAVITY){
   if(event.values.length<3)return;
   attitude.update(event.values[0],event.values[1],event.values[2],event.timestamp);
  }else{
   if(event.values.length<3)return;
   SensorManager.getRotationMatrixFromVector(attitudeMatrix,event.values);
   attitude.update(attitudeMatrix[6],attitudeMatrix[7],attitudeMatrix[8],event.timestamp);
  }
  if(page==5||page==3)face.postInvalidateOnAnimation();
 }

 boolean asiDemo=false,asiNight=false;
 // All mutable air-data state is owned by the UI thread.
 boolean machEnabled=true,machOnline=false,machLoading=false;
 double machLat=Double.NaN,machLon=Double.NaN,machHeight=Double.NaN,machTrack=Double.NaN;
 double lastWeatherLat=Double.NaN,lastWeatherLon=Double.NaN;boolean machSpeedReliable=true;
 long lastWeatherAttempt=0;int weatherGeneration=0;
 WindsAloft.Profile windProfile;
 String weatherStatus="Online winds disabled";
 static final class MachReading {
  final double mach,tasKt,tempK,windFrom,windKt; final String source,details;
  MachReading(double m,double tas,double temp,double from,double wind,String src,String d){mach=m;tasKt=tas;tempK=temp;windFrom=from;windKt=wind;source=src;details=d;}
 }
 MachReading unavailableMach(String reason){return new MachReading(Double.NaN,Double.NaN,Double.NaN,Double.NaN,Double.NaN,"NO EST",reason);}
 MachReading estimateMach(){
  if(!machEnabled)return unavailableMach("Estimated Mach disabled");
  if(!speedValid()||!machSpeedReliable||!Double.isFinite(machHeight))return unavailableMach("Fresh GPS speed and altitude needed");
  long now=System.currentTimeMillis();
  double speedMs=gs*MachMath.KT_TO_MS;
  if(machOnline&&windProfile!=null&&Double.isFinite(machTrack)&&gs>=5&&windProfile.usable(machLat,machLon,now)){
   MachMath.Air a=windProfile.airAt(machHeight);
   if(a!=null){
    double tas=MachMath.horizontalAirSpeed(speedMs,machTrack,a.eastMs,a.northMs);
    double windKt=Math.hypot(a.eastMs,a.northMs)/MachMath.KT_TO_MS;
    double dir=(Math.toDegrees(Math.atan2(-a.eastMs,-a.northMs))+360)%360;
    return new MachReading(MachMath.mach(tas,a.kelvin),tas/MachMath.KT_TO_MS,a.kelvin,dir,windKt,"WX EST","Open-Meteo forecast; horizontal TAS; nearest forecast hour");
   }
  }
  double k=MachMath.isaKelvin(machHeight);
  if(!Double.isFinite(k))return unavailableMach("Altitude outside supported ISA estimate");
  return new MachReading(MachMath.mach(speedMs,k),Double.NaN,k,Double.NaN,Double.NaN,"ISA GS","Ground speed divided by ISA speed of sound; wind unknown");
 }
 void maybeWeather(){
  if(!active||page!=4||asiDemo||!machEnabled||!machOnline||machLoading||!speedValid()||!Double.isFinite(machHeight)||!Double.isFinite(machLat)||!Double.isFinite(machLon))return;
  long now=SystemClock.elapsedRealtime();
  boolean moved=Double.isFinite(lastWeatherLat)&&MachMath.distanceKm(machLat,machLon,lastWeatherLat,lastWeatherLon)>=35;
  if(lastWeatherAttempt>0&&now-lastWeatherAttempt<600000&&!(moved&&now-lastWeatherAttempt>=120000))return;
  lastWeatherAttempt=now;lastWeatherLat=machLat;lastWeatherLon=machLon;machLoading=true;weatherStatus="Fetching forecast";
  final int id=++weatherGeneration;final double lat=machLat,lon=machLon;
  new Thread(()->{
   WindsAloft.Profile result=null;try{result=WindsAloft.fetch(lat,lon);}catch(Exception ignored){}
   final WindsAloft.Profile got=result;
   runOnUiThread(()->{
    if(id!=weatherGeneration)return;
    machLoading=false;if(!machOnline)return;
    if(got!=null){windProfile=got;weatherStatus="Forecast received";}else weatherStatus="Forecast unavailable; ISA fallback";
    if(active)face.invalidate();
   });
  },"WindsAloft").start();
 }
 void machMenu(){
  String[] items={machEnabled?"Turn estimated Mach off":"Turn estimated Mach on",machOnline?"Disable online winds":"Enable online winds (optional)","Mach estimate details"};
  new AlertDialog.Builder(this).setTitle("Estimated Mach").setItems(items,(d,i)->{
   if(i==0){machEnabled=!machEnabled;save();face.invalidate();maybeWeather();}
   else if(i==1){
    if(machOnline){machOnline=false;windProfile=null;machLoading=false;weatherGeneration++;weatherStatus="Online winds disabled";save();face.invalidate();}
    else new AlertDialog.Builder(this).setTitle("Online forecast consent").setMessage("Allow Open-Meteo forecast requests using your GPS latitude/longitude rounded to 0.1 degree while this instrument is open? No account or API key. Data is forecast, not measured aircraft air data. You can turn this off anytime.").setPositiveButton("Enable",(a,b)->{machOnline=true;lastWeatherAttempt=0;weatherStatus="Waiting for GPS";save();maybeWeather();face.invalidate();}).setNegativeButton("Cancel",null).show();
   }else machDetails();
  }).setNegativeButton("Close",null).show();
 }
 void machDetails(){
  MachReading a=estimateMach();StringBuilder m=new StringBuilder();
  m.append(a.details).append("\n\n").append(weatherStatus);
  if(Double.isFinite(a.mach))m.append(String.format(Locale.US,"\nEstimated Mach %.3f\nGPS speed %.1f kt\nGPS altitude %.0f ft\nTemperature %.1f °C",a.mach,gs,machHeight*3.280839895,a.tempK-273.15));
  if(Double.isFinite(a.tasKt))m.append(String.format(Locale.US,"\nEstimated horizontal TAS %.1f kt\nWind from %.0f° / %.0f kt",a.tasKt,a.windFrom,a.windKt));
  if("WX EST".equals(a.source)&&windProfile!=null){Calendar valid=Calendar.getInstance(TimeZone.getTimeZone("UTC"));valid.setTimeInMillis(windProfile.validMs);m.append(String.format(Locale.US,"\nForecast valid %tR UTC",valid));}
  m.append("\n\nGPS altitude may use the WGS84 ellipsoid. Estimates omit vertical wind and vertical airspeed. Do not use for navigation or flight control.");
  new AlertDialog.Builder(this).setTitle("Mach estimate details").setMessage(m.toString()).setPositiveButton("OK",null).show();
 }
 double demoSpeed=277.6,demoMach=.78,demoLimit=390,demoLimitAltitude=0;
 int asiLimitMode=1;
 final double[] asiBugs={125,155,210};
 void asiOptions(){
  String[] items={asiDemo?"Use live GPS ground speed":"Start instrument simulation","Speed units",asiNight?"Day illumination":"Night illumination","Set speed reference bugs",asiDemo?"Set simulated speed / Mach":"GPS status","Barber pole reference","Estimated Mach settings"};
  new AlertDialog.Builder(this).setTitle("Airspeed instrument").setItems(items,(d,i)->{
   switch(i){
    case 0:asiDemo=!asiDemo;face.resetAsi();face.invalidate();maybeWeather();break;
    case 1:chooseSpeed();break;
    case 2:asiNight=!asiNight;save();face.invalidate();break;
    case 3:asiBugMenu();break;
    case 4:if(asiDemo)asiDemoControls();else new AlertDialog.Builder(this).setMessage(speedValid()?"GPS ground speed available":"Waiting for a fresh GPS speed fix. Enable location and allow precise location permission.").setPositiveButton("OK",null).show();break;
    case 5:asiLimitMenu();break;
    case 6:machMenu();break;
   }
  }).setNegativeButton("Close",null).show();
 }
 void asiLimitMenu(){
  String[] items={"Off","737-800 ISA reference","Manual reference (knots)"};
  new AlertDialog.Builder(this).setTitle("Barber pole · visual reference only").setSingleChoiceItems(items,asiLimitMode,(d,i)->{asiLimitMode=i;save();face.invalidate();d.dismiss();if(i==2)asiAdjust("Manual reference (knots)",demoLimit,60,400,1,v->{demoLimit=v;save();face.invalidate();});else if(i==1&&asiDemo)asiAdjust("Simulated altitude (ft)",demoLimitAltitude,0,41000,1,v->{demoLimitAltitude=v;save();face.invalidate();});}).setNegativeButton("Close",null).show();
 }
 interface AsiValue {void set(double v);}
 void asiAdjust(String title,double initial,int min,int max,int multiplier,AsiValue update){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(16,0,16,0);
  TextView label=new TextView(this);box.addView(label);SeekBar slider=new SeekBar(this);box.addView(slider);
  slider.setMax((max-min)*multiplier);slider.setProgress((int)Math.round((initial-min)*multiplier));
  label.setText(String.format(Locale.US,"%.2f",initial));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int progress,boolean user){double v=min+progress/(double)multiplier;label.setText(String.format(Locale.US,"%.2f",v));if(user)update.set(v);}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
  new AlertDialog.Builder(this).setTitle(title).setView(box).setPositiveButton("Done",null).show();
 }
 void asiBugMenu(){
  String[] labels=new String[3];for(int i=0;i<3;i++)labels[i]=String.format(Locale.US,"Bug %d: %.0f %s",i+1,asiBugs[i]*AirspeedMath.factor(speedUnit),speedUnits[speedUnit]);
  new AlertDialog.Builder(this).setTitle("Reference markers").setItems(labels,(d,i)->asiAdjust("Bug "+(i+1)+" (knots)",asiBugs[i],60,400,1,v->{asiBugs[i]=v;save();face.invalidate();})).setNegativeButton("Close",null).show();
 }
 void asiDemoControls(){
  new AlertDialog.Builder(this).setTitle("Simulation").setItems(new String[]{"Speed (knots)","Mach × 100","Accelerate / decelerate test"},(d,i)->{
   if(i==0)asiAdjust("Speed (knots)",demoSpeed,0,400,10,v->{face.sweepStart=0;demoSpeed=v;face.invalidate();});
   else if(i==1)asiAdjust("Mach × 100",demoMach*100,0,99,10,v->{demoMach=v/100;face.invalidate();});
   else face.runDemoSweep();
  }).setNegativeButton("Close",null).show();
 }
 Face face; SensorManager sm; LocationManager lm; Handler h=new Handler(); double pressure=Double.NaN,qnh=1013.25,alt=Double.NaN,gps=Double.NaN,gs=Double.NaN,vsi=Double.NaN,last=Double.NaN; long lastT=0,gpsT=0,metT=0,pressureT=0; boolean active=false; boolean useGps=false,auto=true,std=false; int requestId=0; int page=0; int speedUnit=0; final String[] speedUnits={"kt","mph","km/h"}; double speed(){return gs*(speedUnit==1?1.150779448:speedUnit==2?1.852:1.0);} boolean speedValid(){return Double.isFinite(gs)&&gs>=0&&gpsT>0&&SystemClock.elapsedRealtime()-gpsT>=0&&SystemClock.elapsedRealtime()-gpsT<15000;} String speedText(){return (speedValid()?String.format(Locale.US,"%.0f",speed()):"--")+" "+speedUnits[speedUnit];} void cycleSpeed(){speedUnit=(speedUnit+1)%3;save();face.invalidate();} void chooseSpeed(){new AlertDialog.Builder(this).setTitle("Speed units").setSingleChoiceItems(new String[]{"Knots (kt)","Miles per hour (mph)","Kilometres per hour (km/h)"},speedUnit,(d,i)->{speedUnit=i;save();face.invalidate();d.dismiss();}).setNegativeButton("Cancel",null).show();} String airport="EGLL",temp="--",cloud="--",wind="--",vis="--",raw="No METAR",status="Waiting"; final String[] airports={"EGLL","EGSS","LKMT","LKPR","FACT"}; final String[] names={"London Heathrow","London Stansted","Ostrava","Prague","Cape Town"}; final String[] rwys={"09/27 L/R","04/22","04/22","06/24 · 12/30","01/19"};
 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(128);getWindow().getDecorView().setSystemUiVisibility(5894);android.content.SharedPreferences p=getPreferences(0);loadRadar(p);loadTraffic(p);restoreAttitudePrefs(p);loadRoute(p);restoreTripPrefs(p);dmeUnit=DistanceMath.distanceUnit(p.getInt("dmeUnit",0));dmeDecimals=DistanceMath.decimalPlaces(p.getInt("dmeDecimals",1));page=Math.max(0,Math.min(12,p.getInt("page",0)));if(page==2)page=3;vsiRange=com.dme.aviation.instrument.VsiMath.range(p.getInt("vsiRange",2000));asiNight=p.getBoolean("asiNight",false);attitudeNight=p.getBoolean("attitudeNight",false);attitudeIls=p.getBoolean("attitudeIls",true);ilsFlicker=p.getBoolean("ilsFlicker",true);observedAirport=p.getString("observedAirport","");observedId=p.getString("observedId","");approachSimActive=p.getBoolean("approachSimActive",false);runwayObserver=p.getBoolean("runwayObserver",false);distanceMode=Math.max(0,Math.min(7,p.getInt("distanceMode",p.getBoolean("dmeNdb",false)?1:0)));vorKey=p.getString("vorKey","");loadFixes(p);for(int i=0;i<2;i++){if(p.getBoolean("waypointAdjusted"+i,false)){double la=Double.longBitsToDouble(p.getLong("waypointLat"+i,0)),lo=Double.longBitsToDouble(p.getLong("waypointLon"+i,0));if(DistanceMath.position(la,lo)){waypointLat[i]=la;waypointLon[i]=lo;waypointAdjusted[i]=true;}}}ndbKey=p.getString("ndbKey","");machEnabled=p.getBoolean("machEnabled",true);machOnline=p.getBoolean("machOnline",false);demoLimit=Math.max(60,Math.min(400,p.getFloat("asiLimit",390)));asiLimitMode=Math.max(0,Math.min(2,p.getInt("asiLimitMode",1)));demoLimitAltitude=Math.max(0,Math.min(41000,p.getFloat("asiLimitAltitude",0)));for(int i=0;i<3;i++)asiBugs[i]=Math.max(60,Math.min(400,p.getFloat("asiBug"+i,(float)asiBugs[i])));speedUnit=Math.max(0,Math.min(2,p.getInt("speedUnit",0)));airport=p.getString("airport","EGLL");qnh=Double.longBitsToDouble(p.getLong("qnh",Double.doubleToLongBits(1013.25)));auto=p.getBoolean("auto",true);std=p.getBoolean("std",false);useGps=p.getBoolean("gps",false);face=new Face();setContentView(face);if(!observedAirport.isEmpty()&&!observedId.isEmpty())loadObservedRunways(observedAirport,false);if(!ndbKey.isEmpty())loadNdb(ndbKey,true);if(!vorKey.isEmpty())loadVor(vorKey,true,false);sm=(SensorManager)getSystemService(SENSOR_SERVICE);lm=(LocationManager)getSystemService(LOCATION_SERVICE);if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0)requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},1);}
 void save(){android.content.SharedPreferences.Editor ed=getPreferences(0).edit();ed.putInt("dmeUnit",dmeUnit).putInt("dmeDecimals",dmeDecimals).putBoolean("attitudePowered",attitudePowered).putInt("gyroRundownSeconds",gyroRundownSeconds);double[] mount=attitude.mount();for(int j=0;j<mount.length;j++)ed.putLong("attMount"+j,Double.doubleToLongBits(mount[j]));for(int i=0;i<2;i++){ed.putBoolean("waypointAdjusted"+i,waypointAdjusted[i]).putLong("waypointLat"+i,Double.doubleToLongBits(waypointLat[i])).putLong("waypointLon"+i,Double.doubleToLongBits(waypointLon[i]));}ed.putInt("page",page).putInt("vsiRange",vsiRange).putInt("speedUnit",speedUnit).putString("airport",airport).putLong("qnh",Double.doubleToLongBits(qnh)).putBoolean("std",std).putBoolean("auto",auto).putBoolean("gps",useGps).putBoolean("asiNight",asiNight).putBoolean("attitudeNight",attitudeNight).putBoolean("attitudeIls",attitudeIls).putBoolean("runwayObserver",runwayObserver).putBoolean("ilsFlicker",ilsFlicker).putString("observedAirport",observedAirport).putString("observedId",observedId).putBoolean("approachSimActive",approachSimActive).putBoolean("dmeNdb",distanceMode==1).putInt("distanceMode",distanceMode).putString("vorKey",vorKey).putString("fixKey",fixKey).putString("ndbKey",ndbKey).putBoolean("machEnabled",machEnabled).putBoolean("machOnline",machOnline).putInt("asiLimitMode",asiLimitMode).putFloat("asiLimitAltitude",(float)demoLimitAltitude).putFloat("asiLimit",(float)demoLimit).putFloat("asiBug0",(float)asiBugs[0]).putFloat("asiBug1",(float)asiBugs[1]).putFloat("asiBug2",(float)asiBugs[2]).apply();}
 Runnable tick=new Runnable(){public void run(){maybeWeather();face.invalidate();h.postDelayed(this,1000);}}; Runnable refresh=new Runnable(){public void run(){fetch();h.postDelayed(this,1800000);}};
 protected void onResume(){super.onResume();active=true;pressureT=0;lastT=0;vsi=Double.NaN;getWindow().getDecorView().setSystemUiVisibility(5894);Sensor s=sm.getDefaultSensor(Sensor.TYPE_PRESSURE);if(s!=null)sm.registerListener(this,s,SensorManager.SENSOR_DELAY_NORMAL);startGps();startAttitude();startSlip();updateHeadingSensor();h.post(tick);h.post(refresh);}
 protected void onPause(){super.onPause();if(hsiEdit)lockHsi();active=false;stopHeadingSensor();if(returnNav!=null)returnNav.resetEvidence();stopGnss();routeProximity.reset();suspendSlip();suspendAttitude();cancelNearest();face.resetAnimation();face.resetAsi();gs=Double.NaN;gpsT=0;sm.unregisterListener(this);lm.removeUpdates(this);h.removeCallbacks(tick);h.removeCallbacks(refresh);save();}
 void startGps(){if(!active)return;try{if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0){lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);startGnss();}}catch(Exception e){}}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);startGps();}
 public void onLocationChanged(Location l){
  long fixMs=l.getElapsedRealtimeNanos()/1000000L;
  long age=SystemClock.elapsedRealtime()-fixMs;
  if(age<0||age>=15000)return;
  gps=l.hasAltitude()?l.getAltitude()*3.280839895:Double.NaN;
  observerMsl=Double.NaN;observerMslAcc=Double.NaN;
  if(Build.VERSION.SDK_INT>=34&&l.hasMslAltitude()&&l.hasMslAltitudeAccuracy()){observerMsl=l.getMslAltitudeMeters();observerMslAcc=l.getMslAltitudeAccuracyMeters();}
  gs=l.hasSpeed()?l.getSpeed()/MachMath.KT_TO_MS:Double.NaN;gpsT=fixMs;
  machLat=l.getLatitude();machLon=l.getLongitude();gpsAccuracy=l.hasAccuracy()?l.getAccuracy():Float.POSITIVE_INFINITY;
  magDeclination=new GeomagneticField((float)machLat,(float)machLon,l.hasAltitude()?(float)l.getAltitude():0f,System.currentTimeMillis()).getDeclination();
  if(active&&hsiTarget())trackReading(SystemClock.elapsedRealtime());
  if(active&&!manualHsi()&&distanceMode==7&&returnNav!=null&&returnNav.sample(machLat,machLon,gpsAccuracy,age,fixMs)){saveTripPrefs();if(returnNav.target()==null)notice("Trip return complete");}
  if(active&&!manualHsi()&&distanceMode==6&&routeAutoNext&&routeProximity.sample(route,machLat,machLon,gpsAccuracy,age,fixMs)){saveRoute();notice("FMC next waypoint: "+route.target().name);}
  if(nearestBusy&&nearestWaitingFix&&recentPosition())beginNearest(requestId);
  machHeight=l.hasAltitude()?l.getAltitude():Double.NaN;
  if(Build.VERSION.SDK_INT>=34&&l.hasMslAltitude())machHeight=l.getMslAltitudeMeters();
  if(l.hasVerticalAccuracy()&&l.getVerticalAccuracyMeters()>250&&!(Build.VERSION.SDK_INT>=34&&l.hasMslAltitude()))machHeight=Double.NaN;
  machTrack=l.hasBearing()&&(!l.hasBearingAccuracy()||l.getBearingAccuracyDegrees()<=35)?l.getBearing():Double.NaN;
  machSpeedReliable=!l.hasSpeedAccuracy()||l.getSpeedAccuracyMetersPerSecond()<=15;
  radarOrientation.observeTrack(machTrack,radarTrackValid());
  maybeWeather();face.invalidate();
 }public void onProviderEnabled(String p){}public void onProviderDisabled(String p){gnssQuality.clear();gs=Double.NaN;gpsT=0;face.invalidate();}public void onStatusChanged(String p,int s,Bundle b){}
 public void onAccuracyChanged(Sensor s,int a){} public void onSensorChanged(SensorEvent e){if(e.sensor.getType()==Sensor.TYPE_ACCELEROMETER){if(active&&slipSensor!=null&&e.sensor==slipSensor&&e.values.length>=3&&slipBall.update(e.values[0],e.values[1],e.values[2],e.timestamp)&&page==5)face.invalidate();return;}if(e.sensor.getType()!=Sensor.TYPE_PRESSURE){attitudeSample(e);return;}long now=SystemClock.elapsedRealtime();double sample=e.values[0];if(!Double.isFinite(sample)||sample<=0)return;double dt=(now-pressureT)/1000.0;if(pressureT==0||dt>5||dt<0){lastT=0;vsi=Double.NaN;}pressure=pressureT==0||Double.isNaN(pressure)||dt>5?sample:pressure+(sample-pressure)*(-Math.expm1(-Math.max(0,dt)/0.8));pressureT=now;double a=44330*(1-Math.pow(pressure/qnh,.190263))*3.280839895;long t=SystemClock.elapsedRealtime();if(t-lastT>=1000){if(lastT>0&&t-lastT<10000){double v=(a-last)*60000/(t-lastT);vsi=Double.isNaN(vsi)?v:.15*v+.85*vsi;}last=a;lastT=t;}alt=a;face.invalidate();}
 boolean nearestBusy=false,nearestWaitingFix=false;float gpsAccuracy=Float.POSITIVE_INFINITY;
 boolean recentPosition(){long age=SystemClock.elapsedRealtime()-gpsT;return gpsT>0&&age>=0&&age<15000&&gpsAccuracy<=1000&&Double.isFinite(machLat)&&Double.isFinite(machLon);}
 void notice(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 void cancelNearest(){if(nearestBusy){nearestBusy=false;nearestWaitingFix=false;requestId++;}}
 void nearestQnh(){
  if(nearestBusy){notice("Nearest METAR search already running");return;}
  if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=0){notice("Allow precise GPS location, then hold QNH again");requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},1);return;}
  final int id=++requestId;nearestBusy=true;nearestWaitingFix=!recentPosition();face.editQ=false;face.invalidate();
  if(nearestWaitingFix){
   notice("Waiting for GPS position");startGps();
   h.postDelayed(()->{if(nearestBusy&&nearestWaitingFix&&id==requestId){cancelNearest();notice("No GPS fix. QNH unchanged.");face.invalidate();}},20000);
  }else beginNearest(id);
 }
 void beginNearest(int id){
  if(!nearestBusy||id!=requestId||!recentPosition())return;
  nearestWaitingFix=false;final double lat=machLat,lon=machLon;notice("Finding nearest fresh METAR");
  new Thread(()->{
   MetarLookup.Report candidate=null;boolean error=false;
   try{candidate=MetarLookup.nearest(lat,lon);}catch(Exception e){error=true;}
   final MetarLookup.Report got=candidate;final boolean failed=error;
   runOnUiThread(()->{
    if(!nearestBusy||id!=requestId)return;
    nearestBusy=false;
    if(!active)return;
    if(failed||got==null||!MetarLookup.fresh(got.observed,System.currentTimeMillis())){
     notice(failed?"METAR unavailable. QNH unchanged.":"No fresh METAR within 250 km. QNH unchanged.");face.invalidate();return;
    }
    airport=got.icao;raw=got.raw;metT=got.observed;temp=got.temp;wind=got.wind;vis=got.visibility;cloud=got.cloud;
    status="Nearest METAR";auto=true;std=false;
    applyMetarQ(got.qnh,got.icao,got.observed);
    notice(String.format(Locale.US,"%s %.0f km | QNH %.1f hPa",airport,got.km,qnh));
   });
  },"NearestMETAR").start();
 }
 void changeQ(double q){if(Double.compare(qnh,q)!=0){lastT=0;vsi=Double.NaN;}qnh=q;if(!Double.isNaN(pressure))alt=44330*(1-Math.pow(pressure/qnh,.190263))*3.280839895;save();face.invalidate();}
 int index(){for(int i=0;i<airports.length;i++)if(airports[i].equals(airport))return i;return -1;}
 String airportName(){int i=index();return i<0?"METAR station":names[i];}
 String runway(){int i=index();return i<0?"--":rwys[i];}
 void fetch(){if(nearestBusy)return;final int id=++requestId;final String a=airport;status="Fetching";new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL("https://aviationweather.gov/api/data/metar?ids="+a+"&format=json").openConnection();c.setRequestProperty("User-Agent","DME-Aviation/5.9 (personal METAR instrument)");c.setConnectTimeout(12000);c.setReadTimeout(12000);String body;try(java.io.InputStream in=c.getInputStream();java.util.Scanner sc=new java.util.Scanner(in,"UTF-8")){body=sc.useDelimiter("\\A").hasNext()?sc.next():"";}finally{c.disconnect();}JSONObject j=new JSONArray(body).getJSONObject(0);double q=MetarLookup.qnh(j.optString("rawOb",""));long time=j.optLong("obsTime",0)*1000;String t=j.optString("temp","--")+"°C",w=j.optString("wdir","--")+"° / "+j.optString("wspd","--")+" kt",v=j.optString("visib","--")+" SM",cl="--";JSONArray cs=j.optJSONArray("clouds");if(cs!=null&&cs.length()>0){JSONObject o=cs.getJSONObject(0);cl=o.optString("cover")+" "+o.optString("base","");}final String cc=cl;runOnUiThread(()->{if(id!=requestId||!airport.equals(a))return;temp=t;wind=w;vis=v;cloud=cc;raw=j.optString("rawOb","--");metT=time;status="METAR";if(auto&&MetarLookup.validQ(q)&&MetarLookup.fresh(time,System.currentTimeMillis()))applyMetarQ(q,a,time);face.invalidate();});}catch(Exception e){runOnUiThread(()->{if(id==requestId&&airport.equals(a)){status="METAR unavailable";face.invalidate();}});}}).start();}
 void airports(){
  String[] choices=new String[airports.length+2];choices[0]="Nearest METAR / auto QNH";choices[1]="Manual QNH / STD";
  System.arraycopy(airports,0,choices,2,airports.length);
  new AlertDialog.Builder(this).setTitle("Airport / QNH").setItems(choices,(d,i)->{
   if(i==0){nearestQnh();return;}if(i==1){cancelNearest();baro();return;}
   cancelNearest();airport=airports[i-2];metT=0;temp=cloud=wind=vis="--";raw="No METAR";save();fetch();
  }).show();
 }
 String mode(){return nearestBusy?"FIND":auto?"AUTO":std?"STD":"MAN";}
 void manual(double v){cancelNearest();auto=false;std=false;appliedMetarStation="";appliedMetarTime=0;changeQ(Math.max(850,Math.min(1100,Math.round(v*10)/10.0)));}
 void automatic(){cancelNearest();face.editQ=false;auto=true;std=false;save();face.invalidate();fetch();}
 void baro(){LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(20,0,20,0);TextView info=new TextView(this);info.setText(airport+" · "+mode()+" · "+face.age());layout.addView(info);final EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(8194);e.setText(String.format(Locale.US,"%.2f",qnh));layout.addView(e);LinearLayout buttons=new LinearLayout(this);for(final double step:new double[]{-1,-.1,.1,1}){Button b=new Button(this);b.setText(String.format(Locale.US,"%+.1f",step));b.setTextSize(12);buttons.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->{try{manual(Double.parseDouble(e.getText().toString())+step);e.setText(String.format(Locale.US,"%.1f",qnh));info.setText(airport+" · MAN");}catch(Exception ex){}});}layout.addView(buttons);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("BARO / QNH hPa").setView(layout).setPositiveButton("SET",null).setNegativeButton("AUTO",(d,w)->automatic()).setNeutralButton("STD",(d,w)->{auto=false;std=true;appliedMetarStation="";appliedMetarTime=0;changeQ(1013.25);}).create();dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(b->{try{double q=Double.parseDouble(e.getText().toString());if(!Double.isNaN(q)&&q>=850&&q<=1100){manual(q);dialog.dismiss();return;}}catch(Exception ex){}e.setError("850–1100 hPa");}));dialog.show();}
 class Face extends View {
 double shownSpeed=Double.NaN,shownMach=Double.NaN,shownLimit=Double.NaN;long asiFrame=0,sweepStart=0;boolean lastDemo=false;
 void resetAsi(){shownSpeed=shownMach=shownLimit=Double.NaN;asiFrame=0;sweepStart=0;}
 void runDemoSweep(){sweepStart=SystemClock.elapsedRealtime();invalidate();}
 void asi(){
  long now=SystemClock.elapsedRealtime();
  if(asiDemo&&sweepStart>0){
   double t=(now-sweepStart)/1000.0;
   if(t>=16){sweepStart=0;demoSpeed=60;}else demoSpeed=60+320*(1-Math.abs(t/8-1));
  }
  double target=asiDemo?demoSpeed:speedValid()?gs:Double.NaN;
  MachReading est=asiDemo?null:estimateMach();
  double targetMach=asiDemo?demoMach:est.mach;
  String machSource=asiDemo?"SIM":!machEnabled?"OFF":est.source;
  double dt=(now-asiFrame)/1000.0;
  if(asiFrame==0||lastDemo!=asiDemo){shownSpeed=target;shownMach=targetMach;}
  else{shownSpeed=AirspeedMath.approach(shownSpeed,target,dt,.005);shownMach=AirspeedMath.approach(shownMach,targetMach,dt,.00005);}
  double targetLimit=asiLimitMode==0?Double.NaN:asiLimitMode==2?demoLimit:AirspeedMath.reference737(asiDemo?demoLimitAltitude/3.280839895:speedValid()?machHeight:Double.NaN);
  shownLimit=asiFrame==0||lastDemo!=asiDemo?targetLimit:AirspeedMath.approach(shownLimit,targetLimit,dt,.005);
  String referenceLabel=asiLimitMode==0?"":asiLimitMode==2?"MAN REF":Double.isFinite(targetLimit)?"737 REF / ISA":"737 REF / NO ALT";
  lastDemo=asiDemo;asiFrame=now;
  asiDial.draw(c,shownSpeed,shownMach,speedUnit,asiDemo,asiNight,asiBugs,shownLimit,!speedValid(),machSource,referenceLabel);
  if(active&&((Double.isFinite(targetLimit)&&Math.abs(shownLimit-targetLimit)>=.005)||sweepStart>0||(Double.isFinite(target)&&Math.abs(shownSpeed-target)>=.005)||(Double.isFinite(targetMach)&&Math.abs(shownMach-targetMach)>=.00005)))postInvalidateOnAnimation();
 }
 Canvas c;Paint p=new Paint(3);float downX,downY; boolean editQ=false,turning=false,knobGesture=false,moved=false; long downTime; float maxMove; double angle0,rotation,baseQ; int white=Color.WHITE,cream=0xfff2dfa0,blue=0xff609ac0,orange=0xffff963d,gray=0xffa5b6c4;Face(){super(Main.this);}void color(int v){p.setColor(v);p.setStyle(Paint.Style.FILL);p.setShader(null);}void txt(String s,float x,float y,float z,int col,boolean bold){color(col);p.setTypeface(Typeface.create("sans-serif-condensed",bold?1:0));p.setTextSize(z);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}void line(float x,float y,float X,float Y,float w,int col){color(col);p.setStrokeWidth(w);c.drawLine(x,y,X,Y,p);}void rect(float x,float y,float X,float Y,float r,int col){color(col);c.drawRoundRect(x,y,X,Y,r,r,p);}void ring(float x,float y,float r,float w,int col){color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}void ticks(float x,float y,float r,int n,int col,boolean nums){for(int i=0;i<n;i++){double a=i*Math.PI*2/n;float s=(float)Math.sin(a),co=(float)Math.cos(a),len=i%(n/10)==0?15:7;line(x+s*(r-len),y-co*(r-len),x+s*r,y-co*r,i%(n/10)==0?3:1.5f,col);if(nums&&i%(n/10)==0)txt(""+(i/(n/10)),x+s*(r-30),y-co*(r-30)+7,23,col,false);}}String num(double a){return Double.isNaN(a)?"----":String.format(Locale.US,"%,.0f",a);}final AltitudeDrumMotion altitudeDrums=new AltitudeDrumMotion();long drumFrameT=0;double shownAlt=Double.NaN;long frameT=0;boolean priorGps=false;void resetAnimation(){shownAlt=Double.NaN;frameT=0;altitudeDrums.reset();drumFrameT=0;}double targetAltitude(){return useGps?(gpsT>0&&SystemClock.elapsedRealtime()-gpsT>=0&&SystemClock.elapsedRealtime()-gpsT<15000?gps:Double.NaN):alt;}double a(){return shownAlt;}void animateAltitude(){double target=targetAltitude();long now=SystemClock.elapsedRealtime();if(!Double.isFinite(target)||!Double.isFinite(shownAlt)||frameT==0||priorGps!=useGps){shownAlt=target;altitudeDrums.reset();drumFrameT=0;}else{double dt=Math.min(0.1,Math.max(0,(now-frameT)/1000.0));double difference=target-shownAlt;shownAlt=Math.abs(difference)<0.05?target:shownAlt+difference*(-Math.expm1(-dt/(editQ?0.10:0.24)));}frameT=now;priorGps=useGps;if(active&&Double.isFinite(target)&&Math.abs(target-shownAlt)>=0.05)postInvalidateOnAnimation();}String q(){return String.format(Locale.US,"%.1f",qnh);}String age(){return metT==0?status:Math.max(0,(System.currentTimeMillis()-metT)/60000)+" min ago";}
 boolean portraitCdu(){return page==7&&getHeight()>getWidth()*1.35;}
 protected void onDraw(Canvas cv){super.onDraw(cv);if(!needsHeadingSensor()&&headingSensor!=null)stopHeadingSensor();if(page<4)animateAltitude();c=cv;c.save();float panelHeight=page==10?RadarPhonePanel.height(getWidth(),getHeight()):portraitCdu()?770:480;float scale=Math.min(getWidth()/480f,getHeight()/panelHeight);c.translate((getWidth()-480*scale)/2,(getHeight()-panelHeight*scale)/2);c.scale(scale,scale);color(Color.BLACK);c.drawColor(Color.BLACK);if(page==10){drawRadar(panelHeight);c.restore();return;}color(0xff10161b);p.setShader(new RadialGradient(240,220,240,new int[]{0xff18242c,0xff050709},null,Shader.TileMode.CLAMP));c.drawCircle(240,240,238,p);p.setShader(null);ring(240,240,232,3,0xff3b454d);if(page==0)vintage();else if(page==1)modern();else if(page==3)drawPfd();else if(page==4)asi();else if(page==5)drawAttitude();else if(page==6)drawDistance();else if(page==7)drawRoute();else if(page==8)drawTripPlot();else if(page==9)drawHsi();else if(page==11)drawRmi();else if(page==12)drawVsi();else vintage();if(!portraitCdu())for(int i=0,j=0;i<13;i++){if(i==2)continue;color(i==page?orange:0xff56616c);c.drawCircle(163+j++*14,page==0?462:page>=4?452:448,3,p);}c.restore();}
 final com.dme.aviation.instrument.PfdDial pfd=new com.dme.aviation.instrument.PfdDial();
 final com.dme.aviation.instrument.PfdMath.SpeedTrend pfdTrend=new com.dme.aviation.instrument.PfdMath.SpeedTrend();
 final com.dme.aviation.instrument.PfdMath.DisplayMotion pfdMotion=new com.dme.aviation.instrument.PfdMath.DisplayMotion();
 void drawPfd(){
  long now=SystemClock.elapsedRealtime();
  double speed=speedValid()&&machSpeedReliable?gs:Double.NaN;
  double baro=pressureT>0&&now>=pressureT&&now-pressureT<=5000?alt:Double.NaN;
  double rate=com.dme.aviation.instrument.VsiMath.fresh(now,pressureT,lastT,vsi)?vsi:Double.NaN;
  AttitudeMath.Reading live=attitudePowered&&!attitudeDemo&&attitudeStart>0&&now-attitudeStart>=AttitudeMath.STARTUP_SECONDS*1000&&!caging(now)?attitude.reading(SystemClock.elapsedRealtimeNanos()):null;
  boolean moving=pfdMotion.update(speed,baro,now);
  double mag=currentMagHeading();pfd.draw(c,live,pfdMotion.speed(),pfdTrend.update(speed,gpsT,now),pfdMotion.altitude(),com.dme.aviation.instrument.PfdMath.altitudeTrend(rate),rate,Double.isFinite(mag)?mag:radarTrackValid()?machTrack:Double.NaN,Double.isFinite(mag)?"MAG":"TRK",q(),metarLed());
  if(active&&moving)postInvalidateOnAnimation();
 }
 void drawAttitude(){
  long now=SystemClock.elapsedRealtime();
  AttitudeMath.Reading live=attitude.reading(SystemClock.elapsedRealtimeNanos());
  double elapsed=(now-attitudeStart)/1000.0;
  boolean starting=active&&attitudeStart>0&&elapsed<AttitudeMath.STARTUP_SECONDS;
  boolean cage=active&&caging(now);
  AttitudeMath.Reading reading=cage?AttitudeMath.cageMotion((now-cageStart)/1000.0,cagePrior,live):starting?AttitudeMath.spinUp(elapsed,live):attitudeDemo?AttitudeMath.demo((now-attitudeDemoStart)/1000.0):live;
  double downTime=gyroOffAt==0?gyroActiveRundown:(now-gyroOffAt)/1000.0;
  boolean runningDown=!attitudePowered&&downTime<gyroActiveRundown;
  if(!attitudePowered){reading=AttitudeMath.rundown(downTime,gyroOffPose,gyroActiveRundown);starting=false;cage=false;}
  lastAttitudeDisplay=reading;
  boolean approach=approachSimActive&&observedRunway!=null;
  boolean routeObs=attitudePowered&&!attitudeDemo&&attitudeIls&&(approach||hsiTarget());
  boolean obs=routeObs;
  RunwayObservation.Reading rr=obs?(approach?runwayReading(now):trackReading(now).needles()):null;
  double testSeconds=cage?(now-cageStart)/1000.0:starting?elapsed:Double.NaN;
  attitudeDial.draw(c,reading,attitudeNight,attitudeDemo,starting,cage,attitudeIls,(now-attitudeDemoStart)/1000.0,live==null?(attitudeSensor==null?"NO SENSOR":"WAITING"):attitudeSource,obs,rr,routeObs?((approach||runwayLinked())?observedAirport+" "+observedId:distanceMode==7?"RETURN TRACK":distanceMode==6?"FMC TRACK":"DME "+dmeTarget().label):"",testSeconds,attitudePowered,runningDown,ilsFlicker,dhTestUntil>now,attitudePowered?elapsed:downTime,attitudeDemo||(live!=null&&Double.isFinite(live.bank)),attitudeDemo?com.dme.aviation.instrument.SlipBallMath.demo((now-attitudeDemoStart)/1000.0):slipBall.reading(SystemClock.elapsedRealtimeNanos(),attitude.mount()));
  if(active&&(starting||cage||attitudeDemo||runningDown||dhTestUntil>now))postInvalidateOnAnimation();
 }
 void drawRoute(){
  if(portraitCdu()){cduPanel.draw(c,cduScreen(),routeScratch,route.ready()&&route.target()==null,cduBrightness);return;}
  long now=SystemClock.elapsedRealtime();RoutePlan.Point t=route.target();long age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  double nm=t==null?Double.NaN:distanceTo(t.lat,t.lon,now);
  routeDial.draw(c,route,nm,RoutePlan.bearing(machLat,machLon,t,gpsAccuracy,age),route.totalRemaining(machLat,machLon,gpsAccuracy,age),attitudeNight);
 }
 void drawRadar(float panelHeight){
  long now=SystemClock.elapsedRealtime();
  if(radarStormDemo){
   int r=RadarViewport.range(radarRangeIndex);
   double msl=freshDistanceFix()&&Double.isFinite(observerMsl)&&observerMslAcc<=100?Math.round(observerMsl/100)*100:3048;
   String st="SIM • "+Math.round(msl*3.28084)+" FT "+(freshDistanceFix()&&Double.isFinite(observerMsl)&&observerMslAcc<=100?"GPS":"SCENARIO");
   RadarData.Frame f=stormFrame(r,msl);
   radarPhonePanel.draw(c,panelHeight,f,false,r,radarPan,0,0,"SIM",radarTilt,msl,false,now,true,true,st,0,0,Double.NaN,Double.NaN,Collections.emptyList(),"FICTIONAL STORM CELLS",false,RadarOrientation.TRACK);
   if(active)postInvalidateDelayed(65);return;
  }
  refreshRadar(now);refreshTraffic(now);
  int range=RadarViewport.range(radarRangeIndex);boolean fix=freshDistanceFix();updateHeadingSensor();double compassTrue=fix?HeadingMath.trueAngle(currentMagHeading(),magDeclination):Double.NaN;
  double hd=radarOrientation.update(radarOrientationMode,now,machTrack,radarTrackValid(),compassTrue);
  double forward=Double.NaN;String orient=radarOrientation.label;
  if(radarOrientationMode==RadarOrientation.NORTH){forward=radarTrackValid()?machTrack:Double.isFinite(compassTrue)?compassTrue:radarOrientation.heldTrack();orient=radarTrackValid()?"NORTH / TRK":Double.isFinite(compassTrue)?"NORTH / HDG":Double.isFinite(forward)?"NORTH / HOLD":"NORTH / WAIT";}
  else if(!orient.contains("WAIT"))forward=hd;
  RadarData.Frame frame=radarFrame;String status=radarStatus;
  if(!radarEnabled){frame=null;status="STANDBY / TAP TO ENABLE";}
  else if(!fix){frame=null;status="NO FRESH GPS";}
  else if(frame!=null&&frame.valid>0){
   double moved=DistanceMath.nm(machLat,machLon,frame.lat,frame.lon,0,0);
   if(!RadarViewport.covers(range,frame.range,moved)){frame=null;status=radarFailed?radarStatus:radarBusy?"LOADING "+range+" NM":"REQUEST "+range+" NM QUEUED";}
   else if(!radarTerrain&&(System.currentTimeMillis()-frame.dataTime>30*60000L||System.currentTimeMillis()<frame.dataTime-60000L)){frame=null;status="STALE WX / WAIT";}
   else if(radarBusy)status="UPDATING SNAPSHOT";else if(!frame.error.isEmpty())status=frame.error;else if(status.isEmpty()||status.equals("LAYER CHANGED")||status.equals("RANGE CHANGED"))status=radarTerrain?"REAL ELEVATION / SNAPSHOT":"SNAPSHOT / GREY = UNKNOWN";
  }else if(radarBusy)status="LOADING "+range+" NM";else if(!radarFailed)status="REQUEST "+range+" NM QUEUED";
  SharedTarget t=dmeTarget();double bearing=frame==null||t==null?Double.NaN:HeadingMath.bearing(machLat,machLon,t.lat,t.lon,gpsAccuracy,now-gpsT),distance=frame==null||t==null?Double.NaN:t.distance(machLat,machLon,gpsAccuracy,now-gpsT);
  long wall=System.currentTimeMillis();ArrayList<RadarDial.Contact> contacts=trafficContacts(wall,fix,range);
  final double sectorForward=forward;contacts.removeIf(t0->!RadarViewport.inSector(t0.distance,t0.bearing,sectorForward,range));
  if(!radarTerrain&&frame!=null&&frame.valid>0)status+=" • WX "+Math.max(0,(wall-frame.dataTime)/60000)+"m";
  radarPhonePanel.draw(c,panelHeight,frame,radarTerrain,range,radarPan,hd,forward,orient,radarTilt,fix&&observerMslAcc<=100?observerMsl:Double.NaN,radarBeam,now,radarEnabled,fix,status,machLat,machLon,bearing,distance,contacts,trafficLabel(wall,fix,range,contacts.size()),trafficEnabled,radarOrientationMode);
  if(active&&radarEnabled)postInvalidateDelayed(65);
 }

 double vsiNeedle=Double.NaN;long vsiFrame=0;
 void drawVsi(){
  long now=SystemClock.elapsedRealtime();
  double rate=com.dme.aviation.instrument.VsiMath.fresh(now,pressureT,lastT,vsi)?vsi:Double.NaN;
  double dt=(now-vsiFrame)/1000.0;
  if(!Double.isFinite(rate)||!Double.isFinite(vsiNeedle)||vsiFrame==0||dt>1||dt<0)vsiNeedle=rate;
  else vsiNeedle+= (rate-vsiNeedle)*(-Math.expm1(-Math.min(.1,dt)/.20));
  vsiFrame=now;
  vsiDial.draw(c,rate,vsiNeedle,vsiRange,attitudeNight);
  if(active&&Double.isFinite(rate)&&Math.abs(vsiNeedle-rate)>1)postInvalidateOnAnimation();
 }
 void drawRmi(){
  long now=SystemClock.elapsedRealtime(),age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  updateHeadingSensor();
  double hd=currentMagHeading();boolean magnetic=freshDistanceFix()&&Double.isFinite(hd)&&Double.isFinite(magDeclination);
  double ref=magnetic?hd:radarTrackValid()?machTrack:Double.NaN,variation=magnetic?magDeclination:0;
  double vor=vorTarget==null?Double.NaN:HeadingMath.bearing(machLat,machLon,vorTarget.lat,vorTarget.lon,gpsAccuracy,age);
  double ndb=ndbTarget==null?Double.NaN:HeadingMath.bearing(machLat,machLon,ndbTarget.lat,ndbTarget.lon,gpsAccuracy,age);
  double approach=approachSimActive&&observedRunway!=null?HeadingMath.bearing(machLat,machLon,observedRunway.lat,observedRunway.lon,gpsAccuracy,age):Double.NaN;
  rmiDial.draw(c,ref,HeadingMath.magnetic(vor,variation),HeadingMath.magnetic(ndb,variation),HeadingMath.magnetic(approach,variation),approachSimActive?observedAirport+" "+observedId:"",vorTarget==null?"--":vorTarget.ident,ndbTarget==null?"--":ndbTarget.ident,magnetic,attitudeNight);
 }
 void drawQnhLed(float x,float y){
  int state=metarLed();
  color(0xff171c1b);c.drawCircle(x,y,7,p);
  color(state==2?0xff31ec59:state==1?0xffffa43a:0xff34413a);c.drawCircle(x,y,4.7f,p);
  if(state==2){color(0xffb0ffc2);c.drawCircle(x-1.6f,y-1.6f,1.3f,p);}
 }
 void drawHsi(){
  long now=SystemClock.elapsedRealtime(),age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  SharedTarget t=dmeTarget();double nm=t==null?Double.NaN:t.distance(machLat,machLon,gpsAccuracy,age),total=Double.NaN;
  String label=t==null?(distanceMode==7&&returnNav!=null?"RETURN COMPLETE":"TAP TO SELECT DME"):t.label;
  if(t!=null&&distanceMode==7)total=returnNav.remaining(machLat,machLon,gpsAccuracy,age);
  else if(t!=null&&distanceMode==6)total=route.totalRemaining(machLat,machLon,gpsAccuracy,age);
  double tr=freshDistanceFix()&&machSpeedReliable&&gs>=3?machTrack:Double.NaN;
  updateHeadingSensor();
  double reference=hsiMag?currentMagHeading():tr;
  double variation=hsiMag?(freshDistanceFix()?magDeclination:Double.NaN):0;
  double bearing=t==null?Double.NaN:HeadingMath.bearing(machLat,machLon,t.lat,t.lon,gpsAccuracy,age);
  hsiDial.draw(c,trackReading(now),reference,nm,total,dmeUnit,dmeDecimals,label,attitudeNight,manualHsi(),hsiEdit,hsiMag,variation,hsiBearing,bearing);
 }
 void drawTripPlot(){
  long now=SystemClock.elapsedRealtime();TripLog.Trip t=refreshPlot(now);
  TripLog.Return r=returnTripId.equals(plotTripId)?returnNav:null;
  double nm=r==null?Double.NaN:TripLog.distance(machLat,machLon,r.target(),gpsAccuracy,gpsT<=0?Long.MAX_VALUE:now-gpsT);
  tripDial.draw(c,t,tripRecording(),r,machLat,machLon,freshDistanceFix(),tripEta(nm,now),attitudeNight);
 }
 void drawDistance(){
  long now=SystemClock.elapsedRealtime(),age=gpsT<=0?Long.MAX_VALUE:now-gpsT;
  SharedTarget t=dmeTarget();String label="SELECT TARGET",source="GPS HORIZONTAL",detail="NO TARGET";
  double nm=Double.NaN;
  if(t!=null){nm=t.distance(machLat,machLon,gpsAccuracy,age);label=t.label;source=t.source;detail=t.mode==7?"ETA "+tripEta(nm,now)+"  HH:MM":t.detail;if(label.length()>21)label=label.substring(0,21);if(detail.length()>32)detail=detail.substring(0,32);if(!Double.isFinite(nm))detail="NO FRESH GPS";}
  else if(distanceMode==6){source="FMC ROUTE";detail="EXEC ROUTE FIRST";}
  else if(distanceMode==7){source="TRIP RETURN";label=returnNav==null?"CHOOSE TRIP":"RETURN COMPLETE";detail=returnNav==null?"OPEN PLOTTER":"ALL RECORDED POINTS VISITED";}
  if(DistanceMath.offScale(nm,dmeUnit,dmeDecimals))detail="DISTANCE OFF SCALE";
  distanceDial.draw(c,nm,source,label,detail,attitudeNight,satelliteStatus(now),dmeUnit,dmeDecimals);
 }
 void modern(){ticks(240,240,228,60,gray,false);txt("✈  DME AVIATION",240,65,22,white,true);int bat=((BatteryManager)getSystemService(BATTERY_SERVICE)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);txt("▰ "+bat+"%",142,88,16,0xff8be8a5,false);txt(SystemClock.elapsedRealtime()-gpsT<15000&&!Double.isNaN(gps)?"GPS FIX":"GPS --",338,88,15,gray,false);txt(airport,240,130,38,white,true);txt(airportName(),240,148,13,gray,false);txt(temp,105,119,23,white,false);txt(cloud,102,141,13,gray,false);txt("METAR",375,119,18,metT>0&&System.currentTimeMillis()-metT<3600000?0xff58df81:orange,true);txt(age(),375,141,12,gray,false);ring(240,267,121,6,blue);for(int i=0;i<50;i++){double b=i*Math.PI/25;line(240+(float)Math.sin(b)*109,267-(float)Math.cos(b)*109,240+(float)Math.sin(b)*116,267-(float)Math.cos(b)*116,1.5f,gray);}txt("A L T I T U D E",240,212,16,gray,false);txt(num(a()),240,278,65,white,true);txt("FEET",240,302,16,gray,false);txt("GS "+speedText(),240,325,17,white,true);rect(14,222,118,315,25,editQ?0xffa91920:0xff101d27);txt(editQ?"QNH EDIT":"QNH "+mode(),66,246,13,editQ?white:gray,false);txt(q(),66,274,24,white,true);drawQnhLed(105,244);txt(editQ?"TAP TO EXIT":"hPa",66,294,12,editQ?white:gray,false);rect(362,222,466,315,25,0xff101d27);txt("V/S",414,246,16,gray,false);txt(num(vsi),414,274,24,white,true);txt("FT/MIN",414,294,12,gray,false);rect(163,337,317,367,15,0xff263744);rect(useGps?164:240,338,useGps?240:316,366,14,0xff167bab);txt("GPS",201,358,17,white,true);txt("BARO",278,358,17,white,true);txt("WIND",145,392,13,gray,false);txt(wind,145,412,15,white,false);txt("RWY",240,392,13,gray,false);txt(runway(),240,412,14,white,false);txt("VIS",335,392,13,gray,false);txt(vis,335,412,15,white,false);}
 void well(float l,float t,float r,float b,float radius){rect(l,t,r,b,radius,0xff39362e);rect(l+1,t+1,r-1,b-1,radius,0xff050505);color(Color.BLACK);p.setShader(new LinearGradient(0,t,0,b,new int[]{0xff050505,0xff27251f,0xff171612,0xff030303},null,Shader.TileMode.CLAMP));c.drawRoundRect(l+2,t+2,r-2,b-2,radius,radius,p);p.setShader(null);}
 void altitudeDrumFace(double value){
  long now=SystemClock.elapsedRealtime();double dt=drumFrameT==0?1:(now-drumFrameT)/1000.0;drumFrameT=now;
  boolean supported=AltitudeDrumMotion.supported(value);
  boolean animating=altitudeDrums.update(value,dt);
  for(int i=0;i<5;i++){
   float l=153+i*35,t=105,r=l+34,b=140;
   if(i==1){l=189;t=94;r=225;b=150;}
   if(i==2)l=225;
   well(l,t,r,b,2);
   c.save();c.clipRect(l+1,t+2,r-1,b-2);
   float center=(l+r)/2,baseline=(t+b)/2+11,pitch=35;
   if(!supported){txt("-",center,baseline,31,cream,false);}
   else if(i==0&&value<0){txt("-",center,baseline,31,cream,false);}
   else{
    double pos=altitudeDrums.position(i);long n=(long)Math.floor(pos);float shift=(float)(pos-n)*pitch;
    for(int k=-1;k<=2;k++){
     long digit=n+k;float y=baseline+k*pitch-shift;
     if(i==0&&digit==0&&value>=0){
      c.save();c.clipRect(l+2,y-25,r-2,y+7);
      for(int j=-4;j<7;j++)line(l+j*9,y+7,l+j*9+32,y-25,5,cream);
      c.restore();
     }else txt(""+AirspeedMath.digit(digit),center,y,31,cream,false);
    }
   }
   c.restore();
  }
  if(active&&animating)postInvalidateOnAnimation();
 }

 void vintage(){color(Color.BLACK);c.drawCircle(240,240,240,p);color(0xff111110);p.setShader(new RadialGradient(180,110,420,new int[]{0xff252422,0xff111110,0xff050505},null,Shader.TileMode.CLAMP));c.drawCircle(240,240,238,p);p.setShader(null);ring(240,240,236,3,0xff373634);ring(240,240,232,1,0xff191918);
 float cy=169,r=147;for(int i=0;i<50;i++){double angle=i*Math.PI/25;float sn=(float)Math.sin(angle),co=(float)Math.cos(angle);float len=i%5==0?20:11;line(240+sn*(r-len),cy-co*(r-len),240+sn*r,cy-co*r,i%5==0?5:2.5f,cream);if(i%5==0){float rr=r-37;txt(""+(i/5),240+sn*rr,cy-co*rr+11,31,cream,false);}}
 txt("100       FEET",240,64,13,0xff9b9b95,true);
 // Pointer rotates once per 1000 feet; counter remains above the pivot.
 if(!Double.isNaN(a())){c.save();c.rotate((float)(a()*360/1000),240,cy);color(0xff000000);Path shadow=new Path();shadow.moveTo(234,cy+7);shadow.lineTo(234,cy-r+33);shadow.lineTo(228,cy-r+33);shadow.lineTo(242,cy-r+8);shadow.lineTo(254,cy-r+33);shadow.lineTo(246,cy-r+33);shadow.lineTo(246,cy+7);shadow.close();c.drawPath(shadow,p);color(cream);Path needle=new Path();needle.moveTo(236,cy+5);needle.lineTo(236,cy-r+31);needle.lineTo(230,cy-r+31);needle.lineTo(240,cy-r+10);needle.lineTo(250,cy-r+31);needle.lineTo(244,cy-r+31);needle.lineTo(244,cy+5);needle.close();c.drawPath(needle,p);c.restore();}
 color(0xff080808);c.drawCircle(240,cy,13,p);ring(240,cy,12,1,0xff42413c);txt(useGps?"GPS ALT":"ALT",240,225,25,cream,true);
 rect(149,101,331,143,2,cream);rect(191,89,232,155,2,cream);rect(152,104,328,140,1,0xff090908);rect(194,92,229,152,1,0xff090908);altitudeDrumFace(a());
 txt("MB",80,242,17,0xff93938c,true);drawQnhLed(111,240);txt("IN HG",400,242,17,0xff93938c,true);well(31,249,129,286,4);well(351,249,449,286,4);if(editQ){rect(31,249,129,286,4,0xffa91920);rect(351,249,449,286,4,0xffa91920);}txt(q(),80,276,24,cream,false);txt(String.format(Locale.US,"%.2f",qnh*.029529983),400,276,27,cream,false);
 txt(editQ?"QNH EDIT · LOCKED":mode()+" · "+airport,240,278,15,editQ?0xffff6868:cream,true);txt(age(),240,299,12,0xffaaa696,false);knob(65,344);line(39,320,441,320,2.5f,cream);well(103,333,377,388,6);c.save();c.clipRect(106,335,374,386);if(!Double.isNaN(gs)&&SystemClock.elapsedRealtime()-gpsT<15000){int center=(int)(Math.floor(speed()/20)*20);for(int n=Math.max(0,center-60);n<=center+60;n+=5){float x=240+(float)(n-speed())*4;line(x,370,x,n%20==0?385:378,n%20==0?3:1.5f,cream);if(n%20==0)txt(""+n,x,365,25,cream,false);}}else txt("NO GPS SPEED",240,366,19,0xff9a9580,false);c.restore();color(cream);Path tri=new Path();tri.moveTo(240,390);tri.lineTo(232,410);tri.lineTo(248,410);tri.close();c.drawPath(tri,p);txt("GS  "+speedText(),240,409,19,cream,true);txt("DME AVIATION",240,439,15,cream,true);line(139,433,166,433,2,orange);line(314,433,341,433,2,orange);
 }
 void mechanical(boolean vintage){int col=vintage?cream:white;float cy=vintage?205:240,r=vintage?157:177;txt("DME AVIATION",240,45,18,col,true);ring(240,cy,r+4,3,vintage?0xff615c43:blue);ticks(240,cy,r,50,col,true);txt("100 FEET",240,cy-r+52,13,col,false);if(!Double.isNaN(a())){c.save();c.rotate((float)(a()*360/1000),240,cy);color(col);Path path=new Path();path.moveTo(240,cy-r+7);path.lineTo(232,cy-r+27);path.lineTo(236,cy-r+27);path.lineTo(236,cy+12);path.lineTo(244,cy+12);path.lineTo(244,cy-r+27);path.lineTo(248,cy-r+27);path.close();c.drawPath(path,p);c.restore();}rect(156,cy-64,324,cy-20,4,col);rect(158,cy-62,322,cy-22,3,Color.BLACK);txt(num(a()),240,cy-30,36,col,true);txt(useGps?"GPS ALT":"ALT",240,cy+52,18,col,true);txt("MB",80,cy+81,14,gray,false);drawQnhLed(108,cy+77);txt(q(),80,cy+106,24,col,true);txt("IN HG",400,cy+81,14,gray,false);txt(String.format(Locale.US,"%.2f",qnh*.029529983),400,cy+106,24,col,true);if(vintage){line(63,373,417,373,2,col);c.save();c.clipRect(100,378,380,420);if(!Double.isNaN(gs)&&SystemClock.elapsedRealtime()-gpsT<15000){int center=(int)(Math.floor(speed()/20)*20);for(int n=Math.max(0,center-60);n<=center+60;n+=10){float x=240+(float)(n-speed())*3;line(x,405,x,n%20==0?417:411,2,col);if(n%20==0)txt(""+n,x,399,18,col,false);}}else txt("NO GPS SPEED",240,400,15,col,false);c.restore();txt("▲ GPS GS · "+speedText(),240,433,15,col,true);}else {rect(155,358,325,386,8,editQ?0xffa91920:0xff24282b);txt(editQ?"QNH EDIT · LOCKED":mode()+" · "+airport,240,379,15,col,true);txt(age(),240,397,12,gray,false);txt("737 CLASSIC · BARO",240,418,15,col,false);}}
 void tape(){txt("DME · 737 NG",240,54,21,white,true);txt("ALTITUDE",240,83,18,gray,false);rect(150,95,315,388,4,0xff42494e);double a=a();if(!Double.isNaN(a)){c.save();c.clipRect(150,98,315,385);int base=(int)Math.floor(a/100)*100;for(int n=base-1000;n<=base+1000;n+=100){float y=240+(float)(a-n)*.32f;line(153,y,170,y,2,white);if(n%200==0)txt(""+n,230,y+7,20,white,false);}c.restore();}rect(132,218,328,262,3,white);rect(134,220,326,260,2,Color.BLACK);txt(num(a),230,251,33,white,true);txt("V/S",373,145,17,gray,false);txt(num(vsi),373,171,22,0xff62df83,true);txt("FT/MIN",373,190,11,gray,false);rect(163,394,317,443,8,editQ?0xffa91920:0xff202428);txt(editQ?"QNH EDIT · LOCKED":"BARO "+mode(),240,414,15,editQ?white:gray,false);txt(q()+" hPa",240,436,19,0xff62df83,true);drawQnhLed(299,410);}
 void knob(float x,float y){color(editQ?0xffa91920:0xff141413);c.drawCircle(x,y,23,p);ring(x,y,22,2,0xff77736a);for(int i=0;i<16;i++){double t=i*Math.PI/8;line(x+(float)Math.sin(t)*18,y+(float)Math.cos(t)*18,x+(float)Math.sin(t)*22,y+(float)Math.cos(t)*22,2,0xff55534c);}txt(editQ?"QNH":"BARO",x,y+4,10,cream,true);}
 double angle(float x,float y){return Math.atan2(x-240,-(y-(page==0?169:240)));}
 boolean dial(float x,float y){double r=Math.hypot(x-240,y-(page==0?169:240));return r>=55&&r<=230;}
 boolean knobHit(float x,float y){return page==0&&Math.hypot(x-65,y-344)<30;}
 boolean speedHit(float x,float y){return (page==0&&x>=103&&x<=377&&y>=325&&y<=421)||(page==1&&x>=150&&x<=330&&y>=305&&y<=334);}
 boolean qHit(float x,float y){return knobHit(x,y)||(page==0&&y>=230&&y<=310)||(page==1&&x<125&&y>200&&y<320)||(page==2&&y>310)||(page==3&&y>390);}
 void toggleEdit(){cancelNearest();if(editQ){editQ=false;save();invalidate();}else{editQ=true;auto=false;std=false;appliedMetarStation="";appliedMetarTime=0;save();invalidate();}}
 public boolean onTouchEvent(MotionEvent e){
 float panelHeight=page==10?RadarPhonePanel.height(getWidth(),getHeight()):portraitCdu()?770:480;float s=Math.min(getWidth()/480f,getHeight()/panelHeight);if(s<=0)return false;
 float x=(e.getX()-(getWidth()-480*s)/2)/s,y=(e.getY()-(getHeight()-panelHeight*s)/2)/s;int action=e.getActionMasked();
 if(action==MotionEvent.ACTION_DOWN&&page==9&&(HsiDial.knobHit(x,y)||hsiEdit)){
  hsiGesture=true;hsiControlDown=HsiDial.knobHit(x,y);hsiTurning=hsiEdit&&!hsiControlDown;downX=x;downY=y;downTime=SystemClock.elapsedRealtime();maxMove=0;
  hsiTurn.begin(x,y,HsiDial.CX,HsiDial.CY);return true;
 }
 if(action==MotionEvent.ACTION_MOVE&&hsiGesture){
  maxMove=Math.max(maxMove,(float)Math.hypot(x-downX,y-downY));
  if(hsiTurning&&hsiEdit&&hsiTarget()){
   double d=hsiTurn.move(x,y,HsiDial.CX,HsiDial.CY);
   if(d!=0)setHsiCourse(hsiCourse+d);
  }
  return true;
 }
 if(action==MotionEvent.ACTION_UP&&hsiGesture){
  boolean control=hsiControlDown&&HsiDial.knobHit(x,y)&&maxMove<=8;hsiGesture=false;hsiTurning=false;hsiTurn.reset();
  if(control){if(SystemClock.elapsedRealtime()-downTime>=600&&!hsiEdit)chooseCourse();else toggleHsiEdit();}
  else if(hsiEdit){saveHsi();save();face.invalidate();}
  return true;
 }
 if(action==MotionEvent.ACTION_CANCEL&&hsiGesture){hsiGesture=false;hsiTurning=false;hsiTurn.reset();saveHsi();return true;}
 if(action==MotionEvent.ACTION_DOWN){downX=x;downY=y;downTime=SystemClock.elapsedRealtime();maxMove=0;moved=false;knobGesture=editQ&&knobHit(x,y);turning=editQ&&(knobGesture||dial(x,y));rotation=0;baseQ=qnh;angle0=knobGesture?Math.atan2(x-65,-(y-344)):angle(x,y);return true;}
 if(action==MotionEvent.ACTION_MOVE){maxMove=Math.max(maxMove,(float)Math.hypot(x-downX,y-downY));moved=maxMove>8;
 if(editQ&&turning){double radius=knobGesture?Math.hypot(x-65,y-344):Math.hypot(x-240,y-(page==0?169:240));if(radius<(knobGesture?7:45)){turning=false;return true;}double a=knobGesture?Math.atan2(x-65,-(y-344)):angle(x,y);double delta=Math.atan2(Math.sin(a-angle0),Math.cos(a-angle0));angle0=a;rotation+=delta;if(moved){double next=Math.max(850,Math.min(1100,Math.round((baseQ+Math.toDegrees(rotation)/36.0)*10)/10.0));if(next!=qnh)manual(next);}}return true;}
 if(action==MotionEvent.ACTION_CANCEL){turning=false;return true;}
 if(action==MotionEvent.ACTION_UP){turning=false;float dx=x-downX,dy=y-downY;boolean tap=maxMove<=8&&Math.hypot(dx,dy)<=12;
 if(page==3){if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}if(tap&&y>=395)nearestQnh();return true;}
 if(page==12){if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}if(tap){if(SystemClock.elapsedRealtime()-downTime>=600)vsiOptions();else{vsiRange=vsiRange==2000?6000:2000;save();face.invalidate();}}return true;}
 if(page==11){if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}if(tap)approachMenu();return true;}
 if(page==10){if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}if(tap){int hit=RadarPhonePanel.hit(x,y,panelHeight);if(hit==RadarPhonePanel.hit(downX,downY,panelHeight))radarTap(hit);}return true;}
 if(page==9){if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}if(tap){if(HsiDial.headingHit(x,y))chooseHeadingMode();else trackOptions();}return true;}
 if(page==8){
  if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
  if(tap){int hit=TripPlotDial.hit(x,y);if(hit==0){if(tripRecording())stopTrip();else startTrip();}else if(hit==1)chooseTrip();else if(hit==2)beginReturn();else tripDetails();}return true;
 }
 if(page==7){
  if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
  if(tap){if(portraitCdu()){cduTap(CduPanel.hit(x,y));return true;}int hit=RouteDial.hit(x,y);if(hit==0)routeOptions();else if(hit==1)routeLegs();else if(hit==2)executeRoute();else if(hit==3)nextRouteLeg();else if(hit==4)routeArrival();else routeOptions();}return true;
 }
 if(page==6){
  if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
  if(tap){if(DistanceDial.precisionHit(downX,downY)&&DistanceDial.precisionHit(x,y))toggleDmeDecimals();else if(DistanceDial.unitHit(downX,downY)&&DistanceDial.unitHit(x,y)){if(SystemClock.elapsedRealtime()-downTime>=600)chooseDmeUnit();else setDmeUnit((dmeUnit+1)%3);}else distanceOptions();}return true;
 }
 if(page==5){
  if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
  if(maxMove<=22&&Math.hypot(dx,dy)<=22&&AttitudeDial.powerHit(downX,downY)&&AttitudeDial.powerHit(x,y)){toggleGyroPower();return true;}
  if(maxMove<=22&&Math.hypot(dx,dy)<=22&&AttitudeDial.cageHit(downX,downY)&&AttitudeDial.cageHit(x,y)){calibrateAttitude();return true;}
  if(tap){if(SystemClock.elapsedRealtime()-downTime>=600)calibrateAttitude();else attitudeOptions();}return true;
 }
 if(page==4){
  if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
  if(tap){if(SystemClock.elapsedRealtime()-downTime>=600)asiOptions();else if(x>=140&&x<=315&&y>=275&&y<=385)cycleSpeed();else asiOptions();}return true;
 }
 if(tap&&qHit(downX,downY)&&qHit(x,y)){if(SystemClock.elapsedRealtime()-downTime>=600){editQ=false;invalidate();nearestQnh();}else toggleEdit();return true;}
 if(editQ){return true;}
 if(Math.abs(dx)>45&&Math.abs(dx)>Math.abs(dy)){nextPage(dx<0);return true;}
 if(!tap)return true;
 if(speedHit(downX,downY)&&speedHit(x,y)){if(SystemClock.elapsedRealtime()-downTime>=600)chooseSpeed();else cycleSpeed();return true;}
 if(page==1&&y<155){if(x>310)new AlertDialog.Builder(Main.this).setTitle("METAR "+airport).setMessage(raw).setPositiveButton("Refresh",(d,w)->fetch()).setNegativeButton("Close",null).show();else airports();}else if(page==1&&y>330&&y<375){useGps=x<240;save();invalidate();}else if(y<90)airports();else{useGps=!useGps;save();invalidate();}return true;}return true;
 }
 }
}
