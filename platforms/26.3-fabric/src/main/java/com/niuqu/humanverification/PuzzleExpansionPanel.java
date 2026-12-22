package com.niuqu.humanverification;

import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.PuzzleExpansion.*;
import static com.niuqu.humanverification.VariantPanel.Mob.*;

final class PuzzleExpansionPanel {
    private static final String[] ORES={"coal_ore","iron_ore","diamond_ore"};
    private static final String[] GEAR={"wooden_pickaxe","golden_pickaxe","stone_pickaxe","iron_pickaxe","diamond_pickaxe",
        "diamond_axe","iron_shovel","golden_hoe","stone_sword"};
    private static final String[] FLOATING={"sand","gravel","red_sand","stone","dirt","oak_planks","sand","gravel","red_sand"};
    private final PuzzlePanel board;
    private final Panel p;
    private final Puzzle q;
    private final PuzzleExpansion e;

    PuzzleExpansionPanel(PuzzlePanel board){
        this.board=board;p=board.p;q=board.q;e=q.expansion;
    }
    Hit tile(int i){
        return switch(q.k){
            case 38 -> ChallengeLayout.grid(i,4,1,ChallengeLayout.SHORT);
            case 39 -> ChallengeLayout.grid(i,3,2,186);
            case 40 -> ChallengeLayout.grid(i,1,4,0);
            case 41 -> new Hit(27+i*102,224,102,102);
            case 42 -> ChallengeLayout.pair(i);
            case 47 -> ChallengeLayout.grid(i,2,2,0);
            case 48 -> {
                int cell=q.cells.get(i);
                yield i==0?new Hit(18,204,76,120):new Hit(102+cell%4*60,114+cell/4*60,60,60);
            }
            case 49 -> ChallengeLayout.grid(i,2,1,238);
            case 43 -> ChallengeLayout.grid(i,3,3,0);
            case 45 -> ChallengeLayout.grid(i,3,3,ChallengeLayout.TALL);
            default -> ChallengeLayout.grid(i,3,3,ChallengeLayout.SHORT);
        };
    }
    private void block(String id,int x,int y,int size){p.variant.image("block/"+id,x,y,size);}
    private void item(String id,int x,int y,int size){p.variant.image("item/"+id,x,y,size);}
    private void hint(String key){p.prose(18,94,324,144,16,dark,true,p.t(key));}
    void draw(){
        p.page.begin(HvShell.Group.CONTENT,0,18,94,324,q.k==39?189:q.k==49?218:board.tiles[0].y()-94);
        switch(q.k){
            case 39 -> recipe();
            case 45 -> {
                block(ORES[e.variant],62,128,46);
                p.prose(98,98,236,157,17,dark,true,p.t("oreHint"+e.variant));
            }
            case 49 -> progress();
            case 38,41,44,46 -> hint("clue"+q.k);
        }
        p.page.end();
        if(q.k==42)for(int pair:q.picks){
            int a=pair/6,b=pair%6;
            p.line(board.x(a),board.tiles[a].bottom(),board.x(b),board.tiles[b].y(),4,0xff007d75);
        }
        for(int i=0;i<board.tiles.length;i++){
            Hit h=board.tiles[i];
            int x=board.x(i),y=board.y(i);
            boolean selected=q.picks.contains(i);
            float hot=p.ui.interaction(i,p.phase==0&&p.ui.time>=q.until&&h.has(p.ui.x,p.ui.y));
            float sel=p.ui.tween(96+i,selected,155);
            p.page.begin(HvShell.Group.CONTENT,1+(h.y()-ChallengeLayout.TOP)/64,h.x(),h.y(),h.w(),h.h());
            p.box(h.x(),h.y(),h.w(),h.h(),HvTokens.BUTTON_HOVER);
            p.box(h.x(),h.y(),h.w(),h.h(),((int)(hot*42+sel*85)<<24)|(blue&0xffffff));
            content(i,q.cells.get(i),x,y,selected);
            if(selected&&q.k!=48){
                int cx=h.right()-15,cy=h.y()+15;
                board.dot(cx,cy,12,blue);
                if(q.k==47)p.text(""+(q.picks.indexOf(i)+1),cx,cy,21,15,white,true);
                else p.check(cx,cy,7,white);
            }
            p.page.end();
        }
        if(q.held>=0){
            int x=Math.clamp(p.ui.x,22,338),y=Math.clamp(p.ui.y,112,421);
            if(q.k==42){
                p.line(board.x(q.held),256,x,y,3,blue);
                p.variant.head(VILLAGER,x,y,36);
            }else block("obsidian",x,y,42);
        }
    }
    private void recipe(){
        for(int j=0;j<9;j++){
            int x=71+j%3*58,y=131+j/3*58;
            p.box(x-27,y-27,54,54,j==e.missing?blue:HvTokens.BUTTON_HOVER);
            if(j==e.missing)p.text("?",x,y,48,25,white,true);
            else if(e.ingredient(j)>=0)item(INGREDIENTS[e.ingredient(j)],x,y,42);
        }
        p.line(226,189,254,189,3,dark);
        p.line(244,180,254,189,3,dark);p.line(244,198,254,189,3,dark);
        item(METALS[e.material]+"_"+TOOLS[e.variant],294,189,64);
    }
    private void progress(){
        int step=(int)Math.clamp((p.ui.time-q.started)/SAVE_STEP,0L,4L);
        if(step<4)hint("saveCheck");
        p.box(35,192,290,14,0xffdde5ef);
        p.box(35,192,2.9f*e.trace[step],14,0xffef8426);
        for(int i=0;i<=step;i++){
            int x=60+i*60;
            p.text(e.trace[i]+"%",x,265,57,17,dark,true);
            p.box(x-22,303-e.trace[i]*.21f,44,e.trace[i]*.21f,0xffef8426);
        }
    }
    private void content(int i,int v,int x,int y,boolean selected){
        switch(q.k){
            case 38 -> {
                item("iron_pickaxe",x,y-109,34);
                for(int row=0;row<4;row++){
                    int cy=y-55+row*50;
                    if(row==v&&v!=0){
                        p.box(x-25,cy-25,50,50,0xffef540d);
                        for(int j=0;j<4;j++)p.box(x-22+(j*13+e.variant*5)%29,cy-20+j*11,15,6,0xffffba21);
                    }else block(row==0?"dirt":"stone",x,cy,50);
                }
            }
            case 39 -> item(INGREDIENTS[v],x,y,45);
            case 40 -> {
                block("redstone_block",x-128,y,38);
                block("redstone_lamp",x+119,y,38);
                for(int j=1;j<=3;j++){
                    int left=x-109+(j-1)*70;
                    if(j!=v){p.box(left,y-4,70,8,0xffac2222);item("redstone",left+35,y,24);}
                    else p.box(left+22,y-14,26,28,0xffd2dbe5);
                }
            }
            case 41 -> {
                p.box(x-49,y-49,98,98,i==e.variant||selected?0xff337bea:0xffb6c9dc);
                if(i==e.variant||selected)item("water_bucket",x,y,54);
                for(int dx=-34;dx<=34;dx+=34){
                    block("stone",x+dx,207,34);
                    block("stone",x+dx,343,34);
                }
                if(i!=1)p.box(i==0?18:333,190,9,170,0xff738592);
            }
            case 42 -> {
                if(i<3)p.variant.head(VILLAGER,x,y-14,42);
                else block(STATIONS[v],x,y-14,45);
                board.label(p.t((i<3?"job":"station")+v),x,y+26,14);
            }
            case 43 -> {
                block(FLOATING[v],x,y-17,34);
                if(v>=6)block("stone",x,y+17,34);
            }
            case 44 -> {
                p.variant.head(v<3||v>=6?ZOMBIE:VILLAGER,x,y-10,43);
                int distance=v>=6?10+v-6+e.variant:1+(v+e.variant)%7;
                board.label(distance+" m",x,y+26,14);
            }
            case 45 -> item(GEAR[v],x,y,53);
            case 46 -> {
                if(v==0)item("water_bucket",x,y-10,43);else block(SURFACES[v],x,y-10,43);
                board.label(p.t("surface"+v),x,y+25,14);
            }
            case 47 -> {
                String wood=WOODS[e.material];
                switch(v){
                    case 0 -> block(wood+"_log",x,y,67);
                    case 1 -> block(wood+"_planks",x,y,67);
                    case 2 -> item("stick",x,y,67);
                    case 3 -> item("wooden_"+TOOLS[e.variant],x,y,67);
                }
            }
            case 48 -> {
                if(i==0){block("obsidian",x,y-10,46);board.label("× "+(2-q.picks.size()),x,y+25,16);}
                else if(!e.answer.contains(i)||selected)block("obsidian",x,y,58);
                else p.text("+",x,y,44,24,blue,true);
            }
            case 49 -> p.text(p.t(i==0?"saveNormal":"saveRollback"),x,y,142,16,p.ui.time<q.until?grey:dark,true);
        }
    }
}
