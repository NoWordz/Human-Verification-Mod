package com.niuqu.humanverification;

/** Positions are in rows. Retarget from the last painted position, including on reversal. */
final class RowScroll {
    final Hit rail;
    final int max;
    private final int thumb;
    private int target;
    private float from,position,grab;
    private long since;
    private boolean dragging;
    RowScroll(int right,int top,int height,int rows,int visible){
        rail=new Hit(right-12,top,12,height);
        max=Math.max(0,rows-visible);
        thumb=Math.max(32,height*visible/Math.max(rows,visible));
    }
    int row(){return target;}
    int offset(int pitch){return Math.round(position*pitch);}
    private float top(){return rail.y()+position*(rail.h()-thumb)/max;}
    void wheel(int delta,long time,boolean animate){
        int next=Math.clamp(target+delta,0,max);
        if(dragging||next==target)return;
        from=position;target=next;since=time;
        if(!animate)position=from=target;
    }
    void update(long time,boolean animate){
        if(!dragging)position=animate?from+(target-from)*PanelMotion.ease(time-since,185):target;
    }
    boolean press(int x,int y){
        if(max==0||!rail.has(x,y))return false;
        float d=y-top();grab=d>=0&&d<thumb?d:thumb*.5f;
        dragging=true;return drag(y,false,0);
    }
    boolean drag(int y,boolean release,long time){
        if(!dragging)return false;
        position=Math.clamp((y-rail.y()-grab)*max/(rail.h()-thumb),0f,(float)max);
        target=Math.round(position);from=position;since=time;dragging=!release;
        return true;
    }
    void draw(Panel p){
        if(max==0)return;
        int w=dragging||rail.has(p.ui.x,p.ui.y)?8:5;
        p.box(rail.x()+6-w/2,rail.y(),w,rail.h(),0xffdde6f1);
        p.box(rail.x()+6-w/2,top(),w,thumb,Panel.blue);
    }
}
