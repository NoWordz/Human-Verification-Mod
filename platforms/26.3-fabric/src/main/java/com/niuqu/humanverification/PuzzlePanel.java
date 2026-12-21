package com.niuqu.humanverification;

import static com.niuqu.humanverification.VariantPanel.Mob.*;
import io.github.humbleui.types.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.VerificationScreen.*;

final class PuzzlePanel {
    final Panel p;
    final Puzzle q;
    final int k;
    final Hit[] tiles;
    private final MemeCard meme;
    private final PuzzleExpansionPanel extra;
    static final Hit RESET=new Hit(18,437,96,47),PLAY=new Hit(22,104,148,50),VISUAL=new Hit(190,104,148,50);
    static final String[] ITEMS={"apple","diamond","emerald","cookie","carrot","gold_ingot","coal","stick","book"};
    PuzzlePanel(Panel panel,Practice practice){
        p=panel;k=p.kind;q=new Puzzle(k,rng,now(),practice);
        // The repair puzzle uses vanilla blocks and does not need a bundled photo.
        meme=k>=32&&k<=37?new MemeCard(this):null;
        extra=q.expansion==null?null:new PuzzleExpansionPanel(this);
        tiles=new Hit[q.gesture!=null?0:k==20?2:q.cells.size()];
        for(int i=0;i<tiles.length;i++)tiles[i]=extra!=null?extra.tile(i):switch(k){
            case 25 -> new Hit(21+i%3*107,232+i/3*65,104,62);
            case 36 -> new Hit(24+i%3*104,292+i/3*44,104,44);
            case 31 -> new Hit(21+i%5*64,105+i/5*64,61,61);
            case 20 -> new Hit(22+i*170,356,146,60);
            case 23,27 -> new Hit(55+i%2*126,170+i/2*126,124,124);
            case 24,28 -> new Hit(21+i%3*107,132+i/3*180,104,86);
            default -> new Hit(21+i%3*107,170+i/3*85,104,82);
        };
    }
    private boolean ready(){return switch(k){case 32->p.enderman.ready();case 37->p.pigs.ready();default->true;};}
    void submit(){if(ready()&&now()>=q.until&&q.held<0)p.result(q.correct());}
    int at(int x,int y){for(int i=0;i<tiles.length;i++)if(tiles[i].has(x,y))return i;return -1;}
    void click(int x,int y){
        if(!ready())return;
        if(Hit.SEND.has(x,y)){submit();return;}
        if(RESET.has(x,y)){q.reset(now());return;}
        if(k==32){q.gesture.start(x,y);return;}
        if(k==33){
            if(MemeRound.BUCKET.has(x,y))q.gesture.bucket(now());
            return;
        }
        if(k==29){
            if(PLAY.has(x,y)){
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SOUNDS[q.goal],1f));
                return;
            }
            if(VISUAL.has(x,y)){q.hint=!q.hint;return;}
        }
        int i=at(x,y);if(i<0)return;
        if(extra!=null&&q.expansion.source(i)){q.held=i;return;}
        if(k==22)q.picks.clear();
        q.select(i,now());
        if(k==22||k==23||k==28||k==31)q.held=i;
    }
    void drag(int x,int y,boolean release){
        if(k==32){if(ready())q.gesture.move(x,y,release);else q.gesture.reset();return;}
        if(q.held<0)return;
        int i=at(x,y);
        if(extra!=null){
            if(release){q.expansion.drop(q.picks,q.held,i);q.held=-1;}
            return;
        }
        if(i>=0&&i!=q.held&&(release||k==22||k==31)){
            if(k!=22||q.path.contains(i))q.select(i,now());
            q.held=i;
        }
        if(release)q.held=-1;
    }
    int x(int i){return tiles[i].x()+tiles[i].w()/2;}
    int y(int i){return tiles[i].y()+tiles[i].h()/2;}
    void label(String s,int x,int y,int size){p.text(s,x,y,94,size,dark,true);}
    void dot(float x,float y,float r,int color){p.c.drawCircle(x,y,r,p.ink.setColor(color));}
    private void banner(String key){p.prose(83,103,244,155,17,dark,true,p.t(key));}
    private void road(int i,int x,int y){
        boolean current=i/3==q.crossingRow(),stop=q.red(i,p.ui.time);
        p.box(x-50,y-39,100,78,current?0xff3f536d:0xff8090a2);
        for(int j=-2;j<=2;j++)p.box(x+j*18-6,y-25,12,50,0x55ffffff);
        if(q.picks.contains(i)){
            if(i==q.picks.getLast())p.variant.head(ZOMBIE,x,y,46);
            else p.check(x,y,12,white);
            return;
        }
        p.box(x-42,y-32,30,64,0xff172231);
        for(int j=0;j<2;j++)dot(x-27,y-15+j*30,10,(j==0)==stop?(stop?0xffff5959:0xff49ef92):0xff34445a);
        if(q.occupied(i))p.variant.head(VILLAGER,x+18,y,42);
        else if(stop){p.line(x+7,y-10,x+27,y+10,4,white);p.line(x+7,y+10,x+27,y-10,4,white);}
        else {p.line(x+17,y+14,x+17,y-12,4,white);for(int d:new int[]{-1,1})p.line(x+17,y-12,x+17+d*10,y-2,4,white);}
        if(!current)p.box(x-50,y-39,100,78,0x88d7e1ee);
    }
    private void chest(int v,int x,int y,boolean active,float hot){
        p.box(x-47,y-36,94,72,active?blue:0xff63422b);
        p.box(x-43,y-32,86,64,0xffb77b3a);
        if(p.ui.time<q.until){
            p.box(x-40,y-29,80,58,0xff392b26);
            p.variant.image("item/"+ITEMS[v],x,y,48);
        }else{
            p.box(x-43,y-9,86,5,0xff493225);
            p.box(x-7,y-15,14,22,0xffdce8eb);
            if(active)p.check(x+26,y+16,8,white);
            p.box(x-43,y-32,86,64,(int)(hot*50)<<24|0xffffff);
        }
    }
    private void village(int i,int x,int y,boolean active){
        if(!q.open.contains(i)){
            p.box(x-51,y-40,102,80,0xffc8e2bc);
            p.variant.image((i+q.a)%2==0?"block/poppy":"block/oak_sapling",x,y,42);
            return;
        }
        if(i==q.goal){
            p.variant.image("block/oak_door_top",x,y-18,36);
            p.variant.image("block/oak_door_bottom",x,y+18,36);
        }else if(i==q.bell()&&!q.rang)p.variant.image("item/bell",x,y,52);
        else if(!active)dot(x,y,6,blue);
        if(active)p.variant.head(VILLAGER,x,y,50);
    }
    // The thumbnail and the four pieces use the same block grid and crop.
    private void house(float x,float y,float size){
        float d=size/8;
        p.box(x,y,size,size,0xffbfe5ff);
        String roof=q.a%2==0?"bricks":"spruce_planks";
        for(int row=0;row<8;row++)for(int col=0;col<8;col++){
            String block=null;
            if(row==7)block="grass_block_side";
            else if(row<4&&Math.abs(col-3.5f)<=row+.5f)block=roof;
            else if(row>=4&&col>=1&&col<=6){
                block=col==1||col==6?"oak_log":row==6?"cobblestone":"oak_planks";
                if(row==5&&(col==2||col==5))block="glass";
                if(col==3+q.b%2&&row>=5)block=row==5?"oak_door_top":"oak_door_bottom";
            }else if(row==6&&col==0)block="poppy";
            else if(row==1&&col==5)block="cobblestone";
            if(block!=null)p.variant.image("block/"+block,x+(col+.5f)*d,y+(row+.5f)*d,d);
        }
    }
    private void piece(int v,int x,int y,float inset){
        float size=124-2*inset,l=x-size/2,t=y-size/2;
        p.c.save();try{
            p.c.clipRect(Rect.makeXYWH(l,t,size,size));
            house(l-v%2*size,t-v/2*size,size*2);
        }finally{p.c.restore();}
    }
    private static final String[] COPPER={"copper_block","exposed_copper","weathered_copper","oxidized_copper"};
    private void caveTile(Puzzle.Rock rock,int x,int y,boolean active){
        p.c.save();p.c.translate(x,y);p.c.rotate(90*rock.turns());
        p.variant.image("block/"+rock.base(),0,0,76);
        if(!rock.diamond())p.variant.image("block/glow_lichen",0,0,76);
        p.box(-38,-38,76,76,0x40061224);
        p.c.restore();
        if(active){dot(x+35,y-26,12,blue);p.check(x+35,y-26,7,white);}
    }
    private static final net.minecraft.sounds.SoundEvent[] SOUNDS={SoundEvents.CREEPER_PRIMED,SoundEvents.ZOMBIE_AMBIENT,
        SoundEvents.VILLAGER_AMBIENT,SoundEvents.BELL_BLOCK,SoundEvents.BUCKET_EMPTY,SoundEvents.PISTON_EXTEND,
        SoundEvents.FLINTANDSTEEL_USE,SoundEvents.SHEEP_SHEAR,SoundEvents.CHEST_OPEN};
    private static final String[] SOURCES={"item/bell","item/water_bucket","block/piston_side","item/flint_and_steel","item/shears"};
    private static final String[] GOODS={"emerald","wheat","bread","paper","book","carrot","potato","stick","apple"};

    private void rune(int value,int x,int y){
        p.box(x-28,y-28,56,56,0xff483453);
        p.variant.rune('A'+(value+q.a*3)%26,x+4,y,44);
    }
    void clue(){
        if(q.theme==Puzzle.Theme.CAVE){
            p.variant.image("item/iron_pickaxe",48,130,40);banner("caveClue");
        }else if(q.theme==Puzzle.Theme.COPPER){
            p.variant.image("item/honeycomb",48,130,40);banner("copperClue");
        }
        switch(k){
            case 16 -> {
                p.variant.image("block/enchanting_table_side",51,130,44);
                for(int j=0;j<3;j++)rune(q.cells.get(q.path.get(j)),120+72*j,130);
            }
            case 25 -> {
                boolean before=p.ui.time<q.until;
                p.variant.head(CREEPER,58,146,48);
                p.prose(95,106,112,210,16,dark,true,p.t(before?"beforeBlast":"afterBlast"));
                p.box(215,102,120,120,0xff30282a);
                for(int j=0;j<9;j++){
                    if(before||!q.path.contains(j))p.variant.image("block/"+Puzzle.WALL.get(q.wall.get(j)),235+j%3*40,122+j/3*40,40);
                }
                if(before)p.box(23,214,178*(q.until-p.ui.time)/3500f,4,blue);
            }
            case 30 -> {
                int n=q.picks.size();p.variant.head(VILLAGER,48,130,40);
                p.prose(80,104,176,157,16,dark,true,p.t(n<3&&now()-q.missedAt<700?"tradeNo":"trade"+n));
                if(n<3)p.variant.image("item/"+GOODS[q.cells.get(q.path.get(n))],299,130,46);
                else p.check(299,130,15,blue);
            }
            case 17 -> {
                p.variant.head(ZOMBIE,48,130,40);
                banner(q.correct()?"crossed":p.ui.time-q.missedAt<850?"trafficMiss":"puzzle17clue");
                p.box(21,158,318,4,0xffd1ddec);
                if(!q.correct())p.box(21,158,318*(1-(p.ui.time-q.started)%2200/2200f),4,blue);
            }
            case 18 -> {
                p.variant.head(ENDERMAN,48,130,40);
                if(p.ui.time<q.until){banner("puzzle18clue");p.box(21,158,318*(q.until-p.ui.time)/4000f,4,blue);}
                else{
                    float show=p.ui.enabled?PanelMotion.ease(p.ui.time-q.until,300):1;
                    p.variant.image("item/"+ITEMS[q.cells.get(q.goal)],99,130,28+show*16);
                    p.prose(131,104,202,158,17,dark,true,p.t("stolen"));
                }
            }
            case 19 -> {p.variant.image("item/bell",48,130,39);banner(q.rang?"rang":"toBell");}
            case 20 -> {
                label("→  "+q.cells.get(q.goal),180,127,23);
                for(int i=0;i<102;i++){
                    int dy=i/3;
                    p.box(78+i,180-dy,1.5f,115,blue);
                    p.box(281-i,180-dy,1.5f,115,0xff49399c);
                    p.box(78+i,180-dy,1.5f,2*dy,0xff8bbcff);
                    p.box(281-i,180-dy,1.5f,2*dy,0xff8bbcff);
                }
                p.text(""+q.cells.get(q.position),128,258,86,36,white,true);
                p.text(""+q.cells.get((q.position+1)%4),232,258,86,36,white,true);
            }
            case 23 -> {p.variant.head(CREEPER,48,130,40);p.prose(78,104,180,158,16,dark,true,p.t("puzzle23clue"));house(268,100,64);}
            case 26 -> {
                int d=q.picks.isEmpty()?9:Integer.compare(q.goal,q.cells.get(q.picks.getFirst()))*9;
                p.line(80,143+d,280,143-d,4,blue);p.line(180,143,180,164,5,dark);
                label(q.a+" + "+q.b,104,122+d,22);
                label(q.picks.isEmpty()?"?":""+q.cells.get(q.picks.getFirst()),256,122-d,22);
            }
            case 29 -> {
                p.button(22,22,104,148,50,p.t("listen"),true);
                p.button(23,190,104,148,50,p.t(q.hint?"soundHint"+q.goal:"visual"),false);
            }
        }
    }
    void draw(){
        q.advance(now());int brand=Challenge.service(k);
        String task=switch(q.theme){
            case CAVE -> "caveTask";
            case COPPER -> "copperTask";
            case VERTICAL -> "creativeTask";
            case CLASSIC,WATERLOGGED -> "task"+k;
        };
        p.banner(brand,p.t(task));
        if(meme!=null||extra!=null){
            if(extra!=null)extra.draw();else meme.draw();
            p.button(21,18,437,96,47,p.t("resetPuzzle"),false);
            return;
        }
        clue();
        for(int i=0;i<tiles.length;i++){
            Hit h=tiles[i];int x=x(i),y=y(i),v=q.cells.get(i);
            boolean active=q.picks.contains(i)||q.matched.contains(i)||i==q.first||i==q.second;
            float hot=p.ui.interaction(i>=20?i+4:i,p.phase==0&&p.ui.time>=q.until&&(k!=17||q.crossingRow()==i/3)&&h.has(p.ui.x,p.ui.y));
            float sel=p.ui.tween(96+i,active,155);
            p.page.begin(HvShell.Group.CONTENT,i,h.x(),h.y(),h.w(),h.h());
            p.box(h.x(),h.y(),h.w(),h.h(),k==31&&!q.open.contains(i)?dark:HvTokens.BUTTON_HOVER);
            p.box(h.x(),h.y(),h.w(),h.h(),((int)(hot*45+sel*80)<<24)|(blue&0xffffff));
            switch(k){
                case 15 -> {
                    if(q.theme==Puzzle.Theme.CAVE)caveTile(q.rocks.get(v),x,y,active);
                    else label(""+v,x,y,30);
                }
                case 16 -> rune(v,x,y);
                case 25 -> {
                    if(p.ui.time>=q.until)p.variant.image("block/"+Puzzle.WALL.get(v),x,y,54);
                    else label("?",x,y,23);
                    if(active){dot(x+35,y-16,11,blue);p.check(x+35,y-16,6,white);}
                }
                case 29 -> {
                    switch(v){
                        case 0 -> p.variant.head(CREEPER,x,y,44);
                        case 1 -> p.variant.head(ZOMBIE,x,y,44);
                        case 2 -> p.variant.head(VILLAGER,x,y,44);
                        case 8 -> chest(v,x,y,active,hot);
                        default -> p.variant.image(SOURCES[v-3],x,y,48);
                    }
                }
                case 30 -> p.variant.image("item/"+GOODS[v],x,y,48);
                case 17 -> road(i,x,y);
                case 18 -> chest(v,x,y,active,hot);
                case 19 -> village(i,x,y,active);
                case 31 -> {
                    if(i==q.goal)p.variant.head(VILLAGER,active?x+13:x,y,active?27:42);
                    if(active)p.variant.head(ZOMBIE,i==q.goal?x-13:x,y,i==q.goal?24:40);
                }
                case 20 -> p.arrow(x,y,i==0?-18:18,dark);
                case 21,24,28 -> {if(k==24&&!active)label("?",x,y,32);else p.variant.image("item/"+ITEMS[(v+q.a)%9],x,y,48+hot*6);}
                case 22 -> {if(q.path.contains(i)){dot(x,y,23,white);label(""+(1+q.path.indexOf(i)),x,y,24);}}
                case 23 -> piece(v,x,y,sel*6+hot*2);
                case 27 -> {
                    if(q.theme==Puzzle.Theme.COPPER)p.variant.image("block/"+COPPER[v],x,y,92);
                    else {p.box(x-53,y-53,106,106,dark);dot(x,y,39,white);if(v<3)dot(x-13-21*v,y,39,dark);}
                }
                default -> label(""+v,x,y,30);
            }
            if(active&&(k==27||k==16||k==30)){
                if(k==27)dot(h.x()+14,h.y()+14,12,white);
                label(""+(q.picks.indexOf(i)+1),h.x()+14,h.y()+14,16);
            }
            if(k==17||k==19)p.box(h.x(),h.y(),h.w(),h.h(),(int)(hot*54)<<24|0xffffff);
            p.page.end();
        }
        if(k==22)for(int j=1;j<q.picks.size();j++)join(q.picks.get(j-1),q.picks.get(j));
        if(k==28)for(int i=0;i<3;i++)if(q.matched.contains(i))join(i,q.cells.lastIndexOf(q.cells.get(i)));
        p.button(21,18,437,96,47,p.t("resetPuzzle"),false);
    }
    void join(int i,int j){p.line(x(i),y(i)+23,x(j),y(j)+(k==28?-23:23),3,blue);}
}
