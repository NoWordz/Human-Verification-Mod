package com.niuqu.humanverification;

import static com.niuqu.humanverification.Panel.*;

final class WorkshopPanel {
    static final Hit BOOTS=new Hit(18,102,324,56);
    static Hit tile(int k,int i){
        if(k==69){
            if(i>=8)return ChallengeLayout.grid(i-8,2,1,223);
            return new Hit(18+i%4*82,150+i/4*80,78,77);
        }
        int columns=k==66?1:k==70?3:5;
        return ChallengeLayout.grid(i,columns,columns==1?3:columns,k==66?60:ChallengeLayout.SHORT);
    }
    private static final String[] SHELVES={"","block/bookshelf","block/enchanting_table_top","block/torch"};
    private static final String[] TEMPLE={"block/sandstone_top","block/ladder","item/diamond","block/stone","block/cut_sandstone"};
    private static final String[] CHANNEL={"","item/water_bucket","item/lava_bucket","","","block/cobblestone"};
    private static final String[] LOOT={"item/diamond","item/emerald","item/ender_pearl","item/snowball","item/iron_pickaxe"};
    static void draw(PuzzlePanel b){
        Puzzle q=b.q;Panel p=b.p;int k=q.k;
        String hint=p.t("work"+k);
        if(k==67)hint+="   "+Workshop.levels(q.cells)+" / 30";
        if(k==70)hint+="   "+java.util.Collections.frequency(q.cells,0)+" / 3";
        if(k==66){
            p.variant.image("item/diamond_boots",46,131,42);
            p.text(hint,207,131,260,16,dark,true);
        }else p.text(hint,180,121,319,16,dark,true);
        for(int i=0;i<b.tiles.length;i++){
            Hit h=b.tiles[i];int x=b.x(i),y=b.y(i),v=q.cells.get(i),n=q.picks.indexOf(i);
            float hot=p.ui.interaction(i>=20?i+4:i,p.phase==0&&!(k==67&&i==12)&&h.has(p.ui.x,p.ui.y));
            p.page.begin(HvShell.Group.CONTENT,i,h.x(),h.y(),h.w(),h.h());
            p.box(h.x(),h.y(),h.w(),h.h(),n>=0?0xffbbdcff:HvTokens.BUTTON_HOVER);
            p.box(h.x(),h.y(),h.w(),h.h(),((int)(hot*40)<<24)|(blue&0xffffff));
            switch(k){
                case 66 -> {
                    p.variant.image("item/enchanted_book",54,y,46);
                    p.text(p.t("bookCost"+v),90,y,158,17,dark,false);
                    int cost=Workshop.cost(q.cells,i,n<0?q.picks.size():n);
                    p.text((n<0?"":(n+1)+".  ")+cost+" Lv",291,y,88,16,cost>=40?0xffba3322:dark,true);
                }
                case 67 -> {if(v!=0)p.variant.image(SHELVES[v],x,y,46);}
                case 68 -> {
                    if(v==4)p.box(h.x(),h.y(),h.w(),h.h(),0xff80563c);
                    p.variant.image(TEMPLE[v],x,y,v==3?31:v==4?35:45);
                    if(v==3)p.text(p.t("plate"),x,y,52,13,white,true);
                    if(n>=0)p.check(x,y,10,blue);
                }
                case 69 -> {if(v!=0)p.variant.image(CHANNEL[v],x,y,58);
                    if(i<4&&v==0&&q.workshop.correct(q.cells,q.picks)){
                        if(i==1+q.workshop.variant%2)p.box(h.x(),h.y(),h.w(),h.h(),0xff438de2);
                        else p.variant.image("block/cobblestone",x,y,58);
                    }}
                case 70 -> {if(v>0){p.variant.image(LOOT[v/100],x,y-5,49);p.text(""+(v%100),x+28,y+25,40,17,dark,true);}}
            }
            p.page.end();
        }
        if(k==66&&q.held>=0)p.variant.image("item/enchanted_book",p.ui.x,p.ui.y,38);
    }
}
