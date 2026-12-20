package com.niuqu.humanverification;

import java.util.Random;

/** State for the two continuous gestures. Coordinates are in the verification card. */
final class MemeRound {
    static final Hit BUCKET=new Hit(28,361,304,58);
    static final int START=49, END=311, MID=280, GAZE_RADIUS=42;
    final int eyeX,eyeY,duration;
    int x,y;
    long fallingAt;
    boolean dragging,miss,done;

    MemeRound(Random r){
        eyeX=145+r.nextInt(71);eyeY=245+r.nextInt(71);
        duration=2200+r.nextInt(601);
        reset();
    }
    void reset(){
        x=START;y=MID;dragging=miss=done=false;fallingAt=-1;
    }
    void start(int px,int py){
        if(!done&&Math.hypot(px-START,py-MID)<=24){reset();dragging=true;}
    }
    void move(int px,int py,boolean release){
        if(!dragging)return;
        // Test the whole swept segment, including sparse events at low frame rates.
        double dx=(double)px-x,dy=(double)py-y,len=dx*dx+dy*dy;
        double t=len==0?0:Math.clamp(((eyeX-x)*dx+(eyeY-y)*dy)/len,0,1);
        if(px<21||px>339||py<165||py>421||Math.hypot(x+t*dx-eyeX,y+t*dy-eyeY)<=GAZE_RADIUS){
            reset();miss=true;return;
        }
        x=px;y=py;
        if(release){
            dragging=false;done=Math.hypot(x-END,y-MID)<=25;
            if(!done)reset();
        }
    }
    double fall(long now){return fallingAt<0?0:Math.clamp((now-fallingAt)/(double)duration,0,1);}
    boolean inZone(long now){double t=fall(now);return t*t>=0.60&&t<1;}
    void bucket(long now){
        if(done)return;
        if(fallingAt<0||miss){reset();fallingAt=now;return;}
        done=inZone(now);miss=!done;
    }
    void advance(long now){if(!done&&fall(now)>=1)miss=true;}
}
