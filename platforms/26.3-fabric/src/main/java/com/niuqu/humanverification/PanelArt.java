package com.niuqu.humanverification;

import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.Rect;

/** Marks use the same 24-unit geometry in the service list and challenge. */
final class PanelArt {
    private PanelArt() {}

    static String brand(int service) {
        return switch (service) {
            case 4 -> "Bedrock Labs";
            case 5 -> "勾验Jeetest";
            case 6 -> "Claudeflare";
            default -> "reCRAFTCHA";
        };
    }

    static void icon(Panel p, int service, float cx, float cy, float size) {
        p.c.save();
        try {
            p.c.translate(cx,cy);
            p.c.scale(size/24,size/24);
            switch (service) {
                case -1 -> {
                    p.box(-10,-9,20,16,0xff3578ee);
                    p.box(-7,7,14,3,0xff3578ee);
                    p.box(-4,10,8,2,0xff3578ee);
                    p.box(-10,-9,20,3,0xff80d8ff);
                    p.check(0,0,6,Panel.white);
                }
                case 4 -> {
                    for (int i=0;i<3;i++) {
                        int y=3-6*i;
                        p.box(-10,y,20,5,i==0?0xff342669:i==1?0xff6651c7:0xff9280ff);
                        p.box(i==1?-5:3,y,2,5,0xffece8ff);
                    }
                }
                case 5 -> {
                    p.c.drawCircle(0,0,11,p.ink.setColor(0xff007d75));
                    p.check(-1,1,6,Panel.white);
                    p.c.drawCircle(8,-7,4,p.ink.setColor(0xff45daa3));
                }
                case 6 -> {
                    p.c.drawCircle(3,-3,7,p.ink.setColor(0xffffb135));
                    p.c.drawCircle(-5,1,6,p.ink.setColor(0xffe96217));
                    p.box(-6,0,17,6,0xffe96217);
                    p.box(-7,8,13,2,0xffed7819);
                    p.line(-5,2,0,-2,2,Panel.white);
                    p.line(0,-2,5,2,2,Panel.white);
                }
                default -> {
                    p.box(-10,-10,9,9,0xff1a58c9);
                    p.box(1,-10,9,9,0xff439bff);
                    p.box(-10,1,9,9,0xff3988ed);
                    p.line(1,5,5,9,3,0xff144895);
                    p.line(4,9,11,1,3,0xff144895);
                }
            }
        } finally { p.c.restore(); }
    }

    // AtomChat's vertical bezel stops, with a light top edge and shaded foot.
    static void rim(Panel p,int top,int height) {
        try (var light=Shader.makeLinearGradient(0,top,0,top+height,
                new int[]{0x99ffffff,0x42ffffff,0x227490b0,0x55324c6e},
                new float[]{0,.16f,.48f,1});
             var paint=new Paint().setMode(PaintMode.STROKE).setStrokeWidth(1).setShader(light)) {
            p.c.drawRect(Rect.makeXYWH(.5f,top+.5f,p.panelWidth()-1,height-1),paint);
        }
    }
}
