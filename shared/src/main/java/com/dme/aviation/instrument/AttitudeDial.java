package com.dme.aviation.instrument;

import android.graphics.*;
import java.util.Locale;
import java.util.Random;

/** Original functional ADI with proportions taken from the supplied hardware photo. */
public final class AttitudeDial {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private Canvas c;
    private static final float X=240,Y=224,R=136;
    private int ink, amber, panel, panelDark;
    private final float[][] grain=new float[320][3];
    public AttitudeDial(){
        Random random=new Random(747);
        for(float[] g:grain){g[0]=35+410*random.nextFloat();g[1]=28+400*random.nextFloat();g[2]=.12f+.5f*random.nextFloat();}
    }
    private void fill(int v){p.setShader(null);p.setColor(v);p.setStyle(Paint.Style.FILL);}
    private void circle(float x,float y,float r,int col){fill(col);c.drawCircle(x,y,r,p);}
    private void ring(float x,float y,float r,float w,int col){fill(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);}
    private void line(float x,float y,float a,float b,float w,int col){fill(col);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,a,b,p);p.setStrokeCap(Paint.Cap.BUTT);}
    private void text(String s,float x,float y,float size,int col,boolean bold){
        fill(col);p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);c.drawText(s,x,y,p);
    }
    private void shape(float... pts){path.reset();path.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);path.close();}
    private void poly(int col,float... pts){shape(pts);fill(col);c.drawPath(path,p);}
    private void box(float l,float t,float r,float b,float rad,int col){fill(col);c.drawRoundRect(l,t,r,b,rad,rad,p);}
    private void plaque(String s,float x,float y,float width,int bg,int fg){
        box(x-width/2,y-14,x+width/2,y+4,1.5f,bg);text(s,x,y,13,fg,true);
    }
    /** Sliding mechanical warning flag, clipped by its own small window. */
    private void movingFlag(String s,float x,float y,float width,double fraction,boolean rightSide){
        float f=(float)Math.max(0,Math.min(1,fraction));
        if(f<=0)return;
        c.save();c.clipRect(x-width/2,y-14,x+width/2,y+4);
        float offset=(rightSide?1:-1)*width*(1-f);
        plaque(s,x+offset,y,width,0xffa52524,0xfffff1dc);c.restore();
    }
    private void screw(float x,float y,float angle){
        circle(x+1.5f,y+2,9,0x9900090e);circle(x,y,9,0xff293a40);ring(x,y,8,1,0xff809197);
        fill(0xff6a7c84);p.setShader(new LinearGradient(x-7,y-7,x+7,y+7,0xff88989b,0xff354a53,Shader.TileMode.CLAMP));c.drawCircle(x,y,6.6f,p);
        c.save();c.rotate(angle,x,y);line(x-4.5f,y,x+4.5f,y,2,0xff111a1e);line(x-4.4f,y+1.2f,x+4.4f,y+1.2f,.7f,0xff94a0a4);c.restore();
    }
    private void arch(float left,float right,float top,float bottom){
        path.reset();path.moveTo(left,214);
        path.cubicTo(left,119,132,top,X,top);
        path.cubicTo(348,top,right,119,right,214);
        path.lineTo(right,bottom-45);path.lineTo(right-28,bottom-22);
        path.lineTo(304,bottom);path.lineTo(176,bottom);path.lineTo(left+28,bottom-22);
        path.lineTo(left,bottom-45);path.close();
    }
    private void plate(boolean night,boolean dhLit,boolean dhTest){
        // Squared cockpit chassis with reduced chamfers, fitted to the circular watch.
        poly(0xff10181c,82,66,117,39,363,39,398,66,440,121,440,340,394,399,353,422,127,422,86,399,40,340,40,121);
        shape(85,69,120,44,360,44,395,69,435,123,435,337,391,396,352,417,128,417,89,396,45,337,45,123);
        fill(panel);p.setShader(new LinearGradient(95,42,397,411,panel,panelDark,Shader.TileMode.CLAMP));c.drawPath(path,p);
        c.save();c.clipPath(path);
        for(int i=0;i<grain.length;i++){float[] g=grain[i];circle(g[0],g[1],g[2],i%3==0?0x268eabb5:0x240b1c25);}
        c.restore();
        line(120,44,360,44,1.25f,night?0xff52656c:0xff9aa9aa);line(132,417,348,417,1.9f,0xff293c45);
        screw(95,83,42);screw(385,83,-37);screw(99,380,-42);screw(381,380,29);

        // Physical black arch, broad side pillars and the angled lower instrument mask.
        arch(61,419,54,393);fill(0xff080d11);c.drawPath(path,p);
        arch(69,411,61,385);fill(0xff13191a);p.setShader(new LinearGradient(130,61,322,386,0xff121519,0xff080d12,Shader.TileMode.CLAMP));c.drawPath(path,p);
        // Ball carrier, shadow and a narrow metallic ridge.
        circle(X,Y+1,R+10,0xff060b0e);ring(X,Y,R+7,2.1f,0xff283940);
        circle(X,Y,R+3,0xff121b20);

        // Simulated or test-only DH annunciator, never linked to live altitude.
        text(dhLit?(dhTest?"DH TEST":"SIM DH"):"DH",390,102,10,dhLit?amber:night?0xff8e958b:0xffbfc8c4,true);
        circle(390,119,12,0xff172025);circle(390,119,10.6f,0xffc7ccc3);circle(390,119,7.8f,0xff716348);
        fill(0xff51371c);p.setShader(new RadialGradient(387,116,9,new int[]{0xffa77745,0xff76512e,0xff30251a},new float[]{0f,.52f,1f},Shader.TileMode.CLAMP));c.drawCircle(390,119,6.7f,p);
        ring(390,119,7,1,0xff3d3024);
        if(dhLit){
            fill(0xffff9a25);p.setShader(new RadialGradient(390,119,18,new int[]{0x88ffb328,0x44e77815,0x00ff9415},new float[]{0f,.52f,1f},Shader.TileMode.CLAMP));c.drawCircle(390,119,18,p);
            fill(0xffffad26);p.setShader(new RadialGradient(388,117,8,new int[]{0xfffff9a4,0xffffbf2f,0xffc9530b},new float[]{0f,.55f,1f},Shader.TileMode.CLAMP));c.drawCircle(390,119,7.3f,p);
            ring(390,119,8.2f,1.3f,0xffffbe60);
        }
    }
    private void graduation(double pitch,int deg){
        double angle=Math.toRadians(pitch-deg);
        if(Math.abs(pitch-deg)>86)return;
        float yy=Y+R*(float)Math.sin(angle);
        boolean major=deg%10==0;float compress=(float)Math.sqrt(Math.max(.12,Math.cos(angle)));
        float half=(major?38:14)*compress;
        float bow=(float)Math.sin(angle)*2.5f;
        line(X-half,yy+bow,X-half*.52f,yy,major?1.5f:1.05f,ink);
        line(X-half*.52f,yy,X+half*.52f,yy,major?1.5f:1.05f,ink);
        line(X+half*.52f,yy,X+half,yy+bow,major?1.5f:1.05f,ink);
        if(major&&Math.abs(pitch-deg)<=70){String n=""+Math.abs(deg);text(n,X-half-10,yy+4,11.5f*compress+1,ink,false);text(n,X+half+10,yy+4,11.5f*compress+1,ink,false);}
    }
    private void ball(AttitudeMath.Reading a,boolean night){
        path.reset();path.addCircle(X,Y,R,Path.Direction.CW);c.save();c.clipPath(path);
        if(a!=null&&Double.isFinite(a.bank)){
            c.save();c.rotate((float)-a.bank,X,Y);
            float horizon=Y+R*(float)Math.sin(Math.toRadians(a.pitch));
            int sky=night?0xff215264:0xff3a9ec6,skyDark=night?0xff122f45:0xff175071;
            int earth=night?0xff4a392d:0xff81532e,earthDark=night?0xff2a231c:0xff3d2c22;
            fill(sky);p.setShader(new LinearGradient(0,horizon-R*1.6f,0,horizon,skyDark,sky,Shader.TileMode.CLAMP));c.drawRect(-600,-600,1080,horizon,p);
            fill(earth);p.setShader(new LinearGradient(0,horizon,0,horizon+R*1.6f,earth,earthDark,Shader.TileMode.CLAMP));c.drawRect(-600,horizon,1080,1080,p);
            line(-600,horizon,1080,horizon,2.6f,ink);
            for(int deg=-90;deg<=90;deg+=5)if(deg!=0)graduation(a.pitch,deg);
            c.restore();
            // The dark edges and restrained blue glass reflection are stationary.
            fill(0xff000000);p.setShader(new RadialGradient(X-8,Y-19,R+20,new int[]{0x00000000,0x04000000,0x9c000000},new float[]{0f,.57f,1f},Shader.TileMode.CLAMP));c.drawCircle(X,Y,R,p);
            if(!night){
                fill(0xffffffff);p.setShader(new LinearGradient(0,Y-R,0,Y-R+44,0x437aa5a4,0x00b8e3dd,Shader.TileMode.CLAMP));c.drawCircle(X,Y,R,p);
            }
            c.save();c.rotate((float)-a.bank,X,Y);
            poly(0xff1a2021,X,Y-R+2,X-10,Y-R+19,X+10,Y-R+19);
            poly(ink,X,Y-R+4,X-6.5f,Y-R+17,X+6.5f,Y-R+17);c.restore();
        }else{box(0,0,480,480,0,0xff1c252b);text(a==null?"NO ATTITUDE":"BANK UNDEFINED",X,Y+47,14,ink,true);}
        c.restore();ring(X,Y,R,2,0xff12191b);
    }
    private void bankScale(){
        // Thin etched ticks on the black arc, as in the photograph.
        for(int deg:new int[]{-60,-45,-30,-20,-10,0,10,20,30,45,60}){
            c.save();c.rotate(deg,X,Y);boolean major=deg==0||Math.abs(deg)==30||Math.abs(deg)==60;
            if(deg==0)poly(ink,X,Y-140,X-10,Y-159,X+10,Y-159);
            else line(X,Y-139,X,Y-(major?154:147),major?2.3f:1.6f,ink);
            c.restore();
        }
    }
    private void wings(boolean night){
        // Slim ivory wing bars with yellow inner bars and low red triangular nose.
        line(103,Y+4,377,Y+4,4.2f,0xff131415);
        line(103,Y+3,377,Y+3,2.1f,ink);
        poly(0xff27241b,113,Y-7,184,Y-7,211,Y+4,203,Y+11,180,Y+3,113,Y+3);
        poly(0xff27241b,367,Y-7,296,Y-7,269,Y+4,277,Y+11,300,Y+3,367,Y+3);
        poly(night?0xffb8a344:0xffffe348,117,Y-6,182,Y-6,207,Y+5,202,Y+9,179,Y+1,117,Y+1);
        poly(night?0xffb8a344:0xffffe348,363,Y-6,298,Y-6,273,Y+5,278,Y+9,301,Y+1,363,Y+1);
        poly(0xff2b211e,X-48,Y+6,X,Y-12,X+48,Y+6,X+42,Y+10,X,Y+2,X-42,Y+10);
        poly(night?0xffa45b3a:0xffd66a42,X-42,Y+6,X,Y-9,X+42,Y+6,X,Y+1);
        line(X-36,Y+6,X,Y-4,1.15f,amber);line(X,Y-4,X+36,Y+6,1.15f,amber);
    }
    private void speedScale(boolean demo,boolean starting,double t){
        float x=82;
        box(66,167,98,286,4,0xff090e12);
        text("FAST",x,164,10,ink,true);text("SLOW",x,291,10,ink,true);
        circle(x,181,2.1f,ink);circle(x,267,2.1f,ink);
        line(x-7,Y,x+7,Y,1.2f,ink);
        if(demo&&!starting){
            float yy=Y+(float)(35*Math.sin(t*.34));
            poly(0xff24251c,x-14,yy-5,x+3,yy-5,x+10,yy,x+3,yy+5,x-14,yy+5);
            poly(amber,x-12,yy-3.5f,x+2,yy-3.5f,x+8,yy,x+2,yy+3.5f,x-12,yy+3.5f);
        }else plaque("SPD",x,Y+4,33,0xff8c2926,0xfff3e5d3);
    }
    private void lowerMask(boolean night){
        // Grey lower apron shapes the opening like the reference casing.
        shape(65,332,415,332,415,350,386,373,302,396,178,396,94,373,65,350);
        fill(panelDark);p.setShader(new LinearGradient(0,332,0,397,night?0xff34434a:0xff53636a,panelDark,Shader.TileMode.CLAMP));c.drawPath(path,p);
        line(65,333,415,333,1.4f,night?0xff526168:0xff839294);
        screw(123,372,-33);
    }
    /** Passive liquid-damped ball, inset across the bottom of the horizon. */
    private void slipTube(double slip,boolean night){
        float centerY=338,half=63;
        // A concave-up curved tube: the ends rise slightly above the centre.
        path.reset();path.moveTo(X-half,centerY-5);
        path.cubicTo(X-half/3,centerY+1.667f,X+half/3,centerY+1.667f,X+half,centerY-5);
        for(int layer=0;layer<3;layer++){
            int col=layer==0?0xff172025:layer==1?(night?0xff89918a:0xffe0ded1):(night?0xff9a9380:0xffe4dfc8);
            float width=layer==0?18:layer==1?14:11;
            fill(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawPath(path,p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);p.setStyle(Paint.Style.FILL);
        // Fixed centre marks, with a ball diameter between them.
        for(int side:new int[]{-1,1})line(X+side*9,centerY-7,X+side*9,centerY+7,1.4f,0xff252c2b);
        if(Double.isFinite(slip)){
            float n=(float)Math.max(-1,Math.min(1,slip));
            float xx=X+n*56,yy=centerY-5*(n*56/half)*(n*56/half);
            circle(xx,yy,5.9f,0xff161b1c);
            fill(0xff262a28);p.setShader(new RadialGradient(xx-1.6f,yy-2,7,new int[]{0xff717774,0xff262b29,0xff090d0d},new float[]{0f,.45f,1f},Shader.TileMode.CLAMP));c.drawCircle(xx,yy,5.2f,p);
        }else text("SLIP --",X,centerY+3.4f,8,0xff3d4140,true);
    }
    public static boolean cageHit(float x,float y){return x>=322&&x<=392&&y>=340&&y<=407;}
    public static boolean powerHit(float x,float y){return x>=87&&x<=159&&y>=340&&y<=407;}
    private void powerKnob(boolean powered){
        float x=123,y=371;circle(x,y,22,0xff121a1e);ring(x,y,21,1.5f,0xff85949a);
        circle(x,y,17,0xff303c43);text(powered?"ON":"OFF",x,y+4,12,powered?ink:amber,true);
        text("PWR",x,y-26,10,ink,true);
    }
    private void cageKnob(boolean engaged,boolean night){
        float x=357,y=371;
        circle(x+1.5f,y+2,23,0xaa071014);
        circle(x,y,22,0xff121a1e);ring(x,y,21,1.7f,night?0xff748080:0xff9ca8a7);
        fill(0xff45535a);p.setShader(new RadialGradient(x-6,y-7,29,new int[]{0xff657278,0xff303e45,0xff12191e},new float[]{0f,.65f,1f},Shader.TileMode.CLAMP));c.drawCircle(x,y,18.6f,p);
        for(int i=0;i<16;i++){
            double a=2*Math.PI*i/16;
            line(x+(float)Math.sin(a)*16.8f,y+(float)Math.cos(a)*16.8f,x+(float)Math.sin(a)*20.1f,y+(float)Math.cos(a)*20.1f,1,0xff131c21);
        }
        if(engaged)ring(x,y,18.3f,1.8f,amber);
        text("CAGE",x,y+4.5f,11.8f,engaged?amber:ink,true);
    }
    private static double lateralValue(boolean demo,boolean starting,double t,boolean obs,RunwayObservation.Reading rr,boolean test,double sweep,boolean flicker){
        if(test)return -sweep;
        if(starting)return Double.NaN;
        if(obs)return rr==null?Double.NaN:rr.lateral;
        return demo?AttitudeMath.demoNeedle(t,false,flicker).deflection:Double.NaN;
    }
    private static double verticalValue(boolean demo,boolean starting,double t,boolean obs,RunwayObservation.Reading rr,boolean test,double sweep,boolean flicker){
        if(test)return sweep;
        if(starting)return Double.NaN;
        if(obs)return rr==null?Double.NaN:rr.vertical;
        return demo?AttitudeMath.demoNeedle(t,true,flicker).deflection:Double.NaN;
    }
    // Two frame-mounted mechanical cross pointers. Each has a dark bent
    // support, a warm illuminated blade and a tiny specular edge. Neither
    // pointer rotates with the attitude ball; deflections are independent.
    private void needleStem(float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3){
        path.reset();path.moveTo(x0,y0);path.cubicTo(x1,y1,x2,y2,x3,y3);
        fill(0xff171917);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.0f);
        p.setStrokeCap(Paint.Cap.ROUND);c.drawPath(path,p);
        p.setStrokeWidth(1.0f);p.setColor(0xff71674a);c.drawPath(path,p);
        p.setStrokeCap(Paint.Cap.BUTT);p.setStyle(Paint.Style.FILL);
    }
    private void illuminatedBlade(float x0,float y0,float x1,float y1,boolean night){
        float ox=y0==y1?0:1.6f,oy=y0==y1?1.6f:0;
        line(x0+ox,y0+oy,x1+ox,y1+oy,4.0f,0x990c0e0c);
        line(x0,y0,x1,y1,3.8f,night?0xff59451c:0xff9a711b);
        line(x0,y0,x1,y1,2.7f,night?0xffc9a64a:0xffffcf43);
        line(x0-ox*.44f,y0-oy*.44f,x1-ox*.44f,y1-oy*.44f,.75f,night?0xffe6cc77:0xfffff09a);
    }
    private void horizontalNeedle(double vertical,boolean night){
        if(!Double.isFinite(vertical))return;
        float offset=CrossNeedleGeometry.offset(vertical);
        float yy=Y-offset;
        float extent=CrossNeedleGeometry.halfSpan(offset,R-5);
        path.reset();path.addCircle(X,Y,R-3,Path.Direction.CW);c.save();c.clipPath(path);
        // Right-side bent arm enters from the bezel and curves into the blade.
        needleStem(X+extent-28,yy,X+extent-12,yy,X+extent-13,yy+15,X+extent+8,yy+16);
        illuminatedBlade(X-extent+10,yy,X+extent-27,yy,night);
        line(X-extent+5,yy,X-extent+10,yy,1.3f,0xff25231a);
        c.restore();
    }
    private void longNeedle(double lateral,boolean night){
        if(!Double.isFinite(lateral))return;
        float offset=CrossNeedleGeometry.offset(lateral);
        float xx=X+offset;
        float extent=CrossNeedleGeometry.halfSpan(offset,R-5);
        path.reset();path.addCircle(X,Y,R-3,Path.Direction.CW);c.save();c.clipPath(path);
        // Top-mounted stem bends sideways before the lit vertical blade.
        needleStem(xx,Y-extent+29,xx,Y-extent+11,xx-17,Y-extent+14,xx-17,Y-extent-9);
        illuminatedBlade(xx,Y-extent+28,xx,Y+extent-11,night);
        line(xx,Y+extent-11,xx,Y+extent-6,1.3f,0xff25231a);
        c.restore();
    }
    private void runwayMarker(float xx,float locY,boolean night){
        int color=night?0xffac752f:0xffffaa38;
        // Moving miniature runway silhouette and bright centreline in the lower window.
        poly(0xff402f20,xx-12,locY-14,xx+12,locY-14,xx+8,locY+3,xx-8,locY+3);
        poly(color,xx-10,locY-12,xx+10,locY-12,xx+6,locY+2,xx-6,locY+2);
        line(xx,locY-11,xx,locY+1,1.5f,night?0xffe6d9a1:0xfffff0b4);
    }
    private void scales(boolean ils,boolean demo,boolean starting,double t,boolean obs,RunwayObservation.Reading rr,boolean test,double sweep,boolean flicker,boolean night){
        if(!ils)return;
        int needle=night?0xffb5ba43:0xfff3fa51;
        float gsX=398,gsHalf=47,locY=365,locHalf=48;
        box(gsX-10,Y-62,gsX+10,Y+62,1.8f,0xff090e13);
        // Small, deep lower window rather than a modern electronic bar.
        box(X-62,locY-19,X+62,locY+19,3,0xff20282b);
        box(X-59,locY-16,X+59,locY+16,2,0xff070b10);
        for(int i=-2;i<=2;i++){
            float xx=X+i*locHalf/2,yy=Y+i*gsHalf/2;
            if(i==0){line(xx,locY+2,xx,locY+11,1.7f,ink);line(gsX-6,yy,gsX+6,yy,1.5f,ink);}
            else{circle(xx,locY+7,1.9f,ink);circle(gsX,yy,2.0f,ink);}
        }
        text(test?"TEST":obs?"VERT":"G/S",gsX,Y-66,10,test?amber:ink,true);text(test?"TEST":obs?"LAT":"LOC",X,locY+29,11,test?amber:ink,true);
        if(test){
            float xx=X-(float)sweep*locHalf,yy=Y-(float)sweep*gsHalf;
            runwayMarker(xx,locY,night);
            poly(needle,gsX-15,yy,gsX-3,yy-3.8f,gsX+6,yy-2.8f,gsX+6,yy+2.8f,gsX-3,yy+3.8f);
            return;
        }
        if(obs){
            if(!starting&&rr!=null&&Double.isFinite(rr.lateral)){
                float xx=X+(float)rr.lateral*locHalf;runwayMarker(xx,locY,night);
            }else plaque("LAT",X,locY+3,49,0xffa52524,0xfffff1dc);
            if(!starting&&rr!=null&&Double.isFinite(rr.vertical)){
                float yy=Y-(float)rr.vertical*gsHalf;poly(needle,gsX-15,yy,gsX-3,yy-3.8f,gsX+6,yy-2.8f,gsX+6,yy+2.8f,gsX-3,yy+3.8f);
            }else plaque("VERT",gsX,Y+4,39,0xffa52524,0xfffff1dc);
            return;
        }
        if(demo&&!starting){
            AttitudeMath.DemoNeedle loc=AttitudeMath.demoNeedle(t,false,flicker),gs=AttitudeMath.demoNeedle(t,true,flicker);
            float xx=X+(float)loc.deflection*locHalf;
            float yy=Y-(float)gs.deflection*gsHalf;
            runwayMarker(xx,locY,night);
            poly(needle,gsX-15,yy,gsX-3,yy-3.8f,gsX+6,yy-2.8f,gsX+6,yy+2.8f,gsX-3,yy+3.8f);
            if(!loc.valid)plaque("LOC",X,locY+3,38,0xffa52524,0xfffff1dc);
            if(!gs.valid)plaque("G/S",gsX,Y+4,35,0xffa52524,0xfffff1dc);
        }else{
            plaque("LOC",X,locY+3,49,0xffa52524,0xfffff1dc);
            plaque("G/S",gsX,Y+4,35,0xffa52524,0xfffff1dc);
        }
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean ils,double demoSeconds,String source){
        draw(canvas,a,night,demo,starting,false,ils,demoSeconds,source);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,false,null,"");
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,0);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,testSeconds,true,false);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds,boolean powered,boolean rundown){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,testSeconds,powered,rundown,true);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds,boolean powered,boolean rundown,boolean flicker){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,testSeconds,powered,rundown,flicker,false);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds,boolean powered,boolean rundown,boolean flicker,boolean dhManualTest){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,testSeconds,powered,rundown,flicker,dhManualTest,starting?testSeconds:(!powered?AttitudeMath.RUNDOWN_SECONDS:0),a!=null&&Double.isFinite(a.bank));
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds,boolean powered,boolean rundown,boolean flicker,boolean dhManualTest,double powerSeconds,boolean liveReady){
        draw(canvas,a,night,demo,starting,caging,ils,demoSeconds,source,obs,rr,runway,testSeconds,powered,rundown,flicker,dhManualTest,powerSeconds,liveReady,demo?SlipBallMath.demo(demoSeconds):Double.NaN);
    }
    public void draw(Canvas canvas,AttitudeMath.Reading a,boolean night,boolean demo,boolean starting,boolean caging,boolean ils,double demoSeconds,String source,boolean obs,RunwayObservation.Reading rr,String runway,double testSeconds,boolean powered,boolean rundown,boolean flicker,boolean dhManualTest,double powerSeconds,boolean liveReady,double slip){
        boolean test=powered&&ils&&(caging||(starting&&testSeconds<AttitudeMath.STARTUP_NEEDLE_TEST_SECONDS));
        double sweep=test?AttitudeMath.needleSweep(testSeconds,caging?AttitudeMath.CAGE_SECONDS:AttitudeMath.STARTUP_NEEDLE_TEST_SECONDS):0;
        c=canvas;ink=night?0xffbcad85:0xffe6e5d6;amber=night?0xffb7954c:0xffe3ce60;
        panel=night?0xff3d4d53:0xff899da4;panelDark=night?0xff25343c:0xff506773;
        boolean dhTest=powered&&(dhManualTest||caging||(starting&&testSeconds<AttitudeMath.STARTUP_NEEDLE_TEST_SECONDS));
        boolean dhLit=powered&&(dhTest||(!starting&&!caging&&demo&&AttitudeMath.demoDh(demoSeconds)));
        plate(night,dhLit,dhTest);ball(a,night);bankScale();
        wings(night);
        if(powered&&ils)longNeedle(lateralValue(demo,starting||caging,demoSeconds,obs,rr,test,sweep,flicker),night);
        if(powered&&ils)horizontalNeedle(verticalValue(demo,starting||caging,demoSeconds,obs,rr,test,sweep,flicker),night);
        speedScale(demo,starting||caging,demoSeconds);lowerMask(night);slipTube(slip,night);powerKnob(powered);cageKnob(caging,night);
        boolean invalid=!powered||starting||caging||a==null||!Double.isFinite(a.bank);
        if(invalid){
            double primary=caging?1:AttitudeMath.flagDeployment(powerSeconds,powered,starting,liveReady,false);
            double secondary=caging?1:AttitudeMath.flagDeployment(powerSeconds,powered,starting,liveReady,true);
            movingFlag("ATT",X-91,Y-60,46,primary,false);
            movingFlag(!powered?"OFF":caging?"CAGE":starting?"GYRO":"FAIL",X+91,Y-60,54,secondary,true);
            if(primary>0){
                c.save();c.clipRect(69,341,98,352);
                float yOffset=(float)(1-primary)*11;
                box(69,341+yOffset,98,352+yOffset,2,0xffbb2926);text("ATT",83.5f,350+yOffset,8,0xffffeee3,true);
                c.restore();
            }
        }
        scales(ils,powered&&demo,!powered||starting||caging,demoSeconds,powered&&obs,powered?rr:null,test,sweep,flicker,night);
        String status=!powered?(rundown?"SIM RUN-DOWN":"GYRO OFF"):caging?"CAGING":starting?"SIM SPIN-UP":demo?(ils?"SIM ILS":"SIM"):a==null||!Double.isFinite(a.bank)?"ATT INVALID":source;
        plaque(obs?((runway.equals("FMC TRACK")||runway.equals("RETURN TRACK")||runway.startsWith("DME "))?"GPS TRACK / NOT ILS":"GPS OBS / NOT ILS"):status,X,412,148,invalid&&!obs?0xff8e2924:0xff151e23,invalid&&!obs?0xffffe8d8:obs?0xff74e1f4:demo?amber:ink);
        // Numerical readout is retained unobtrusively outside the classic face.
        String values=!powered||starting||caging||a==null?"P --   B --":Double.isFinite(a.bank)?String.format(Locale.US,"P %+.0f°   B %+.0f°",a.pitch,a.bank):String.format(Locale.US,"P %+.0f°   B --",a.pitch);
        text(test?(obs?runway+" • NEEDLE TEST":"NEEDLE TEST"):obs?runway+" • "+(invalid?status:rr==null?"NO GPS":rr.status):values,X,438,13,invalid?0xffff9a80:test?amber:ink,false);
    }
}
