package com.niuqu.humanverification;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.renderer.entity.state.EndermanRenderState;
import net.minecraft.world.entity.EntityTypes;
import java.util.List;
import io.github.humbleui.types.Rect;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.MemeRound.*;

final class MemeCard {
    private final PuzzlePanel g;
    private final Panel p;
    private final Puzzle q;
    private static final String[] BED={"red","orange","yellow","lime","cyan","blue","purple"};
    private final int scene;
    private static final String[] WARPED={"wild1_88.jpg","wild1_90.jpg","wild1_95.jpg"};
    MemeCard(PuzzlePanel game){
        g=game;p=g.p;q=g.q;
        scene=switch(q.k){
            case 32 -> SceneDeck.capture(WARPED[q.a%WARPED.length]);
            case 36 -> SceneDeck.capture("wild7_41.jpg");
            default -> -1;
        };
    }
    private void capture(int top,int width,int height){
        var src=p.img(scene);
        float scale=Math.min(src.getWidth()/(float)width,src.getHeight()/(float)height);
        p.c.drawImageRect(src,Rect.makeXYWH((src.getWidth()-width*scale)/2,(src.getHeight()-height*scale)/2,width*scale,height*scale),
                Rect.makeXYWH((360-width)/2f,top,width,height));
    }
    private void image(String path,int x,int y,int size){p.variant.image(path,x,y,size);}
    private void hint(String key){
        p.box(28,ChallengeLayout.TOP,304,50,0xe6ffffff);
        p.prose(31,ChallengeLayout.TOP,298,ChallengeLayout.TOP+50,16,dark,true,p.t(key));
    }
    void draw(){
        switch(q.k){
            case 32 -> {gaze();return;}
            case 33 -> {falling();return;}
            case 35 -> {
                if(q.theme!=Puzzle.Theme.VERTICAL){
                    String name=I18n.get(q.copperKey());
                    if(q.theme==Puzzle.Theme.WATERLOGGED)name=I18n.get("screen.humanverification.wetName",name);
                    p.prose(25,104,310,160,19,dark,true,name);
                }
            }
            case 36 -> {landscape(135,true);landscape(292,false);return;}
            default -> {}
        }
        for(int i=0;i<9;i++){
            Hit h=g.tiles[i];int x=g.x(i),y=g.y(i),v=q.cells.get(i);
            boolean selected=q.picks.contains(i);
            float hover=p.ui.interaction(i,p.phase==0&&h.has(p.ui.x,p.ui.y));
            p.page.begin(HvShell.Group.CONTENT,i,h.x(),h.y(),h.w(),h.h());
            p.box(h.x(),h.y(),h.w(),h.h(),selected?blue:HvTokens.BUTTON_HOVER);
            p.box(h.x()+3,h.y()+3,h.w()-6,h.h()-6,q.k==34?0xff432632:0xffeef3f9);
            switch(q.k){
                case 34 -> bed(v,x,y);
                case 35 -> copper(v,x,y);
                case 37 -> p.pigs.draw(p,x,y,v==q.goal,(v+q.a)%2==0);
            }
            p.box(h.x(),h.y(),h.w(),h.h(),(int)(hover*44)<<24|0x2473df);
            if(selected){g.dot(x+37,y-26,11,blue);p.check(x+37,y-26,6,white);}
            p.page.end();
        }
    }
    static EntityPreview endermanPreview(){
        return new EntityPreview(new EntityPreview.View(()->{
            var state=new EndermanRenderState();
            state.entityType=EntityTypes.ENDERMAN;
            state.lightCoords=0xf000f0;
            state.boundingBoxWidth=.6f;state.boundingBoxHeight=2.9f;state.eyeHeight=2.55f;
            return state;
        },80,1.45f,2.86f,0,List.of(),List.of()),256);
    }
    private void gaze(){
        var m=q.gesture;
        capture(ChallengeLayout.TOP,318,421-ChallengeLayout.TOP);
        p.box(21,165,318,256,0x30368f91);
        p.box(21,163,318,2,0x99ffffff);
        if(m.done||m.miss)hint(m.done?"safeLook":"seen");
        // Keep the eyes on the original hit circle. Scale to the space below it.
        int size=(421-m.eyeY)*256/216;
        int top=m.eyeY-Math.round(size*40f/256);
        g.dot(m.eyeX,m.eyeY,GAZE_RADIUS,0x60420d61);
        p.enderman.draw(p,new Hit(m.eyeX-size/2,top,size,size));
        for(int i=0;i<40;i++){
            double angle=i*Math.PI/20;
            int x=m.eyeX+(int)Math.round(GAZE_RADIUS*Math.cos(angle));
            int y=m.eyeY+(int)Math.round(GAZE_RADIUS*Math.sin(angle));
            p.box(x-2,y-2,4,4,i%2==0?0xffe99bff:0xffae49df);
        }
        p.box(END-22,MID-22,44,44,0x9952d4bc);
        p.box(END-20,MID-20,40,40,0xff14262a);
        image("item/ender_pearl",END,MID,36);
        if(!m.done){
            g.dot(m.x,m.y,20,0x77000000);
            image("gui/sprites/hud/crosshair",m.x,m.y,31);
        }else p.check(END,MID,14,white);
    }
    private void falling(){
        var m=q.gesture;long time=p.ui.time;
        boolean ready=m.fallingAt<0;
        p.box(28,ChallengeLayout.TOP,304,350-ChallengeLayout.TOP,0xffbce5ff);
        p.box(52,138,90,10,white);p.box(70,130,42,9,white);p.box(238,178,72,12,white);
        if(m.done||m.miss)hint(m.done?"landed":"splat");
        p.box(28,265,304,60,0xff82dabb);
        for(int j=0;j<12;j++)image("block/stone",41+j*25,337,25);
        double t=m.fall(time);
        int foot=m.done?309:m.miss?325:175+(int)(150*t*t);
        if(m.done)p.box(97,309,166,16,0xff397beb);
        image("item/iron_boots",180,foot-9,34);
        p.line(155,foot,205,foot,3,dark);
        p.button(22,BUCKET.x(),BUCKET.y(),BUCKET.w(),BUCKET.h(),p.t(m.done?"landed":ready?"jump":m.miss?"retryFall":"pour"),!m.done);
        image(m.done?"item/bucket":"item/water_bucket",60,390,34);
    }
    private void bed(int v,int x,int y){
        if(v<2){image("block/respawn_anchor_side"+(v==0?0:1+q.a%4),x,y,60);return;}
        String id="block/"+BED[(v-2+q.b)%7]+"_bed_";
        image(id+"head_up",x,y-17,34);image(id+"foot_up",x,y+17,34);
    }
    private void copper(int v,int x,int y){
        int piece=q.copperPiece(v);
        boolean wet=q.theme==Puzzle.Theme.WATERLOGGED&&v<6;
        if(wet){
            p.box(x-28,y-28,56,56,0xff4385dd);
            p.box(x-28,y-28,56,4,0xff91d7ff);
        }
        p.c.save();
        if(q.theme==Puzzle.Theme.VERTICAL&&v==q.goal)p.c.clipRect(Rect.makeXYWH(x-14,y-28,28,56));
        else if(piece%3==2){
            p.c.clipRect(Rect.makeXYWH(x-28,y-28,56,56));
            p.c.clipRect(Rect.makeXYWH(x-28,y-28,28,28),io.github.humbleui.skija.ClipMode.DIFFERENCE,false);
        }else if(piece%3==1)p.c.clipRect(Rect.makeXYWH(x-28,y,56,28));
        image("block/"+Puzzle.CUT[piece/3],x,y,56);p.c.restore();
        image("item/honeycomb",x-31,y+21,23);
        if(wet)image("item/water_bucket",x+29,y+20,23);
    }
    private void landscape(int top,boolean before){
        p.text(p.t(before?"before":"after"),24,top-14,310,15,dark,false);
        int slot=q.cells.indexOf(q.goal);
        int x=76+slot%3*104+(q.b-3)*5,y=top+22+slot/3*44;
        // Frame the same exposed cliff in both shots, never place a tunnel in the sky.
        var src=p.img(scene);
        float unit=src.getWidth()/320f;
        p.c.drawImageRect(src,Rect.makeXYWH((148-(x-24)*.5f)*unit,(166-(y-top)*.5f)*unit,156*unit,66*unit),
                Rect.makeXYWH(24,top,312,132));
        if(before){
            // A precise two-by-two opening with a receding stone lining.
            for(int j=0;j<4;j++)image("block/stone",x-7+j%2*14,y-7+j/2*14,14);
            p.box(x-12,y-12,24,24,0xff383538);
            p.box(x-9,y-10,18,19,0xff1c1b1d);
            p.box(x-6,y-8,12,14,0xff080709);
        }
        for(int i=0;i<12;i++)p.box(24,top+i*11,312,11,(78-6*i)<<24|0xc3d6df);
        if(before)return;
        for(int i=0;i<9;i++){
            Hit h=g.tiles[i];boolean selected=q.picks.contains(i);
            p.box(h.x(),h.y(),104,1,0x88ffffff);p.box(h.x(),h.y(),1,44,0x88ffffff);
            if(h.has(p.ui.x,p.ui.y)||selected)p.box(h.x(),h.y(),104,44,selected?0x992473df:0x55ffffff);
            if(selected)p.check(g.x(i),g.y(i),10,white);
        }
    }
}
