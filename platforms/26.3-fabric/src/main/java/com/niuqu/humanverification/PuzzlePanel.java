package com.niuqu.humanverification;

import static com.niuqu.humanverification.VariantPanel.Mob.*;
import io.github.humbleui.types.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.VerificationScreen.*;

final class PuzzlePanel {
    static final int[] DX={0,1,0,-1},DY={-1,0,1,0};
    static final String[] ORES={"coal","diamond","emerald","iron","gold","copper"};
    static final String[] FOOD={"wheat","carrot","wheat_seeds","cod"};
    final Panel p;
    final Puzzle q;
    final int k;
    final Hit[] tiles;
    private final EntityPreview[] animals;
    private final MemeCard meme;
    private final SurvivalPanel survival;
    private final PuzzleExpansionPanel extra;
    static final Hit RESET=new Hit(18,437,96,47),PLAY=new Hit(22,104,148,50),VISUAL=new Hit(190,104,148,50);
    static final String[] ITEMS={"apple","diamond","emerald","cookie","carrot","gold_ingot","coal","stick","book"};
    PuzzlePanel(Panel panel,Practice practice){
        p=panel;k=p.kind;q=new Puzzle(k,rng,now(),practice);
        // The repair puzzle uses vanilla blocks and does not need a bundled photo.
        meme=k>=32&&k<=37?new MemeCard(this):null;
        survival=q.survival==null?null:new SurvivalPanel(this);
        extra=q.expansion==null?null:new PuzzleExpansionPanel(this);
        tiles=new Hit[q.gesture!=null?0:k==20?2:q.cells.size()];
        for(int i=0;i<tiles.length;i++)tiles[i]=q.workshop!=null?WorkshopPanel.tile(k,i):survival!=null?survival.tile(i):extra!=null?extra.tile(i):switch(k){
            case 25 -> ChallengeLayout.grid(i,3,3,128);
            case 36 -> new Hit(24+i%3*104,292+i/3*44,104,44);
            case 31 -> ChallengeLayout.grid(i,5,5,0);
            case 20 -> ChallengeLayout.grid(i,2,1,244);
            case 23 -> new Hit(55+i%2*126,174+i/2*126,124,124);
            case 27 -> ChallengeLayout.grid(i,2,2,0);
            case 24 -> ChallengeLayout.grid(i,3,2,0);
            case 28 -> ChallengeLayout.pair(i);
            case 15,19,21,22,34,37 -> ChallengeLayout.grid(i,3,3,0);
            case 35 -> ChallengeLayout.grid(i,3,3,q.theme==Puzzle.Theme.VERTICAL?0:ChallengeLayout.TALL);
            default -> ChallengeLayout.grid(i,3,3,ChallengeLayout.TALL);
        };
        animals=k==28?new EntityPreview[3]:null;
        if(animals!=null)for(int i=0;i<3;i++){
            int pair=(q.cells.get(i)+q.a)%4;
            animals[i]=p.preview(animalBounds(i),FeedingPreview.view(pair),256);
        }
    }
    private Hit animalBounds(int i){return new Hit(x(i)-49,y(i)-49,98,98);}
    boolean animalsReady(){return animals[0].ready()&&animals[1].ready()&&animals[2].ready();}
    private boolean ready(){return switch(k){case 28->animalsReady();case 32->p.enderman.ready();case 37->p.pigs.ready();case 50->p.sheep.ready();default->true;};}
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
        if(k==66||k==69||k==70){q.held=i;return;}
        if(k==22)q.picks.clear();
        q.select(i,now());
        if(k==22||k==23||k==28||k==31)q.held=i;
    }
    void drag(int x,int y,boolean release){
        if(k==32){
            if(!ready()){q.gesture.reset();return;}
            if(!q.gesture.dragging)return;
            p.last=now();
            q.gesture.move(x,y,release);
            return;
        }
        if(q.held<0)return;
        p.last=now();
        int i=at(x,y);
        if(k==66||k==69||k==70){
            if(release){
                int from=q.held;q.held=-1;
                if(k==66){
                    if(i==from||WorkshopPanel.BOOTS.has(x,y))q.select(from,now());
                    return;
                }
                if(i<0)return;
                if(i!=from)q.picks.clear();
                q.select(from,now());
                if(i!=from)q.select(i,now());
            }
            return;
        }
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
            Hit h=tiles[i];p.box(h.x()+2,h.y()+2,h.w()-4,h.h()-4,0xffc8e2bc);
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
                if(q.correct()||p.ui.time-q.missedAt<850)banner(q.correct()?"crossed":"trafficMiss");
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
            case 20 -> {
                for(int i=0;i<4;i++){
                    int x=180+94*DX[i],y=226+81*DY[i];
                    p.variant.image(i==q.goal?"block/slime_block":"block/obsidian",x,y,66);
                }
                p.variant.image("block/piston_top",180,226,77);
                int d=q.position;
                p.line(180,226,180+50*DX[d],226+50*DY[d],6,white);
                for(int sign:new int[]{-1,1})p.line(180+50*DX[d],226+50*DY[d],180+35*DX[d]+sign*13*DY[d],226+35*DY[d]+sign*13*DX[d],5,white);
            }
            case 23 -> {p.variant.head(CREEPER,48,130,40);p.prose(78,104,180,158,16,dark,true,p.t("puzzle23clue"));house(268,100,64);}
            case 26 -> {
                p.variant.image("item/raw_iron",72,133,44);label("× "+(q.a*8+q.b),122,133,19);
                p.variant.image("block/furnace_front",182,133,49);
                p.variant.image("item/coal",240,133,42);label(q.picks.isEmpty()?"?":"× "+q.cells.get(q.picks.getFirst()),282,133,19);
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
        if(q.workshop!=null||survival!=null||meme!=null||extra!=null){
            if(q.workshop!=null)WorkshopPanel.draw(this);else if(survival!=null)survival.draw();else if(extra!=null)extra.draw();else meme.draw();
            p.button(21,RESET,p.t("resetPuzzle"),false);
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
                    else p.variant.image("item/"+Puzzle.MATERIALS.get(v),x,y,52);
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
                case 21 -> {
                    p.variant.image("item/"+ITEMS[(v+q.a)%9],x,y-5,48);
                    label(""+q.stack(i),x+28,y+29,17);
                }
                case 28 -> {
                    int pair=(v+q.a)%4;
                    if(i<3)animals[i].draw(p,animalBounds(i));
                    else p.variant.image("item/"+FOOD[pair],x,y,48);
                }
                case 24 -> {
                    if(!active)label("?",x,y,32);
                    else {
                        int pair=(v+q.a)%ORES.length;
                        String ore=ORES[pair];
                        p.variant.image(q.cells.indexOf(v)==i?"block/"+ore+"_ore":"item/"+(pair>=3?"raw_":"")+ore,x,y,48+hot*6);
                    }
                }
                case 22 -> {if(!q.open.contains(i)||i==0||i==8||active)p.variant.image(i==0?"block/redstone_block":i==8?"block/redstone_lamp":active?"item/redstone":"block/bedrock",x,y,58);}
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
        if(k==19&&q.rang)p.caption(p.t("rang"),114,437,124,47,13,dark,true);
        p.button(21,RESET,p.t("resetPuzzle"),false);
    }
    void join(int i,int j){
        if(k==28)p.line(x(i),tiles[i].bottom(),x(j),tiles[j].y(),3,blue);
        else p.line(x(i),y(i),x(j),y(j),4,0xffc62a19);
    }
}
