package com.niuqu.humanverification;

import io.github.humbleui.types.Rect;
import io.github.humbleui.skija.Picture;
import io.github.humbleui.skija.PictureRecorder;
import static com.niuqu.humanverification.HvTokens.*;

/** Route transitions do not invalidate the cached world backdrop. */
final class PageMotion {
    private final Panel p;
    private record Route(int kind,int legal,int section,int detail){}
    private Route route;
    private long entered, optionsAt;
    float options=1;
    float optionOpacity(int slot){
        float delay=Math.min(9,slot)*MOTION_OPTION_STEP;
        float u=Math.clamp((options*MOTION_OPTION_DURATION-delay)/380f,0f,1f);
        float tail=1-u;
        return 1-tail*tail*tail;
    }
    private Picture current,previous;
    private Picture lastRound;
    private static final Rect BOARD=Rect.makeXYWH(12,100,336,330);
    boolean sliding(){return lastRound!=null;}
    void nextRound(){
        endRound();
        if(route!=null&&route.kind()==p.kind){lastRound=current;current=null;}
    }
    void endRound(){if(lastRound!=null){lastRound.close();lastRound=null;}}
    private void drawRound(){
        if(lastRound==null){p.c.drawPicture(current);return;}
        float t=Math.clamp((p.ui.time-p.slideAt)/(float)MOTION_DURATION,0,1);
        if(t>=1){endRound();p.c.drawPicture(current);return;}
        float dx=336*HvShell.Frame.travel(t);
        p.c.save();
        p.c.clipRect(BOARD,io.github.humbleui.skija.ClipMode.DIFFERENCE,false);
        p.c.drawPicture(current);p.c.restore();
        p.c.save();p.c.clipRect(BOARD);
        p.c.save();p.c.translate(-dx,0);p.c.clipRect(BOARD);p.c.drawPicture(lastRound);p.c.restore();
        p.c.translate(336-dx,0);p.c.clipRect(BOARD);p.c.drawPicture(current);p.c.restore();
    }
    private int oldWidth,width;
    private float oldScale,scale;
    private float transition;
    void close(){
        endRound();
        if(current!=null){current.close();current=null;}
        if(previous!=null){previous.close();previous=null;}
    }
    void paint(float cx,float cy){
        var canvas=p.c;
        if(previous!=null){
            if(transition>=1||p.visual.closed()){previous.close();previous=null;}
            else{
                float fade=HvShell.Frame.travel(transition);
                canvas.save();
                canvas.translate(cx,cy+oldScale*MOTION_LIFT*fade);canvas.scale(oldScale,oldScale);
                canvas.translate(-oldWidth/2f,-250);
                canvas.saveLayerAlpha(Rect.makeXYWH(-60,-60,oldWidth+120,620),Math.round(255*(1-fade)*p.visual.alpha()));
                canvas.drawPicture(previous);canvas.restore();canvas.restore();
            }
        }
        width=p.panelWidth();scale=p.scale;
        canvas.translate(cx,cy+scale*frame.dy());canvas.scale(scale,scale);canvas.translate(-width/2f,-250);
        var bounds=Rect.makeXYWH(-60,-60,width+120,620);
        if(frame.alpha()<1)canvas.saveLayerAlpha(bounds,Math.round(255*frame.alpha()));
        try{
            if(frame.mode()==HvShell.Mode.OFF){close();p.paint();return;}
            // Capture only UI commands; never retain the world surface or replay input.
            try(var recorder=new PictureRecorder()){
                p.c=recorder.beginRecording(bounds);
                try{p.paint();}finally{p.c=canvas;}
                if(current!=null)current.close();
                current=recorder.finishRecordingAsPicture();
                drawRound();
            }
        }finally{if(frame.alpha()<1)canvas.restore();}
    }
    HvShell.Frame frame;
    boolean inside;
    private boolean layer;
    private Hit viewport;
    void viewport(int x,int y,int w,int h){
        viewport=new Hit(x,y,w,h);p.c.save();p.c.clipRect(Rect.makeXYWH(x,y,w,h));
    }
    void endViewport(){p.c.restore();viewport=null;}
    private record Shift(Hit area,float dy,float zoom,Hit clip,boolean visible){
        int inverse(int value,float center,float offset){return (int)Math.floor(center+(value+.5f-center-offset)/zoom);}
        int x(int x){return inverse(x,area.x()+area.w()/2f,0);}
        int y(int y){return inverse(y,area.y()+area.h()/2f,dy);}
    }
    private final java.util.ArrayList<Shift> shifts=new java.util.ArrayList<>();
    private int pointerX,pointerY;
    // Invert the last painted local transform, topmost control first.
    private int resolve(int x,int y,boolean vertical){
        boolean vacated=false;
        for(int i=shifts.size()-1;i>=0;i--){
            var shift=shifts.get(i);
            if(shift.clip!=null&&!shift.clip.has(x,y))continue;
            int sx=shift.x(x),sy=shift.y(y);
            if(shift.area.has(sx,sy))return !shift.visible?-1:vertical?sy:sx;
            vacated|=shift.area.has(x,y);
        }
        return vacated?-1:vertical?y:x;
    }
    int hitY(int x,int y){return resolve(x,y,true);}
    int dragX(Hit row,int x){
        for(var shift:shifts)if(shift.area.equals(row))return shift.x(x);
        return x;
    }
    int hitX(int x,int y){return resolve(x,y,false);}
    PageMotion(Panel p){this.p=p;}
    void update(){
        shifts.clear();
        Route next=new Route(p.kind,p.legal,p.trust.active()?-1:p.tab,
            p.trust.active()?p.trust.route():p.kind==14?p.mail.route():p.kind>=0?0:p.tab==3?p.brand:0);
        if(!next.equals(route)){
            if(route!=null&&route.kind()<0&&next.kind()<0){
                // Console navigation changes the options only. Never restart the shell.
                optionsAt=p.ui.time;
            }else if(route!=null){
                optionsAt=0;
                if(previous!=null)previous.close();
                previous=current;current=null;oldWidth=width;oldScale=scale;
                entered=p.ui.time;p.ui.clear();
            }
            route=next;
        }
        var shell=p.visual;
        float progress=shell.mode()==HvShell.Mode.OFF?1:Math.clamp((p.ui.time-entered)/(float)MOTION_DURATION,0,1);
        options=shell.full()?
            Math.clamp((p.ui.time-optionsAt)/(float)MOTION_OPTION_DURATION,0,1):1;
        transition=progress;
        frame=new HvShell.Frame(Math.min(progress,shell.progress()),shell.mode(),shell.closed());
    }
    void begin(HvShell.Group group,int index,int x,int y,int w,int h){
        inside=true;
        pointerX=p.ui.x;pointerY=p.ui.y;
        // Fixed navigation tabs stay still; only actual content cards cascade,
        // matching AC Settings' list viewport slots.
        boolean option=options<1&&group==HvShell.Group.CONTENT;
        layer=option||frame.progress()<1&&frame.full();
        if(!layer)return;
        float u=frame.group(group,index);
        float reveal=option?optionOpacity(index):1;
        // AC uses one item clock for opacity, rise and zoom: the first frame is hidden.
        float opacity=u*reveal;
        p.c.saveLayerAlpha(Rect.makeXYWH(x-4,y-4,w+8,h+22),Math.round(255*opacity));
        float dy=MOTION_LIFT*(1-u)+MOTION_OPTION_RISE*(1-reveal);
        if(p.kind<0&&(group==HvShell.Group.CONTENT||option))dy=ConsoleLayout.listOffset(dy);
        float scale=.97f+.03f*reveal;
        // A clipped row may already be moving under the edge. Keep its hit box in
        // the same viewport coordinates; the scroll itself provides the movement.
        if(viewport!=null){
            dy=Math.min(dy,HvTokens.LAYOUT_CONTROL_GAP);
            if(y<viewport.y()||y+h>viewport.bottom()){dy=0;scale=1;}
        }
        Shift shift=new Shift(new Hit(x,y,w,h),dy,scale,viewport,viewport==null||Math.round(255*opacity)>0);
        shifts.add(shift);
        p.ui.x=shift.x(pointerX);p.ui.y=shift.y(pointerY);
        p.c.translate(x+w/2f,y+h/2f+dy);
        p.c.scale(scale,scale);
        p.c.translate(-x-w/2f,-y-h/2f);
    }
    void end(){if(layer)p.c.restore();p.ui.x=pointerX;p.ui.y=pointerY;inside=false;}
}
