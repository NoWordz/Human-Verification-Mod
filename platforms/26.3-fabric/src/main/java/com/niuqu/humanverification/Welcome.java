package com.niuqu.humanverification;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;

import net.minecraft.world.level.storage.LevelResource;

final class Welcome {
    static final Hit OK=new Hit(32,410,296,54);
    private Object checked;

    void tick(Minecraft mc){
        TrustPanel.bind(mc);var connection=mc.getConnection();
        if(connection==null){checked=null;return;}
        if(checked==connection || mc.level==null || mc.player==null || !mc.player.isAlive()
            || mc.player.hurtTime>0 || mc.gui.screen()!=null || mc.gui.overlay()!=null)return;
        var local=mc.getSingleplayerServer();
        var server=mc.getCurrentServer();
        if(local==null && server==null)return;
        String destination=local!=null?"world:"+local.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
                :"server:"+server.ip.toLowerCase(Locale.ROOT);
        String identity=mc.getUser().getProfileId()+":"+destination;
        Path file=LocalData.path.resolveSibling("humanverification-visits")
            .resolve(UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString());
        if(Files.exists(file)){checked=connection;return;}
        var screen=new VerificationScreen(null,-1,-1,null);
        screen.panel.welcome=new Notice(file,connection);
        mc.gui.setScreen(screen);
    }

    final class Notice {
        private static final long WAIT_MS=5000;
        private final Path file;
        private final Eye eye=new Eye();
        private long deadline;
        private final Object connection;
        private boolean completed;
        Notice(Path file,Object connection){this.file=file;this.connection=connection;}
        void visible(){
            if(deadline==0)deadline=VerificationScreen.now()+WAIT_MS;
            if(!completed && remaining()==0){
                remember(file);
                checked=connection;
                eye.guide();completed=true;
            }
        }
        long remaining(){return deadline==0?WAIT_MS:Math.max(0,deadline-VerificationScreen.now());}
        boolean ready(){return completed;}
        void draw(Panel p){
            drawNotice(p,eye);
            long left=remaining();
            if(left==0){p.button(23,OK,p.t("welcome.ok"),true);return;}
            float t=1-left/(float)WAIT_MS;
            float eased=t*t*(3-2*t);
            p.surface(OK.x(),OK.y(),OK.w(),OK.h(),0xffdce6f4);
            p.box(OK.x(),OK.bottom()-5,OK.w()*eased,5,Panel.blue);
            p.caption(p.t("welcome.ok")+"  ("+Math.ceilDiv(left,1000)+"s)",OK.x(),OK.y(),OK.w(),OK.h()-4,17,0xff465976,true);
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
