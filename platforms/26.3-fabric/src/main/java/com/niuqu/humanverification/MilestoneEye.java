package com.niuqu.humanverification;

import io.github.humbleui.types.Rect;
import static com.niuqu.humanverification.TrustBook.Event.*;

final class MilestoneEye {
    private final Eye curious=new Eye();
    private long started=-1;
    enum Mood { CURIOUS, HAPPY, SUSPICIOUS, SHOCKED, GLITCH, PROUD }
    static Mood mood(int events,long elapsed,boolean animate){
        if((events&TRICK.bit())!=0){
            if(animate&&elapsed<900)return Mood.SUSPICIOUS;
            if(animate&&elapsed<1200)return Mood.GLITCH;
            if(elapsed<2200||(events&(GALLERY.bit()|ALL.bit()))==0)return Mood.SHOCKED;
        }
        if((events&ALL.bit())!=0)return animate&&elapsed%3000>=1700?Mood.PROUD:Mood.HAPPY;
        if((events&GALLERY.bit())!=0)return Mood.PROUD;
        return animate&&elapsed<950?Mood.CURIOUS:Mood.HAPPY;
    }

    void draw(Panel p,float cx,float cy,float scale,int events){
        long now=p.ui.time;
        boolean animate=p.ui.enabled;
        if(started<0)started=now;
        long elapsed=now-started;
        Mood mood=mood(events,elapsed,animate);
        float wave=animate?(float)Math.sin(elapsed*.005):0;
        if(mood==Mood.CURIOUS){
            p.c.save();
            try{
                p.c.translate(cx,cy);p.c.rotate(wave*7);p.c.translate(-cx,-cy);
                curious.draw(p,cx,cy,scale);
            }finally{p.c.restore();}
            return;
        }
        float openness=Math.max(.04f,p.visual.alpha());
        float radius=26,tilt=0,lookX=Math.clamp((p.ui.x-cx)*.18f,-30,30),lookY=Math.clamp((p.ui.y-cy)*.05f,-6,6);
        switch(mood){
            case HAPPY -> {cy-=Math.abs(wave)*9;openness*=.84f;}
            case SUSPICIOUS -> {openness*=.52f;tilt=-7;scale*=1+Math.min(1,elapsed/900f)*.11f;}
            case SHOCKED -> {
                float recoil=animate?Math.max(0,1-(elapsed-1200)/450f):0;
                scale*=1-.13f*recoil;openness*=1.2f;radius=14-4*recoil;
            }
            case PROUD -> {tilt=-9+wave*5;openness*=.68f;lookY=-7;lookX*=.65f;cy-=5;}
            case GLITCH -> {cx+=(elapsed/40%2==0?5:-5);lookX=-lookX;}
        }
        p.c.save();
        try{
            p.c.translate(cx,cy);p.c.rotate(tilt);p.c.scale(scale,scale*openness);
            p.c.drawOval(Rect.makeXYWH(-94,-46,188,92),p.ink.setColor(0xff090b10));
            if(mood==Mood.HAPPY){
                p.c.drawOval(Rect.makeXYWH(-95,-19,190,86),p.ink.setColor(Panel.white));
                return;
            }
            p.c.drawOval(Rect.makeXYWH(-83,-35,166,70),p.ink.setColor(Panel.white));
            p.c.drawCircle(lookX,lookY,radius,p.ink.setColor(0xff090b10));
            p.c.drawCircle(lookX+radius*.35f,lookY-radius*.35f,radius*.23f,p.ink.setColor(Panel.white));
            if(mood==Mood.GLITCH){
                float offset=elapsed/50%2==0?12:-12;
                p.box(-92+offset,-17,184,5,0xff090b10);
                p.box(-94-offset,8,188,6,Panel.white);
                p.box(-60+offset,19,108,3,0xff090b10);
            }
        }finally{p.c.restore();}
    }
}
