package com.dme.aviation.instrument;

import android.graphics.*;
import java.util.Locale;

/** Original Canvas instrument sized for a 480x480 normalized round display. */
public final class AirspeedDial {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;
    private int ink, blue, amber;
    private final Typeface font=Typeface.create("sans-serif-condensed",Typeface.NORMAL);
    private final Typeface mono=Typeface.create("monospace",Typeface.NORMAL);
    private void fill(int col){p.setShader(null);p.setColor(col);p.setStyle(Paint.Style.FILL);}
    private void line(float x,float y,float a,float b,float w,int col){fill(col);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);}
    private void circle(float x,float y,float r,int col){fill(col);c.drawCircle(x,y,r,p);}
    private void ring(float x,float y,float r,float w,int col){fill(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
    private void text(String s,float x,float y,float size,int col,boolean digits){
        fill(col);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(digits?mono:font);p.setTextSize(size);c.drawText(s,x,y,p);
    }
    private void rect(float l,float t,float r,float b,float radius,int col){fill(col);c.drawRoundRect(l,t,r,b,radius,radius,p);}
    private void path(float[] xy,int col){fill(col);Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();c.drawPath(a,p);}
    private void radial(float angle,float inner,float outer,float width,int col){c.save();c.rotate(angle,240,240);line(240,240-outer,240,240-inner,width,col);c.restore();}
    private void label(String s,double a,float r,float size){double rad=Math.toRadians(a);text(s,240+(float)Math.sin(rad)*r,240-(float)Math.cos(rad)*r+size*.33f,size,ink,false);}
    private void well(float l,float t,float r,float b){
        rect(l,t,r,b,4,ink);rect(l+2,t+2,r-2,b-2,3,0xff10110f);
        fill(Color.BLACK);p.setShader(new LinearGradient(0,t,0,b,new int[]{0xff080907,0xff35382f,0xff44463b,0xff080907},new float[]{0,.35f,.55f,1},Shader.TileMode.CLAMP));
        c.drawRoundRect(l+4,t+4,r-4,b-4,2,2,p);p.setShader(null);
    }
    private void barrel(double value,int place,float x,float cy,float l,float t,float r,float b,float size,float spacing,int col){
        c.save();c.clipRect(l,t,r,b);
        if(!Double.isFinite(value))text("-",x,cy+size*.34f,size,col,true);
        else{
            double pos=AirspeedMath.drumPosition(value,place);
            long base=(long)Math.floor(pos);float shift=(float)(pos-base)*spacing;
            for(int i=-2;i<=2;i++)text(""+AirspeedMath.digit(base+i),x,cy+size*.34f-i*spacing+shift,size,col,true);
        }
        // Curved drum shading follows the window rather than moving with the numerals.
        fill(Color.BLACK);p.setShader(new LinearGradient(0,t,0,b,new int[]{0x99000000,0x00000000,0x00000000,0x99000000},new float[]{0,.27f,.73f,1},Shader.TileMode.CLAMP));c.drawRect(l,t,r,b,p);p.setShader(null);c.restore();
    }
    private void bug(double knots){
        c.save();c.rotate((float)AirspeedMath.angle(knots),240,240);
        path(new float[]{240,39,229,18,235,8,245,8,251,18},0xffe6e2d0);
        path(new float[]{240,39,245,8,251,18},0xff939387);c.restore();
    }
    private void limit(double knots){
        c.save();c.rotate((float)AirspeedMath.angle(knots),240,240);
        Path shape=new Path();shape.moveTo(240,49);shape.lineTo(247,62);shape.lineTo(247,224);shape.lineTo(233,224);shape.lineTo(233,62);shape.close();
        fill(0xffeae5d8);c.drawPath(shape,p);c.save();c.clipPath(shape);
        for(int y=59;y<225;y+=26)path(new float[]{233,y,247,y-10,247,y+3,233,y+13},0xffcb402b);
        c.restore();c.restore();
    }
    private void pointer(double knots){
        c.save();c.rotate((float)AirspeedMath.angle(knots),240,240);
        line(242,240,242,65,6,0xff10110f);line(240,240,240,65,3,0xff777b72);
        path(new float[]{240,43,250,57,246,80,234,80,230,57},0xffdbbd32);
        line(240,47,240,73,1.2f,0xfff9df63);c.restore();
    }
    public void draw(Canvas canvas,double knots,double mach,int unit,boolean demo,boolean night,double[] bugs,double referenceLimit,boolean waiting,String machSource,String referenceLabel){
        c=canvas;ink=night?0xffdda66b:0xfff2eee2;blue=night?0xffc99c68:0xff8ebfce;amber=night?0xffe6b35a:0xffe5df77;
        circle(240,240,238,0xff101112);ring(240,240,235,4,night?0xff3d3b35:0xff555a5d);ring(240,240,228,3,0xff080909);
        fill(Color.BLACK);p.setShader(new RadialGradient(195,155,300,new int[]{night?0xff28221b:0xff373831,0xff0a0c0c},null,Shader.TileMode.CLAMP));c.drawCircle(240,240,223,p);p.setShader(null);
        ring(240,240,220,1,0xff42443d);
        // Keep the familiar non-linear angle mapping while converting every legend.
        double factor=AirspeedMath.factor(unit);
        radial((float)AirspeedMath.angle(0),203,218,3,ink);
        label("0",AirspeedMath.angle(0),177,22);
        for(int v=60;v<=400;v+=5){
            boolean major=false;for(double tick:AirspeedMath.SPEEDS)if(v==tick)major=true;
            radial((float)AirspeedMath.angle(v),major?197:v%10==0?207:212,218,major?3.2f:1.6f,ink);
            if(major)label(Long.toString(Math.round(v*factor)),AirspeedMath.angle(v),173,unit==0?28:25);
        }
        // Upper, offset Mach counter. Unknown in GPS-only mode.
        text(demo?"MACH":"MACH EST",demo?188:173,132,demo?22:17,blue,false);
        well(183,141,265,185);well(226,123,271,203);
        circle(174,172,3,ink);
        double mv=Double.isFinite(mach)&&mach>=0&&mach<1?mach*100:Double.NaN;
        barrel(mv,10,205,163,187,145,225,182,32,35,ink);
        barrel(mv,1,248,163,230,127,267,199,34,36,ink);
        path(new float[]{275,163,284,158,284,168},ink);
        // Mode flag makes simulated or GPS-derived data unambiguous.
        rect(94,224,164,251,4,0xff151612);rect(316,224,386,251,4,0xff151612);
        text(demo?"SIM":"GPS",129,242,18,demo?amber:blue,false);
        text(demo?"IAS":waiting?"NO FIX":"GS",351,242,waiting?13:18,demo?amber:blue,false);
        if(Double.isFinite(referenceLimit))limit(referenceLimit);
        if(Double.isFinite(knots))pointer(knots);
        fill(Color.BLACK);p.setShader(new RadialGradient(233,234,19,new int[]{0xff81847d,0xff343632,0xff111312},null,Shader.TileMode.CLAMP));c.drawCircle(240,240,14,p);p.setShader(null);
        ring(240,240,14,1,0xff50534c);
        if(!demo)text(Double.isFinite(mach)&&mach>=1?"MACH >= 1":machSource,240,216,15,amber,false);
        // Lower speed window: units drum is intentionally taller.
        well(163,300,290,344);well(249,280,294,364);
        double v=knots*factor;
        boolean over=Double.isFinite(v)&&v>=1000;
        double shown=over?Double.NaN:v;
        barrel(shown,100,185,322,167,304,205,340,36,39,amber);
        barrel(shown,10,227,322,207,304,247,340,36,39,amber);
        line(205,304,205,340,1,0xff151612);
        barrel(shown,1,271,322,253,284,290,360,38,40,amber);
        for(int y=291;y<=353;y+=20)line(287,y,290,y,2,amber);
        path(new float[]{299,322,309,317,309,327},amber);
        text(AirspeedMath.unit(unit),225,370,21,blue,false);
        if(over)text("DISPLAY LIMIT",240,395,15,amber,false);
        else if(Double.isFinite(knots)&&knots>400)text("OFF SCALE",240,395,15,amber,false);
        for(double b:bugs)bug(b);
        if(!referenceLabel.isEmpty())text(referenceLabel,240,416,13,amber,false);
        text("DME",240,437,13,blue,false);
    }
}
