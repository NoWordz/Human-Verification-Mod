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
    private int oldWidth,width;
    private float oldScale,scale;
    private float transition;
    void close(){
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
                canvas.drawPicture(current);
            }
        }finally{if(frame.alpha()<1)canvas.restore();}
    }
    HvShell.Frame frame;
    boolean inside;
    private boolean layer;
    private record Shift(Hit area,int offset){}
    private final java.util.ArrayList<Shift> shifts=new java.util.ArrayList<>();
    private int pointerY;
    // Resolve against the last painted frame, including gaps above displaced rows.
    int hitY(int x,int y){
        boolean vacated=false;
        for(var shift:shifts){
            if(shift.area.has(x,y-shift.offset))return y-shift.offset;
            vacated|=shift.area.has(x,y);
        }
        return vacated?-1:y;
    }
    PageMotion(Panel p){this.p=p;}
    void update(){
        shifts.clear();
        Route next=new Route(p.kind,p.legal,p.trust.active()?-1:p.tab,
            p.trust.active()?p.trust.route():p.kind==14?p.mail.route():p.kind>=0?0:p.tab==3?p.brand:p.actionIndex);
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
        float progress=shell.mode()==HvShell.Mode.OFF?1:Math.clamp((p.ui.time-entered)/(float)(shell.full()?MOTION_DURATION:MOTION_REDUCED),0,1);
        options=shell.full()&&shell.quality()!=HvShell.Quality.MERGED?
            Math.clamp((p.ui.time-optionsAt)/(float)MOTION_OPTION_DURATION,0,1):1;
        transition=progress;
        frame=new HvShell.Frame(Math.min(progress,shell.progress()),shell.mode(),shell.quality(),shell.closed());
    }
    void begin(HvShell.Group group,int index,int x,int y,int w,int h){
        inside=true;
        pointerY=p.ui.y;
        // Fixed navigation tabs stay still; only actual content cards cascade,
        // matching AC Settings' list viewport slots.
        boolean option=options<1&&(group==HvShell.Group.CONTENT
            ||group==HvShell.Group.CONTROLS&&x>=Panel.LEFT&&y<430);
        layer=option||frame.progress()<1&&frame.full()&&frame.quality()!=HvShell.Quality.MERGED;
        if(!layer)return;
        float u=frame.group(group,index);
        float reveal=option?optionOpacity(group==HvShell.Group.CONTENT?index:Math.max(0,(y-55)/32)):1;
        // AC uses one item clock for opacity, rise and zoom: the first frame is hidden.
        float opacity=u*reveal;
        p.c.saveLayerAlpha(Rect.makeXYWH(x-4,y-4,w+8,h+22),Math.round(255*opacity));
        float dy=MOTION_LIFT*(1-u)+MOTION_OPTION_RISE*(1-reveal);
        if(p.kind<0){
            if(group==HvShell.Group.CONTENT||option)dy=ConsoleLayout.listOffset(dy);
            int offset=Math.round(dy);
            p.ui.y-=offset;
            shifts.add(new Shift(new Hit(x,y,w,h),offset));
        }
        float scale=.97f+.03f*reveal;
        p.c.translate(x+w/2f,y+h/2f+dy);
        p.c.scale(scale,scale);
        p.c.translate(-x-w/2f,-y-h/2f);
    }
    void end(){if(layer)p.c.restore();p.ui.y=pointerY;inside=false;}
}
