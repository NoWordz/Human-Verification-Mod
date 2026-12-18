package com.niuqu.humanverification;
record GridAnswer(int required,int optional) {
    // astronaut.png full frame, rows read left to right, top to bottom.
    // Wing crosses into column three; adjacent tip and base are ambiguous.
    static final GridAnswer SHUTTLE=new GridAnswer(0x08c8,0x0404);
    boolean accepts(int selected){return (selected&required)==required && (selected&~(required|optional))==0;}
}
