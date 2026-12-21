package com.niuqu.humanverification;

/** Half-open panel coordinates, shared by drawing and input. */
record Hit(int x,int y,int w,int h) {
    int right(){return x+w;}
    int bottom(){return y+h;}
    int midY(){return y+h/2;}
    boolean has(int px,int py){return px>=x && px<x+w && py>=y && py<y+h;}
    static final Hit CHECK=new Hit(20,234,32,32), PRIVACY=new Hit(230,268,54,20), TERMS=new Hit(296,268,54,20),
        SEND=new Hit(238,437,104,47), LEFT=new Hit(22,351,146,65), RIGHT=new Hit(192,351,146,65),
        HANDLE=new Hit(24,350,54,54), RESTORE=new Hit(200,453,144,39), SAVE=new Hit(552,453,152,39);
    static int link(int x,int y){return PRIVACY.has(x,y)?1:TERMS.has(x,y)?2:0;}
    static int turn(int x,int y){return LEFT.has(x,y)?-1:RIGHT.has(x,y)?1:0;}
}
