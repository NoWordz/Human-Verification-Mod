package com.niuqu.humanverification;

import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.VerificationScreen.now;

/** Fictional local case. No identity, answer or mail leaves this screen. */
final class Suspension {
    private enum Page { CHECK, QUESTION, LETTER, APPEAL }
    private Page page;
    int route(){return page.ordinal();}
    private long since;
    private final Panel p;
    private static final Hit YES=new Hit(24,350,149,46),NO=new Hit(187,350,149,46),
        APPEAL=new Hit(184,429,152,45), CANCEL=new Hit(24,429,134,45),
        PROOF=new Hit(179,341,157,47), BACK=new Hit(24,341,141,47);
    Suspension(Panel p){this.p=p;}
    boolean initial(){return page==Page.CHECK;}
    boolean appealed(){return page==Page.APPEAL;}
    void reset(){page=Page.CHECK;}
    void question(){open(Page.QUESTION);}
    private void open(Page next){page=next;since=p.last=now();p.ui.clear();}
    void click(int x,int y){
        if(CANCEL.has(x,y)){p.host.onClose();return;}
        switch(page){
            case QUESTION -> {if(YES.has(x,y))open(Page.LETTER);else if(NO.has(x,y))p.result(true);}
            case LETTER -> {if(APPEAL.has(x,y))open(Page.APPEAL);}
            case APPEAL -> {if(PROOF.has(x,y))p.result(true);else if(BACK.has(x,y))open(Page.LETTER);}
        }
    }
    private void action(int id,Hit hit,String label,boolean primary){
        p.button(id,hit.x(),hit.y(),hit.w(),hit.h(),label,primary);
    }
    private float reveal(int delay){return p.visual.full()?PanelMotion.ease(Math.max(0,p.ui.time-since-delay/3),HvTokens.MOTION_DURATION-75):1;}
    private void line(String key,int y,int size,int color,int delay){
        float u=reveal(delay);
        p.text(p.t(key),26,y+10*(1-u),308,size,(color&0xffffff)|((int)(255*u)<<24),false);
    }
    void draw(){
        boolean letter=page==Page.LETTER;
        int rust=0xffa24525;
        float u=reveal(0);
        p.c.save();
        try{
            // Only the letter content animates; controls stay anchored.
            p.box(2,2,356,496,0xfffcfaf6);
            p.box(2,2,356*u,4,0xffdf6633);
            PanelArt.icon(p,6,40,37,33);
            p.text(PanelArt.brand(6),65,37,155,21,dark,false);
            p.line(24,66,336,66,1,0xffded8ce);
            if(page==Page.QUESTION){
                line("second",105,16,grey,15);
                p.text("Are you Chinese?",180,213,316,31,dark,true);
                action(10,YES,"Yes",true);action(11,NO,"No",false);
            }else if(letter){
                line("sender",92,14,grey,15);
                line("suspended",136,25,rust,55);
                int signature=APPEAL.y()-HvTokens.LAYOUT_GAP-59;
                String join=p.t("letter1").endsWith("。")?"":" ";
                p.prose(26,163,308,signature-HvTokens.LAYOUT_GAP,16,(int)(255*reveal(100))<<24|(dark&0xffffff),false,
                    p.t("dear"),p.t("letter1")+join+p.t("letter2"),p.t("letter3")+join+p.t("letter4"));
                p.box(24,signature,312,59,0xfff4eee5);
                line("signature",signature+17,15,dark,205);line("case",signature+41,14,grey,225);
                action(12,APPEAL,p.t("appeal"),true);
            }else{
                line("case",96,14,grey,10);line("review",136,23,dark,40);
                p.prose(26,166,308,PROOF.y()-HvTokens.LAYOUT_GAP-34,16,(int)(255*reveal(70))<<24|(dark&0xffffff),false,
                    p.t("timeline1"),p.t("timeline2"),p.t("timeline3"));
                line("objection",PROOF.y()-24,16,grey,175);
                action(13,BACK,p.t("readAgain"),false);action(14,PROOF,p.t("prove"),true);
            }
            action(15,CANCEL,p.t("cancel"),false);
        }finally{p.c.restore();}
    }
}
