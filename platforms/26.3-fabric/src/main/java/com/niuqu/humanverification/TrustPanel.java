package com.niuqu.humanverification;

import net.minecraft.client.Minecraft;
import java.nio.file.Path;
import java.util.ArrayList;
import io.github.humbleui.skija.*;
import io.github.humbleui.types.Rect;
import java.nio.file.Files;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.TrustBook.*;

public final class TrustPanel {
    private static final Path OLD=LocalData.path.resolveSibling("humanverification-trust.dat");
    private static Path file;
    private static TrustBook book;
    private static boolean dirty;
    private static Object connection;
    private static final java.util.Map<Path,TrustBook> unsaved=new java.util.HashMap<>();
    static void bind(Minecraft mc){
        Object next=mc.getConnection();
        if(connection==next)return;
        VerificationScreen.p.resetSession();VerificationScreen.data.draws=new Challenge.Draws();
        if(dirty){save();if(dirty)unsaved.put(file,book);}
        file=null;book=null;dirty=false;connection=null;
        if(next==null||mc.level==null||mc.player==null)return;
        var local=mc.getSingleplayerServer();var remote=mc.getCurrentServer();
        if(local==null&&remote==null)return;
        String player=mc.getUser().getProfileId().toString();
        if(local!=null)file=local.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
            .resolve("humanverification").resolve(player+".dat");
        else{
            var key=java.util.UUID.nameUUIDFromBytes(remote.ip.toLowerCase(java.util.Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            file=LocalData.path.resolveSibling("humanverification-archives").resolve(key.toString()).resolve(player+".dat");
        }
        connection=next;load();
    }
    private static void error(Exception e){LocalData.log.log(System.Logger.Level.ERROR,"Trust archive: "+file,e);}
    private static void load(){
        if(book!=null||file==null)return;
        try{
            Files.createDirectories(file.getParent());book=unsaved.remove(file);dirty=book!=null;
            if(!dirty)book=TrustBook.load(file,new long[7]);
            HvAdvancements.sync(book);
        }catch(Exception e){error(e);}
    }
    private static void save(){
        try{book.save(file);dirty=false;}catch(Exception e){dirty=true;error(e);}
    }
    private static void toast(int id){Minecraft.getInstance().gui.toastManager().addToast(new HvAwardToast(id));}
    static TrustBook currentBook(){return book;}
    static void shown(TrustBook owner,int events){
        if(book==owner){book.shown(events);save();}
    }
    static void record(int kind,int reason,boolean missed,long ms,boolean appeal,int action,boolean direct,long night){
        if(action<4)return;load();if(book==null)return;
        try{
            int fresh=book.settle(kind,reason,missed,ms,appeal,action,direct,night);
            save();HvAdvancements.sync(book);
            for(int id=0;id<GOALS.length;id++)if((fresh&(1<<id))!=0)toast(id);
        }catch(RuntimeException e){error(e);}
    }
    private final Panel p;
    final GalleryIcons icons;
    private boolean opened,confirm,failed,dragging;
    final RowScroll gallery=new RowScroll(710,67,368,Math.ceilDiv(COUNT,3),3);
    private int tab,branch,panX,panY,startX,startY;
    private int detail=-1;
    private Image face;
    private TrustBook legacy;
    private final ArrayList<Target> hits=new ArrayList<>();
    private record Target(Hit hit,Runnable action){}
    private static final int PALE=0xffedf4ff;
    TrustPanel(Panel panel){p=panel;icons=new GalleryIcons(p);}
    void open(){bind(Minecraft.getInstance());opened=true;select(0);}
    void close(){icons.close();if(face!=null)face.close();}
    boolean active(){return opened&&p.kind<0;}
    int route(){return detail>=0?1000+detail:tab*100+branch*4+(legacy!=null?2:0);}
    private void select(int i){tab=i;detail=-1;legacy=null;confirm=false;dragging=false;hits.clear();p.ui.clear();}
    boolean back(){
        if(detail>=0)select(1);
        else if(confirm)confirm=false;
        else if(legacy!=null)legacy=null;
        else if(tab==5)select(0);
        else return false;
        hits.clear();return true;
    }
    void click(int x,int y){
        if(tab==1&&detail<0&&book!=null&&gallery.press(x,y))return;
        for(var target:hits)if(target.hit.has(x,y)){hits.clear();target.action.run();return;}
        if(tab==2&&TREE.has(x,y)){dragging=true;startX=x-panX;startY=y-panY;}
    }
    void drag(int x,int y,boolean release){
        if(gallery.drag(y,release,VerificationScreen.now()))return;
        if(!dragging)return;
        panX=Math.clamp(x-startX,-100,100);panY=Math.clamp(y-startY,-75,75);dragging=!release;
    }
    void wheel(int direction){if(tab==1&&detail<0)gallery.wheel(direction,VerificationScreen.now(),p.ui.enabled);}
    private String t(String key,String zh){return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("zh")?zh:p.t("trust."+key);}

    private void hit(int x,int y,int w,int h,Runnable action){hits.add(new Target(new Hit(x,y,w,h),action));}
    private void button(int x,int y,int w,int h,String label,boolean primary,Runnable action){
        p.button(8+hits.size(),x,y,w,h,label,primary);hit(x,y,w,h,action);
    }
    private void band(int i,int x,int y,int w,int h){p.page.begin(HvShell.Group.CONTENT,i,x,y,w,h);}
    private void label(String text,int x,int y,int w){p.text(text,x,y,w,16,dark,false);}
    private void metric(int i,int x,int y,int w,String title,String value){
        band(i,x,y,w,78);p.surface(x,y,w,78,white);label(title,x+14,y+19,w-28);
        p.text(value,x+14,y+51,w-28,23,blue,false);p.page.end();
    }
    void draw(){
        hits.clear();String[] titles={t("tab0","身份概览"),t("tab1","验证图鉴"),t("tab2","成就进度"),p.t("providers")};
        p.frame(p.t("trust"),detail>=0?p.t("gallery.detail"):tab==5?t("tab6","档案管理"):titles[tab]);
        icons.svg("settings",634,27,21);
        hit(612,4,44,46,()->select(5));hit(662,4,50,46,()->p.host.requestClose(detail>=0));
        for(int i=0;i<titles.length;i++){
            int id=i;Hit r=ConsoleLayout.navigation(i);
            p.nav(i,r.y(),r.h(),i==tab,titles[i]);hits.add(new Target(r,()->select(id)));
        }
        if(tab==3)providers();
        else if(book==null){label(t("broken","档案无法读取，原件已保留"),215,150,470);button(215,190,170,40,t("retry","重试"),true,TrustPanel::load);return;}
        else switch(tab){case 0->overview();case 1->catalog();case 2->badges();case 5->storage();}
        if(dirty)button(12,453,160,38,t("dirty","未保存 · 重试"),true,TrustPanel::save);
    }
    private static final int[] BRAND_COLORS={blue,0xff49399c,0xff007d75,0xffac480f};
    private void providers(){
        int gap=HvTokens.LAYOUT_GAP,w=(ConsoleLayout.WIDTH-gap)/2,h=(ConsoleLayout.BOTTOM-ConsoleLayout.TOP-gap)/2;
        for(int i=0;i<BRANDS.length;i++){
            int x=ConsoleLayout.LEFT+i%2*(w+gap),y=ConsoleLayout.TOP+i/2*(h+gap);
            band(i,x,y,w,h);
            p.surface(x,y,w,h,white);
            PanelArt.icon(p,BRANDS[i],x+35,y+35,38);
            p.text(PanelArt.brand(BRANDS[i]),x+64,y+35,w-76,20,BRAND_COLORS[i],false);
            p.line(x+16,y+64,x+w-16,y+64,1,0xffdce4ef);
            p.region(x+16,y+76,w-32,y+h-12,16,dark,false,false,HvTokens.TYPE_LINE,p.t("providerIntro"+i));
            p.page.end();
        }
    }
    private void avatar(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        var id=mc.player.getSkin().body().texturePath();
        var texture=mc.getTextureManager().getTexture(id);
        if(texture instanceof net.minecraft.client.renderer.texture.DynamicTexture dynamic&&dynamic.getPixels()!=null){
            if(face==null){
                var pixels=dynamic.getPixels();int u=pixels.getWidth()/64,n=8*u;
                byte[] rgba=new byte[n*n*4];
                for(int y=0;y<n;y++)for(int x=0;x<n;x++){
                    int base=pixels.getPixel(n+x,n+y),hat=pixels.getPixel(5*n+x,n+y),a=hat>>>24;
                    int offset=(y*n+x)*4;
                    for(int i=0;i<3;i++){
                        int shift=16-i*8;
                        rgba[offset+i]=(byte)((((hat>>>shift)&255)*a+((base>>>shift)&255)*(255-a))/255);
                    }
                    rgba[offset+3]=(byte)255;
                }
                face=Image.makeRasterFromBytes(new ImageInfo(n,n,ColorType.RGBA_8888,ColorAlphaType.PREMUL),rgba,n*4L);
            }
            p.c.drawImageRect(face,Rect.makeXYWH(224,97,72,72));
        }else if(id.getPath().startsWith("textures/")&&id.getPath().endsWith(".png")){
            p.variant.playerHead(id.getPath().substring(9,id.getPath().length()-4),224,97,72);
        }else icons.draw(32,260,133,60);
    }
    private void overview(){
        Stats all=book.sum(-1);
        band(0,200,70,504,126);p.surface(200,70,504,126,PALE);avatar();
        p.text(Minecraft.getInstance().getUser().getName(),319,116,360,24,dark,false);
        label(t("world","当前世界"),319,152,360);p.page.end();
        metric(1,200,214,162,t("checks","验证次数"),""+all.seen());
        metric(2,371,214,162,t("rate","通过率"),p.ratio(all.passed(),all.seen()));
        metric(3,542,214,162,t("chain","连续正确"),""+book.period(2).streak);
        for(int i=1;i<=2;i++){
            int id=i,y=310+(i-1)*65;
            band(3+i,200,y,504,54);p.surface(200,y,504,54,p.ui.inside(200,y,504,54)?PALE:white);
            icons.svg(i==1?"grid":"shield",227,y+27,23);label(t("tab"+i,i==1?"验证图鉴":"成就进度"),252,y+27,230);
            label(i==1?book.discovered()+" / "+COUNT:earnedCount()+" / 27",570,y+27,90);
            p.arrow(677,y+27,8,blue);p.page.end();hit(200,y,504,54,()->select(id));
        }
        p.caption(t("hint","只记录世界内正式验证，练习不计入"),200,451,504,40,15,grey,false);
    }
    private int earnedCount(){int n=0;for(int[] ids:BRANCHES)for(int id:ids)if(book.earned(id))n++;return n;}
    private void catalog(){
        if(detail>=0){drawDetail(detail);return;}
        gallery.update(p.ui.time,p.ui.enabled);
        int offset=gallery.offset(126),first=offset/126;
        p.page.viewport(200,67,498,368);
        for(int i=0;i<12&&first*3+i<COUNT;i++){
            int k=first*3+i,x=200+i%3*169,y=67+k/3*126-offset;
            if(y>=435||y+116<=67)continue;
            boolean known=book.known(k),done=book.get(k).passed()>0;
            band(i,x,y,160,116);
            boolean hover=known&&p.ui.inside(x,y,160,116);
            p.surface(x,y,160,116,hover?PALE:known?white:0xffedf1f6);
            icons.draw(known?k:-1,x+80,y+31,known?40:23);
            p.caption(known?p.t("service"+k):"???",x+3,y+55,154,32,16,dark,true);
            p.caption(hover?p.t("gallery.view"):done?t("passed","已通过"):known?t("found","已发现"):"#"+k,x,y+87,160,23,14,done||hover?blue:grey,true);
            p.page.end();if(known)hit(x,Math.max(67,y),160,Math.min(435,y+116)-Math.max(67,y),()->{detail=k;p.ui.clear();});
        }
        p.page.endViewport();gallery.draw(p);
        label(book.discovered()+" / "+COUNT,208,472,120);
        button(439,453,125,38,t("up","上一行"),false,()->wheel(-1));
        button(575,453,129,38,t("down","下一行"),false,()->wheel(1));
    }
    private void drawDetail(int k){
        Stats stats=book.get(k);
        int provider=brand(k),service=BRANDS[provider];
        band(0,200,65,504,100);p.surface(200,65,504,100,PALE);
        icons.draw(k,251,115,58);
        p.text(p.t("service"+k),300,96,384,23,dark,false);
        PanelArt.icon(p,service,311,135,20);
        p.text(PanelArt.brand(service)+"   ·   #"+String.format(java.util.Locale.ROOT,"%03d",k),330,135,350,16,BRAND_COLORS[provider],false);
        p.page.end();
        metric(1,200,175,162,t("checks","验证次数"),Long.toString(stats.seen()));
        metric(2,371,175,162,t("passed","已通过"),Long.toString(stats.passed()));
        metric(3,542,175,162,t("rate","通过率"),p.ratio(stats.passed(),stats.seen()));
        boolean unlocked=stats.passed()>0;
        band(4,200,263,504,172);p.surface(200,263,504,172,white);
        icons.svg(unlocked?"grid":"lock",230,291,20);
        p.text(p.t("gallery.notes"),250,291,420,18,dark,false);
        p.line(220,313,684,313,1,0xffdce4ef);
        p.region(220,322,464,425,18,unlocked?dark:grey,false,true,HvTokens.TYPE_LINE,p.t(unlocked?"gallery.note"+k:"gallery.locked"));
        p.page.end();
        button(200,453,152,39,p.t("gallery.back"),false,()->select(1));
        button(552,453,152,39,t("try","重新练习"),true,()->p.start(k));
    }
    private static final int[] BADGE_ART={0,1,40,6,14,8,9,15,47,16,24,25,32,33,35,36,37,30,13,10,11,12,22,23,26,27,42,44};
    private static final Hit TREE=new Hit(200,123,504,311);
    private void badges(){
        String[] names={"认证","收集","挑战","异常","经历"};
        for(int i=0;i<BRANCHES.length;i++){
            int b=i;button(200+102*i,67,96,44,t("branch"+i,names[i]),branch==i,()->{branch=b;panX=panY=0;});
        }
        band(2,200,123,504,311);p.surface(200,123,504,311,0xffe6edf6);
        p.c.save();p.c.clipRect(Rect.makeXYWH(201,124,502,309));
        for(int y=136+panY%22;y<434;y+=22)for(int x=210+panX%22;x<704;x+=22)p.box(x,y,2,2,0xffccd8e7);
        int[] ids=BRANCHES[branch];int hover=-1;
        int x=452-(ids.length-1)*40+panX,y=278+panY;
        int prev=y;
        for(int j=0;j<ids.length;j++,x+=80){
            int id=ids[j],cy=y+new int[]{0,-57,-57,46,46,0}[j];
            boolean done=book.earned(id),hidden=!done&&id>=18&&id<=21;
            if(j>0){
                int edge=done?0xffb68a38:0xff8296af;
                p.line(x-54,prev,x-40,prev,4,edge);p.line(x-40,prev,x-40,cy,4,edge);p.line(x-40,cy,x-24,cy,4,edge);
            }
            prev=cy;
            p.surface(x-27,cy-27,54,54,done?0xffffca59:0xff99aec6);
            p.surface(x-22,cy-22,44,44,done?0xfffff5cf:0xffedf2f8);
            icons.draw(hidden?-1:BADGE_ART[id],x,cy,32);
            if(TREE.has(p.ui.x,p.ui.y)&&p.ui.inside(x-27,cy-27,54,54)){hover=id;p.box(x-27,cy-27,54,54,0x33ffffff);}
        }
        p.c.restore();
        if(hover>=0){
            int left=Math.clamp(p.ui.x+12,204,381),top=Math.clamp(p.ui.y+16,126,322);
            boolean done=book.earned(hover),hidden=!done&&hover>=18&&hover<=21;
            p.surface(left,top,316,108,white);p.text(hidden?"???":p.t("award"+hover),left+12,top+20,288,18,dark,false);
            p.prose(left+12,top+36,292,top+78,15,dark,false,hidden?"???":p.t("goal"+hover));
            p.text(done?t("earned","已达成"):Math.min(GOALS[hover],book.progress(hover))+" / "+GOALS[hover],left+12,top+91,290,15,blue,false);
        }
        p.page.end();label(earnedCount()+" / 27",208,472,120);
        button(552,453,152,39,t("center","回到中心"),false,()->{panX=panY=0;});
    }
    private void storage(){
        boolean old=legacy!=null;
        var stats=(old?legacy:book).sum(-1);
        band(0,200,70,504,190);p.surface(200,70,504,190,white);
        label(old?t("legacy","旧版全局档案"):t("world","当前世界"),220,104,460);
        label(t("checks","验证次数")+"   "+stats.seen()+"     "+t("passed","已通过")+"   "+stats.passed(),220,145,460);
        if(confirm)p.prose(220,170,461,245,16,0xffa23232,false,old?t("oldErase","永久清除旧版全局档案？"):t("worldErase","清除当前世界的档案、图鉴及 HV 进度？此操作无法撤销"));
        if(failed)label(t("failed","操作失败，请查看日志"),217,290,460);p.page.end();
        if(!confirm&&!old&&Files.isRegularFile(OLD))button(200,315,250,42,t("legacy","旧版全局档案"),false,()->{
            try{legacy=TrustBook.load(OLD,new long[7]);}catch(Exception e){failed=true;error(e);}
        });
        button(200,453,152,39,t("back","返回"),false,this::back);
        button(462,453,242,39,confirm?t("erase","确认清除"):t("delete","清除档案…"),false,()->{
            if(!confirm){confirm=true;failed=false;return;}
            try{
                if(old)Files.delete(OLD);
                else{book=TrustBook.clear(file);dirty=false;HvAdvancements.sync(book);}
                failed=false;select(0);
            }catch(Exception e){failed=true;error(e);}
        });
    }
}
