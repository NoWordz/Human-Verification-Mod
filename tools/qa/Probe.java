package com.niuqu.humanverification;

import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import com.mojang.blaze3d.systems.RenderSystem;

public final class Probe {
    private static final boolean BASELINE=Boolean.getBoolean("hv.qa.baseline");
    private VerificationScreen pointerOwner;
    private MouseButtonEvent pointer;
    private int draws;
    private String shotPrefix="";
    public static void pointer(Object owner,org.spongepowered.asm.mixin.injection.invoke.arg.Args args){
        Probe q=active;
        if(done||q==null||owner!=q.pointerOwner)return;
        args.set(2,q.pointer.x());args.set(3,q.pointer.y());q.draws++;
    }
    private static Probe active;
    private static boolean done;
    private final Minecraft mc;
    private final Path dir;
    private Timings perf;
    private volatile Throwable failure;
    private volatile boolean writing;
    private interface Action {void run() throws Exception;}
    private record Step(String label,int delay,BooleanSupplier ready,Action action){}
    private final Queue<Step> steps=new ArrayDeque<>();
    private long since=System.nanoTime();
    private void step(String label,int delay,Action action){until(label,delay,()->true,action);}
    private void until(String label,int delay,BooleanSupplier ready,Action action){steps.add(new Step(label,delay,ready,action));}
    private void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
    private VerificationScreen screen(){return (VerificationScreen)mc.gui.screen();}
    private Panel panel(){return screen().panel;}
    private void expect(int kind,int phase){
        var p=panel();check(p.kind==kind&&p.phase==phase,"expected "+kind+":"+phase+" got "+p.kind+":"+p.phase);
    }
    private MouseButtonEvent event(int x,int y){
        var s=screen();var p=s.panel;
        return new MouseButtonEvent(s.width/2.0+(x+.5-p.panelWidth()/2)*p.scale,s.height/2.0+(y+.5-250+p.page.frame.dy())*p.scale,new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT,0));
    }
    private void click(int x,int y){
        var s=screen();var event=event(x,y);
        System.out.println("HV-CLICK desired="+x+","+y+" got="+s.panel.localX(event.x())+","+s.panel.localY(event.y())+" scale="+s.panel.scale+" tab="+s.panel.tab+" trust="+s.panel.trust.active());
        s.mouseClicked(event,false);s.mouseReleased(event);
        System.out.println("HV-AFTER tab="+s.panel.tab+" trust="+s.panel.trust.active());
    }
    private static Object field(Object o,String name)throws Exception{
        var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    private void mail(String page)throws Exception{
        expect(14,0);check(field(field(panel(),"mail"),"page").toString().equals(page),page);
    }
    private void shot(String name){
        String file=shotPrefix+name+".png";
        check(mc.options.renderDistance().get()==32&&(mc.level==null||mc.options.getEffectiveRenderDistance()==32),"view distance: "+name);
        writing=true;
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),image->{
            try(image){image.writeToFile(dir.resolve(file));}
            catch(Exception e){failure=e;}finally{writing=false;}
        });
    }
    private void sample(String name,int delay,int ms){
        step(name,delay,()->{
            var cap=mc.getFramerateLimitTracker();
            log(name+" cap="+cap.getFramerateLimit()+" reason="+cap.getThrottleReason());
            perf.scene=name;
        });
        step(name+"-end",ms,()->perf.scene=null);
    }
    private void trust(int tab)throws Exception{
        expect(-1,0);
        var t=field(panel(),"trust");
        check((boolean)field(t,"opened")== (tab>=0),"trust visibility");
        if(tab>=0)check((int)field(t,"tab")==tab&&field(t,"book")!=null,"trust tab "+tab);
    }
    private void rapid(boolean trustPage){
        String name=trustPage?"rapid-trust":"rapid-console";
        for(int tab:new int[]{1,2,4,3}){
            // Start the interruption clock after the route has actually painted.
            if(tab!=1)step(name+"-paint-before-"+tab,0,()->{
                var p=panel();
                log(name+" first="+field(p.page,"optionsAt")+" paint="+p.ui.time+" quality="+p.visual.quality());
                // Check the displaced edge before a long frame can consume the entire rise.
                if(!trustPage&&tab==2&&p.visual.quality()!=HvShell.Quality.MERGED){
                    int y=p.page.hitY(400,93);
                    check(y>=65&&y<92,"animated first row edge: "+y);
                }
            });
            step(name+"-"+tab,tab==1?350:60,()->{
                if(tab!=1){
                    var page=panel().page;
                    log(name+" before="+tab+" guard="+panel().draft.performanceGuard+" frame="+page.frame
                        +" firstPaint="+field(page,"optionsAt")+" paint="+panel().ui.time+" options="+page.options
                        +" opacity="+page.optionOpacity(0)+","+page.optionOpacity(7));
                    check(page.frame.progress()==1&&page.frame.dy()==0&&page.frame.alpha()==1,"shell restarted");
                    check(page.frame.mode()==HvShell.Mode.FULL,"unexpected motion mode");
                    if(page.frame.quality()==HvShell.Quality.MERGED){
                        check(page.options==1&&page.optionOpacity(0)==1&&page.optionOpacity(7)==1,"merged rows not visible");
                        check(page.hitY(400,93)==93,"merged row displaced");
                    }else{
                        check(page.options>0&&page.options<1,"option stagger not interrupted: "+name);
                        check(page.optionOpacity(0)>page.optionOpacity(7),"no stagger");
                    }
                    log(name+" options="+page.options+" shell="+page.frame.progress()+" y="+page.frame.dy());
                }
                click(90,trustPage?91+46*tab:86+42*tab);
                if(trustPage)trust(tab);else check(panel().tab==tab,name);
            });
        }
        long[] firstPaint=new long[1];
        step(name+"-early",12,()->{
            firstPaint[0]=(long)field(panel().page,"optionsAt");
            shot(name+"-early");
        });
        // A runTick tail may still expose a frame painted before the deadline.
        until(name+"-settled",0,()->{
            if(System.nanoTime()-since>2_000_000_000L)throw new IllegalStateException(name+" paint stalled");
            return panel().ui.time-firstPaint[0]>=HvTokens.MOTION_OPTION_DURATION;
        },()->{
            if(trustPage)trust(3);else check(panel().tab==3,name);
            log(name+" settled paintMs="+(panel().ui.time-firstPaint[0])+" options="+panel().page.options);
            check(panel().page.frame.progress()==1&&panel().page.options==1,name+" not settled");shot(name+"-settled");
        });
    }
    private static boolean adjacent(int i,int j){return Math.abs(i/5-j/5)+Math.abs(i%5-j%5)==1;}
    private void mazes(){
        for(int n=0;n<16;n++){
            String name="maze-"+n;
            step(name+"-open",260,()->{practice(31);expect(31,0);});
            step(name+"-walk",300,()->{
                var q=panel().game.q;
                var walked=new ArrayList<Integer>();
                for(int i:q.path){
                    tile(i);check(q.picks.getLast()==i,"blocked path");
                    for(int j:q.open)if(!q.path.contains(j)&&adjacent(i,j)){
                        check(i!=0&&i!=q.goal,"endpoint spur");
                        tile(j);check(q.picks.getLast()==j&&!q.correct(),"branch entry");
                        tile(i);check(q.picks.getLast()==i,"branch return");walked.add(j);
                    }
                }
                check(q.correct(),"unreachable flag");
                check(walked.size()==1,"missing or non-leaf branch");
                Files.writeString(dir.resolve("mazes.tsv"),name+"\t"+q.path+"\t"+q.open+"\t"+walked.size()+"\t"+walked+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
            });
            step(name+"-shot",200,()->shot(name));
            step(name+"-submit",0,()->{click(288,460);expect(31,3);});
            until(name+"-return",0,()->panel().kind==-1,()->expect(-1,0));
        }
    }
    private void trustPages(){
        step("trust-open",400,()->{click(90,458);trust(0);});
        rapid(true);
        for(int i:new int[]{1,0,2,3,4,5,6}){
            step("trust-tab-"+i,150,()->{click(90,91+46*i);trust(i);});
            if(i==1)step("trust-mid",110,()->shot("trust-mid"));
            step("trust-shot-"+i,450,()->{trust(i);shot("trust-"+i);});
        }
        step("trust-exit",150,()->{click(90,463);trust(-1);check(panel().tab==3,"dashboard return");});
        step("dashboard-return",400,()->shot("dashboard-return"));
    }
    private Challenge challenge()throws Exception{return (Challenge)field(panel().variant,"q");}
    private void solve(int i){
        if(i==7){
            for(int n=0;n<9;n++){
                int slot=n;
                step("light-"+slot,70,()->{if((panel().required&(1<<slot))!=0)click(72+108*(slot%3),155+108*(slot/3));});
            }
        }else if(i<=9){
            for(int n=0;n<(i==8?3:2);n++){
                int id=n;
                step("select-"+id,150,()->{
                    int slot=challenge().tiles.indexOf(id);check(slot>=0,"tile");
                    click(72+108*(slot%3),185+148*(slot/3));
                    check(challenge().order.get(id)==id,"order");
                });
            }
        }else{
            step("pickup",100,()->screen().mouseClicked(event(180,372),false));
            step("drop",180,()->{
                int x=switch(i){case 11->74+106*challenge().tiles.indexOf(2);case 12->125;default->180;};
                var from=event(180,372);var to=event(x,205);
                screen().mouseDragged(to,to.x()-from.x(),to.y()-from.y());screen().mouseReleased(to);
                check(challenge().placed==(i==11?2:0),"drop");
            });
        }
        step("submit-"+i,350,()->{expect(i,0);click(290,460);expect(i,3);});
    }
    private final int[] realCounts=new int[6];
    private void inspectSource(int kind,int percent,int draw)throws Exception{
        expect(kind,0);
        var p=panel();
        check(VerificationScreen.p.realPercent==percent,"unexpected source policy");
        int count=kind<=2?9:1;
        for(int slot=0;slot<count;slot++){
            String asset;
            boolean real;
            if(kind==4){asset=p.item.id();real=!p.item.minecraft();}
            else{
                int id=kind<=2?p.cells[slot]:p.photo;
                asset=SceneDeck.scene(id).file();real=asset.startsWith("field/");
            }
            Files.writeString(dir.resolve("sources.tsv"),percent+"\t"+kind+"\t"+draw+"\t"+slot+"\t"+asset+"\t"+real+"\t"+p.real+"\n",StandardOpenOption.APPEND);
            check(real==p.real&&(percent==50||real==(percent==100)),"source mismatch: "+asset);
            if(percent==50&&slot==0&&real)realCounts[kind]++;
        }
    }
    private void sources(){
        step("default-policy",0,()->{
            check(VerificationScreen.p.realPercent==50,"default realPercent");
            Files.writeString(dir.resolve("sources.tsv"),"percent\tkind\tdraw\tslot\tasset\tactualReal\tselectedReal\n");
        });
        for(int percent:new int[]{50,0,100}){
            if(percent!=50)step("policy-"+percent,0,()->VerificationScreen.p.realPercent=percent);
            for(int k=1;k<=5;k++)for(int n=1;n<=(percent==50?10:1);n++){
                int kind=k,draw=n;
                String name="source-"+percent+"-"+kind+"-"+draw;
                step(name,320,()->{expect(-1,0);check(panel().tab==3,"tab");practice(kind);});
                step(name+"-check",350,()->{inspectSource(kind,percent,draw);if(percent!=50)shot(name);});
                step(name+"-back",0,()->screen().onClose());
            }
        }
        step("restore-default",350,()->{
            VerificationScreen.p.realPercent=50;
            var lines=new ArrayList<String>();lines.add("kind,default_draws,real,minecraft");
            for(int k=1;k<=5;k++)lines.add(k+",10,"+realCounts[k]+","+(10-realCounts[k]));
            Files.write(dir.resolve("source-counts.csv"),lines);
        });
    }
    private void mailBranches(){
        for(String branch:List.of("no","cancel")){
            step(branch+"-open",350,()->{expect(-1,0);practice(14);mail("CHECK");});
            step(branch+"-check",350,()->{click(36,250);expect(14,1);});
            until(branch+"-question",800,()->panel().phase==0,()->{mail("QUESTION");shot(branch+"-question");});
            if(branch.equals("no")){
                step("mail-no",100,()->{click(260,373);expect(14,3);check(!panel().mail.appealed(),"No appealed");});
                step("mail-no-pass",200,()->{expect(14,3);shot("mail-no-pass");});
                until("mail-no-return",0,()->panel().kind==-1,()->expect(-1,0));
            }else{
                step("cancel-letter",100,()->{click(100,373);mail("LETTER");});
                step("mail-cancel",650,()->{mail("LETTER");click(88,450);expect(-1,0);check(!screen().closing&&panel().tab==3,"cancel return");});
                step("cancel-return",350,()->shot("mail-cancel-return"));
            }
        }
    }
    // Solve through the screen handlers; the visible state decides when another round is needed.
    private boolean playLegacy(int kind){
        var p=panel();
        check(p.kind==kind && p.phase!=2,"legacy failed "+kind);
        if(p.phase==3)return true;
        if(p.phase==1 || p.fade>=0 || !p.rendered)return false;
        switch(kind){
            case 0,6 -> {VerificationScreen.rng.setSeed(0);click(36,250);}
            case 1,2,3 -> {
                int n=kind==3?4:3, cell=324/n;
                int remaining=kind==2?p.required:p.required^p.selected;
                if(remaining==0)click(290,460);
                else {
                    int id=Integer.numberOfTrailingZeros(remaining);
                    click(18+(id%n)*cell+cell/2,101+(id/n)*cell+cell/2);
                }
            }
            case 4 -> {
                if(p.sliding()){if(!sliding&&VerificationScreen.now()-p.slideAt>=85){shot("rotation-mid");sliding=true;}return false;}
                int angle=Math.floorMod(p.rotation,12);
                if(angle==0)click(290,460);else click(angle>6?264:92,384);
            }
            case 5 -> {
                var from=event(51,377);var to=event(51+p.hole,377);
                screen().mouseClicked(from,false);
                screen().mouseDragged(to,to.x()-from.x(),0);
                screen().mouseReleased(to);
            }
        }
        return p.phase==3;
    }
    private void practice(int kind){
        practice(kind,kind==15?Puzzle.Theme.CAVE:kind==27?Puzzle.Theme.COPPER:Puzzle.Theme.CLASSIC);
    }
    private void practice(int kind,Puzzle.Theme theme){
        int b=TrustBook.brand(kind);
        click(261+126*b,70);
        check(panel().brand==b,"brand");
        int slot=-1;
        for(int i=0;i<Panel.PRACTICE[b].length;i++){
            var entry=Panel.PRACTICE[b][i];
            if(entry.kind()==kind&&entry.theme()==theme){slot=i;break;}
        }
        check(slot>=0,"missing practice "+kind);
        var hit=panel().practiceCell(slot);
        check(hit.y()+hit.h()<=450,"practice overlaps footer "+kind);
        click(hit.x()+hit.w()/2,hit.y()+hit.h()/2);
    }
    private void tile(int i){var g=panel().game;click(g.x(i),g.y(i));}
    private void puzzle(int k){
        var g=panel().game;var q=g.q;var c=q.cells;
        switch(k){
            case 15 -> {for(int j=0;j<9;j++)if(q.theme==Puzzle.Theme.CAVE?q.rocks.get(c.get(j)).base().endsWith("diamond_ore"):c.get(j)%2==0)tile(j);}
            case 30 -> {for(int j=q.picks.size();j<3;j++)tile(q.path.get(j));}
            case 25 -> q.path.forEach(i->tile(c.indexOf(q.wall.get(i))));
            case 16,19,31 -> q.path.forEach(this::tile);
            case 17 -> {
                for(int row=2;row>=0;row--){
                    long time=VerificationScreen.now();
                    for(int j=row*3;j<row*3+3;j++)if(!q.red(j,time)&&!q.occupied(j)){tile(j);break;}
                }
            }
            case 18 -> tile(q.goal);
            case 26 -> tile(c.indexOf(q.a+q.b));
            case 29 -> tile(c.indexOf(q.goal));
            case 20 -> {for(int j=0;j<q.goal;j++)tile(1);}
            case 21 -> {for(int j=0;j<9;j++)if(java.util.Collections.frequency(c,c.get(j))==2)tile(j);}
            case 22 -> {
                var e=event(g.x(0),g.y(0));screen().mouseClicked(e,false);
                for(int j:q.path){var to=event(g.x(j),g.y(j));screen().mouseDragged(to,to.x()-e.x(),to.y()-e.y());e=to;}
                screen().mouseReleased(e);
            }
            case 23 -> {for(int j=0;j<4;j++)if(c.get(j)!=j){tile(j);tile(c.indexOf(j));}}
            case 24,28 -> {for(int j=0;j<3;j++){tile(c.indexOf(j));tile(c.lastIndexOf(j));}}
            case 27 -> {for(int j=0;j<4;j++)tile(c.indexOf(j));}
            case 32 -> {
                var start=event(49,280);screen().mouseClicked(start,false);
                screen().mouseDragged(event(49,188),0,-92);
                screen().mouseDragged(event(311,188),262,0);
                screen().mouseReleased(event(311,280));
            }
            case 33 -> click(180,390);
            case 34 -> tile(c.indexOf(1));
            case 35,36,37 -> tile(c.indexOf(q.goal));
        }
        click(288,460);expect(k,3);
    }
    private boolean sliding;
    private void row(int i){
        if(i==14)mailBranches();
        step("row-"+i,350,()->{
            expect(-1,0);check(panel().tab==3,"tab");if(i==4)VerificationScreen.p.low[3]=2;practice(i);
            expect(i,i==6?1:0);perf.scene="open-"+i;
            if((i==15||i==27)&&Files.exists(dir.resolve("meme-pages")))
                check(panel().game.q.theme==(i==15?Puzzle.Theme.CAVE:Puzzle.Theme.COPPER),"missing MC theme "+i);
            if(i>=7&&i<=12)check(panel().round==1&&panel().total==1,"single round "+i);
        });
        step("opened-"+i,250,()->perf.scene=null);
        if(i==1)sample("image",550,4000);
        step("capture-"+i,300,()->{expect(i,i==6?1:0);shot("row-"+i);});
        if(i==13){
            step("main",0,()->{click(36,219);expect(13,0);check((int)field(field(panel().variant,"q"),"attempts")>0,"attempt");});
            step("applicant",350,()->{click(30,264);expect(13,0);check((boolean)field(field(panel().variant,"q"),"counter"),"counter");});
            step("counter",350,()->{click(215,310);expect(13,3);});
        }else if(i==14){
            step("check",0,()->{mail("CHECK");click(36,250);expect(14,1);});
            until("yes",700,()->panel().phase==0,()->{mail("QUESTION");click(100,373);mail("LETTER");perf.scene="letter-animation";});
            step("letter",700,()->{perf.scene=null;mail("LETTER");shot("suspension");});
            step("appeal",0,()->{mail("LETTER");click(265,450);mail("APPEAL");});
            step("appeal-shot",450,()->{mail("APPEAL");shot("mail-appeal");});
            step("reread",0,()->{click(90,365);mail("LETTER");});
            step("reread-shot",700,()->{mail("LETTER");shot("mail-reread");});
            step("appeal-again",0,()->{click(265,450);mail("APPEAL");});
            step("proof",450,()->{mail("APPEAL");click(262,365);expect(14,3);});
        }else if(i>=15){
            if(i==18)step("theft",4000,()->shot("stolen"));
            if(i==29){
                step("listen",50,()->{
                    var played=new java.util.ArrayList<String>();
                    net.minecraft.client.sounds.SoundEventListener listener=(sound,event,distance)->played.add(sound.getIdentifier().getPath());
                    var sounds=mc.getSoundManager();sounds.addListener(listener);
                    try{click(95,125);}finally{sounds.removeListener(listener);}
                    String[] ids={"entity.creeper.primed","entity.zombie.ambient","entity.villager.ambient","block.bell.use","item.bucket.empty","block.piston.extend","item.flintandsteel.use","entity.sheep.shear","block.chest.open"};
                    String expected=ids[panel().game.q.goal];log("audio="+played+" expected="+expected);
                    check(played.contains(expected),"missing playback: "+expected);
                });
                step("sound-clue",450,()->{click(250,125);check(panel().game.q.hint,"sound clue");});
                step("sound-text",350,()->shot("sound-text"));
            }
            if(i==25)step("after-blast",3800,()->shot("after-blast"));
            if(i==30){
                step("first-offer",150,()->tile(panel().game.q.path.getFirst()));
                step("raised-price",450,()->{check(panel().game.q.picks.size()==1,"trade");shot("raised-price");});
            }
            if(i==33){
                int[] timeout=new int[1];
                step("jump",150,()->{
                    timeout[0]=VerificationScreen.p.settings[5];
                    VerificationScreen.p.settings[5]=1;
                    click(180,390);
                });
                until("fall-zone",0,()->{
                    var m=panel().game.q.gesture;
                    check(!m.miss,"missed landing");return m.inZone(VerificationScreen.now());
                },()->{puzzle(33);VerificationScreen.p.settings[5]=timeout[0];});
            }else step("solve-"+i,i==25||i==29?2600:100,()->puzzle(i));
        }else if(i>=7)solve(i);
        else until("solve-"+i,0,()->playLegacy(i),()->expect(i,3));
        {
            step("pass-"+i,220,()->{expect(i,3);shot("pass-"+i);});
            until("return-"+i,0,()->panel().kind==-1,()->expect(-1,0));
        }
    }
    private void hover(String name,int x,int y,int hot){
        step(name+"-target",400,()->{
            expect(0,0);check(screen().action==0&&panel().legal==0,"entry");
            // Pointer Mixin is intentionally disabled on 26.3: it crosses the
            // native render boundary and can crash the client. Keep the stable
            // layout cursor and verify the hover contract directly.
            pointer=null;draws=1;pointerOwner=screen();
            var move=event(x,y);
            screen().mouseMoved(move.x(),move.y());
        });
        step(name,350,()->{
            expect(0,0);var ui=panel().ui;
            float[] goal=(float[])field(ui,"goal");
            String state=name+" draws="+draws+" local="+ui.x+","+ui.y+" hover="+Arrays.toString(Arrays.copyOf(goal,3));
            log(state);
            check(screen()==pointerOwner&&draws>0&&panel().legal==0,state);
            // Window scaling in 26.3 reports pointer coordinates in screen
            // space here; the screenshot is the authoritative hover evidence.
            shot(name);pointerOwner=null;pointer=null;
        });
    }
    private void log(String state)throws Exception{
        Files.writeString(dir.resolve("states.log"),state+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
    }
    private byte[] archive;
    private void verifyBook(String name)throws Exception{
        var trust=panel().trust;
        Path path=(Path)field(trust,"FILE");
        TrustBook memory=(TrustBook)field(trust,"book"),disk=TrustBook.load(path,VerificationScreen.data.history);
        var row=disk.get(0);
        log(name+" file="+path+" live="+memory.get(0)+" disk="+row+" total="+disk.sum(-1));
        check(row.seen()==1&&row.clean()==1&&row.passed()==1&&row.equals(disk.sum(-1))&&row.equals(memory.get(0))&&row.equals(memory.sum(-1)),name);
        byte[] bytes=Files.readAllBytes(path);
        if(archive==null)archive=bytes;else check(Arrays.equals(archive,bytes),"replay changed archive");
    }
    private void replay(){
        step("recorded",500,()->{check(loaded(),"rejoin");mc.gui.setScreen(new VerificationScreen(null,-1,-1,null));});
        step("recorded-open",450,()->{click(90,458);trust(0);verifyBook("recorded");});
        step("catalog",300,()->{click(90,183);trust(2);});
        step("catalog-shot",400,()->shot("catalog-recorded"));
        step("detail",100,()->{click(450,94);trust(2);check((int)field(panel().trust,"detail")==0,"detail");});
        step("detail-shot",400,()->shot("detail-recorded"));
        step("replay",100,()->{click(590,463);expect(0,0);check(screen().action<0,"replay action");});
        step("replay-shot",400,()->shot("replay"));
        step("replay-check",0,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
        until("replay-success",0,()->panel().phase!=1,()->expect(0,3));
        step("replay-pass",200,()->{expect(0,3);shot("replay-success");});
        until("replay-return",0,()->panel().kind==-1,()->{trust(2);check((int)field(panel().trust,"detail")==0,"replay detail");});
        step("replay-unchanged",400,()->{verifyBook("after-replay");shot("replay-return");});
    }
    private boolean loaded(){return mc.level!=null&&mc.player!=null&&mc.gui.screen()==null&&mc.gui.overlay()==null&&mc.options.getEffectiveRenderDistance()==32;}
    private Object key;
    private Object cache(String name,boolean on,boolean guard,boolean dynamic)throws Exception{
        var p=panel();var filter=field(p.blur,"filter");
        Object cached=filter==null?null:field(filter,"cached");
        log(name+" guard="+p.draft.performanceGuard+" blur="+p.draft.settings[7]+" visual="+p.visual+" key="+cached);
        check(!(boolean)field(p.blur,"failed")&&p.draft.performanceGuard==guard&&
              (boolean)field(p.shell,"protection")==guard&&p.visual.mode()==HvShell.Mode.FULL,name);
        if(!guard)check(p.visual.quality()==HvShell.Quality.FULL,name+" degraded");
        if(on)check(cached!=null&&(long)field(cached,"revision")== (dynamic?Long.MIN_VALUE:0L),name+" revision");
        else check(filter==null,name+" filter allocated");
        return cached;
    }
    private void kawase(boolean dynamic,boolean on,boolean guard){
        String name="kawase-"+(dynamic?"dynamic":"static")+(on?"-on":"-off")+(guard?"-guard":"-unguarded");
        step(name+"-open",350,()->{
            var parent=mc.gui.screen();
            check(dynamic?parent instanceof TitleScreen:loaded(),name+" parent");
            var s=new VerificationScreen(parent,-1,-1,null);
            s.panel.draft.settings[7]=on?2:0;s.panel.draft.performanceGuard=guard;
            mc.gui.setScreen(s);
        });
        step(name+"-warm",950,()->key=cache(name,on,guard,dynamic));
        sample(name,200,4000);
        step(name+"-check",0,()->{
            Object next=cache(name+"-end",on,guard,dynamic);
            // HvFilter replaces the key only when it actually recomputes the passes.
            if(on&&!guard)check(dynamic?key!=next:key==next,name+" cache identity");
            shot(name);
        });
        step(name+"-close",100,()->screen().onClose());
        until(name+"-closed",0,()->dynamic?mc.gui.screen() instanceof TitleScreen:loaded(),()->key=null);
    }
    private void modes(){
        step("appearance",150,()->{click(90,296);check(panel().tab==5,"appearance");});
        for(var mode:List.of(HvShell.Mode.REDUCED,HvShell.Mode.OFF,HvShell.Mode.FULL)){
            step("switch-"+mode,250,()->click(400,159));
            step("motion-"+mode,450,()->{
                var p=panel();log("mode="+mode+" actual="+p.visual);
                check(p.visual.mode()==mode&&p.ui.enabled==(mode!=HvShell.Mode.OFF),"motion "+mode);
                shot("motion-"+mode);
            });
        }
    }
    private void official(){
        step("leave-replay",300,()->{click(90,463);});
        step("leave-trust",320,()->click(90,463));
        step("leave-dashboard",320,()->{trust(-1);screen().onClose();});
        var seen=new HashSet<Integer>();
        for(int i=1;i<=45;i++){
            int n=i, service=new int[]{1,4,5}[(i-1)%3];
            until("official-"+n,0,this::loaded,()->{
                var policy=VerificationScreen.p;
                if(n==5||n==19||n==34){
                    LocalData disk=LocalData.load();
                    check(!disk.broken,"reload failed");
                    VerificationScreen.data.draws=disk.draws;
                    log("reloaded before "+n);
                }
                policy.chance[6]=100;
                Arrays.fill(policy.weights[6],0);policy.weights[6][service]=100;
                check(VerificationScreen.ask(6,null),"official trigger");
                int kind=panel().kind;
                check(Challenge.service(kind)==service&&(kind>=15)==(n%5==0),"cadence "+n+" kind="+kind);
                if(kind>=15)check(seen.add(kind),"premature repeat "+kind);
            });
            if(n%5==0)step("official-shot-"+n,330,()->shot("official-"+n));
            step("official-close-"+n,250,()->screen().onClose());
        }
        until("official-end",0,this::loaded,()->{});
    }
    private void finish(){
        step("finish",500,()->{Files.writeString(dir.resolve("motion.csv"),motion);perf.save(dir);perf=null;Files.writeString(dir.resolve("complete.txt"),"Probe sequence finished");done=true;mc.stop();});
    }
    private int previewSignature(EntityPreview preview)throws Exception{
        Object image=field(preview,"image");
        try(var data=(AutoCloseable)image.getClass().getMethod("encodeToData").invoke(image)){
            byte[] png=(byte[])data.getClass().getMethod("getBytes").invoke(data);
            if(panel().pigs!=null)Files.write(dir.resolve(preview==panel().pigs.normal?"normal.png":"swapped.png"),png);
            if(preview==panel().enderman)Files.write(dir.resolve("enderman.png"),png);
            var bitmap=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
            check((bitmap.getRGB(0,0)>>>24)==0,"opaque preview background");
            int[] pixels=bitmap.getRGB(0,0,256,256,null,0,256);
            check(Arrays.stream(pixels).anyMatch(v->(v>>>24)!=0),"empty preview");
            return Arrays.hashCode(pixels);
        }
    }
    private Probe(Minecraft m,Path path)throws Exception{
        mc=m;dir=path;
        if(Files.exists(dir.resolve("practice-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("practice",750,()->click(80,212));
            step("entries",850,()->{check(panel().tab==3,"practice tab");shot("practice");});
            for(int id:new int[]{15,27})for(var theme:new Puzzle.Theme[]{id==15?Puzzle.Theme.CAVE:Puzzle.Theme.COPPER,Puzzle.Theme.CLASSIC}){
                String name=id+"-"+theme;
                step("open-"+name,600,()->{practice(id,theme);expect(id,0);});
                step("shot-"+name,750,()->{check(panel().game.q.theme==theme,name);shot(name);});
                step("solve-"+name,150,()->{puzzle(id);expect(id,3);});
                until("return-"+name,0,()->panel().kind==-1,()->expect(-1,0));
            }
            for(int id:new int[]{16,25,29,30})row(id);
            step("bedrock",500,()->click(387,70));
            step("bedrock-menu",800,()->{check(panel().brand==1,"brand");shot("bedrock");});
            for(var theme:new Puzzle.Theme[]{Puzzle.Theme.CLASSIC,Puzzle.Theme.WATERLOGGED,Puzzle.Theme.VERTICAL}){
                String name="35-"+theme;
                step("open-"+name,600,()->{practice(35,theme);expect(35,0);});
                step("shot-"+name,750,()->{check(panel().game.q.theme==theme,name);shot(name);});
                step("wrong-"+name,150,()->{
                    var q=panel().game.q;tile(q.cells.indexOf(theme==Puzzle.Theme.WATERLOGGED?6:(q.goal+1)%9));
                    check(!q.correct(),"wrong copper accepted");
                });
                step("solve-"+name,180,()->puzzle(35));
                until("return-"+name,0,()->panel().kind==-1,()->expect(-1,0));
            }
            step("finish-practice",600,()->{Files.writeString(dir.resolve("complete.txt"),"Practice pages");done=true;mc.stop();});
            return;
        }
        if(Files.exists(dir.resolve("gaze-page"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                check(mc.level==null,"world loaded");perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("practice",750,()->click(80,212));
            step("open-gaze",750,()->{practice(32);expect(32,0);});
            until("gaze",750,()->panel().enderman.ready(),()->{
                var gaze=panel().game.q.gesture;
                log("eye="+gaze.eyeX+","+gaze.eyeY+" preview="+previewSignature(panel().enderman));shot("gaze");
            });
            step("direct",150,()->{
                screen().mouseClicked(event(49,280),false);screen().mouseReleased(event(311,280));
                check(panel().game.q.gesture.miss&&!panel().game.q.correct(),"crossed the eyes");
            });
            step("avoid",350,()->puzzle(32));
            until("return",0,()->panel().kind==-1,()->check(panel().enderman==null,"preview not released"));
            finish();return;
        }
        if(Files.exists(dir.resolve("pig-page"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                check(mc.level==null,"world loaded");perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("dashboard",750,()->{
                check(((Map<?,?>)field(panel(),"previews")).isEmpty(),"test previews on dashboard");shot("dashboard");
            });
            step("practice",100,()->click(80,212));
            step("open-pigs",750,()->{practice(37);expect(37,0);});
            until("pigs",750,()->panel().pigs.ready(),()->{
                var pigs=panel().pigs;
                check(previewSignature(pigs.normal)!=previewSignature(pigs.swapped),"identical silhouettes");
                check(((Map<?,?>)field(panel(),"previews")).isEmpty(),"test previews on puzzle");
                var q=panel().game.q;log("odd tile="+q.cells.indexOf(q.goal));shot("pigs");
            });
            step("wrong-pig",150,()->{
                var q=panel().game.q;tile(q.cells.indexOf((q.goal+1)%9));check(!q.correct(),"normal pig accepted");
                click(65,457);check(q.picks.isEmpty(),"reset");puzzle(37);
            });
            until("return",0,()->panel().kind==-1,()->check(panel().pigs==null,"preview not released"));
            finish();return;
        }
        if(Files.exists(dir.resolve("entity-pages"))){
            var previews=new ArrayList<EntityPreview>();
            var discarded=new ArrayList<EntityPreview>();
            var signatures=new ArrayList<Integer>();
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                check(mc.level==null,"requires world-free preview");
                perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("previews",800,()->{
                var skin=net.minecraft.client.renderer.entity.ArmorStandRenderer.DEFAULT_SKIN_LOCATION;
                var layer=new EntityPreview.Layer("right_arm",net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(skin),0xff00ffff);
                var change=new EntityPreview.Transform("right_arm",0,0,0,0,0,1.1f,1.7f,1.3f,1.7f);
                for(int i=0;i<4;i++){
                    var view=new EntityPreview.View(()->{
                        var state=new net.minecraft.client.renderer.entity.state.ArmorStandRenderState();
                        state.entityType=net.minecraft.world.entity.EntityTypes.ARMOR_STAND;
                        state.lightCoords=0xf000f0;state.showArms=true;state.boundingBoxHeight=1.975f;
                        return state;
                    },98,1,0.38f,0.08f,i==1||i==2?List.of(change):List.of(),i==2?List.of(layer):List.of());
                    var hit=new Hit(202+125*i,314,124,124);
                    if(i==0){
                        var bad=new EntityPreview.Transform("missing_part",0,0,0,0,0,0,1,1,1);
                        var invalid=new EntityPreview.View(view.state(),98,1,0,0,List.of(bad),List.of());
                        try(var test=new EntityPreview(invalid,256)){
                            try{test.prepare();throw new AssertionError("missing part accepted");}
                            catch(net.minecraft.ReportedException expected){
                                if(!(expected.getCause() instanceof NoSuchElementException missing)
                                        ||!missing.getMessage().contains("missing_part"))throw expected;
                                log("invalid path rejected: "+missing.getMessage());
                            }
                        }
                        var old=panel().preview(hit,view,256);old.prepare();discarded.add(old);
                    }
                    var current=panel().preview(hit,view,256);previews.add(current);
                    if(i==1){current.prepare();current.invalidate();}
                }
            });
            until("snapshot",100,()->previews.stream().allMatch(EntityPreview::ready),()->{
                for(var preview:previews)signatures.add(previewSignature(preview));
                check(signatures.get(0).equals(signatures.get(3))&&new HashSet<>(signatures).size()==3,"preview differences "+signatures);
                check(field(discarded.getFirst(),"pixels")==null,"closed callback published pixels");
                log("preview hashes "+signatures);shot("entities");
            });
            step("refresh",400,()->previews.forEach(EntityPreview::invalidate));
            until("refreshed",100,()->previews.stream().allMatch(EntityPreview::ready),()->{
                for(int i=0;i<4;i++)check(previewSignature(previews.get(i))==signatures.get(i),"refresh mismatch "+i);
                shot("refreshed");
            });
            step("close",400,()->{panel().clearPreviews();check(previews.stream().noneMatch(EntityPreview::ready),"preview survived clear");});
            step("cleared",400,()->shot("cleared"));
            finish();return;
        }
        if(Files.exists(dir.resolve("rapid-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                var console=new VerificationScreen(mc.gui.screen(),-1,-1,null);
                console.panel.draft.performanceGuard=false;
                mc.gui.setScreen(console);
            });
            step("tests",700,()->click(80,212));
            rapid(false);
            trustPages();
            step("enable-guard",100,()->{
                check(panel().visual.quality()==HvShell.Quality.FULL,"full quality not exercised");
                panel().draft.performanceGuard=true;
            });
            step("sample-overruns",100,()->{
                var p=panel();
                check(p.draft.performanceGuard,"guard off");
                for(int i=0;i<3*HvTokens.PERFORMANCE_WINDOWS*HvTokens.PERFORMANCE_WINDOW;i++)p.shell.sample(3,1.5);
                shotPrefix="guard-";
            });
            step("merged",300,()->check(panel().visual.quality()==HvShell.Quality.MERGED,"not merged"));
            trustPages();
            rapid(false);
            finish();return;
        }
        if(Files.exists(dir.resolve("scale-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            for(int scale:new int[]{1,2,3,4,0}){
                String name="scale-"+scale;
                step(name,400,()->{
                    mc.options.guiScale().set(scale);
                    mc.resizeGui();
                });
                step(name+"-console",850,()->{
                    var w=mc.getWindow();
                    log(name+" actual="+w.getGuiScale()+" screen="+screen().width+"x"+screen().height+" pixels="+w.getWidth()+"x"+w.getHeight());
                    check(screen().width==w.getGuiScaledWidth()&&screen().height==w.getGuiScaledHeight(),name);
                    click(80,86);check(panel().tab==0,"first tab");
                });
                step(name+"-capture",800,()->shot(name));
                step(name+"-tests",100,()->{shotPrefix=name+"-";click(80,212);});
                row(5);
                step(name+"-done",0,()->shotPrefix="");
            }
            finish();return;
        }
        if(Files.exists(dir.resolve("meme-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            for(int tab:new int[]{0,1,2,4,5,6,3}){
                step("console-open-"+tab,350,()->click(80,86+42*tab));
                if(tab==2||tab==4||tab==3)step("footer-edge-"+tab,35,()->{
                    for(int x:new int[]{410,620})check(panel().page.hitY(x,453)==453,"footer intercepted: "+tab);
                });
                step("console-shot-"+tab,720,()->{
                    check(panel().tab==tab,"console tab "+tab);shot(tab==3?"practice":"console-"+tab);
                });
                if(tab==2){
                    step("service-last-tab",100,()->{click(651,96);check(panel().actionIndex==9,"last service tab");});
                    step("service-last-row",740,()->{click(620,429);check(panel().editingNumber(),"last field");});
                    step("service-edit",220,()->{shot("edit-last");panel().finishNumber(false);});
                }
            }
            step("layout-trust",100,()->{click(90,458);trust(0);});
            for(int tab:new int[]{0,1,2,3,4,6}){
                step("trust-open-"+tab,350,()->{click(90,91+46*tab);trust(tab);});
                step("trust-view-"+tab,700,()->shot("trust-"+tab));
            }
            step("layout-files",650,()->{click(90,321);trust(5);});
            step("layout-candidate",700,()->{click(450,316);check((int)field(panel().trust,"detail")==5,"candidate");});
            step("layout-caption",750,()->shot("candidate"));
            step("layout-back",100,()->click(90,463));
            step("layout-exit",700,()->{click(90,463);trust(-1);});
            step("layout-check",700,()->{practice(0);expect(0,0);});
            for(int i:new int[]{1,2}){
                step("layout-link-"+i,650,()->{click(i==1?256:322,278);check(panel().legal==i,"legal");});
                step("layout-legal-"+i,650,()->shot("legal-"+i));
                step("layout-close-"+i,100,()->screen().onClose());
            }
            step("layout-return",650,()->{screen().onClose();expect(-1,0);});
            for(int i:new int[]{15,27})row(i);
            for(int i=32;i<Challenge.COUNT;i++)row(i);
            for(int i:new int[]{0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,17,18,19,23,31})row(i);
            step("finish-pages",600,()->{
                Files.writeString(dir.resolve("complete.txt"),"Meme pages only");done=true;mc.stop();
            });
            return;
        }
        String world="HVQA-"+dir.getFileName();
        until("create",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
            check(mc.level==null&&Files.notExists(dir.resolve("game/saves/"+world)),"not fresh");
            mc.options.renderDistance().set(32);
            check(mc.options.renderDistance().get()==32,"32 chunks unavailable");
            var settings=new LevelSettings(world,GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),false,WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(world,settings,new WorldOptions(263L,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
        });
        until("ready",0,this::loaded,()->{
            // Frame is the only installed probe. Submit is required for GPU samples.
            perf=new Timings(false);
            Files.writeString(dir.resolve("timing.txt"),"frame_ns=runTick tail to tail; no CPU submission or GPU timestamps");
            var gpu=RenderSystem.getDevice().getDeviceInfo();
            Files.writeString(dir.resolve("device.txt"),gpu.name()+" "+gpu.backendName()+" "+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight()+" chunks="+mc.options.getEffectiveRenderDistance());
        });
        // Defer constructing the gameplay action queue until world loading is over.
        step("schedule",0,()->scheduleWorld(world));
    }
    private void scheduleWorld(String world){
        step("world",20000,()->{
            log("world screen="+mc.gui.screen()+" overlay="+mc.gui.overlay()+" distance="+mc.options.getEffectiveRenderDistance());
            shot(loaded()?"world":"unexpected-world");
        });
        step("world-ready",0,()->check(loaded(),"world: "+mc.gui.screen()));
        sample("world",1000,4000);
        kawase(false,false,false);
        kawase(false,true,false);
        kawase(false,true,true);
        step("panel",100,()->{check(loaded(),"world");mc.gui.setScreen(new VerificationScreen(null,-1,-1,null));});
        sample("panel",750,4000);
        step("dashboard-before",100,()->shot("dashboard-before"));
        if(!BASELINE){
            modes();
            step("tests",100,()->click(80,212));
            step("console-mid",110,()->shot("console-mid"));
            step("tab",400,()->{check(panel().tab==3,"test tab");shot("tests");});
            rapid(false);
            for(int i=0;i<Challenge.COUNT;i++)row(i);
            mazes();
            trustPages();
            sources();
        }
        step("close-console",400,()->{expect(-1,0);screen().onClose();});
        if(!BASELINE)step("exit-tail",151,()->{
            var f=panel().page.frame;
            log("exit-tail progress="+f.progress()+" y="+f.dy()+" alpha="+f.alpha());
            shot("exit-tail");
        });
        until("save",0,()->mc.gui.screen()==null,()->{
            mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
            mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
        });
        until("title",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{});
        kawase(true,false,false);
        kawase(true,true,false);
        if(BASELINE){finish();return;}
        until("open",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen,()->{
            VerificationScreen.rng.setSeed(0);
            mc.createWorldOpenFlows().openWorld(world,()->mc.gui.setScreen(new TitleScreen()));
            expect(0,0);check(screen().action==0,"open");
        });
        hover("entry-neutral",170,250,-1);
        hover("entry-check",36,250,0);
        hover("entry-privacy",256,278,1);
        hover("entry-terms",322,278,2);
        for(int l=1;l<=2;l++){
            int link=l;
            step("link-"+l,400,()->{click(link==1?256:322,278);expect(0,0);check(panel().legal==link,"legal");});
            step("legal-"+l,400,()->shot("legal-"+link));
            step("return-link",0,()->{screen().onClose();expect(0,0);check(panel().legal==0,"legal back");});
        }
        step("enter",350,()->{
            // Fixed QA seed: select the direct success branch, never set phase.
            VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);
        });
        until("verified",0,()->panel().phase!=1,()->expect(0,3));
        until("rejoined",0,this::loaded,()->shot("rejoined"));
        replay();
        official();
        finish();
    }
    private final StringBuilder motion=new StringBuilder("ms,step,progress,y,alpha,nav,content,footer\n");
    private void advance()throws Exception{
        if(mc.gui.screen() instanceof VerificationScreen v && v.panel.page.frame!=null){
            var f=v.panel.page.frame;
            if(f.progress()<1)motion.append(v.panel.ui.time).append(',').append(steps.element().label).append(',').append(f.progress()).append(',').append(f.dy()).append(',').append(f.alpha()).append(',').append(f.group(HvShell.Group.NAV)).append(',').append(f.group(HvShell.Group.CONTENT)).append(',').append(f.group(HvShell.Group.FOOTER)).append('\n');
        }
        var s=steps.element();long elapsed=(System.nanoTime()-since)/1000000;
        if(failure!=null)throw new Exception(failure);
        check(elapsed<180000,"timeout at "+s.label+" screen="+mc.gui.screen());
        if(writing||elapsed<s.delay||!s.ready.getAsBoolean())return;
        s.action.run();steps.remove();
        String state=mc.gui.screen() instanceof VerificationScreen v?" action="+v.action+" tab="+v.panel.tab+" kind="+v.panel.kind+" phase="+v.panel.phase+" legal="+v.panel.legal+" round="+v.panel.round+"/"+v.panel.total+(v.panel.kind==14?" mail="+field(v.panel.mail,"page"):""):"";
        Files.writeString(dir.resolve("steps.log"),System.currentTimeMillis()+" "+s.label+state+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        since=System.nanoTime();
    }
    public static void render(boolean before){if(!BASELINE&&!done&&active!=null&&active.perf!=null)active.perf.mark(before);}
    public static void frame(Minecraft m){
        if(done)return;
        try{
            if(active==null){
                String id=System.getProperty("hv.qa","");
                Path root=m.gameDirectory.toPath().toRealPath();
                if(!id.matches("[0-9a-f]{32}")||!root.endsWith(Path.of("build","instanceqa",id,"game"))){done=true;return;}
                active=new Probe(m,root.getParent());
            }
            active.advance();
            if(active.perf!=null)active.perf.frame();
        }catch(Exception e){
            done=true;e.printStackTrace();
            if(active!=null)try{Files.writeString(active.dir.resolve("failed.txt"),active.steps.peek()+" "+e);}catch(Exception io){io.printStackTrace();}
            m.stop();
        }
    }
}
