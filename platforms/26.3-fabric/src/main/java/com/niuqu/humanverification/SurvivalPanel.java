package com.niuqu.humanverification;

import static com.niuqu.humanverification.Panel.*;

final class SurvivalPanel {
    private final PuzzlePanel board;
    private final Panel p;
    private final Puzzle q;
    private final SurvivalRound s;
    private final int k;
    private static final String[] NAMES={"jeb_","Dinnerbone","Toast","Johnny","Grumm"};
    private static final String[] EQUIPMENT={"iron_helmet","iron_chestplate","iron_boots","bow","iron_pickaxe","iron_leggings"};
    private static final String[] DOORS={"iron","oak","iron","spruce","iron","bamboo"};
    SurvivalPanel(PuzzlePanel b){board=b;p=b.p;q=b.q;s=q.survival;k=q.k;}
    Hit tile(int i){
        int n=s.slots.size();
        int cols=n==9?3:n==3||n==5?1:2;
        return ChallengeLayout.grid(i,cols,Math.ceilDiv(n,cols),reserved());
    }
    private int reserved(){
        return switch(k){
            case 50,53,61 -> 0;
            case 54,56,65 -> ChallengeLayout.TALL;
            default -> ChallengeLayout.SHORT;
        };
    }
    private String label(String name,int v){return p.t("s"+name+"_"+v);}
    private String unit(int i,int n){return label("unit",i).replace("{}",""+n);}
    private String hint(){
        if(k==52||k==55||k==58||k==60||k==62||k==63)return label(""+k,s.variant);
        String h=p.t("sHint"+k);
        if(k==56)return h.replaceFirst("\\{\\}",""+s.origin()).replaceFirst("\\{\\}",""+s.rival()).replace("{}",""+(s.origin()/8+4));
        return k==65?h.replace("{}",label("65",s.variant)):h;
    }
    private int route(int v){
        if(v==s.rotate(6))return 4;
        if(v==s.rotate(2))return 0;
        if(v==s.rotate(4))return 5;
        if(v==s.rotate(3)||v==s.rotate(1))return 1;
        return 2+(v+s.offset)%2;
    }
    private String title(int v){return switch(k){
        case 51 -> unit(1,s.light(v));
        case 52 -> unit(0,v+3);
        case 53 -> unit(2,v+1);
        case 54 -> label("54",route(v));
        case 55 -> label("fix",v);
        case 56 -> "X = "+s.portal(v);
        case 57 -> label("57",v==3?v+s.variant:v);
        case 58 -> label("spawn",v);
        case 59 -> label("59",v);
        case 60 -> NAMES[v];
        case 61 -> unit(3,progress(v));
        case 62 -> label("aggro",v);
        case 63 -> label("milk",v);
        case 64 -> v==s.variant?label("floor",0):v==s.wall()?label("floor",1):"";
        case 65 -> label("65",v);
        default -> throw new IllegalStateException();
    };}
    private String icon(int v){return switch(k){
        case 51 -> q.picks.contains(q.cells.indexOf(v))?"block/torch":"block/stone";
        case 52 -> "block/dirt";
        case 53 -> "block/lectern_front";
        case 54 -> switch(route(v)){case 0->"item/ender_pearl";case 1->"block/blackstone";case 2->"item/golden_axe";case 3->"block/gilded_blackstone";case 4->"item/golden_boots";default->"item/gold_ingot";};
        case 55 -> switch(v){case 0->"item/hopper";case 1->"item/redstone";default->"item/bundle";};
        case 56 -> "block/obsidian";
        case 57 -> switch(v){case 0->"item/water_bucket";case 1->"block/obsidian";case 2->"item/iron_pickaxe";default->switch(s.variant){case 0->"block/diamond_ore";case 1->"item/stone_pickaxe";case 2->"item/wooden_pickaxe";default->"item/bucket";};};
        case 58 -> switch(v){case 0->"block/red_wool";case 1->"item/compass_00";default->"block/respawn_anchor_side0";};
        case 59 -> "item/"+DOORS[v]+"_door";
        case 60 -> "item/name_tag";
        case 61 -> "block/stone";
        case 62 -> switch(v){case 0->"block/gilded_blackstone";case 1->"block/gold_block";case 2->"item/golden_axe";case 3->"item/golden_sword";case 4->"item/gold_ingot";default->"item/golden_boots";};
        case 63 -> v==2?"item/glass_bottle":"item/milk_bucket";
        case 64 -> v==s.variant?"item/water_bucket":v==s.wall()?"block/stone":"item/redstone";
        case 65 -> "item/"+EQUIPMENT[v];
        default -> throw new IllegalStateException();
    };}
    private int progress(int v){
        long elapsed=Math.max(0,p.ui.time-q.started);
        return (int)Math.min(v==s.variant?100:15,elapsed/(v==s.variant?12:80));
    }
    private void villager(int x,int y,int v){
        p.variant.head(VariantPanel.Mob.VILLAGER,x,y+4,33);
        if(v==s.variant){
            for(int dx:new int[]{-16,0,16}){
                int top=y-15-Math.floorMod((int)((p.ui.time-q.started)/75)+dx,12);
                p.box(x+dx-1,top-4,2,8,0xff268a35);
                p.box(x+dx-4,top-1,8,2,0xff268a35);
            }
        }
    }
    void draw(){
        if(reserved()>0)p.prose(18,94,324,board.tiles[0].y(),16,dark,true,hint());
        for(int i=0;i<board.tiles.length;i++){
            Hit h=board.tiles[i];int x=board.x(i),y=board.y(i),v=q.cells.get(i);
            int order=q.picks.indexOf(i);boolean on=order>=0;
            float hot=p.ui.interaction(i,p.phase==0&&h.has(p.ui.x,p.ui.y));
            p.surface(h.x(),h.y(),h.w(),h.h(),on?0xffbadcff:hot>0?0xffdcecff:0xffeef3fa);
            if(k==50)p.sheep.draw(p,x,y,v==s.variant);
            else if(k==53){
                villager(x-24,y-13,v);
                p.variant.image(icon(v),x+24,y-9,36);
                p.prose(h.x()+4,y+16,h.w()-8,h.bottom()-2,15,dark,true,title(v));
            }else if(h.w()>200){
                p.variant.image(icon(v),h.x()+32,y,Math.min(42,h.h()-6));
                if(k==61){
                    p.box(h.x()+66,h.bottom()-12,222,5,0xffd3dfef);
                    p.box(h.x()+66,h.bottom()-12,222*progress(v)/100f,5,blue);
                }
                p.caption(title(v),h.x()+60,h.y(),h.w()-90,h.h(),19,dark,false);
            }else{
                boolean bare=k==64&&title(v).isEmpty();
                int size=Math.min(58,h.h()/2-4);
                p.variant.image(icon(v),x,bare?y:y-13,bare?48:size);
                if(!bare)p.prose(h.x()+4,y-13+size/2,h.w()-8,h.bottom()-2,15,dark,true,title(v));
            }
            if(on){
                int bx=h.right()-14,by=h.y()+14;
                board.dot(bx,by,11,blue);
                if(s.ordered())p.text(""+(order+1),bx,by,20,14,white,true);
                else p.check(bx,by,5,white);
            }
        }
    }
}
