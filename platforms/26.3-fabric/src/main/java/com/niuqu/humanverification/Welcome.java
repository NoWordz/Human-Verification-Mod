package com.niuqu.humanverification;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;

import net.minecraft.world.level.storage.LevelResource;
import com.niuqu.humanverification.TrustBook.Event;

final class Welcome {
    static final Hit OK=new Hit(32,410,296,54);
    private Object checked;

    void tick(Minecraft mc){
        TrustPanel.bind(mc);var connection=mc.getConnection();
        if(connection==null){checked=null;return;}
        if(mc.level==null || mc.player==null || !mc.player.isAlive()
            || mc.player.hurtTime>0 || mc.gui.screen()!=null || mc.gui.overlay()!=null)return;
        // Both the first welcome and milestone screens invalidate a pending block retry.
        if(VerificationScreen.waitingFor(4)||VerificationScreen.waitingFor(5))return;
        if(checked==connection){
            var book=TrustPanel.currentBook();
            if(book!=null&&book.pendingEvents()!=0){
                var screen=new VerificationScreen(null,-1,-1,null);
                screen.panel.welcome=new Notice(book,connection);
                mc.gui.setScreen(screen);
            }
            return;
        }
        var local=mc.getSingleplayerServer();
        var server=mc.getCurrentServer();
        if(local==null && server==null)return;
        UUID player=mc.getUser().getProfileId();
        Path file;
        if(local!=null){
            // Keep the marker with the save, so reusing its directory name starts fresh.
            file=local.getWorldPath(LevelResource.ROOT).resolve("humanverification").resolve(player+".welcome");
            Path suspension=file.resolveSibling(player+".suspension");
            if(!local.isPublished()&&Files.isRegularFile(suspension,LinkOption.NOFOLLOW_LINKS)){
                try{
                    int action;
                    try(var input=Files.newInputStream(suspension,LinkOption.NOFOLLOW_LINKS)){
                        action=input.read()-'0';
                        if(action<4||action>9||input.read()!=-1)throw new IOException("Invalid suspension marker");
                    }
                    var screen=new VerificationScreen(null,action,Challenge.MAIL,null);
                    screen.deliveredMail=true;
                    screen.panel.mail.letter();
                    mc.gui.setScreen(screen);
                    if(mc.gui.screen()==screen)Files.delete(suspension);
                    return;
                }catch(IOException e){
                    System.getLogger("humanverification").log(System.Logger.Level.WARNING,"Cannot consume suspension marker",e);
                    if(mc.gui.screen()!=null){checked=connection;return;}
                }
            }
        }else{
            String identity=player+":server:"+server.ip.toLowerCase(Locale.ROOT);
            String key=UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
            file=LocalData.storage.resolve("visits").resolve(key);
            if(Files.exists(LocalData.path.resolveSibling("humanverification-visits").resolve(key))){checked=connection;return;}
        }
        if(Files.exists(file)){checked=connection;return;}
        var screen=new VerificationScreen(null,-1,-1,null);
        screen.panel.welcome=new Notice(file,connection);
        mc.gui.setScreen(screen);
    }

    final class Notice {
        private static final long WAIT_MS=5000;
        private final Path file;
        private final Eye eye;
        private final MilestoneEye milestoneEye;
        private long deadline;
        private final Object connection;
        private boolean completed;
        private final TrustBook owner;
        final int events;
        Notice(Path file,Object connection){
            this.file=file;this.connection=connection;owner=null;events=0;
            eye=new Eye();milestoneEye=null;
        }
        Notice(TrustBook book,Object connection){
            file=null;this.connection=connection;owner=book;events=book.pendingEvents();
            eye=null;milestoneEye=new MilestoneEye();
        }
        void visible(){
            if(events!=0){
                if(!completed&&Minecraft.getInstance().getConnection()==connection){
                    TrustPanel.shown(owner,events);completed=true;
                }
                return;
            }
            if(deadline==0)deadline=VerificationScreen.now()+WAIT_MS;
            if(!completed && remaining()==0){
                remember(file);
                checked=connection;
                eye.guide();completed=true;
            }
        }
        long remaining(){return events!=0?0:deadline==0?WAIT_MS:Math.max(0,deadline-VerificationScreen.now());}
        boolean ready(){return events!=0||completed;}
        void dismiss(){if(events!=0)visible();}
        void draw(Panel p){
            if(events==0)drawNotice(p,eye);else drawMilestone(p);
            long left=remaining();
            if(left==0){p.button(23,OK,p.t("welcome.ok"),true);return;}
            float t=1-left/(float)WAIT_MS;
            float eased=t*t*(3-2*t);
            p.surface(OK.x(),OK.y(),OK.w(),OK.h(),0xffdce6f4);
            p.box(OK.x(),OK.bottom()-5,OK.w()*eased,5,Panel.blue);
            p.caption(p.t("welcome.ok")+"  ("+Math.ceilDiv(left,1000)+"s)",OK.x(),OK.y(),OK.w(),OK.h()-4,17,0xff465976,true);
        }
        private void drawMilestone(Panel p){
            int count=Integer.bitCount(events);
            milestoneEye.draw(p,180,count==1?126:96,1,events);
            int top=count==1?206:166;
            int height=count==1?110:Math.min(84,(384-top)/count);
            for(Event e:Event.values())if((events&e.bit())!=0){
                String key="milestone."+e.name().toLowerCase(Locale.ROOT);
                p.caption(p.t(key),16,top,328,count==1?48:height, count==1?24:19,Panel.dark,true);
                if(count==1)p.prose(28,top+50,304,top+110,17,Panel.grey,true,p.t(key+".body"));
                top+=height;
            }
            if((events&Event.FIRST.bit())!=0&&count<3){
                var key=HumanVerificationClient.archive;
                p.surface(32,337,296,48,0xffeff5ff);
                String tip=key.isUnbound()?p.t("welcome.unbound"):net.minecraft.client.resources.language.I18n.get(
                    "screen.humanverification.welcome.archive",key.getTranslatedKeyMessage().getString());
                p.caption(tip,36,337,288,48,16,Panel.blue,true);
            }
        }
    }

    private static void remember(Path file){
        try{
            Files.createDirectories(file.getParent());
            Files.createFile(file);
        }catch(FileAlreadyExistsException alreadySeen){
            // A concurrent client already marked this destination.
        }catch(IOException e){
            LocalData.log.log(System.Logger.Level.WARNING,"Cannot save first visit; notice may repeat",e);
        }
    }

    private static void drawNotice(Panel p, Eye eye){
        var key=HumanVerificationClient.archive;
        var mc=Minecraft.getInstance();
        eye.draw(p,180,106,1);
        p.caption(p.t(mc.getSingleplayerServer()==null?"welcome.server":"welcome.world"),16,178,328,52,23,Panel.dark,true);
        p.prose(24,232,312,288,17,Panel.grey,true,p.t("welcome.body"));
        p.surface(32,300,296,88,0xffeff5ff);
        if(key.isUnbound())p.caption(p.t("welcome.unbound"),40,302,280,42,16,Panel.grey,true);
        else{
            p.surface(48,308,66,30,Panel.white);
            p.caption(key.getTranslatedKeyMessage().getString(),48,308,66,30,16,Panel.blue,true);
            p.caption(p.t("welcome.profile"),126,302,185,42,17,Panel.dark,false);
        }
        p.surface(48,348,66,30,Panel.white);
        p.caption("/hv",48,348,66,30,16,Panel.blue,true);
        p.caption(p.t("welcome.settings"),126,342,185,42,17,Panel.dark,false);
    }
}
