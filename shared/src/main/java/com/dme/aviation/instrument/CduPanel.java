package com.dme.aviation.instrument;
import android.graphics.*;
import java.util.*;

/** Original aviation-style physical CDU panel; all drawn keys have working hit regions. */
public final class CduPanel {
 public static final int HEIGHT=770;
 public static final String[] PAGES={"INIT","RTE","LEGS","DEP ARR","PROG","FIX","CLB","CRZ","DES","MENU"};
 private static final String[][] FN={{"INIT","RTE","LEGS","DEP ARR","PROG"},{"CLB","CRZ","DES","FIX","MENU"},{"PREV","NEXT","HOLD","BRT","EXEC"}};
 private static final String[][] NUM={{"1","2","3"},{"4","5","6"},{"7","8","9"},{".","0","+/-"}};
 private static final String[][] ALPHA={{"A","B","C","D","E"},{"F","G","H","I","J"},{"K","L","M","N","O"},{"P","Q","R","S","T"},{"U","V","W","X","Y"},{"Z","SP","DEL","/","CLR"}};
 public static final class Screen {
  public String title="",status="";
  public final String[] left=new String[6],right=new String[6],la=new String[6],ra=new String[6];
  public Screen(String title){this.title=title;Arrays.fill(left,"");Arrays.fill(right,"");Arrays.fill(la,"");Arrays.fill(ra,"");}
  public Screen row(int i,String l,String a,String r,String b){left[i]=l;la[i]=a;right[i]=r;ra[i]=b;return this;}
 }
 private Canvas c;private final Paint p=new Paint(3);
 private void rect(float l,float t,float r,float b,float rd,int col){p.setShader(null);p.setColor(col);p.setStyle(Paint.Style.FILL);c.drawRoundRect(l,t,r,b,rd,rd,p);}
 private void txt(String v,float x,float y,float sz,int col,Paint.Align a){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(col);p.setTypeface(Typeface.create("monospace",Typeface.NORMAL));p.setTextAlign(a);p.setTextSize(sz);c.drawText(v,x,y,p);}
 private void line(float x,float y,float X,float Y,int color){p.setShader(null);p.setColor(color);p.setStrokeWidth(1.5f);c.drawLine(x,y,X,Y,p);}
 private void screw(float x,float y){p.setColor(0xff30393b);c.drawCircle(x,y,7,p);p.setColor(0xff718184);c.drawCircle(x,y,5,p);line(x-3,y+3,x+3,y-3,0xff293334);}
 private void key(String k,float x,float y,float w,float h,boolean light,boolean round){float rad=round?h/2:5;rect(x,y,x+w,y+h,rad,0xff20282b);rect(x+1,y+1,x+w-1,y+h-2,rad,0xff182125);rect(x+3,y+3,x+w-3,y+h-4,rad,light?0xff41665a:0xff354246);line(x+6,y+5,x+w-6,y+5,0xff536165);txt(k,x+w/2,y+h/2+5,k.length()>5?10:k.length()>3?12:16,light?0xffecf6c7:0xffe6e9df,Paint.Align.CENTER);}
 private String shortText(String s,int max){return s.length()>max?s.substring(0,max-1)+"…":s;}
 public void draw(Canvas cv,Screen s,String scratch,boolean exec,int brightness){
  c=cv;rect(5,5,475,765,15,0xff2e393c);rect(9,8,471,761,12,0xff718085);rect(14,13,466,756,10,0xff536468);
  screw(24,24);screw(456,24);screw(24,744);screw(456,744);
  txt("DME / FLIGHT COMPUTER",240,30,13,0xffe2e8e4,Paint.Align.CENTER);
  rect(48,39,432,355,12,0xff263234);rect(54,45,426,349,9,0xff0a1312);rect(59,50,421,344,6,0xff101918);
  int white=brightness==0?0xff869e98:brightness==1?0xffd0eedc:0xffedfff1,green=brightness==0?0xff648f80:brightness==1?0xff8fe9ae:0xffb4ffd0,amber=0xffefcf81;
  txt(shortText(s.title,30),240,74,18,white,Paint.Align.CENTER);
  for(int i=0;i<6;i++){
   float y=83+i*35;boolean l=!s.la[i].isEmpty(),r=!s.ra[i].isEmpty();
   key("—",17,y,27,29,l,false);key("—",436,y,27,29,r,false);
   line(44,y+15,54,y+15,0xff26363b);line(426,y+15,436,y+15,0xff26363b);
   txt(shortText(s.left[i],19),65,y+21,15,l?green:white,Paint.Align.LEFT);
   txt(shortText(s.right[i],19),415,y+21,15,r?green:white,Paint.Align.RIGHT);
  }
  line(65,298,415,298,0xff4c6860);txt(shortText(s.status,35),240,312,12,amber,Paint.Align.CENTER);
  rect(65,318,415,339,3,0xff0a100f);
  String tail=scratch.length()>28?"…"+scratch.substring(scratch.length()-27):scratch;
  txt(tail.isEmpty()?"[                     ]":tail,70,334,15,white,Paint.Align.LEFT);
  rect(22,366,458,509,8,0xff405055);
  for(int row=0;row<3;row++)for(int col=0;col<5;col++)key(FN[row][col],28+col*86,373+row*43,82,39,FN[row][col].equals("EXEC")&&exec,false);
  rect(377,503,423,507,2,exec?0xffdceca4:0xff263032);
  rect(20,517,460,746,9,0xff405055);
  for(int row=0;row<4;row++)for(int col=0;col<3;col++)key(NUM[row][col],29+col*49,548+row*48,43,43,false,true);
  for(int row=0;row<6;row++)for(int col=0;col<5;col++)key(ALPHA[row][col],182+col*54,523+row*36,49,32,false,false);
  txt("GPS OBSERVER",100,538,11,0xffb8cbc4,Paint.Align.CENTER);
 }
 public static String hit(float x,float y){
  for(int i=0;i<6;i++)if(y>=83+i*35&&y<=112+i*35){if(x>=17&&x<=44)return "L"+i;if(x>=436&&x<=463)return "R"+i;}
  for(int r=0;r<3;r++)for(int j=0;j<5;j++)if(inside(x,y,28+j*86,373+r*43,82,39))return FN[r][j];
  for(int r=0;r<4;r++)for(int j=0;j<3;j++)if(inside(x,y,29+j*49,548+r*48,43,43))return NUM[r][j];
  for(int r=0;r<6;r++)for(int j=0;j<5;j++)if(inside(x,y,182+j*54,523+r*36,49,32))return ALPHA[r][j];return "";
 }
 private static boolean inside(float x,float y,float l,float t,float w,float h){return x>=l&&x<=l+w&&y>=t&&y<=t+h;}
 public static int pageCount(int legs){return Math.max(1,(legs+4)/5);}
 public static int pageIndex(int current,int legs){return Math.max(0,Math.min(current,pageCount(legs)-1));}
 public static double etaMinutes(double nm,double kt){return Double.isFinite(nm)&&nm>=0&&Double.isFinite(kt)&&kt>=5?60*nm/kt:Double.NaN;}
}
