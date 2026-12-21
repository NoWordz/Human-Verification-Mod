package com.niuqu.humanverification;

import io.github.humbleui.types.Rect;
import java.util.concurrent.ThreadLocalRandom;

final class Eye {
    private long previous, idle, blink, glance, guideUntil; void guide(){guideUntil=VerificationScreen.now()+650;}
    private int lastX,lastY;
    private double x,y,angle;

    void draw(Panel p,float cx,float cy,float scale){
        long now=p.ui.time;
        boolean animate=p.ui.enabled;
        if(previous==0 || lastX!=p.ui.x || lastY!=p.ui.y){
            idle=now;lastX=p.ui.x;lastY=p.ui.y;
        }
        double dx=lastX-cx,dy=lastY-cy;
        if(animate&&now<guideUntil){dx=0;dy=Welcome.OK.midY()-cy;} else if(animate && now-idle>=2000){
            if(now>=glance){
                angle=ThreadLocalRandom.current().nextDouble(2*Math.PI);
                glance=now+ThreadLocalRandom.current().nextLong(800,1900);
            }
            dx=Math.cos(angle)*120;dy=Math.sin(angle)*120;
        }
        double norm=Math.max(120,Math.hypot(dx,dy));
        double ease=animate?1-Math.exp(-(now-previous)/96.0):1;
        x+=(dx/norm*42-x)*ease;y+=(dy/norm*8-y)*ease;previous=now;
        if(now>blink+180)blink=now+ThreadLocalRandom.current().nextLong(3000,7000);
        float lid=animate?Math.min(1,Math.abs(now-blink-90)/90f):1;
        float openness=Math.max(.04f,lid*p.visual.alpha());
        p.c.save();
        try{
            p.c.translate(cx,cy);p.c.scale(scale,scale*openness);
            p.c.drawOval(Rect.makeXYWH(-94,-46,188,92),p.ink.setColor(0xff090b10));
            p.c.drawOval(Rect.makeXYWH(-83,-35,166,70),p.ink.setColor(Panel.white));
            float pupil=26-3*p.ui.tween(103,Welcome.OK.has(lastX,lastY),150);p.c.drawCircle((float)x,(float)y,pupil,p.ink.setColor(0xff090b10));
            p.c.drawCircle((float)x+9,(float)y-9,6,p.ink.setColor(Panel.white));
        }finally{p.c.restore();}
    }
}
