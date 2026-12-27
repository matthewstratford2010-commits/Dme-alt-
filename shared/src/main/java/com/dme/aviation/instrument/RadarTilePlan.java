package com.dme.aviation.instrument;
import java.util.*;

/** Preflight the complete circular sample footprint; lower zoom before exceeding the tile budget. */
public final class RadarTilePlan {
 public final int zoom,n,expected;public final List<String> keys;public final int[] tile,pixel;
 private RadarTilePlan(int z,int n,int expected,List<String> keys,int[] tile,int[] pixel){this.zoom=z;this.n=n;this.expected=expected;this.keys=keys;this.tile=tile;this.pixel=pixel;}
 public static RadarTilePlan create(double lat,double lon,int range,int n,int startZoom,int budget){
  for(int z=Math.max(0,startZoom);z>=0;z--){
   LinkedHashMap<String,Integer> keys=new LinkedHashMap<>();int[] tile=new int[n*n],pixel=new int[n*n];Arrays.fill(tile,-1);int expected=0;
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    double east=(x+.5-n/2.0)*2*range/n,north=(n/2.0-y-.5)*2*range/n;
    if(Math.hypot(east,north)>range)continue;expected++;
    double[] ll=RadarMath.point(lat,lon,east,north);if(Math.abs(ll[0])>85.0511)continue;
    double tx=RadarMath.tileX(ll[1],z),ty=RadarMath.tileY(ll[0],z);int ix=(int)Math.floor(tx),iy=(int)Math.floor(ty);
    if(iy<0||iy>=(1<<z))continue;
    String key=Math.floorMod(ix,1<<z)+"/"+iy;Integer k=keys.get(key);if(k==null){k=keys.size();keys.put(key,k);}
    tile[y*n+x]=k;pixel[y*n+x]=Math.min(255,Math.max(0,(int)((ty-iy)*256)))*256+Math.min(255,Math.max(0,(int)((tx-ix)*256)));
   }
   if(keys.size()<=Math.max(1,budget)||z==0)return new RadarTilePlan(z,n,expected,new ArrayList<>(keys.keySet()),tile,pixel);
  }
  throw new IllegalStateException("tile plan");
 }
}
