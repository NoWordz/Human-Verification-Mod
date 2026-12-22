package com.niuqu.humanverification;

/** Body of a full-size challenge, between the banner and action buttons. */
final class ChallengeLayout {
    static final int LEFT=18, WIDTH=Hit.SEND.right()-LEFT;
    static final int TOP=94+HvTokens.LAYOUT_GAP, BOTTOM=Hit.SEND.y()-12;
    static final int GAP=HvTokens.LAYOUT_CONTROL_GAP+1;
    static final int SHORT=40, TALL=66;

    static Hit pair(int index){
        int height=(BOTTOM-TOP-73)/2;
        Hit cell=grid(index,3,2,0);
        return new Hit(cell.x(),index<3?TOP:BOTTOM-height,cell.w(),height);
    }

    static Hit grid(int index,int columns,int rows,int reserved){
        int col=index%columns,row=index/columns,top=TOP+reserved;
        int w=WIDTH+GAP,h=BOTTOM-top+GAP;
        int x=col*w/columns,y=row*h/rows;
        return new Hit(LEFT+x,top+y,(col+1)*w/columns-x-GAP,(row+1)*h/rows-y-GAP);
    }
}
