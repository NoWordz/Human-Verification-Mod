package com.niuqu.humanverification;

import io.github.humbleui.skija.Image;
import io.github.humbleui.types.Rect;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.Challenge.*;
import static com.niuqu.humanverification.VerificationScreen.*;

/** Uses the host panel's coordinates, materials, input lock, timeout and result animation. */
final class VariantPanel {
    private final Panel p;
    private final PanelMotion ui;
    private final Map<String,Image> art=new HashMap<>();
    private Challenge q;
    // A timeout replaces the question, but does not start a new verification.
    private boolean triedHuman;
    private boolean grabbed, moved, armed;
    private int downX,downY;
    private long changed;
    private String label(int id){return q.kind==WORDS?p.t(q.labels[id]):switch(q.labels[id]){case "ender_pearl","snowball","egg","bucket"->"16";case "diamond","emerald","apple","iron_ingot","stick","carrot"->"64";default->"1";};}
    private static final String[] BLOCK={"copper_block","weathered_copper","oxidized_copper"};
    VariantPanel(Panel panel){p=panel;ui=p.ui;}
    void beginVerification(){triedHuman=false;}
    void reset(){
        q=p.kind>=WORDS&&p.kind<=MAIL?new Challenge(p.kind,rng):null;
        grabbed=moved=armed=false;
        changed=now()-500;
    }
    void close(){art.values().forEach(Image::close);art.clear();}
    boolean directCounter(){return q!=null&&q.kind==TROLL&&q.counter&&!triedHuman;}
    void submit(){
        if(grabbed || q.kind==TROLL&&!q.counter)return;
        p.result(q.correct());
    }
    private record Area(int x,int y,int w,int h){
        boolean hit(int mx,int my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
        boolean hot(PanelMotion ui){return ui.inside(x,y,w,h);}
    }
    private static final Area SOURCE=new Area(136,326,88,92);
    static final Hit RESET=new Hit(18,437,88,47);
    private static final Hit SEQUENCE_RESET=new Hit(18,437,64,47),UNDO=new Hit(88,437,64,47);
    private Hit resetButton(){return q.sequence()?SEQUENCE_RESET:RESET;}
    private static final Area HUMAN=new Area(20,203,32,32), BOT=new Area(20,254,20,20);
    private Area tile(int i){
        if(q.sequence())return new Area(21+108*(i%3),116+148*(i/3),102,138);
        return switch(q.kind){
            case COPPER -> new Area(25+106*i,142,98,126);
            case CAT -> new Area(50,119,151,170);
            default -> new Area(114,131,132,152);
        };
    }
    private int targets(){return q.sequence()?6:q.kind==COPPER?3:1;}
    private int at(int x,int y){
        for(int i=0;i<targets();i++)if(tile(i).hit(x,y))return q.tiles.isEmpty()?0:q.tiles.get(i);
        return -1;
    }
    void click(int x,int y){
        if(q.kind==TROLL){
            if(BOT.hit(x,y))q.counter=!q.counter;
            else if(!q.counter&&HUMAN.hit(x,y)){triedHuman=true;q.attempts++;changed=now();}
            else if(q.counter&&uiHit(x,y,109,291,233,38))submit();
            else if(uiHit(x,y,18,291,82,38))p.host.onClose();
            return;
        }
        if(Hit.SEND.has(x,y)){submit();return;}
        if(resetButton().has(x,y)){q.clear();armed=grabbed=false;return;}
        if(q.sequence()){
            if(UNDO.has(x,y))q.undo();
            int id=at(x,y);
            if(id>=0)q.select(id);
        }else if(SOURCE.hit(x,y)&&(q.kind==COPPER||q.placed<0)){
            grabbed=true;moved=false;downX=x;downY=y;
        }else if(armed)place(x,y);
    }
    private static boolean uiHit(int x,int y,int l,int t,int w,int h){return new Area(l,t,w,h).hit(x,y);}
    private void place(int x,int y){
        int id=at(x,y);
        if(id>=0){q.placed=id;changed=now();}
        armed=false;
    }
    void drag(int x,int y,boolean release){
        if(!grabbed||p.phase!=0)return;
        p.last=now();
        moved|=Math.abs(x-downX)+Math.abs(y-downY)>4;
        if(release){grabbed=false;if(moved)place(x,y);else armed=!armed;}
    }
    private void badge(int x,int y,float scale,String text){
        if(scale<.05f)return;
        p.c.drawCircle(x,y,13*scale,p.ink.setColor(blue));
        if(text.isEmpty())p.check(x,y,6*scale,white);
        else p.text(text,x,y,22,16*scale,white,true);
    }
    void draw(){
        if(q.sequence())sequence();else dragBoard();
        p.button(21,resetButton(),p.t("resetPuzzle"),false);
    }
    private void sequence(){
        String prompt=label(0)+" → "+label(1)+(q.kind==WORDS?" → "+label(2):"");
        p.banner(5,p.t(q.kind==WORDS?"ordered":"twoDigits")+"  "+prompt);
        p.box(18,101,324,324,0xfff2f6fb);
        for(int i=0;i<6;i++){
            int id=q.tiles.get(i),index=q.order.indexOf(id);
            Area a=tile(i);
            float hot=ui.interaction(i,p.phase==0&&a.hot(ui));
            float pick=ui.tween(96+i,index>=0,155);
            p.page.begin(HvShell.Group.CONTENT,i/3,a.x,a.y,a.w,a.h);
            float inset=3+7*pick;
            p.box(a.x+inset,a.y+inset,a.w-2*inset,a.h-2*inset,white);
            p.box(a.x+inset,a.y+inset,a.w-2*inset,a.h-2*inset,(int)(hot*30+pick*35)<<24|0x2878df);
            if(q.kind==NUMBERS)image("item/"+q.labels[id],a.x+51,a.y+69,54-4*pick);
            else p.text(label(id),a.x+51,a.y+69,78,36-4*pick,dark,true);
            if(index>=0)badge(a.x+17,a.y+18,pick,""+(index+1));
            p.page.end();
        }
        p.button(22,UNDO,p.t("undoPick"),false);
        p.footerCount(UNDO,q.order.size(),q.length());
    }
    private Image texture(String path){
        return art.computeIfAbsent(path,key->{
            var id=Identifier.withDefaultNamespace("textures/"+key+".png");
            try(var stream=Minecraft.getInstance().getResourceManager().open(id)){
                return Image.makeDeferredFromEncodedBytes(stream.readAllBytes());
            }catch(IOException e){throw new UncheckedIOException(key,e);}
        });
    }
    void playerHead(String path,int x,int y,int size){
        Image skin=texture(path);float u=skin.getWidth()/64f;
        for(int sx:new int[]{8,40})p.c.drawImageRect(skin,Rect.makeXYWH(sx*u,8*u,8*u,8*u),Rect.makeXYWH(x,y,size,size));
    }
    void rune(int letter,int x,int y,int size){
        var font=texture("font/ascii_sga");
        float w=font.getWidth()/16f,h=font.getHeight()/16f;
        p.c.drawImageRect(font,Rect.makeXYWH(letter%16*w,letter/16*h,w,h),Rect.makeXYWH(x-size/2f,y-size/2f,size,size));
    }
    void image(String path,float x,float y,float size){
        p.c.drawImageRect(texture(path),Rect.makeXYWH(x-size/2,y-size/2,size,size));
    }
    enum Mob {
        ZOMBIE("zombie"), VILLAGER("villager"), ENDERMAN("enderman"), CREEPER("creeper");
        final String path;
        Mob(String id){path="entity/"+id+"/"+id;}
    }
    void head(Mob mob,float x,float y,float size){
        Image skin=texture(mob.path);
        float u=skin.getWidth()/64f, height=mob==Mob.VILLAGER?10:8;
        float d=size/height;
        Rect dst=Rect.makeXYWH(x-4*d,y-size/2,8*d,size);
        p.c.drawImageRect(skin,Rect.makeXYWH(8*u,8*u,8*u,height*u),dst);
        if(mob==Mob.VILLAGER)p.c.drawImageRect(skin,Rect.makeXYWH(26*u,2*u,2*u,4*u),Rect.makeXYWH(x-d,y+d,2*d,4*d));
        if(mob==Mob.ENDERMAN){
            Image eyes=texture(mob.path+"_eyes");float e=eyes.getWidth()/64f;
            p.c.drawImageRect(eyes,Rect.makeXYWH(8*e,8*e,8*e,8*e),dst);
        }
    }
    private void face(boolean cat,float x,float y,float size){
        Image skin=texture(cat?"entity/cat/cat_red":"entity/creeper/creeper");
        float unit=skin.getWidth()/64f;
        Rect part=cat?Rect.makeXYWH(5*unit,5*unit,5*unit,4*unit):Rect.makeXYWH(8*unit,8*unit,8*unit,8*unit);
        if(cat){
            p.box(x-size/2,y-size*.6f,size*.27f,size*.3f,0xffcc7937);
            p.box(x+size*.23f,y-size*.6f,size*.27f,size*.3f,0xffcc7937);
        }
        float h=cat?size*.8f:size;
        p.c.drawImageRect(skin,part,Rect.makeXYWH(x-size/2,y-h/2,size,h));
    }
    private void dragBoard(){
        p.banner(5,p.t("task"+q.kind));
        p.box(18,ChallengeLayout.TOP,324,313-ChallengeLayout.TOP,0xfff2f6fb);
        float progress=ui.enabled?PanelMotion.ease(ui.time-changed,280):1;
        for(int i=0;i<targets();i++){
            Area a=tile(i);
            int id=q.tiles.isEmpty()?0:q.tiles.get(i);
            float hot=ui.interaction(i,p.phase==0&&a.hot(ui));
            float pick=ui.tween(96+i,q.placed==id,155);
            int cx=a.x+a.w/2;
            p.box(a.x,a.y,a.w,a.h,(int)(hot*38+pick*44)<<24|0x2878df);
            if(q.kind==COPPER){
                image("block/"+BLOCK[id],cx,204,86-10*pick);
                badge(cx-34,174,pick,"");
            }else if(q.kind==COOKIE){
                image("item/bucket",cx,192,90+hot*7);
                p.text(p.t("bin"),cx,254,125,17,grey,true);
                badge(cx+39,155,pick,"");
            }else{
                for(int j=0;j<2;j++){
                    for(int k=0;k<150;k+=15)p.box(50+k,119+j*170,9,2,0xffca8332);
                    for(int k=0;k<170;k+=15)p.box(50+j*151,119+k,2,9,0xffca8332);
                }
                image("block/oak_door_top",92,163,64);
                image("block/oak_door_bottom",92,227,64);
                face(false,162+(q.placed>=0?118*progress:0),199,54);
                if(q.placed>=0)face(true,99,217,52*progress);
            }
        }
        String key=q.placed<0?"move"+q.kind:q.kind==COPPER?"wax"+q.placed:"placed"+q.kind;
        p.region(33,287,294,313,16,grey,true,true,HvTokens.TYPE_COMPACT_LINE,p.t(key));
        p.box(18,326,324,92,0xffe9eff6);
        if(q.placed<0||q.kind==COPPER){
            float hot=ui.interaction(4,SOURCE.hot(ui)||armed||grabbed);
            float x=grabbed?Math.clamp(ui.x,38,322):180,y=grabbed?Math.clamp(ui.y,110,406):372;
            p.box(136,326,88,92,(int)(hot*60)<<24|0x2878df);
            float size=60+hot*7;
            if(q.kind==CAT)face(true,x,y,size);
            else image(q.kind==COOKIE?"item/cookie":"item/honeycomb",x,y,size);
        }else p.check(180,372,14*progress,0xff189556);
    }
    void trap(){
        PanelArt.icon(p,0,292,211,32);
        p.text(PanelArt.brand(0),292,242,112,14,grey,true);
        checkbox(HUMAN,0,!q.counter,false);
        checkbox(BOT,1,true,q.counter);
        p.region(62,193,166,245,18,dark,false,true,HvTokens.TYPE_COMPACT_LINE,p.t(q.attempts==0?"human":"again"));
        p.region(50,248,182,282,14,grey,false,true,HvTokens.TYPE_COMPACT_LINE,p.t("applicant"));
        float pulse=ui.enabled?1-PanelMotion.ease(ui.time-changed,320):0;
        p.text(q.attempts+" / "+(q.attempts+2),292,267,98,15+pulse*3,grey,true);
        p.button(19,18,291,82,38,p.t("cancel"),false);
        if(q.counter)p.button(20,109,291,233,38,p.t("counterAction"),true);
    }
    private void checkbox(Area a,int id,boolean enabled,boolean on){
        float hot=ui.interaction(id,enabled&&p.phase==0&&a.hot(ui));
        p.box(a.x,a.y,a.w,a.h,0xffbfc3c7);
        p.box(a.x,a.y,a.w,a.h,(int)(255*hot)<<24|0x1268d4);
        p.box(a.x+2,a.y+2,a.w-4,a.h-4,white);
        if(on)p.check(a.x+10,a.y+10,6*ui.tween(112+id,true,160),blue);
        else ui.tween(112+id,false,160);
    }
}
