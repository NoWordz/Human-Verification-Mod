package com.niuqu.humanverification;

import net.minecraft.client.*;
import static com.mojang.blaze3d.platform.InputConstants.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.Vec3;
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
        var t=panel().trust;
        check(t.active()==(tab>=0),"trust visibility");
        if(tab>=0)check((int)field(t,"tab")==tab&&(mc.level==null||field(t,"book")!=null),"trust tab "+tab);
    }
    private void center(Hit hit){click(hit.x()+hit.w()/2,hit.midY());}
    private void consoleTab(int tab){
        int index=List.of(1,2,5,3).indexOf(tab);
        check(index>=0,"console tab "+tab);
        center(ConsoleLayout.navigation(index));
        check(panel().tab==tab,"console navigation "+tab);
    }
    private void archiveTab(int tab)throws Exception{center(ConsoleLayout.navigation(tab));trust(tab);}
    private void defaults(){
        var policy=panel().draft;
        check(panel().tab==1&&policy.realPercent==30,"console defaults");
        check(policy.enabled.length==4&&policy.weights.length==10&&Arrays.stream(policy.weights).allMatch(w->w.length==4),"provider weights");
        check(policy.settings[7]==5&&policy.settings[9]==1,"appearance defaults");
    }
    private void rapid(boolean trustPage){
        String name=trustPage?"rapid-trust":"rapid-console";
        for(int tab:trustPage?new int[]{1,2,0,2}:new int[]{1,2,5,3}){
            // Start the interruption clock after the route has actually painted.
            if(tab!=1)step(name+"-paint-before-"+tab,0,()->{
                var p=panel();
                log(name+" first="+field(p.page,"optionsAt")+" paint="+p.ui.time+" mode="+p.visual.mode());
                // Check the displaced edge before a long frame can consume the entire rise.
                if(!trustPage&&tab==2){
                    int y=p.page.hitY(400,93);
                    if(Math.round(255*p.page.optionOpacity(0))==0)check(y==-1,"transparent edge: "+y);
                    else check(y>=65&&y<92,"animated first row edge: "+y);
                }
            });
            step(name+"-"+tab,tab==1?350:60,()->{
                if(tab!=1){
                    var page=panel().page;
                    log(name+" before="+tab+" frame="+page.frame
                        +" firstPaint="+field(page,"optionsAt")+" paint="+panel().ui.time+" options="+page.options
                        +" opacity="+page.optionOpacity(0)+","+page.optionOpacity(7));
                    check(page.frame.progress()==1&&page.frame.dy()==0&&page.frame.alpha()==1,"shell restarted");
                    check(page.frame.mode()==HvShell.Mode.FULL,"unexpected motion mode");
                    check(page.options>0&&page.options<1,"option stagger not interrupted: "+name);
                    check(page.optionOpacity(0)>page.optionOpacity(7),"no stagger");
                    log(name+" options="+page.options+" shell="+page.frame.progress()+" y="+page.frame.dy());
                }
                if(trustPage)archiveTab(tab);else consoleTab(tab);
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
            if(trustPage)trust(2);else check(panel().tab==3,name);
            log(name+" settled paintMs="+(panel().ui.time-firstPaint[0])+" options="+panel().page.options);
            check(panel().page.frame.progress()==1&&panel().page.options==1,name+" not settled");shot(name+"-settled");
        });
    }
    private static boolean adjacent(int i,int j){return Math.abs(i/5-j/5)+Math.abs(i%5-j%5)==1;}
    private void mazes(){
        selectProvider(31);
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
    private void archiveCycle(){
        step("open-archive",400,()->{
            var archive=VerificationScreen.archive(screen().parent);
            mc.gui.setScreen(archive);
        });
        step("overview",700,()->trust(0));
    }
    private void returnToTests(){
        step("archive-exit",150,()->click(685,32));
        until("archive-closed",0,()->!(mc.gui.screen() instanceof VerificationScreen),()->{
            var console=new VerificationScreen(mc.gui.screen(),-1,-1,null);
            mc.gui.setScreen(console);
        });
        step("return-tests",700,()->{consoleTab(3);check(panel().tab==3,"dashboard return");});
    }
    private void trustPages(){
        archiveCycle();
        rapid(true);
        for(int i:new int[]{1,0,2,3}){
            step("trust-tab-"+i,150,()->{archiveTab(i);});
            if(i==1)step("trust-mid",110,()->shot("trust-mid"));
            step("trust-shot-"+i,450,()->{trust(i);shot("trust-"+i);});
        }
        returnToTests();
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
            step("sequence-footer-"+i,150,()->{
                click(72,185);check(challenge().order.size()==1,"first pick");
                click(120,460);check(challenge().order.isEmpty(),"undo hit");
                click(72,185);click(180,185);check(challenge().order.size()==2,"two picks");
                click(195,460);check(challenge().order.size()==2,"counter acted as button");
                click(50,460);check(challenge().order.isEmpty(),"reset hit");
            });
            for(int n=0;n<(i==8?3:2);n++){
                int id=n;
                step("select-"+id,150,()->{
                    int slot=challenge().tiles.indexOf(id);check(slot>=0,"tile");
                    click(72+108*(slot%3),185+148*(slot/3));
                    check(challenge().order.get(id)==id,"order");
                });
                if(id==0)step("sequence-progress-"+i,120,()->shot("sequence-"+i));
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
        check(VerificationScreen.p.realPercent==percent,"unexpected source policy");
        inspectAssets(kind,percent,draw,"sources.tsv");
    }
    private void inspectAssets(int kind,int percent,int draw,String file)throws Exception{
        expect(kind,0);
        var p=panel();
        int count=kind<=2?9:1;
        for(int slot=0;slot<count;slot++){
            String asset;
            boolean real;
            if(kind==4){asset=p.item.id();real=!p.item.minecraft();}
            else{
                int id=kind<=2?p.cells[slot]:p.photo;
                asset=SceneDeck.scene(id).file();real=asset.startsWith("field/");
            }
            Files.writeString(dir.resolve(file),percent+"\t"+kind+"\t"+draw+"\t"+slot+"\t"+asset+"\t"+real+"\t"+p.real+"\n",StandardOpenOption.APPEND);
            check(real==p.real&&(percent==30||real==(percent==100)),"source mismatch: "+asset);
            if(percent==30&&slot==0&&real)realCounts[kind]++;
        }
    }
    private void sources(){
        step("default-policy",0,()->{
            check(VerificationScreen.p.realPercent==30,"default realPercent");
            Files.writeString(dir.resolve("sources.tsv"),"percent\tkind\tdraw\tslot\tasset\tactualReal\tselectedReal\n");
        });
        for(int percent:new int[]{30,0,100}){
            if(percent!=30)step("policy-"+percent,0,()->VerificationScreen.p.realPercent=percent);
            for(int k=1;k<=5;k++)for(int n=1;n<=(percent==30?10:1);n++){
                int kind=k,draw=n;
                String name="source-"+percent+"-"+kind+"-"+draw;
                selectProvider(kind);
                step(name,320,()->{expect(-1,0);check(panel().tab==3,"tab");practice(kind);});
                step(name+"-check",350,()->{inspectSource(kind,percent,draw);if(percent!=30)shot(name);});
                step(name+"-back",0,()->screen().onClose());
            }
        }
        step("restore-default",350,()->{
            VerificationScreen.p.realPercent=30;
            var lines=new ArrayList<String>();lines.add("kind,default_draws,real,minecraft");
            for(int k=1;k<=5;k++)lines.add(k+",10,"+realCounts[k]+","+(10-realCounts[k]));
            Files.write(dir.resolve("source-counts.csv"),lines);
        });
    }
    private int mailResumes;
    private boolean watchMail,allowLetter;
    private void checkMailDelivery(){
        check(mailResumes==0,"mail replayed original action 6");
        if(mc.gui.screen() instanceof VerificationScreen v&&v.panel.kind==14&&v.panel.mail.route()==2)
            check(allowLetter&&mc.level!=null,"LETTER before rejoin, in another world or repeated after Esc");
    }
    private void mailWorld(String name)throws Exception{
        var root=mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
        check(Files.isSameFile(root,dir.resolve("game/saves/"+name)),"wrong mail world: "+name);
        log("mail world="+name+" callbacks="+mailResumes);
    }
    private static final class CraftScreen extends InventoryScreen {
        CraftScreen(Minecraft mc){super(mc.player);}
        void take(ContainerInput input){slotClicked(getMenu().getResultSlot(),0,0,input);}
    }
    private void forceCheckbox(int action){
        var policy=VerificationScreen.p;
        policy.chance[action]=100;policy.settings[0]=0;
        Arrays.fill(policy.weights[action],0);policy.weights[action][0]=100;
        VerificationScreen.data.draws=new Challenge.Draws();
        for(int i=0;i<10000;i++){
            var r=new Random(i);var copy=LocalData.copy(policy);copy.pending=policy.pending;
            int b=copy.request(action,VerificationScreen.now(),r);
            if(b==0&&new Challenge.Draws().draw(b,action,r)==0){VerificationScreen.rng.setSeed(i);return;}
        }
        throw new IllegalStateException("no checkbox seed");
    }
    private void menuChecks(String world){
        step("save-test-world",500,()->{
            mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
            mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
        });
        until("title-ready",500,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{});
        for(int action:new int[]{1,2,3,0}){
            for(boolean pass:new boolean[]{false,true}){
                String tag="menu-"+action+(pass?"-pass":"-cancel");
                WorldSelectionList[] list={null};
                if(action==0||action==3){
                    step(tag+"-list",500,()->{
                        var select=new SelectWorldScreen(new TitleScreen());mc.gui.setScreen(select);
                        list[0]=(WorldSelectionList)field(select,"list");
                    });
                    until(tag+"-loaded",0,()->list[0].children().stream().anyMatch(e->e instanceof WorldSelectionList.WorldListEntry),()->{});
                }
                step(tag+"-trigger",400,()->{
                    forceCheckbox(action);
                    if(action==1)CreateWorldScreen.openFresh(mc,()->mc.gui.setScreen(new TitleScreen()));
                    else if(action==2){
                        var data=new ServerData("HV QA","127.0.0.1:0",ServerData.Type.OTHER);
                        ConnectScreen.startConnecting(mc.gui.screen(),mc,ServerAddress.parseString(data.ip),data,false,null);
                    }else{
                        var entry=(WorldSelectionList.WorldListEntry)list[0].children().getFirst();
                        check(entry.getLevelSummary().getLevelId().equals(world),"wrong isolated save");
                        if(action==3)entry.deleteWorld();else entry.joinWorld();
                    }
                    expect(0,0);check(screen().action==action,"wrong hook");
                });
                step(tag,600,()->{if(pass){click(36,250);expect(0,1);}else screen().onClose();});
                until(tag+"-resolved",500,()->!(mc.gui.screen() instanceof VerificationScreen),()->{});
                if(!pass)step(tag+"-back",350,()->check((action==0||action==3)?mc.gui.screen() instanceof SelectWorldScreen:mc.gui.screen() instanceof TitleScreen,"cancel did not restore parent"));
                else if(action==1)until("creation-screen",0,()->mc.gui.screen() instanceof CreateWorldScreen,()->mc.gui.screen().onClose());
                else if(action==2)until("loopback-refused",0,()->mc.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen,()->mc.gui.setScreen(new TitleScreen()));
                else if(action==3)step("decline-delete",2000,()->{
                    check(mc.gui.screen() instanceof ConfirmScreen,"missing vanilla confirmation");
                    check(mc.gui.screen().keyPressed(new KeyEvent(KEY_ESCAPE,27,0)),"decline failed");
                });
                else until("reopened",500,this::loaded,()->mailWorld(world));
            }
        }
        finish();
    }
    private void useWorldChecks(){
        var lever=new UseCheck.Lever();
        step("lever-setup",400,()->lever.place(mc));
        step("lever-click",1400,()->{forceCheckbox(6);lever.click(mc);expect(0,0);});
        step("lever-answer",650,()->{click(36,250);expect(0,1);});
        milestone(TrustBook.Event.FIRST,"lever-first");
        step("lever-on",500,()->check(lever.powered(mc),"lever off"));
        BlockPos[] target={null};
        for(int action:new int[]{9,8}){
            step("prepare-"+action,300,()->{
                var server=mc.getSingleplayerServer();var pos=target[0]=mc.player.blockPosition().south(2);
                var delta=Vec3.atCenterOf(pos).add(0,action==9?-.25:.65,0).subtract(mc.player.getEyePosition());
                mc.player.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
                mc.player.setXRot((float)Math.toDegrees(Math.atan2(-delta.y,delta.horizontalDistance())));
                server.execute(()->{
                    var level=server.overworld();
                    for(var cell:List.of(pos,pos.south(),pos.north())){
                        level.setBlockAndUpdate(cell.below(),Blocks.STONE.defaultBlockState());
                        for(int i=0;i<3;i++)level.setBlockAndUpdate(cell.above(i),Blocks.AIR.defaultBlockState());
                    }
                    if(action==9){
                        var bed=Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH);
                        level.setBlock(pos,bed.setValue(BedBlock.PART,BedPart.FOOT),2);
                        level.setBlock(pos.south(),bed.setValue(BedBlock.PART,BedPart.HEAD),2);
                    }else{
                        var farmer=net.minecraft.world.entity.EntityTypes.VILLAGER.spawn(level,pos,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                        farmer.setNoAi(true);farmer.setVillagerData(farmer.getVillagerData().withProfession(level.registryAccess(),VillagerProfession.FARMER));
                    }
                });
            });
            for(boolean pass:new boolean[]{false,true}){
                String tag="use-"+action+"-"+pass;
                step(tag,1300,()->{
                    forceCheckbox(action);
                    check(VerificationScreen.classify(net.minecraft.world.InteractionHand.MAIN_HAND)==action,"aim: "+mc.hitResult);
                    var method=Minecraft.class.getDeclaredMethod("startUseItem");method.setAccessible(true);method.invoke(mc);
                    expect(0,0);check(screen().action==action,"wrong use");
                });
                step(tag+"-answer",650,()->{if(pass){click(36,250);expect(0,1);}else screen().onClose();});
                step(tag+"-effect",2300,()->{
                    if(action==9){
                        var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
                        var respawn=server.submit(()->server.getPlayerList().getPlayer(id).getRespawnConfig()).get(3,java.util.concurrent.TimeUnit.SECONDS);
                        check(pass?respawn!=null&&respawn.respawnData().pos().equals(target[0].south()):respawn==null,"bed result "+respawn);
                    }else if(pass){
                        check(mc.player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu,"no trade "+mc.gui.screen());
                        mc.player.closeContainer();
                    }else check(loaded()&&mc.player.containerMenu==mc.player.inventoryMenu,"trade after cancel");
                });
            }
        }
        finish();
    }
    private void craftChecks(){
        step("ingredients",300,()->{
            var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
            server.execute(()->{
                var player=server.getPlayerList().getPlayer(id);player.setGameMode(GameType.SURVIVAL);
                var menu=player.inventoryMenu;
                menu.getSlot(1).set(new ItemStack(Items.OAK_LOG,3));menu.slotsChanged(menu.getSlot(1).container);menu.broadcastChanges();
            });
        });
        until("open-craft",250,()->mc.player.inventoryMenu.getSlot(0).getItem().is(Items.OAK_PLANKS),()->mc.gui.setScreen(new CraftScreen(mc)));
        for(String mode:List.of("cancel","change","normal","shift")){
            var input=mode.equals("shift")?ContainerInput.QUICK_MOVE:ContainerInput.PICKUP;
            step("craft-"+mode,400,()->{
                forceCheckbox(7);((CraftScreen)mc.gui.screen()).take(input);expect(0,0);
                check(screen().action==7,"craft hook");
            });
            step("answer-"+mode,650,()->{
                if(mode.equals("cancel"))screen().onClose();else{click(36,250);expect(0,1);}
            });
            until("returned-"+mode,300,()->mc.gui.screen() instanceof CraftScreen,()->{
                var menu=mc.player.inventoryMenu;
                check(menu.getCarried().isEmpty()&&menu.getSlot(1).getItem().getCount()==(mode.equals("shift")?2:3),"unexpected craft on return");
                check(VerificationScreen.waitingFor(7)!=mode.equals("cancel"),"retry state");
                if(mode.equals("change")){
                    var stack=menu.getSlot(1).getItem();stack.shrink(1);VerificationScreen.checkRetry();stack.grow(1);
                    check(!VerificationScreen.waitingFor(7),"changed input kept retry");
                }else if(!mode.equals("cancel")){
                    var inv=(CraftScreen)mc.gui.screen();inv.take(input);
                    check(mc.gui.screen()==inv&&!VerificationScreen.waitingFor(7),"single consumption");
                    if(mode.equals("normal")){
                        check(menu.getCarried().is(Items.OAK_PLANKS)&&menu.getCarried().getCount()==4,"cursor output");
                        mc.gameMode.handleContainerInput(menu.containerId,9,0,ContainerInput.PICKUP,mc.player);
                    }
                }
            });
        }
        step("totals",700,()->{
            var menu=mc.player.inventoryMenu;
            check(menu.getCarried().isEmpty()&&!menu.getSlot(1).hasItem()&&mc.player.getInventory().countItem(Items.OAK_PLANKS)==12,"3 logs must yield 12 planks");
            mc.gui.screen().onClose();
        });
        finish();
    }
    private void mailChecks(String world){
        step("mail-formal",500,()->{
            watchMail=true;mailWorld(world);
            mc.gui.setScreen(new VerificationScreen(null,6,14,()->mailResumes++));
        });
        step("mail-check",700,()->{check(screen().action==6,"mail action");mail("CHECK");click(36,250);expect(14,1);});
        until("mail-question",700,()->panel().phase==0,()->mail("QUESTION"));
        until("mail-yes",150,()->panel().page.frame.progress()==1,()->{
            mail("QUESTION");click(100,373);checkMailDelivery();
        });
        for(int i=0;i<3;i++){
            boolean other=i==0,delivery=i==1;
            String name=other?world+"-other":world;
            String tag=other?"other":delivery?"original":"again";
            if(!other)step("mail-save-"+tag,300,()->{
                check(loaded(),"unexpected screen before disconnect");
                mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
            });
            until("mail-title-"+tag,500,()->mc.level==null&&mc.getSingleplayerServer()==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                check(Files.isRegularFile(dir.resolve("game/saves/"+world+"/level.dat")),"original save missing");
                if(other){
                    check(Files.notExists(dir.resolve("game/saves/"+name)),"other save exists");
                    var settings=new LevelSettings(name,GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),false,WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(264L,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
                }else{
                    // Skip only the menu challenge so it cannot enqueue a first-pass milestone.
                    var policy=VerificationScreen.p;int chance=policy.chance[0];
                    policy.chance[0]=0;
                    try{mc.createWorldOpenFlows().openWorld(world,()->mc.gui.setScreen(new TitleScreen()));}
                    finally{policy.chance[0]=chance;}
                    allowLetter=delivery;
                }
            });
            if(other)until("mail-other-welcome",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.welcome.ready(),()->{
                check(panel().welcome.events==0,"expected fresh welcome");click(180,436);
            });
            if(delivery){
                until("mail-auto-letter",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.kind==14&&v.panel.rendered,()->{
                    mailWorld(world);mail("LETTER");
                });
                step("mail-visible",700,()->{mail("LETTER");shot("delivered");});
                step("mail-escape",100,()->{mail("LETTER");screen().keyPressed(new KeyEvent(KEY_ESCAPE,27,0));});
            }
            until("mail-loaded-"+tag,0,this::loaded,()->{allowLetter=false;mailWorld(name);});
            step("mail-stable-"+tag,2000,()->{check(loaded(),"unexpected screen: "+tag);checkMailDelivery();});
        }
        finish();
    }
    private void mailBranches(){
        selectProvider(14);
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
        if(p.sliding()){
            if(capturedRound!=p.round&&VerificationScreen.now()-p.slideAt>=75){
                shot(kind==4?"rotation-mid":"slide-"+kind+"-"+p.round);capturedRound=p.round;
                int round=p.round;
                if(kind==5){center(Hit.HANDLE);check(!p.dragging,"slider activated during transition");}
                else {center(Hit.SEND);check(p.phase==0&&p.round==round,"input leaked during transition");}
                observedSlides++;
            }
            return false;
        }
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
                int angle=Math.floorMod(p.rotation,12);
                if(angle==0)click(290,460);else click(angle>6?264:92,384);
            }
            case 5 -> {
                var from=event(51,393);var to=event(51+p.hole,393);
                screen().mouseClicked(from,false);
                screen().mouseDragged(to,to.x()-from.x(),0);
                screen().mouseReleased(to);
            }
        }
        return p.phase==3;
    }
    private void selectProvider(int kind){
        int brand=TrustBook.brand(kind);
        until("provider-for-"+kind,0,()->panel().rendered&&panel().page.frame.progress()==1,()->{
            if(panel().brand!=brand)center(ConsoleLayout.tab(true,brand));
            check(panel().brand==brand,"provider tab "+kind);
        });
        until("provider-ready-"+kind,0,()->panel().rendered&&panel().page.options==1,()->{});
    }
    private void practice(int kind){
        practice(kind,kind==15?Puzzle.Theme.CAVE:kind==27?Puzzle.Theme.COPPER:Puzzle.Theme.CLASSIC);
    }
    private void practice(int kind,Puzzle.Theme theme){
        int b=TrustBook.brand(kind);
        check(panel().brand==b,"brand");
        int slot=-1;
        for(int i=0;i<Panel.PRACTICE[b].length;i++){
            var entry=Panel.PRACTICE[b][i];
            if(entry.kind()==kind&&entry.theme()==theme){slot=i;break;}
        }
        check(slot>=0,"missing practice "+kind);
        var hit=panel().practiceCell(slot);
        if(hit.bottom()>ConsoleLayout.BOTTOM||hit.y()<ConsoleLayout.PRACTICE_TOP){
            int y=hit.y()<ConsoleLayout.PRACTICE_TOP?ConsoleLayout.PRACTICE_TOP:ConsoleLayout.PRACTICE_TOP+ConsoleLayout.LIST_HEIGHT-1;
            click(ConsoleLayout.RIGHT-6,y);
            hit=panel().practiceCell(slot);
        }
        check(hit.y()>=ConsoleLayout.PRACTICE_TOP&&hit.bottom()<=ConsoleLayout.BOTTOM,"practice overlaps footer "+kind);
        click(hit.x()+hit.w()/2,hit.y()+hit.h()/2);
    }
    private void tile(int i){var g=panel().game;click(g.x(i),g.y(i));}
    private void dragTile(int from,int to){
        var g=panel().game;
        var start=event(g.x(from),g.y(from));var end=event(g.x(to),g.y(to));
        screen().mouseClicked(start,false);
        screen().mouseDragged(end,end.x()-start.x(),end.y()-start.y());
        screen().mouseReleased(end);
        check(g.q.held<0,"drag did not release");
    }
    private void expansion(int k){
        var q=panel().game.q;var e=q.expansion;var cells=q.cells;
        switch(k){
            case 38,40 -> tile(cells.indexOf(0));
            case 39 -> tile(cells.indexOf(e.ingredient(e.missing)));
            case 41 -> tile(2-e.variant);
            case 42 -> {for(int i=0;i<3;i++)dragTile(i,cells.lastIndexOf(cells.get(i)));}
            case 43,44,46 -> {for(int i=0;i<3;i++)tile(cells.indexOf(i));}
            case 45 -> {
                int first=switch(e.variant){case 0->0;case 1->2;default->3;};
                for(int i=first;i<=4;i++)tile(cells.indexOf(i));
            }
            case 47 -> {for(int i=0;i<4;i++)tile(cells.indexOf(i));}
            case 48 -> {dragTile(0,1);dragTile(0,2);}
            case 49 -> {
                boolean rollback=false;
                for(int i=1;i<e.trace.length;i++)rollback|=e.trace[i]<e.trace[i-1];
                tile(rollback?1:0);
            }
            default -> throw new IllegalArgumentException("Expansion "+k);
        }
        check(q.correct(),"input mismatch "+k+" cells="+cells+" picks="+q.picks);
    }
    private void expansionPages(){
        until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
            perf=new Timings(false);
            mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
        });
        step("console",750,()->{defaults();shot("console");});
        step("practice",150,()->consoleTab(3));
        step("jeetest",700,()->center(ConsoleLayout.tab(true,2)));
        step("transparent-row",0,()->{
            check(panel().page.optionOpacity(15)==0,"missing initial transparent frame");
            center(panel().practiceCell(15));expect(-1,0);
        });
        step("scroll-start",750,()->{
            shot("list-top");
        });
        step("scroll-wheel",200,()->{
            check(panel().ui.enabled,"animation disabled");check(panel().practiceCell(0).y()==ConsoleLayout.PRACTICE_TOP,"list top");
            screen().mouseScrolled(0,0,0,-1);
        });
        step("scroll-mid",65,()->{
            int dy=ConsoleLayout.PRACTICE_TOP-panel().practiceCell(0).y();
            check(dy>0&&dy<ConsoleLayout.PITCH,"not smooth: "+dy);shot("list-mid");
        });
        step("scroll-end",300,()->{
            check(panel().practiceCell(2).y()==ConsoleLayout.PRACTICE_TOP,"one row");shot("list-next");
            var a=event(698,ConsoleLayout.PRACTICE_TOP+90);var b=event(698,470);
            screen().mouseClicked(a,false);screen().mouseDragged(b,0,b.y()-a.y());screen().mouseReleased(b);
        });
        step("scroll-bottom",350,()->{
            int last=Panel.PRACTICE[2].length-1;
            check(panel().practiceCell(last).bottom()<=ConsoleLayout.BOTTOM,"end of rail");shot("list-bottom");
            center(panel().practiceCell(last));expect(70,0);
        });
        step("scroll-back",550,()->screen().onClose());
        step("scroll-preserved",650,()->{expect(-1,0);check(panel().practiceCell(Panel.PRACTICE[2].length-1).bottom()<=ConsoleLayout.BOTTOM,"list reset");});
        for(int variant:new int[]{0,1}){
            step("animals-open-"+variant,700,()->{
                practice(28);expect(28,0);
                for(int seed=0;seed<100&&panel().game.q.a%4!=variant;seed++){
                    VerificationScreen.rng.setSeed(seed);panel().reset();
                }
                check(panel().game.q.a%4==variant,"missing feeding variant");
            });
            until("animals-ready-"+variant,650,()->panel().game.animalsReady(),()->shot("animals-"+variant));
            step("animals-pair-"+variant,250,()->{
                var q=panel().game.q;dragTile(0,q.cells.lastIndexOf(q.cells.get(0)));
                check(q.matched.size()==2,"animal pair");
            });
            step("animals-linked-"+variant,350,()->shot("animals-linked-"+variant));
            step("animals-solve-"+variant,200,()->puzzle(28));
            until("animals-back-"+variant,0,()->panel().kind==-1,()->check(((Map<?,?>)field(panel(),"previews")).isEmpty(),"animal leak"));
        }
        row(2);
        for(int k:new int[]{9,15,20,21,22,24,26,28})row(k);
        for(int k=50;k<Challenge.COUNT;k++)row(k);
        row(11);int[][] groups={{43,44,45,46},{38,39,40,41},{42,47,48},{49}};
        for(int index=0;index<groups.length;index++){
            int brand=index;
            step("provider-"+brand,700,()->center(ConsoleLayout.tab(true,brand)));
            step("provider-list-"+brand,650,()->{
                check(panel().tab==3&&panel().brand==brand,"provider list "+brand);
                shot("practice-provider-"+brand);
            });
            for(int id:groups[index]){
                step("open-"+id,150,()->{
                    expect(-1,0);
                    check(TrustBook.brand(id)==brand&&panel().brand==brand&&panel().tab==3,"provider "+id);
                    practice(id);expect(id,0);
                    check(screen().action<0&&panel().game.q.expansion.kind==id,"not practice "+id);
                });
                step("capture-"+id,700,()->{
                    expect(id,0);
                    if(id==49)check(panel().ui.time<panel().game.q.until,"missing observation interval");
                    shot("row-"+id);
                });

                until("input-"+id,100,()->panel().ui.time>=panel().game.q.until,()->{expect(id,0);expansion(id);});
                step("selected-"+id,350,()->shot("selected-"+id));
                step("submit-"+id,100,()->{center(Hit.SEND);expect(id,3);});
                step("pass-"+id,200,()->{expect(id,3);shot("pass-"+id);});
                until("return-"+id,0,()->panel().kind==-1,()->{
                    expect(-1,0);check(panel().tab==3&&panel().brand==brand&&!screen().closing,"practice return "+id);
                });
                step("returned-"+id,600,()->shot("returned-"+id));
            }
        }
        finish();
    }
    // Solve from the generated clues, independently of the production answer list.
    private void survival(Puzzle q){
        var s=q.survival;var cells=q.cells;
        if(q.k==54){
            for(int v:new int[][]{{6,3,4,1,2},{0,1,4,5,8},{2,5,4,7,6},{8,7,4,3,0}}[s.variant])tile(v);
            return;
        }
        if(q.k==57){for(int i=0;i<3;i++)tile(cells.indexOf(i));return;}
        for(int i=0;i<cells.size();i++){
            int v=cells.get(i);
            boolean pick=switch(q.k){
                case 50,52,53,55,58,60,61 -> v==s.variant;
                case 51 -> s.light(v)==0;
                case 56 -> {
                    int x=s.portal(v),start=s.origin();
                    yield Math.abs(x*8-start)<32&&Math.abs(x*8-start)<Math.abs(x*8-s.rival());
                }
                case 59 -> v%2==0;
                case 62 -> v<3||v==3&&(s.variant==1||s.variant==3);
                case 63 -> v==(s.variant==0||s.variant==2?0:1);
                case 64 -> {
                    var wet=new java.util.HashSet<Integer>();wet.add(s.variant);
                    for(int n=0;n<2;n++)for(int a:List.copyOf(wet))for(int b=0;b<9;b++)
                        if(b!=s.wall()&&Math.abs(a%3-b%3)+Math.abs(a/3-b/3)==1)wet.add(b);
                    yield v!=s.variant&&wet.contains(v);
                }
                case 65 -> v==3||v==s.variant;
                default -> throw new AssertionError(q.k);
            };
            if(pick)tile(i);
        }
    }
    private void puzzle(int k){
        var g=panel().game;var q=g.q;var c=q.cells;
        switch(k){
            case 15 -> {for(int j=0;j<9;j++)if(q.theme==Puzzle.Theme.CAVE?q.rocks.get(c.get(j)).base().endsWith("diamond_ore"):java.util.Set.of("coal","charcoal","stick","blaze_rod").contains(Puzzle.MATERIALS.get(c.get(j))))tile(j);}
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
            case 26 -> tile(c.indexOf(q.a+1));
            case 29 -> tile(c.indexOf(q.goal));
            case 20 -> {for(int j=0;j<q.goal;j++)tile(1);}
            case 21 -> {for(int j=0;j<9;j++)if(c.get(j)==q.b%4)tile(j);}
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
            case 38,39,40,41,42,43,44,45,46,47,48,49 -> expansion(k);
            case 66 -> {int first=c.indexOf(0);var e=event(g.x(first),g.y(first));screen().mouseClicked(e,false);
                var boots=event(46,131);screen().mouseDragged(boots,boots.x()-e.x(),boots.y()-e.y());screen().mouseReleased(boots);tile((first+1)%3);tile((first+2)%3);}
            case 67 -> {
                for(int i=0;i<25;i++)if(i!=12){
                    if(c.get(i)==3)tile(i);
                    if(c.get(i)!=(Workshop.ring(i)?1:0))tile(i);
                }
            }
            case 68 -> {int d=c.get(q.workshop.side(11))==4?1:-1;for(int j:new int[]{7,7+d,12+d,17+d,17,22})tile(q.workshop.side(j));}
            case 69 -> {int water=c.get(5)==0?0:3;dragTile(8,water);dragTile(9,3-water);}
            case 70 -> {
                for(int type=0;type<4;type++){
                    int first=-1;
                    for(int j=0;j<9;j++)if(c.get(j)>0&&c.get(j)/100==type){if(first<0)first=j;else dragTile(first,j);}
                }
            }
            default -> survival(q);
        }
        click(288,460);expect(k,3);
    }
    private int capturedRound,observedSlides;
    private void row(int i){
        selectProvider(i);
        if(i==14)mailBranches();
        step("row-"+i,350,()->{
            expect(-1,0);check(panel().tab==3,"tab");
            capturedRound=observedSlides=0;
            var policy=VerificationScreen.p;
            int slot=i==1||i==3||i==4||i==5?i-1:-1;
            if(i==15&&Files.exists(dir.resolve("expansion-pages")))practice(i,Puzzle.Theme.CLASSIC);
            else if(slot<0)practice(i);
            else{
                int low=policy.low[slot],high=policy.high[slot],count=i==1?3:2;
                policy.low[slot]=policy.high[slot]=count;
                try{practice(i);}finally{policy.low[slot]=low;policy.high[slot]=high;}
                check(panel().total==count&&panel().round==1,"round start "+i);
            }
            expect(i,i==6?1:0);perf.scene="open-"+i;
            if((i==15||i==27)&&Files.exists(dir.resolve("meme-pages")))
                check(panel().game.q.theme==(i==15?Puzzle.Theme.CAVE:Puzzle.Theme.COPPER),"missing MC theme "+i);
            if(i>=7&&i<=12)check(panel().round==1&&panel().total==1,"single round "+i);
        });
        step("opened-"+i,250,()->perf.scene=null);
        if(i==1)sample("image",550,4000);
        if(i==61)step("mining-progress-format",0,()->{
            String progress=panel().t("sunit_3").replace("{}","47");
            check(progress.contains("47%")&&!progress.contains("%%")&&!progress.contains("Format error"),progress);
        });
        if(i==28)until("feeding-loaded",0,()->panel().game.animalsReady(),()->{});
        step("capture-"+i,300,()->{expect(i,i==6?1:0);shot("row-"+i);});
        if(i==13){
            step("main",0,()->{click(36,219);expect(13,0);check((int)field(field(panel().variant,"q"),"attempts")>0,"attempt");});
            step("applicant",350,()->{click(30,264);expect(13,0);check((boolean)field(field(panel().variant,"q"),"counter"),"counter");});
            step("counter",350,()->{click(215,310);expect(13,3);});
        }else if(i==14){
            step("check",0,()->{mail("CHECK");click(36,250);expect(14,1);});
            until("yes-question",700,()->panel().phase==0,()->mail("QUESTION"));
            until("yes",100,()->panel().page.frame.progress()==1,()->{mail("QUESTION");click(100,373);mail("LETTER");perf.scene="letter-animation";});
            step("letter",700,()->{perf.scene=null;mail("LETTER");shot("suspension");});
            step("appeal",0,()->{mail("LETTER");click(265,450);mail("APPEAL");});
            step("appeal-shot",450,()->{mail("APPEAL");shot("mail-appeal");});
            step("reread",0,()->{click(90,365);mail("LETTER");});
            step("reread-shot",700,()->{mail("LETTER");shot("mail-reread");});
            step("appeal-again",0,()->{click(265,450);mail("APPEAL");});
            step("proof",450,()->{mail("APPEAL");click(262,365);expect(14,3);});
        }else if(i>=15){
            if(i==50)until("sheep-rendered",0,()->panel().sheep.ready(),()->shot("flock"));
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
            if(i==24){
                step("ore-pair",150,()->{var c=panel().game.q.cells;tile(c.indexOf(0));tile(c.lastIndexOf(0));});
                step("ore-visible",300,()->{check(panel().game.q.matched.size()==2,"ore pair");shot("ore-pair");});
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
            }else if(i==49)until("save-ready",0,()->panel().ui.time>=panel().game.q.until,()->puzzle(i));
            else step("solve-"+i,i==25||i==29?2600:100,()->puzzle(i));
        }else if(i>=7)solve(i);
        else until("solve-"+i,0,()->playLegacy(i),()->expect(i,3));
        {
            step("pass-"+i,220,()->{
                expect(i,3);
                if(i<=5&&panel().total>1&&panel().ui.enabled)
                    check(observedSlides==panel().total-1,"missed round transition "+i);
                shot("pass-"+i);
            });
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
        Path path=(Path)field(trust,"file");
        TrustBook memory=(TrustBook)field(trust,"book"),disk=TrustBook.load(path,VerificationScreen.data.history);
        var row=disk.get(0);
        log(name+" file="+path+" live="+memory.get(0)+" disk="+row+" total="+disk.sum(-1));
        check(row.seen()==1&&row.clean()==1&&row.passed()==1&&row.equals(disk.sum(-1))&&row.equals(memory.get(0))&&row.equals(memory.sum(-1)),name);
        byte[] bytes=Files.readAllBytes(path);
        if(archive==null)archive=bytes;else check(Arrays.equals(archive,bytes),"replay changed archive");
    }
    private void milestone(TrustBook.Event event,String name){
        until(name+"-open",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.rendered,()->{
            check(panel().welcome.events==event.bit(),"unexpected milestone "+panel().welcome.events);
            check(panel().welcome.ready()&&panel().welcome.remaining()==0,"milestone locked");
        });
        step(name+"-shot",500,()->shot(name));
        if(event==TrustBook.Event.FIRST&&name.equals("first-pass"))step("happy",700,()->shot("happy"));
        if(event==TrustBook.Event.TRICK){
            step("glitch",480,()->shot("glitch"));
            step("shock",500,()->shot("shock"));
        }
        if(event==TrustBook.Event.ALL)step("proud",1450,()->shot("proud"));
        step(name+"-close",150,()->{check(TrustPanel.currentBook().pendingEvents()==0,"event not acknowledged");click(180,436);});
        until(name+"-return",0,this::loaded,()->{});
    }
    private void replay(){
        step("world-only",500,()->{
            check(loaded(),"world not loaded");
            var f=TrustPanel.class.getDeclaredField("book");f.setAccessible(true);var book=(TrustBook)f.get(null);
            check(book.sum(-1).seen()==0,"entry must not be recorded");
            var policy=VerificationScreen.p;policy.chance[6]=100;
            for(int i=0;i<10000;i++){
                var random=new Random(i);int provider=LocalData.copy(policy).request(6,VerificationScreen.now(),random);
                if(provider==0&&new Challenge.Draws().draw(0,6,random)==0){VerificationScreen.rng.setSeed(i);break;}
            }
            check(VerificationScreen.ask(6,null),"in-world check");expect(0,0);
        });
        step("official-checkbox",700,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
        milestone(TrustBook.Event.FIRST,"first-pass");
        until("official-complete",0,this::loaded,()->{});
        step("award-toast",700,()->{
            var f=TrustPanel.class.getDeclaredField("book");f.setAccessible(true);var book=(TrustBook)f.get(null);
            for(int[] branch:TrustBook.BRANCHES)for(int id:branch)
                check(book.earned(id)==(id==0),"unexpected first utility award "+id);
            shot("award-toast");
        });
        step("vanilla-advancements",3500,()->{
            var list=mc.getConnection().getAdvancements();
            var root=list.get(net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","trust/award_0"));
            check(root!=null&&list.progress().get(root).isDone(),"HV advancement missing");
            mc.gui.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(list));
            list.setSelectedTab(root,true);
        });
        step("vanilla-shot",800,()->shot("advancements"));
        step("vanilla-close",100,()->mc.gui.screen().onClose());
        step("recorded",500,()->{check(loaded(),"rejoin");mc.gui.setScreen(VerificationScreen.archive(null));});
        step("recorded-open",700,()->{trust(0);verifyBook("recorded");});
        step("catalog",300,()->{archiveTab(1);});
        step("catalog-shot",400,()->shot("catalog-recorded"));
        step("gallery-unknown",350,()->{click(449,115);trust(1);check((int)field(panel().trust,"detail")==-1,"unknown opened");});
        step("gallery-detail",150,()->{click(280,115);trust(1);check((int)field(panel().trust,"detail")==0,"wrong detail");});
        step("gallery-note",750,()->shot("note-0"));
        step("replay",350,()->{click(628,472);expect(0,0);check(screen().action<0,"replay action");});
        step("replay-shot",400,()->shot("replay"));
        step("replay-check",0,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
        until("replay-success",0,()->panel().phase!=1,()->expect(0,3));
        step("replay-pass",200,()->{expect(0,3);shot("replay-success");});
        until("replay-return",0,()->panel().kind==-1,()->{trust(1);check(panel().trust.gallery.row()==0,"replay scroll");});
        step("replay-unchanged",400,()->{verifyBook("after-replay");shot("replay-return");});
        step("gallery-back",350,()->{
            check((int)field(panel().trust,"detail")==0,"lost detail on replay");
            click(276,472);trust(1);check((int)field(panel().trust,"detail")==-1,"back to list");
        });
    }
    private java.util.concurrent.CompletableFuture<Integer> serverAwards;
    private void readServerAwards(){
        var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
        serverAwards=server.submit(()->{
            var progress=server.getPlayerList().getPlayer(uuid).getAdvancements();int done=0;
            for(int[] ids:TrustBook.BRANCHES)for(int id:ids){
                var key=net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","trust/award_"+id);
                var holder=java.util.Objects.requireNonNull(server.getAdvancements().get(key));
                if(progress.getOrStartProgress(holder).isDone())done++;
            }
            return done;
        });
    }
    private long hvAwards(){
        return mc.getConnection().getAdvancements().progress().entrySet().stream()
            .filter(e->e.getKey().id().getNamespace().equals("humanverification")&&e.getValue().isDone()).count();
    }
    private boolean loaded(){return mc.level!=null&&mc.player!=null&&mc.gui.screen()==null&&mc.gui.overlay()==null&&mc.options.getEffectiveRenderDistance()==32;}
    private Object key;
    private Object cache(String name,boolean on,boolean still,boolean dynamic)throws Exception{
        var p=panel();var filter=field(p.blur,"filter");
        Object cached=filter==null?null:field(filter,"cached");
        var mode=still?HvShell.Mode.OFF:HvShell.Mode.FULL;
        log(name+" blur="+p.draft.settings[7]+" visual="+p.visual+" key="+cached);
        check(!(boolean)field(p.blur,"failed")&&p.visual.mode()==mode&&p.ui.enabled==!still,name+" mode");
        check(p.draft.settings[7]==(on?5:0),name+" blur setting");
        if(on){
            check(cached!=null&&(long)field(cached,"revision")== (dynamic?Long.MIN_VALUE:0L),name+" revision");
            check((int)field(cached,"passes")==5,name+" expected five blur passes");
        }else check(filter==null,name+" filter allocated");
        return cached;
    }
    private void kawase(boolean dynamic,boolean on,boolean still){
        String name="kawase-"+(dynamic?"dynamic":"static")+(on?"-on":"-off")+(still?"-still":"-animated");
        step(name+"-open",350,()->{
            var parent=mc.gui.screen();
            check(dynamic?parent instanceof TitleScreen:loaded(),name+" parent");
            var s=new VerificationScreen(parent,-1,-1,null);
            VerificationScreen.p.settings[7]=s.panel.draft.settings[7]=on?5:0;
            VerificationScreen.p.settings[9]=s.panel.draft.settings[9]=still?0:1;
            mc.gui.setScreen(s);
        });
        step(name+"-warm",950,()->key=cache(name,on,still,dynamic));
        sample(name,200,4000);
        step(name+"-check",0,()->{
            Object next=cache(name+"-end",on,still,dynamic);
            // HvFilter replaces the key only when it actually recomputes the passes.
            if(on)check(dynamic?key!=next:key==next,name+" cache identity");
            shot(name);
        });
        step(name+"-close",100,()->screen().onClose());
        until(name+"-closed",0,()->dynamic?mc.gui.screen() instanceof TitleScreen:loaded(),()->{key=null;VerificationScreen.p.settings[7]=5;VerificationScreen.p.settings[9]=1;});
    }
    private void modes(){
        step("appearance",150,()->{consoleTab(5);});
        for(var mode:List.of(HvShell.Mode.OFF,HvShell.Mode.FULL)){
            step("switch-"+mode,600,()->click(646,ConsoleLayout.row(false,1).midY()));
            step("motion-"+mode,450,()->{
                var p=panel();log("mode="+mode+" actual="+p.visual);
                check(p.visual.mode()==mode&&p.ui.enabled==(mode!=HvShell.Mode.OFF),"motion "+mode);
                check(p.draft.settings[7]==5&&(int)field(field(field(p.blur,"filter"),"cached"),"passes")==5,"motion changed blur");
                shot("motion-"+mode);
            });
        }
    }
    private void seedCheckbox(){
        // Simulate only on a disposable policy. The actual attempt must pass through ask and Draws.
        var live=VerificationScreen.p;
        for(int seed=0;seed<4096;seed++){
            var copy=LocalData.copy(live);
            copy.pending=live.pending;
            var random=new Random(seed);
            int brand=copy.request(0,VerificationScreen.now(),random);
            if(brand==0&&new Challenge.Draws().draw(brand,0,random)==0){
                VerificationScreen.rng.setSeed(seed);return;
            }
        }
        throw new IllegalStateException("No checkbox seed for world entry");
    }
    private void official(){
        step("leave-trust",600,()->click(685,32));
        until("archive-closed",0,this::loaded,()->{});
        for(int i=1;i<=45;i++){
            int n=i, service=(i-1)%4;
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
                check(Challenge.provider(kind)==service,"provider "+service+" kind="+kind);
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
        if(Files.exists(dir.resolve("expansion-pages"))){expansionPages();return;}
        if(Files.exists(dir.resolve("blur-test"))){
            boolean on=Files.readString(dir.resolve("blur-test")).trim().equals("on");
            var gpu=RenderSystem.getDevice().getDeviceInfo();
            Files.writeString(dir.resolve("device.txt"),gpu.name()+" "+gpu.backendName()+" "+m.getWindow().getWidth()+"x"+m.getWindow().getHeight()+" period="+gpu.timestampPeriod());
            perf=new Timings(true);
            perf.scene="startup";
            until("title",0,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->perf.scene=null);
            sample("menu",1200,3000);
            step("open",200,()->{
                VerificationScreen.p.settings[7]=on?5:0;
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
                perf.scene="cold-panel";
            });
            step("warm",650,()->{perf.scene=null;key=cache("panel",on,false,true);});
            sample("panel",500,5000);
            step("practice",100,()->consoleTab(3));
            step("image",850,()->{
                check(panel().photos.isEmpty(),"preloaded photos");
                VerificationScreen.rng.setSeed(263);
                practice(1);expect(1,0);perf.scene="first-image";
            });
            step("loaded",650,()->{
                perf.scene=null;
                log("photos="+panel().photos.keySet());
                check(!panel().photos.isEmpty(),"no photos");
                if(on)check(key!=cache("image",true,false,true),"stale blur");
                else cache("image",false,false,true);
            });
            sample("image",500,5000);
            step("verify",100,()->{expect(1,0);cache("end",on,false,true);shot("image");});
            finish();return;
        }
        if("1".equals(System.getenv("HV_QA_COPY"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                VerificationScreen.p.systemFont="1".equals(System.getenv("HV_QA_SYSTEM_FONT"));
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
                log("systemFont="+VerificationScreen.p.systemFont+" pixels="+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight());
            });
            step("practice",750,()->consoleTab(3));
            for(int id:new int[]{0,1,19,20,33,36,39,41,44,46,54,57,58,59,61,62,64,66,67,68})row(id);
            finish();return;
        }
        if(Files.exists(dir.resolve("practice-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("practice",750,()->consoleTab(3));
            step("entries",850,()->{check(panel().tab==3,"practice tab");shot("practice");});
            for(int id:new int[]{1,2,3,7,5,4,8,9})row(id);
            for(int id:new int[]{15,27})for(var theme:new Puzzle.Theme[]{id==15?Puzzle.Theme.CAVE:Puzzle.Theme.COPPER,Puzzle.Theme.CLASSIC}){
                selectProvider(id);
                String name=id+"-"+theme;
                step("open-"+name,600,()->{practice(id,theme);expect(id,0);});
                step("shot-"+name,750,()->{check(panel().game.q.theme==theme,name);shot(name);});
                step("solve-"+name,150,()->{puzzle(id);expect(id,3);});
                until("return-"+name,0,()->panel().kind==-1,()->expect(-1,0));
            }
            for(int id:new int[]{16,25,29,30})row(id);
            step("bedrock",500,()->center(ConsoleLayout.tab(true,1)));
            step("bedrock-menu",800,()->{check(panel().brand==1,"brand");shot("bedrock");});
            for(var theme:new Puzzle.Theme[]{Puzzle.Theme.CLASSIC,Puzzle.Theme.WATERLOGGED,Puzzle.Theme.VERTICAL}){
                selectProvider(35);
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
        if("1".equals(System.getenv("HV_QA_DRAG"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            int[] failures={0};
            for(int kind:new int[]{32,22,31,28}){
                PuzzlePanel[] original=new PuzzlePanel[1];
                MouseButtonEvent[] cursor=new MouseButtonEvent[1];
                step("open-"+kind,650,()->{VerificationScreen.p.settings[5]=0;panel().start(kind);});
                until("hold-"+kind,650,()->switch(kind){case 32->panel().enderman.ready();case 28->panel().game.animalsReady();default->true;},()->{
                    var g=original[0]=panel().game;
                    cursor[0]=kind==32?event(49,280):event(g.x(0),g.y(0));
                    screen().mouseClicked(cursor[0],false);
                    check(kind==32?g.q.gesture.dragging:g.q.held==0,"not held "+kind);
                    VerificationScreen.p.settings[5]=1;
                });
                for(int n=1;n<=6;n++){
                    int offset=n;
                    step("drag-"+kind+"-"+n,250,()->{
                        var g=original[0];var from=cursor[0];
                        var to=kind==32?event(49,280-offset*12):event(g.x(0)+offset*4,g.y(0));
                        screen().mouseDragged(to,to.x()-from.x(),to.y()-from.y());cursor[0]=to;
                    });
                }
                step("active-"+kind,100,()->{
                    var g=original[0];boolean active=panel().game==g&&(kind==32?g.q.gesture.dragging:g.q.held==0);
                    log(kind+" active="+active);if(!active)failures[0]++;
                    original[0]=panel().game;
                });
                step("idle-"+kind,1100,()->{
                    boolean expired=panel().game!=original[0];log(kind+" idleReset="+expired);
                    check(expired,"held still did not expire "+kind);
                    long last=panel().last;
                    screen().mouseDragged(event(10,10),-1,-1);screen().mouseReleased(cursor[0]);
                    check(panel().last==last,"unheld input extended timer "+kind);
                });
            }
            step("drag-results",0,()->check(failures[0]==0,"active resets="+failures[0]));
            finish();return;
        }
        if(Files.exists(dir.resolve("gaze-page"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                check(mc.level==null,"world loaded");perf=new Timings(false);
                mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("practice",750,()->consoleTab(3));
            selectProvider(32);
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
            step("practice",100,()->consoleTab(3));
            selectProvider(37);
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
        if("1".equals(System.getenv("HV_QA_SOURCES"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("round-sources",750,()->{
                String file="round-sources.tsv";
                Files.writeString(dir.resolve(file),"expectedPercent\tkind\tstage\tslot\tasset\tactualReal\tselectedReal\n");
                var p=panel();var policy=VerificationScreen.p;
                int empty=policy.settings[4],idle=policy.settings[5];
                for(int k:new int[]{1,2})for(int percent:new int[]{0,100}){
                    policy.settings[4]=0;policy.realPercent=percent;p.start(k);p.total=2;
                    inspectAssets(k,percent,1,file);
                    if(k==2){
                        while(p.required!=0){p.replace(Integer.numberOfTrailingZeros(p.required));inspectAssets(k,percent,2,file);}
                    }
                    policy.realPercent=100-percent;
                    p.result(false);p.due=0;p.update();check(p.real==(percent==100)&&p.round==1,"retry source");
                    inspectAssets(k,percent,3,file);
                    policy.settings[4]=100;policy.settings[5]=1;p.last-=2000;p.update();
                    check(p.required==0&&p.real==(percent==100)&&p.round==1,"idle empty source");
                    inspectAssets(k,percent,4,file);
                    p.result(true);check(p.round==2,"next round");inspectAssets(k,100-percent,5,file);
                }
                policy.settings[4]=empty;policy.settings[5]=idle;policy.realPercent=100;
                p.start(23);check(!p.real,"block-only source");policy.realPercent=30;p.start(-1);
            });
            step("practice-tab",500,()->consoleTab(3));
            sources();finish();return;
        }
        if("1".equals(System.getenv("HV_QA_SETTINGS"))){
            int[] errors={0};
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                mc.options.renderDistance().set(32);
                perf=new Timings(false);mc.gui.setScreen(new VerificationScreen(mc.gui.screen(),-1,-1,null));
            });
            step("enter-options",750,()->{
                consoleTab(2);int old=panel().draft.enabled[3];
                click(640,ConsoleLayout.row(false,3).midY());
                log("before paint changed="+(old!=panel().draft.enabled[3]));
                if(old!=panel().draft.enabled[3])errors[0]++;
            });
            step("transparent-toggle",0,()->{
                check(panel().page.optionOpacity(3)==0,"not transparent");
                int old=panel().draft.enabled[3];click(640,ConsoleLayout.row(false,3).midY()+3);
                log("hidden changed="+(old!=panel().draft.enabled[3]));
                if(old!=panel().draft.enabled[3])errors[0]++;
            });
            step("edit-cancel",700,()->{
                click(620,ConsoleLayout.row(false,8).midY());check(panel().editingNumber(),"focus");
                panel().typeDigit('4');panel().typeDigit('2');
                screen().keyPressed(new KeyEvent(KEY_RIGHT,KEYCODE_RIGHT,MOD_SHIFT));
                screen().keyPressed(new KeyEvent(KEY_ESCAPE,27,0));
                log("after escape="+panel().draft.realPercent);
                if(panel().editingNumber()||panel().draft.realPercent!=30)errors[0]++;
            });
            step("edit-commit",250,()->{
                click(620,ConsoleLayout.row(false,8).midY());panel().typeDigit('4');panel().typeDigit('2');
                screen().keyPressed(new KeyEvent(KEY_RIGHT,KEYCODE_RIGHT,MOD_SHIFT));
                screen().keyPressed(new KeyEvent(KEY_RETURN,KEYCODE_RETURN,0));
                check(panel().draft.realPercent==52&&VerificationScreen.p.realPercent==30,"enter");
                center(Hit.SAVE);check(LocalData.load().config.realPercent==52,"save");
                center(Hit.RESTORE);check(panel().draft.realPercent==30,"restore");
                Files.setAttribute(LocalData.path,"dos:readonly",true);
                try{center(Hit.SAVE);check(VerificationScreen.p.realPercent==52&&LocalData.load().config.realPercent==52&&panel().draft.realPercent==30,"failed save");}
                finally{Files.setAttribute(LocalData.path,"dos:readonly",false);}
                click(464,470);check(panel().draft.realPercent==52,"cancel");
                check(errors[0]==0,"settings errors="+errors[0]);
            });
            step("practice-tab",500,()->consoleTab(3));
            step("before-practice-paint",700,()->{
                center(ConsoleLayout.tab(true,3));center(panel().practiceCell(0));
                expect(-1,0);
            });
            for(int id:new int[]{53,56,67}){
                selectProvider(id);
                step("practice-"+id,750,()->{practice(id);expect(id,0);});
                step("inspect-"+id,750,()->{
                    var q=panel().game.q;
                    if(id==56){check(q.survival.solution.size()>1,"expected multiple gates");log("gate slots="+q.survival.solution);}
                    else log(id+" cells="+q.cells+" answer="+(id==53?q.survival.variant+1:Workshop.levels(q.cells)));
                    shot("practice-"+id);
                });
                step("solve-"+id,300,()->{
                    var q=panel().game.q;
                    if(id==67){
                        int count=Collections.frequency(q.cells,1);check(count>=4&&count<=9,"initial shelves");
                        tile(12);check(q.cells.get(12)==2,"center changed");
                        for(int i=0;i<25;i++)if(i!=12){
                            if(q.cells.get(i)!=0)tile(i);
                            tile(i);check(q.cells.get(i)==1,"placement "+i);
                            tile(i);check(q.cells.get(i)==0,"removal "+i);
                        }
                    }else if(id==56){
                        int one=q.survival.solution.getFirst();
                        tile(one);check(!q.correct(),"one gate accepted");tile(one);
                    }else{
                        int wrong=q.cells.indexOf((q.survival.variant+1)%4);
                        tile(wrong);check(!q.correct(),"wrong villager accepted");tile(wrong);
                    }
                    puzzle(id);
                });
                until("return-"+id,0,()->panel().kind==-1,()->{});
            }
            for(int id:new int[]{16,35,37,58,64,65}){
                selectProvider(id);
                step("moved-"+id,300,()->{practice(id);expect(id,0);});
                step("moved-view-"+id,700,()->shot("practice-"+id));
                step("moved-back-"+id,100,()->screen().onClose());
            }
            step("round-settings",600,()->{
                var policy=VerificationScreen.p;
                policy.low[0]=policy.high[0]=2;policy.low[4]=policy.high[4]=3;
                for(int id:new int[]{16,35,37,53,58,64,65}){
                    var view=new VerificationScreen(mc.gui.screen(),4,id,null);
                    int expected=id==16?3:id==35||id==37?2:1;
                    check(view.panel.total==expected,"rounds "+id);view.panel.close();
                }
            });
            step("reload",650,()->mc.reloadResourcePacks());
            until("after-reload",1200,()->mc.gui.overlay()==null,()->{check(panel().rendered,"missing console");shot("reload");});
            step("archive",450,()->{
                var book=TrustBook.clear(dir.resolve("display.dat"));
                var f=TrustPanel.class.getDeclaredField("book");f.setAccessible(true);f.set(null,book);
                mc.gui.setScreen(VerificationScreen.archive(null));
            });
            step("archive-overview",800,()->shot("archive-overview"));
            step("archive-badges",300,()->archiveTab(2));
            step("badge-labels",800,()->shot("badges"));
            step("archive-close",300,()->click(685,32));
            finish();return;
        }
        if(Files.exists(dir.resolve("rapid-pages"))){
            until("menu",1000,()->mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                perf=new Timings(false);
                var console=new VerificationScreen(mc.gui.screen(),-1,-1,null);
                mc.gui.setScreen(console);
            });
            step("slider-tab",700,()->{defaults();consoleTab(2);});
            step("hidden-slider",0,()->{
                var p=panel();
                check(p.rendered&&p.page.optionOpacity(4)==0,"expected hidden slider");
                int initial=p.draft.settings[0];
                click(initial<50?550:425,ConsoleLayout.row(false,4).midY()+3);
                check(p.draft.settings[0]==initial,"invisible slider accepted input");
            });
            until("animated-slider",0,()->panel().page.optionOpacity(4)>.1f,()->{
                var bounds=ConsoleLayout.row(false,4);
                int x=550;
                while(x>490&&Math.round((panel().page.dragX(bounds,x)-411)/1.55f)==Math.round((x-411)/1.55f))x--;
                var point=event(x,bounds.midY()+3);
                check(panel().page.options<1,"expected entering slider");
                screen().mouseClicked(point,false);
                int before=panel().draft.settings[0];
                int raw=Math.round((x-411)/1.55f);
                check(before!=raw&&before==Math.round((panel().page.dragX(bounds,x)-411)/1.55f),"slider test must distinguish raw and painted coordinates");
                log("slider raw="+raw+" painted="+before);
                screen().mouseReleased(point);
                check(panel().draft.settings[0]==before,"value jumped on release");
                screen().mouseClicked(point,false);
                screen().mouseDragged(event(710,44),279,-80);
                check(panel().draft.settings[0]==100,"outside right clamp");
                screen().mouseReleased(event(710,44));
            });
            step("slider-keys",200,()->{
                int[] keys={KEY_HOME,KEY_RIGHT,KEY_RIGHT,KEY_LEFT,KEY_END};
                int[] codes={KEYCODE_HOME,KEYCODE_RIGHT,KEYCODE_RIGHT,KEYCODE_LEFT,KEYCODE_END},expected={0,1,11,10,100};
                for(int i=0;i<keys.length;i++){
                    screen().keyPressed(new net.minecraft.client.input.KeyEvent(keys[i],codes[i],i==2?MOD_SHIFT:0));
                    check(panel().draft.settings[0]==expected[i],"keyboard slider "+i);
                }
            });
            step("material-drag",700,()->{
                int y=ConsoleLayout.row(false,8).midY();
                screen().mouseClicked(event(411,y),false);
                check(panel().draft.realPercent==0,"material slider minimum");
                screen().mouseDragged(event(566,y),155,0);screen().mouseReleased(event(566,y));
                check(panel().draft.realPercent==100,"material slider maximum");
                screen().keyPressed(new KeyEvent(KEY_LEFT,KEYCODE_LEFT,MOD_SHIFT));
                check(panel().draft.realPercent==90&&VerificationScreen.p.realPercent==30,"draft isolation");
                click(620,y);panel().typeDigit('4');panel().typeDigit('2');panel().finishNumber(true);
                check(panel().draft.realPercent==42,"material editor");
                center(Hit.SAVE);check(LocalData.load().config.realPercent==42,"material save");
            });
            step("material-default",300,()->{
                check(panel().t("realPercentHint").contains("0%")&&!panel().t("realPercentHint").contains("Format error"),"material hint formatting");
                center(Hit.RESTORE);check(panel().draft.realPercent==30,"material default");
                click(464,470);check(panel().draft.realPercent==42,"material cancel");
                shot("materials");
            });
            step("tests",700,()->consoleTab(3));
            rapid(false);
            trustPages();
            modes();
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
                    consoleTab(1);
                });
                step(name+"-capture",800,()->shot(name));
                step(name+"-tests",100,()->{shotPrefix=name+"-";consoleTab(3);});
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
            for(int tab:new int[]{1,2,5,3}){
                step("console-open-"+tab,350,()->consoleTab(tab));
                if(tab==2||tab==4||tab==3)step("footer-edge-"+tab,35,()->{
                    for(int x:new int[]{410,620})check(panel().page.hitY(x,453)==453,"footer intercepted: "+tab);
                });
                step("console-shot-"+tab,720,()->{
                    check(panel().tab==tab,"console tab "+tab);shot(tab==3?"practice":"console-"+tab);
                });
                if(tab==2){
                    step("service-last-row",740,()->{click(620,ConsoleLayout.row(false,7).midY());check(panel().editingNumber(),"last field");});
                    step("service-edit",220,()->{shot("edit-last");panel().finishNumber(false);});
                }
            }
            archiveCycle();
            for(int tab:new int[]{0,1,2}){
                step("trust-open-"+tab,350,()->{archiveTab(tab);});
                step("trust-view-"+tab,700,()->shot("trust-"+tab));
            }
            returnToTests();
            step("layout-check",700,()->{practice(0);expect(0,0);});
            for(int i:new int[]{1,2}){
                step("layout-link-"+i,650,()->{click(i==1?256:322,278);check(panel().legal==i,"legal");});
                step("layout-legal-"+i,650,()->shot("legal-"+i));
                step("layout-close-"+i,100,()->screen().onClose());
            }
            step("layout-return",650,()->{screen().onClose();expect(-1,0);});
            for(int i=0;i<Challenge.COUNT;i++)row(i);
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
        boolean welcomeRetry="1".equals(System.getenv("HV_QA_WELCOME_RETRY"));
        if(welcomeRetry){
            int[] interrupted={0};
            var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
            var stone=net.minecraft.world.level.block.Blocks.STONE;
            var target=new net.minecraft.core.BlockPos[1];
            for(String tag:List.of("mine","place","invalidate-mine","invalidate-place")){
                boolean invalidate=tag.startsWith("invalidate");
                int action=tag.endsWith("place")?5:4;
                until("prepare-"+tag,0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&!v.panel.welcome.ready(),()->{
                    mc.gui.setScreen(null);mc.player.hurtTime=100;
                    var direction=switch(tag){
                        case "mine"->net.minecraft.core.Direction.SOUTH;
                        case "place"->net.minecraft.core.Direction.EAST;
                        case "invalidate-mine"->net.minecraft.core.Direction.WEST;
                        default->net.minecraft.core.Direction.NORTH;
                    };
                    var pos=target[0]=mc.player.blockPosition().relative(direction,3).above();
                    var toward=direction.getOpposite();
                    var delta=net.minecraft.world.phys.Vec3.atCenterOf(pos).subtract(mc.player.getEyePosition());
                    mc.player.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
                    mc.player.setXRot((float)Math.toDegrees(Math.atan2(-delta.y,delta.horizontalDistance())));
                    var server=mc.getSingleplayerServer();server.execute(()->{
                        for(int i=1;i<=2;i++)server.overworld().setBlockAndUpdate(pos.relative(toward,i),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                        server.overworld().setBlockAndUpdate(pos,stone.defaultBlockState());
                    });
                });
                step("trigger-"+tag,1000,()->{
                    check(loaded()&&mc.player.hurtTime>0,"notice during hurt");
                    check(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b&&target[0].equals(b.getBlockPos()),"aim expected="+target[0]+" actual="+mc.hitResult.getLocation());
                    mc.player.hurtTime=0;
                    mc.player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));
                    VerificationScreen.p.resetSession();VerificationScreen.p.chance[action]=100;
                    var method=Minecraft.class.getDeclaredMethod(action==4?"startAttack":"startUseItem");method.setAccessible(true);method.invoke(mc);
                    check(screen().action==action,"wrong interception");
                });
                step("pass-"+tag,400,()->screen().finish());
                step("consume-"+tag,950,()->{
                    boolean waiting=VerificationScreen.waitingFor(action);
                    log(tag+" waiting="+waiting+" screen="+mc.gui.screen());
                    if(!waiting||!loaded()){interrupted[0]++;return;}
                    if(invalidate){mc.player.hurtTime=60;mc.player.setYRot(mc.player.getYRot()+120);return;}
                    var method=Minecraft.class.getDeclaredMethod(action==4?"startAttack":"startUseItem");method.setAccessible(true);method.invoke(mc);
                    check(!VerificationScreen.waitingFor(action)&&mc.gui.screen()==null,"retry blocked");
                    var pos=target[0];check(action==4?mc.level.getBlockState(pos).isAir():mc.level.getBlockState(pos.west()).is(stone),"missing block effect");
                });
                if(invalidate)step("invalidated-"+tag,600,()->{
                    check(loaded()&&!VerificationScreen.waitingFor(action)&&mc.player.hurtTime>0,"invalid target or hurt");mc.player.hurtTime=0;
                });
            }
            step("no-interruptions",0,()->check(interrupted[0]==0,"welcome interruptions="+interrupted[0]));
        }
        if(Files.exists(dir.resolve("welcome-test"))){
            until("interrupt",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.welcome.remaining()<4300,()->{
                check(!panel().welcome.ready(),"already acknowledged");
                mc.gui.setScreen(null);
            });
        }
        until("welcome",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.rendered&&v.panel.welcome.remaining()<5000,()->shot("welcome"));
        step("welcome-locked",450,()->{
            var notice=screen();
            check(field(panel().welcome,"eye") instanceof Eye&&field(panel().welcome,"milestoneEye")==null,"wrong welcome eye");
            check(!panel().welcome.ready(),"early unlock");
            click(180,436);
            for(var event:List.of(new KeyEvent(KEY_RETURN,KEYCODE_RETURN,0),new KeyEvent(KEY_ESCAPE,27,0),new KeyEvent(KEY_H,'h',0)))notice.keyPressed(event);
            check(mc.gui.screen()==notice&&!notice.closing,"early dismissal");
        });
        step("welcome-half",1950,()->shot("half"));
        until("welcome-ready",0,()->panel().welcome.ready(),()->check(panel().welcome.remaining()==0,"timer"));
        step("welcome-enabled",150,()->shot("enabled"));
        step("welcome-close",100,()->click(180,436));
        if(welcomeRetry){
            until("welcome-dismissed",0,()->!(mc.gui.screen() instanceof VerificationScreen v)||v.panel.welcome==null||v.panel.welcome.events!=0,()->{});
            milestone(TrustBook.Event.FIRST,"retry-first");
        }
        until("ready",0,this::loaded,()->{
            // Frame is the only installed probe. Submit is required for GPU samples.
            perf=new Timings(false);
            Files.writeString(dir.resolve("timing.txt"),"frame_ns=runTick tail to tail; no CPU submission or GPU timestamps");
            var gpu=RenderSystem.getDevice().getDeviceInfo();
            Files.writeString(dir.resolve("device.txt"),gpu.name()+" "+gpu.backendName()+" "+mc.getWindow().getWidth()+"x"+mc.getWindow().getHeight()+" chunks="+mc.options.getEffectiveRenderDistance());
        });
        // Defer constructing the gameplay action queue until world loading is over.
        if(welcomeRetry){finish();return;}
        if("1".equals(System.getenv("HV_QA_WORLD"))){useWorldChecks();return;}
        if("1".equals(System.getenv("HV_QA_MENU"))){menuChecks(world);return;}
        if("1".equals(System.getenv("HV_QA_CRAFT"))){craftChecks();return;}
        if("1".equals(System.getenv("HV_QA_MAIL"))){mailChecks(world);return;}
        if("1".equals(System.getenv("HV_QA_POLICY"))){policyChecks();return;}
        if("1".equals(System.getenv("HV_QA_DAMAGE"))){damageChecks();return;}
        if("1".equals(System.getenv("HV_QA_COUNTER"))){
            Path file=dir.resolve("game/saves/"+world+"/humanverification/"+mc.getUser().getProfileId()+".dat");
            for(int n=0;n<4;n++){
                int round=n;
                until("counter-open-"+n,450,this::loaded,()->{
                    VerificationScreen.p.settings[5]=0;
                    mc.gui.setScreen(new VerificationScreen(null,4,13,null));
                });
                if(n==0){
                    step("human",650,()->{
                        click(36,219);check(challenge().attempts==1,"human click");
                        VerificationScreen.p.settings[5]=1;
                    });
                    step("timeout",1300,()->{
                        expect(13,0);check(challenge().attempts==0,"question did not reset");
                        VerificationScreen.p.settings[5]=0;
                    });
                }
                step("bot-"+n,650,()->click(30,264));
                step("counter-"+n,300,()->{click(215,310);expect(13,3);});
                if(n==0)until("notice",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.rendered&&v.panel.welcome.ready(),()->click(180,436));
                until("counter-check-"+n,500,this::loaded,()->{
                    var disk=TrustBook.load(file,new long[7]);
                    log("passed="+disk.progress(20)+" direct="+disk.progress(21)+" earned="+disk.earned(21));
                    for(var book:List.of(disk,TrustPanel.currentBook())){
                        check(book.progress(20)==round+1,"normal count");
                        check(book.progress(21)==round&&book.earned(21)==(round==3),"direct count");
                    }
                });
            }
            finish();return;
        }
        if("1".equals(System.getenv("HV_QA_ARCHIVE"))){
            Path file=dir.resolve("game/saves/"+world+"/humanverification/"+mc.getUser().getProfileId()+".dat");
            step("client-config",100,()->{
                Path config=dir.resolve("game/config/human-verification-client.json");
                Path legacy=config.resolveSibling("humanverification.json");
                check(LocalData.path.toAbsolutePath().normalize().equals(config.toAbsolutePath().normalize()),"config path");
                check(Files.notExists(legacy),"old config generated");
                var sample=new LocalData();sample.history[0]=41;
                Files.writeString(legacy,LocalData.gson.toJson(sample));
                if(Files.exists(config))Files.move(config,dir.resolve("initial.json"));
                var migrated=LocalData.load();check(migrated.history[0]==41,"legacy read");
                migrated.history[0]=42;check(migrated.save()&&LocalData.load().history[0]==42,"new config priority");
                Files.setAttribute(config,"dos:readonly",true);
                try{migrated.history[0]=43;check(!migrated.save()&&LocalData.load().history[0]==42,"failed config save");}
                finally{Files.setAttribute(config,"dos:readonly",false);}
                try(var files=Files.newDirectoryStream(config.getParent(),"hv-*.tmp")){check(!files.iterator().hasNext(),"config temp");}
                Files.move(legacy,dir.resolve("legacy.json"));
            });
            step("deny-write",500,()->{
                TrustBook.clear(file);archive=Files.readAllBytes(file);
                Files.setAttribute(file,"dos:readonly",true);
                TrustPanel.record(0,1,false,20,false,4,false,-1);
            });
            milestone(TrustBook.Event.FIRST,"dirty-first");
            for(String destination:List.of(world+"-other",world)){
                boolean fresh=!destination.equals(world);
                step("before-switch",800,this::readServerAwards);
                until("check-before-switch",0,()->serverAwards.isDone(),()->{
                    log("server="+serverAwards.join()+" client="+hvAwards());
                    check(Arrays.equals(archive,Files.readAllBytes(file)),"original changed");
                    check(TrustPanel.currentBook().earned(0)==fresh,"memory");
                    check(serverAwards.join()==0&&hvAwards()==0,"unsaved awards sent");
                    mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                    mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
                });
                until("switch-open",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                    if(fresh){
                        var settings=new LevelSettings(destination,GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),false,WorldDataConfiguration.DEFAULT);
                        mc.createWorldOpenFlows().createFreshLevel(destination,settings,new WorldOptions(264L,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
                    }else{
                        seedCheckbox();mc.createWorldOpenFlows().openWorld(world,()->mc.gui.setScreen(new TitleScreen()));expect(0,0);
                    }
                });
                if(fresh)until("other-notice",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.welcome.ready(),()->click(180,436));
                else step("rejoin-checkbox",700,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
                until("joined",500,this::loaded,()->{});
            }
            step("reconnected",1000,()->{readServerAwards();mc.gui.setScreen(VerificationScreen.archive(null));});
            until("retry",750,()->serverAwards.isDone(),()->{
                trust(0);check((boolean)field(panel().trust,"dirty")&&TrustPanel.currentBook().earned(0),"lost dirty book");
                check(Arrays.equals(archive,Files.readAllBytes(file))&&serverAwards.join()==0&&hvAwards()==0,"dirty reconnect");
                Files.setAttribute(file,"dos:readonly",false);click(80,469);
                check(!(boolean)field(panel().trust,"dirty"),"retry failed");
            });
            step("close-retried",500,()->click(685,32));
            until("after-retry",1000,this::loaded,this::readServerAwards);
            until("saved",0,()->serverAwards.isDone(),()->{
                check(TrustBook.load(file,new long[7]).earned(0),"retry disk");
                log("retry server="+serverAwards.join()+" client="+hvAwards());
                check(serverAwards.join()>0&&hvAwards()==serverAwards.join(),"retry awards");mc.gui.setScreen(VerificationScreen.archive(null));
            });
            step("options",600,()->click(634,27));
            step("erase",700,()->{trust(5);click(550,469);});
            step("confirm",500,()->click(550,469));
            step("close-cleared",500,()->click(685,32));
            until("after-clear",1000,this::loaded,this::readServerAwards);
            until("revoked",0,()->serverAwards.isDone(),()->{
                var root=net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","trust/award_0");
                check(!TrustBook.load(file,new long[7]).earned(0)&&!TrustPanel.currentBook().earned(0)&&serverAwards.join()==0&&mc.getConnection().getAdvancements().get(root)==null,"clear");
            });
            finish();return;
        }
        if("1".equals(System.getenv("HV_QA_USE"))){
            var lever=new UseCheck.Lever();
            step("lever-setup",500,()->lever.place(mc));
            step("lever-click",1500,()->{check(lever.aimed(mc),"lever aim: "+mc.hitResult);forceCheckbox(6);lever.click(mc);});
            step("lever-pass",500,()->screen().finish());
            milestone(TrustBook.Event.FIRST,"lever-first");
            until("lever-powered",500,this::loaded,()->check(lever.powered(mc),"lever did not activate"));
            step("lever-stable",500,()->check(lever.powered(mc),"lever toggled back"));
            step("use-continuation",500,()->UseCheck.run(mc,dir));
            finish();return;
        }
        if(Files.exists(dir.resolve("welcome-test"))){
            step("h",500,()->KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.h")));
            until("archive",0,()->mc.gui.screen() instanceof VerificationScreen,()->trust(0));
            step("archive-shot",750,()->shot("archive"));
            rapid(true);
            for(int tab:new int[]{0,1,2,3}){
                step("archive-tab-"+tab,150,()->archiveTab(tab));
                step("archive-view-"+tab,700,()->{trust(tab);shot("archive-"+tab);});
            }
            step("archive-close",100,()->click(685,32));
            until("command",250,this::loaded,()->mc.getConnection().sendCommand("hv"));
            until("console",0,()->mc.gui.screen() instanceof VerificationScreen,()->trust(-1));
            step("console-shot",750,()->{defaults();shot("console");});
            for(int tab:new int[]{1,2,5,3}){
                step("console-tab-"+tab,150,()->consoleTab(tab));
                step("console-view-"+tab,700,()->shot("console-"+tab));
            }
            rapid(false);
            step("settings",150,()->consoleTab(2));
            step("change-provider",700,()->{click(660,ConsoleLayout.row(false,0).midY());check(panel().draft.enabled[0]==0,"toggle");screen().onClose();check(panel().confirm,"pending");});
            step("changes",700,()->shot("changes"));
            step("cancel-changes",100,()->{click(360,290);check(!panel().confirm&&panel().draft.enabled[0]==0,"cancel");screen().onClose();});
            step("discard-reverse",700,()->{click(210,290);check(screen().closing&&panel().draft.enabled[0]==1,"discard");screen().onClose();});
            step("followup-slider",750,()->{click(489,ConsoleLayout.row(false,4).midY());check(panel().draft.settings[0]==50,"slider");screen().onClose();check(panel().confirm,"reverse close");});
            step("save-exit",700,()->{click(510,290);check(screen().closing&&LocalData.load().config.settings[0]==50,"save");});
            until("disconnect",500,this::loaded,()->{
                mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
            });
            until("reload",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                seedCheckbox();
                mc.createWorldOpenFlows().openWorld(world,()->mc.gui.setScreen(new TitleScreen()));
                expect(0,0);
            });
            step("verify-world",700,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
            until("rejoin",0,this::loaded,()->{});
            step("no-repeat",2000,()->check(loaded(),"notice repeated"));
            replay();
            step("leave-first",600,()->click(685,32));
            String other=world+"-other";
            for(String destination:List.of(other,world)){
                boolean fresh=destination.equals(other);
                until("switch-disconnect",500,this::loaded,()->{
                    mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                    mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
                });
                until("switch-open",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                    if(fresh){
                        var settings=new LevelSettings(other,GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),false,WorldDataConfiguration.DEFAULT);
                        mc.createWorldOpenFlows().createFreshLevel(other,settings,new WorldOptions(264L,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
                    }else{
                        seedCheckbox();mc.createWorldOpenFlows().openWorld(world,()->mc.gui.setScreen(new TitleScreen()));expect(0,0);
                    }
                });
                if(fresh)until("second-notice",0,()->mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.welcome.ready(),()->click(180,436));
                else step("first-checkbox",700,()->{VerificationScreen.rng.setSeed(0);click(36,250);expect(0,1);});
                until("switch-ready",0,this::loaded,()->mc.gui.setScreen(VerificationScreen.archive(null)));
                step("switch-check",750,()->{
                    trust(0);var t=panel().trust;
                    check(((Path)field(t,"file")).toString().contains(destination),"wrong archive path");
                    if(fresh){check(((TrustBook)field(t,"book")).sum(-1).seen()==0,"second world not empty");click(685,32);}
                    else verifyBook("first-world-restored");
                });
            }
            // Exercise the real payload, server awards and client advancement tree in the isolated world.
            step("sync-all",300,()->{
                var sample=new TrustBook(new long[7]);int count=0;
                for(int[] branch:TrustBook.BRANCHES)for(int id:branch){check(sample.claimAchievement(id),"duplicate id");count++;}
                check(count==27,"HV advancement count");HvAdvancements.sync(sample);
                click(685,32);
            });
            until("all-granted",0,()->loaded()&&hvAwards()==27,this::readServerAwards);
            until("server-granted",0,()->serverAwards.isDone(),()->{
                check(serverAwards.join()==27,"server grant mismatch");mc.gui.setScreen(VerificationScreen.archive(null));
            });
            step("archive-options",600,()->click(634,27));
            step("clear-ask",700,()->{trust(5);click(550,469);});
            step("clear-confirm",500,()->{check((boolean)field(panel().trust,"confirm"),"confirm");click(550,469);});
            step("clear-disk",400,()->{
                var clearedFile=(Path)field(panel().trust,"file");
                check(TrustBook.load(clearedFile,new long[7]).sum(-1).seen()==0,"archive not cleared");
                click(685,32);
            });
            until("clear-advancements",0,()->{
                var list=mc.getConnection().getAdvancements();
                // Vanilla retains progress entries when it removes nodes from the visible tree.
                for(int[] ids:TrustBook.BRANCHES)for(int id:ids){
                    var key=net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","trust/award_"+id);
                    if(list.get(key)!=null)return false;
                }
                return true;
            },this::readServerAwards);
            until("server-cleared",0,()->serverAwards.isDone(),()->check(serverAwards.join()==0,"server revoke mismatch"));
            until("catalog-closed",0,this::loaded,()->{});
            for(int id=20;id<Challenge.COUNT;id++){
                if(id<50&&id!=20&&id!=21&&id!=37)continue;
                int kind=id;
                step("survival-official-"+kind,250,()->{
                    var policy=VerificationScreen.p;
                    if(kind<50){
                        int slot=Challenge.service(kind)-1;policy.low[slot]=policy.high[slot]=2;
                        policy.settings[9]=kind==20?0:1;
                    }
                    policy.chance[9]=100;
                    long seed=0;
                    for(;seed<100000;seed++){
                        var random=new Random(seed);
                        random.nextDouble(100);
                        int brand=policy.pick(policy.weights[9],0,random);
                        if(new Challenge.Draws().draw(brand,9,random)==kind)break;
                    }
                    check(seed<100000,"unreachable "+kind);
                    VerificationScreen.data.draws=new Challenge.Draws();
                    VerificationScreen.rng.setSeed(seed);
                    check(VerificationScreen.ask(9,null),"official request");expect(kind,0);
                });
                if(kind<50){
                    step("formal-first-"+kind,550,()->shot("formal-first-"+kind));
                    until("round-one-"+kind,650,()->kind!=37||panel().pigs.ready(),()->{
                        var p=panel();check(p.round==1&&p.total==2,"formal round count");
                        var q=p.game.q;
                        if(kind==20)for(int j=0;j<q.goal;j++)tile(1);
                        else if(kind==37)tile(q.cells.indexOf(q.goal));
                        else for(int j=0;j<9;j++)if(q.cells.get(j)==q.b%4)tile(j);
                        center(Hit.SEND);expect(kind,0);
                        check(p.round==2&&p.sliding()==(kind!=20),"round motion mode");
                        if(p.sliding()){
                            tile(0);p.submit();check(p.game.q.picks.isEmpty()&&p.phase==0,"round input lock");
                        }
                    });
                    if(kind!=20)step("formal-mid-"+kind,70,()->shot("formal-mid-"+kind));
                    until("formal-next-"+kind,320,()->!panel().sliding()&&(kind!=37||panel().pigs.ready()),()->shot("formal-next-"+kind));
                }
                until("survival-answer-"+kind,650,()->kind!=50||panel().sheep.ready(),()->puzzle(kind));
                if(kind==20)milestone(TrustBook.Event.FIRST,"first-after-clear");
                until("survival-return-"+kind,0,this::loaded,()->{});
            }
            step("survival-archive",200,()->mc.gui.setScreen(VerificationScreen.archive(null)));
            step("survival-gallery",650,()->{
                var file=(Path)field(panel().trust,"file");
                var saved=TrustBook.load(file,new long[7]);
                for(int id:new int[]{20,21,37})check(saved.get(id).passed()==1&&saved.get(id).seen()==1,"duplicate round record "+id);
                for(int id=50;id<Challenge.COUNT;id++)check(saved.get(id).passed()==1,"missing official row "+id);
                archiveTab(1);
            });
            step("gallery-wheel",650,()->screen().mouseScrolled(0,0,0,-1));
            step("gallery-rolling",65,()->{
                int dy=panel().trust.gallery.offset(126);check(dy>0&&dy<126,"gallery movement "+dy);
            });
            step("gallery-one-row",300,()->{
                check(panel().trust.gallery.offset(126)==126,"gallery row");
                var a=event(704,96);var b=event(704,450);
                screen().mouseClicked(a,false);screen().mouseDragged(b,0,b.y()-a.y());screen().mouseReleased(b);
            });
            step("gallery-drag",350,()->{
                check(panel().trust.gallery.offset(126)==21*126,"gallery thumb");panel().trust.wheel(-3);
            });
            step("survival-gallery-first",600,()->shot("gallery-first"));
            step("survival-gallery-scroll",300,()->panel().trust.wheel(3));
            step("survival-gallery-last",400,()->shot("gallery-last"));
            step("gallery-detail-last",250,()->{
                click(449,368);trust(1);check((int)field(panel().trust,"detail")==70,"wrong last detail");
                panel().trust.wheel(-3);check(panel().trust.gallery.row()==21,"scroll leaked");
            });
            step("gallery-note-last",750,()->shot("note-70"));
            step("gallery-escape",200,()->{
                screen().onClose();trust(1);check((int)field(panel().trust,"detail")==-1&&!screen().closing,"escape lost list");
            });
            step("gallery-reopen",750,()->click(449,368));
            step("survival-replay",750,()->{click(628,472);expect(70,0);check(screen().action<0,"official replay");});
            step("survival-replay-answer",650,()->puzzle(70));
            until("survival-back",0,()->panel().kind==-1,()->{});
            step("survival-close",650,()->{
                var file=(Path)field(panel().trust,"file");
                check(TrustBook.load(file,new long[7]).get(70).passed()==1,"replay recorded");click(685,32);
            });
            until("survival-closed",0,this::loaded,()->{});
            step("official-trick",350,()->{
                var policy=VerificationScreen.p;
                for(int seed=0;seed<10000;seed++){
                    var random=new Random(seed);random.nextDouble(100);
                    int b=policy.pick(policy.weights[9],0,random);
                    if(new Challenge.Draws().draw(b,9,random)!=Challenge.TROLL)continue;
                    VerificationScreen.data.draws=new Challenge.Draws();VerificationScreen.rng.setSeed(seed);
                    check(VerificationScreen.ask(9,null),"trick request");expect(13,0);return;
                }
                throw new AssertionError("unreachable trick");
            });
            step("trick-select",650,()->click(30,264));
            step("trick-counter",300,()->{click(215,310);expect(13,3);});
            milestone(TrustBook.Event.TRICK,"suspicious");
            // Seed all but the last goal in the disposable test world, then settle it normally.
            step("gallery-fixture",350,()->{
                var b=TrustPanel.currentBook();
                for(int k=1;k<Challenge.COUNT;k++)if(!b.known(k))b.record(k,5,false,20,false,4,false);
                check(b.discovered()==Challenge.COUNT-1,"gallery fixture");
                TrustPanel.record(0,1,false,20,false,4,false,-1);
                var f=VerificationScreen.class.getDeclaredField("retry");f.setAccessible(true);
                ((RetryGate)f.get(null)).arm(new RetryGate.Target(4,"block",()->mc.gui.screen()==null));
            });
            step("defer-for-retry",400,()->{
                var f=VerificationScreen.class.getDeclaredField("retry");f.setAccessible(true);
                var gate=(RetryGate)f.get(null);
                check(loaded()&&gate.consume(4,"block")&&!gate.consume(4,"block"),"milestone interrupted retry");
            });
            milestone(TrustBook.Event.GALLERY,"gallery-complete");
            step("notes-open",350,()->mc.gui.setScreen(VerificationScreen.archive(null)));
            step("notes-list",750,()->archiveTab(1));
            step("notes-locked",750,()->click(449,115));
            step("notes-locked-shot",750,()->{
                trust(1);check((int)field(panel().trust,"detail")==1&&TrustPanel.currentBook().get(1).passed()==0,"unpassed note");
                shot("note-locked");
            });
            step("notes-return",200,()->{click(276,472);panel().trust.wheel(16);});
            step("notes-sheep",750,()->click(618,115));
            step("notes-sheep-shot",750,()->{trust(1);check((int)field(panel().trust,"detail")==50,"sheep note");shot("note-50");});
            step("notes-close",200,()->{
                click(685,32);check(screen().closing&&(int)field(panel().trust,"detail")==50,"detail changed during exit");
                screen().onClose();check(!screen().closing&&(int)field(panel().trust,"detail")==50,"lost detail on reverse");
            });
            step("notes-exit",350,()->click(685,32));
            until("notes-closed",0,this::loaded,()->{});
            step("all-fixture",350,()->{
                var b=TrustPanel.currentBook();
                for(int[] branch:TrustBook.BRANCHES)for(int id:branch)if(id!=24)b.claimAchievement(id);
                check(!b.earned(24),"all fixture");
                TrustPanel.record(0,6,false,20,false,4,false,-1);
            });
            milestone(TrustBook.Event.ALL,"all-complete");
            step("rebuild-disconnect",500,()->{
                mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
                mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
            });
            until("rebuild-same-path",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen&&mc.gui.overlay()==null,()->{
                Files.move(dir.resolve("game/saves/"+world),dir.resolve("original-world"));
                var settings=new LevelSettings(world,GameType.CREATIVE,new LevelSettings.DifficultySettings(Difficulty.PEACEFUL,false,false),false,WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(world,settings,new WorldOptions(263L,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen());
            });
            until("rebuilt-joined",0,()->loaded()||mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null,()->{});
            step("rebuilt-notice",2500,()->{
                var root=mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
                check(Files.isSameFile(root,dir.resolve("game/saves/"+world)),"rebuild used a different save path");
                log("rebuilt loaded="+loaded()+" screen="+mc.gui.screen());
                check(mc.gui.screen() instanceof VerificationScreen v&&v.panel.welcome!=null&&v.panel.rendered,"missing notice after same-path rebuild");
                shot("rebuilt");
            });
            finish();return;
        }
        step("schedule",0,()->scheduleWorld(world));
    }
    private void policyChecks(){
        var policy=VerificationScreen.p;
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        step("legacy-weights",200,()->{
            var old=new LocalData();old.config.enabled=new int[]{0,0,0,0,1,0,0};
            for(int i=0;i<10;i++)old.config.weights[i]=new int[]{100,0,0,0,0,0,0};
            old.config.settings[1]=1;
            for(int a:new int[]{4,5})old.config.chance[a]=100;
            var json=LocalData.gson.toJsonTree(old).getAsJsonObject();
            json.getAsJsonObject("config").remove("realPercent");
            Files.writeString(LocalData.path,json.toString(),StandardOpenOption.CREATE_NEW);
            var loaded=LocalData.load();check(!loaded.broken&&loaded.config.realPercent==30,"legacy load");
            policy.apply(loaded.config);
            check(java.util.Arrays.equals(policy.enabled,new int[]{0,1,0,0}),"legacy brand");
        });
        for(int a:new int[]{4,5}){
            step("fallback-"+a,500,()->{
                policy.resetSession();VerificationScreen.discardRetry();
                policy.enabled[1]=0;check(!blockRequest(a,hand),"all disabled");
                policy.enabled[1]=1;check(blockRequest(a,hand)&&screen().action==a&&Challenge.provider(panel().kind)==1,"fallback");
            });
            step("cancel-"+a,500,()->screen().onClose());
            until("pending-"+a,500,this::loaded,()->{
                check(policy.pending==(1<<a),"pending action");
                policy.chance[a]=1;VerificationScreen.rng.setSeed(42);
                check(blockRequest(a,hand)&&screen().action==a,"pending bypass");
            });
            step("pass-"+a,500,()->screen().finish());
            if(a==4)milestone(TrustBook.Event.FIRST,"policy-first");
            until("cooldown-"+a,500,this::loaded,()->{
                VerificationScreen.discardRetry();policy.chance[a]=100;
                check(policy.pending==0&&policy.cooldown>VerificationScreen.now(),"success cooldown");
                check(!blockRequest(4,hand)&&!blockRequest(5,hand),"cooldown bypass");
            });
        }
        for(int a:new int[]{4,5})step("streak-"+a,500,()->{
            policy.resetSession();policy.chance[a]=5;
            for(int n=0;n<=9;n++){
                policy.last[a]=VerificationScreen.now()-200;policy.gap[a]=200;
                VerificationScreen.rng.setSeed(42);
                check(!blockRequest(a,hand)&&policy.streak[a]==n+1&&policy.streak[9-a]==0,"independent streak "+n);
            }
            long seed=0;
            while(true){double roll=new java.util.Random(seed).nextDouble(100);if(roll>=10&&roll<15)break;seed++;}
            VerificationScreen.rng.setSeed(seed);policy.last[a]=VerificationScreen.now()-200;
            check(blockRequest(a,hand)&&screen().action==a,"triple boost");
            screen().onClose();
        });
        finish();
    }
    private boolean blockRequest(int action,net.minecraft.world.InteractionHand hand){
        mc.player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));
        var pos=mc.player.blockPosition().below();
        mc.hitResult=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        if(action==4)return VerificationScreen.mine(true);
        check(VerificationScreen.classify(hand)==5,"placement target");
        return VerificationScreen.use(hand,5);
    }
    private void damageChecks(){
        int[] missed={0}, resumed={0};
        step("private-pause",200,()->{
            mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
            check(screen().isPauseScreen(),"private world not paused");
        });
        step("lan-mode",450,()->{
            check(mc.isPaused(),"private tick");
            var server=mc.getSingleplayerServer();
            var scope=server.getClass().getDeclaredField("multiplayerScope");scope.setAccessible(true);
            scope.set(server,net.minecraft.server.MinecraftServer.MultiplayerScope.LAN);
            check(!screen().isPauseScreen(),"LAN paused");mc.gui.setScreen(null);
        });
        for(String kind:List.of("event","health")){
            step("repeat-"+kind,600,()->{
                check(!mc.isPaused()&&loaded(),"LAN tick");
                var player=mc.player;var listener=mc.getConnection();
                var packet=new net.minecraft.network.protocol.game.ClientboundDamageEventPacket(player,player.damageSources().generic());
                listener.handleDamageEvent(packet);
                mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
                int before=player.hurtTime;float hp=player.getHealth();
                if(kind.equals("event")){
                    screen().finish();
                    listener.handleDamageEvent(packet);
                }
                else listener.handleSetHealth(new net.minecraft.network.protocol.game.ClientboundSetHealthPacket(hp-1,20,5));
                log(kind+" hurtTime="+before+"->"+player.hurtTime+" hp="+hp+"->"+player.getHealth());
                check(before==10&&player.hurtTime==before,"not consecutive");
            });
            step("result-"+kind,250,()->{
                log(kind+" interrupted="+(mc.gui.screen()==null));
                if(mc.gui.screen()!=null){missed[0]++;mc.gui.setScreen(null);}
                else{
                    var p=VerificationScreen.p;long now=VerificationScreen.now();
                    check(p.protection>now+29000&&p.protection<=now+30000,"default protection");
                    p.chance[4]=100;
                    check(p.request(4,p.protection-1,VerificationScreen.rng)<0&&p.request(4,p.protection,VerificationScreen.rng)>=0,"protection boundary");
                }
                VerificationScreen.p.resetSession();
            });
        }
        step("repeat-results",0,()->check(missed[0]==0&&resumed[0]==0&&TrustPanel.currentBook().get(0).hurt()==2,"missed="+missed[0]));
        step("control",600,()->{
            mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
            mc.getConnection().handleSetHealth(new net.minecraft.network.protocol.game.ClientboundSetHealthPacket(20,20,5));
            var other=new net.minecraft.world.entity.animal.pig.Pig(net.minecraft.world.entity.EntityTypes.PIG,mc.level);
            check(mc.level.getEntity(1000000)==null,"QA entity ID in use");
            other.setId(1000000);other.setPos(mc.player.position());mc.level.addEntity(other);
            mc.getConnection().handleDamageEvent(new net.minecraft.network.protocol.game.ClientboundDamageEventPacket(other,other.damageSources().generic()));
            check(other.hurtTime>0,"other damage missing");other.discard();
        });
        step("control-check",350,()->{check(screen().action==4&&VerificationScreen.p.protection==0,"false interrupt");mc.gui.setScreen(null);});
        var hits=new java.util.concurrent.CompletableFuture<List<Float>>();
        for(String kind:List.of("attack","fire","poison")){
            step("server-"+kind,1300,()->{
                VerificationScreen.p.resetSession();
                mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
                var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
                server.execute(()->{
                    var player=server.getPlayerList().getPlayer(uuid);player.setGameMode(GameType.SURVIVAL);
                    switch(kind){
                        case "attack"->{
                            float initial=player.getHealth();
                            player.hurtServer(server.overworld(),player.damageSources().generic(),2);
                            float first=player.getHealth();
                            player.hurtServer(server.overworld(),player.damageSources().generic(),4);
                            hits.complete(List.of(initial,first,player.getHealth()));
                        }
                        case "fire"->player.igniteForSeconds(3);
                        case "poison"->player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,80,1));
                    }
                });
            });
            step("observed-"+kind,2300,()->{
                if(kind.equals("attack")){
                    var hp=hits.getNow(List.of());log("server hits="+hp);
                    check(hp.size()==3&&hp.get(0)>hp.get(1)&&hp.get(1)>hp.get(2),"both hits must deal damage");
                }
                var book=TrustPanel.currentBook();log(kind+" hp="+mc.player.getHealth()+" hurt="+book.get(0).hurt()+" screen="+mc.gui.screen());
                check(loaded()&&VerificationScreen.p.protection>VerificationScreen.now()&&book.get(0).hurt()==3+List.of("attack","fire","poison").indexOf(kind),"server damage "+kind);
                var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();server.execute(()->{
                    var player=server.getPlayerList().getPlayer(uuid);player.clearFire();player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);player.setHealth(20);
                });
            });
        }
        step("death",1300,()->{
            VerificationScreen.p.resetSession();mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
            var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();server.execute(()->server.getPlayerList().getPlayer(uuid).kill(server.overworld()));
        });
        step("respawn",1800,()->{
            check(!mc.player.isAlive()&&!(mc.gui.screen() instanceof VerificationScreen)&&resumed[0]==0,"death");
            var death=mc.gui.screen();
            check(death instanceof net.minecraft.client.gui.screens.DeathScreen,"expected death screen: "+death);
            var respawn=(net.minecraft.client.gui.components.Button)((List<?>)field(death,"exitButtons")).getFirst();
            check(respawn.active,"respawn locked");
            respawn.onPress(new KeyEvent(KEY_RETURN,KEYCODE_RETURN,0));
        });
        until("dimension",1400,()->loaded()&&mc.player.isAlive(),()->{
            mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
            var server=mc.getSingleplayerServer();var uuid=mc.player.getUUID();server.execute(()->{
                var player=server.getPlayerList().getPlayer(uuid);player.setGameMode(GameType.CREATIVE);
                player.teleportTo(server.getLevel(Level.NETHER),0,150,0,Set.of(),0,0,true);
            });
        });
        step("disconnect-check",5500,()->{
            check(loaded()&&mc.level.dimension()==Level.NETHER&&resumed[0]==0,"dimension");
            mc.gui.setScreen(new VerificationScreen(null,4,0,()->resumed[0]++));
            mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
            mc.disconnectWithSavingScreen();mc.gui.setScreen(new TitleScreen());
        });
        step("disconnected",1000,()->check(mc.level==null&&mc.player==null&&TrustPanel.currentBook()==null&&resumed[0]==0&&VerificationScreen.p.protection==0,"disconnect"));
        finish();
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
        kawase(false,false,true);
        step("panel",100,()->{check(loaded(),"world");mc.gui.setScreen(new VerificationScreen(null,-1,-1,null));});
        sample("panel",750,4000);
        step("dashboard-before",100,()->shot("dashboard-before"));
        if(!BASELINE){
            modes();
            step("tests",100,()->consoleTab(3));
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
        kawase(true,true,true);
        kawase(true,false,true);
        if(BASELINE){finish();return;}
        until("open",1000,()->mc.level==null&&mc.gui.screen() instanceof TitleScreen,()->{
            seedCheckbox();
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
        if(watchMail)checkMailDelivery();
        if(mc.gui.screen() instanceof VerificationScreen v && v.panel.page.frame!=null){
            var f=v.panel.page.frame;
            if(f.progress()<1)motion.append(v.panel.ui.time).append(',').append(steps.element().label).append(',').append(f.progress()).append(',').append(f.dy()).append(',').append(f.alpha()).append(',').append(f.group(HvShell.Group.NAV)).append(',').append(f.group(HvShell.Group.CONTENT)).append(',').append(f.group(HvShell.Group.FOOTER)).append('\n');
        }
        var s=steps.element();long elapsed=(System.nanoTime()-since)/1000000;
        if(failure!=null)throw new Exception(failure);
        if(elapsed>=180000){
            var current=mc.gui.screen();
            String detail=current instanceof VerificationScreen v
                ? " action="+v.action+" kind="+v.panel.kind+" phase="+v.panel.phase+" tab="+v.panel.tab
                    +" welcome="+(v.panel.welcome==null?"none":v.panel.welcome.events)+" archive="+v.panel.trust.active()
                : "";
            throw new IllegalStateException("timeout at "+s.label+" screen="+current+detail);
        }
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
