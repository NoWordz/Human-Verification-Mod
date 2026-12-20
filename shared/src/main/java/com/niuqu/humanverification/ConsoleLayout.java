package com.niuqu.humanverification;

import static com.niuqu.humanverification.HvTokens.*;

/** Design coordinates. The same half-open boxes drive paint, hover and input. */
final class ConsoleLayout {
    static final int LEFT=200,RIGHT=Hit.SAVE.right(),WIDTH=RIGHT-LEFT;
    static final int BOTTOM=Hit.SAVE.y()-LAYOUT_GAP, TOP=65, TAB_TOP=57;
    static final int ROW=(BOTTOM-TOP)/14;
    static final int WEIGHTS_TOP=BOTTOM-12*ROW;
    static final int TAB_HEIGHT=(WEIGHTS_TOP-TAB_TOP-LAYOUT_GAP-LAYOUT_CONTROL_GAP)/2;
    static final int PRACTICE_TOP=TAB_TOP+TAB_HEIGHT+LAYOUT_GAP;
    static Hit tab(boolean practice,int i){
        int columns=practice?4:5,col=i%columns;
        int pitch=WIDTH+LAYOUT_CONTROL_GAP;
        int left=LEFT+col*pitch/columns;
        int right=LEFT+(col+1)*pitch/columns-LAYOUT_CONTROL_GAP;
        return new Hit(left,TAB_TOP+i/columns*(TAB_HEIGHT+LAYOUT_CONTROL_GAP),right-left,TAB_HEIGHT);
    }
    static int tabAt(boolean practice,int x,int y){
        for(int i=0;i<(practice?4:10);i++)if(tab(practice,i).has(x,y))return i;
        return -1;
    }
    static Hit practice(int slot,int count){
        int pitch=Math.min(37,(BOTTOM-PRACTICE_TOP+LAYOUT_CONTROL_GAP)/((count+1)/2));
        int column=(WIDTH+LAYOUT_CONTROL_GAP)/2;
        return new Hit(LEFT+column*(slot%2),PRACTICE_TOP+pitch*(slot/2),column-LAYOUT_CONTROL_GAP,pitch-LAYOUT_CONTROL_GAP);
    }
    static Hit row(boolean weights,int index){
        int y=weights?WEIGHTS_TOP+(index-1)*ROW:TOP+index*ROW;
        return new Hit(LEFT,y,WIDTH,ROW);
    }
    static int rowAt(boolean weights,int y){
        int first=weights?WEIGHTS_TOP:TOP;
        return y<first||y>=BOTTOM?-1:(y-first)/ROW+(weights?1:0);
    }
    static Hit navigation(int tab){return new Hit(0,TOP+42*tab,184,42);}
    // Bound the whole list together so its last two rows cannot slide into each other.
    static float listOffset(float requested){
        return Math.min(requested,Math.max(0,Hit.SAVE.y()-BOTTOM-LAYOUT_CONTROL_GAP));
    }
}
