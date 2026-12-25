package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.*;

/** Original compact CDU-inspired interface, adapted to round displays. */
public final class RouteDial {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private Canvas c;
 private void fill(int col){p.setShader(null);p.setColor(col);p.setStyle(Paint.Style.FILL);}
 private void rect(float l,float t,float r,float b,float rad,int col){fill(col);c.drawRoundRect(l,t,r,b,rad,rad,p);}
 private void text(String s,float x,float y,float size,int col,Paint.Align a){fill(col);p.setTypeface(Typeface.create("monospace",Typeface.NORMAL));p.setTextAlign(a);p.setTextSize(size);c.drawText(s,x,y,p);}
 private void key(String name,float l,float t,float r,float b,boolean lit){rect(l,t,r,b,5,0xff121617);rect(l+2,t+2,r-2,b-2,4,lit?0xff285e42:0xff343e42);text(name,(l+r)/2,(t+b)/2+5,15,0xffe6e9de,Paint.Align.CENTER);}
 private String name(RoutePlan.Point pt){return pt==null?"----":pt.name.length()>12?pt.name.substring(0,12):pt.name;}
 private String n(double val){return Double.isFinite(val)?String.format(Locale.US,"%.1f",val):"---.-";}
 public void draw(Canvas cv,RoutePlan plan,double nm,double bearing,double remaining,boolean night){
  c=cv;int fg=night?0xff85b993:0xffa4efb9,white=night?0xffb5c3b4:0xffe0e9d8,dim=0xff84988b,amber=0xffe9bb63;
  rect(46,81,434,399,23,0xff263238);rect(53,88,427,392,20,0xff4a5559);
  rect(79,98,401,316,9,0xff121a19);rect(84,103,396,311,5,0xff07140f);
  text("DME FLIGHT COMPUTER",240,68,17,white,Paint.Align.CENTER);
  text(plan.target()!=null?"ACTIVE ROUTE":"ROUTE EDIT",240,123,17,fg,Paint.Align.CENTER);
  text("ORIGIN",99,145,12,dim,Paint.Align.LEFT);text("DEST",381,145,12,dim,Paint.Align.RIGHT);
  text(name(plan.origin()),99,165,20,white,Paint.Align.LEFT);text(name(plan.destination()),381,165,20,white,Paint.Align.RIGHT);
  text("TO WAYPOINT",99,190,12,dim,Paint.Align.LEFT);text("GPS DIST NM",381,190,12,dim,Paint.Align.RIGHT);
  text(name(plan.target()),99,212,20,plan.target()!=null?amber:white,Paint.Align.LEFT);text(n(nm),381,212,20,fg,Paint.Align.RIGHT);
  text("TRUE BRG",99,235,12,dim,Paint.Align.LEFT);text("ROUTE LEFT NM",381,235,12,dim,Paint.Align.RIGHT);
  text(Double.isFinite(bearing)?String.format(Locale.US,"%03d°",Math.round(bearing)%360):"---°",99,255,19,fg,Paint.Align.LEFT);
  text(n(remaining),381,255,19,fg,Paint.Align.RIGHT);
  text(plan.target()!=null?"LEG "+(plan.activeIndex()+1)+"/"+plan.legs().size():plan.via().size()+" VIA POINTS",240,281,15,white,Paint.Align.CENTER);
  text("GPS OBSERVATION ONLY",240,302,12,dim,Paint.Align.CENTER);
  key("ROUTE",82,324,158,357,false);key("LEGS",164,324,240,357,false);key("EXEC",246,324,322,357,plan.ready()&&plan.target()==null);key("NEXT",328,324,398,357,false);
  key("ARRIVAL / WX",105,363,375,395,false);
  text("NOT FOR FLIGHT NAVIGATION",240,423,13,amber,Paint.Align.CENTER);
 }
 /** A larger portrait CDU panel provides a functional scratchpad keypad on phones. */
 private static final String[] KEYS={"A","B","C","D","E","F","G","H","I","J","K","L","M","N","O","P","Q","R","S","T","U","V","W","X","Y","Z","/","SP","1","2","3","4","5","6","7","8","9","0","-","DEL","CLR","LOAD"};
 public void drawKeyboard(Canvas canvas,String scratch){
  c=canvas;rect(23,465,457,757,16,0xff29343a);rect(30,471,450,751,12,0xff465156);
  rect(43,480,437,518,4,0xff08150e);
  String visible=scratch.length()>28?"…"+scratch.substring(scratch.length()-27):scratch;
  text(visible.isEmpty()?"ROUTE SCRATCHPAD":visible,240,505,17,0xffa4efb9,Paint.Align.CENTER);
  for(int i=0;i<KEYS.length;i++){int row=i/7,col=i%7;float x=43+col*57,y=528+row*36;key(KEYS[i],x,y,x+51,y+31,KEYS[i].equals("LOAD"));}
 }
 public static String keyboardHit(float x,float y){
  if(x<43||y<528)return "";int col=(int)((x-43)/57),row=(int)((y-528)/36);
  if(col<0||col>=7||row<0||row>=6||x>43+col*57+51||y>528+row*36+31)return "";
  return KEYS[row*7+col];
 }
 /** Return button index, or -1. */
 public static int hit(float x,float y){
  if(y>=324&&y<=357&&x>=82&&x<=398){if(x<=158)return 0;if(x>=164&&x<=240)return 1;if(x>=246&&x<=322)return 2;if(x>=328)return 3;}
  if(x>=105&&x<=375&&y>=363&&y<=395)return 4;return -1;
 }
}
