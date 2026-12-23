package com.niuqu.humanverification;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.*;
import net.minecraft.core.BlockPos;
import java.util.Random;

public final class VerificationScreen extends Screen {
 static final LocalData data=LocalData.load();
 static final Policy p=data.config;
 final long opened=now();boolean missed,ended;
 void answer(boolean ok){if(action>=4&&!ok)missed=true;}
 void end(int reason){if(action<4||ended)return;ended=true;
    TrustPanel.record(panel.kind,reason,missed,now()-opened,panel.mail.appealed(),action,panel.variant.directCounter(),night);}
 static final Random rng=new Random();
 static int bypass=-1;
 static BlockPos lastBlock;
 static Object miningWorld,miningState;
 public static void resetMining(){lastBlock=null;miningWorld=miningState=null;}
 public static Screen suspended;
 private static final RetryGate retry=new RetryGate();
 private RetryGate.Target original;
 public static void checkRetry(){retry.validate();}
 public static boolean waitingFor(int action){return retry.waitingFor(action);}
 public static void discardRetry(){retry.clear();}
 private static RetryGate.Target blockTarget(int action,InteractionHand hand){
    var m=Minecraft.getInstance();var level=m.level;var player=m.player;
    var hit=(BlockHitResult)m.hitResult;var pos=hit.getBlockPos().immutable();
    var state=level.getBlockState(pos);var entity=level.getBlockEntity(pos);
    var stack=player.getItemInHand(hand).copy();
    return new RetryGate.Target(action,hand,()->m.level==level&&m.player==player&&player.isAlive()
        &&m.gui.screen()==null&&m.hitResult instanceof BlockHitResult current
        &&current.getType()==HitResult.Type.BLOCK&&pos.equals(current.getBlockPos())
        &&(action==4||hit.getDirection()==current.getDirection())
        &&level.getBlockState(pos)==state&&level.getBlockEntity(pos)==entity
        &&ItemStack.matches(stack,player.getItemInHand(hand)));
 }
 private record Click(Slot slot,int index,int button,ContainerInput input){}
 public static boolean craft(Slot slot,int index,int button,ContainerInput input){
    if(!(slot instanceof ResultSlot)||!slot.hasItem()){retry.clear();return false;}
    var click=new Click(slot,index,button,input);
    if(retry.consume(7,click))return false;
    var m=Minecraft.getInstance();var level=m.level;var player=m.player;
    var screen=m.gui.screen();var menu=player.containerMenu;
    var result=slot.getItem().copy();var carried=menu.getCarried().copy();
    var inputs=menu instanceof AbstractCraftingMenu crafting?crafting.getInputGridSlots():java.util.List.<Slot>of();
    var ingredients=inputs.stream().map(s->s.getItem().copy()).toList();
    return ask(7,null,new RetryGate.Target(7,click,()->m.level==level&&m.player==player&&player.isAlive()
        &&m.gui.screen()==screen&&player.containerMenu==menu&&ItemStack.matches(result,slot.getItem())
        &&ItemStack.matches(carried,menu.getCarried())&&sameIngredients(inputs,ingredients)));
 }
 private static boolean sameIngredients(java.util.List<Slot> inputs,java.util.List<ItemStack> expected){
    if(inputs.size()!=expected.size())return false;
    for(int i=0;i<inputs.size();i++)if(!ItemStack.matches(inputs.get(i).getItem(),expected.get(i)))return false;
    return true;
 }
 static long now(){return System.nanoTime()/1000000L;}
 boolean suspendToSave(){
    var mc=Minecraft.getInstance();
    var server=mc.getSingleplayerServer();
    if(action<4||server==null||server.isPublished()||world==null||world!=mc.level||owner==null||owner!=mc.player)return false;
    try{
        var file=server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
            .resolve("humanverification").resolve(mc.getUser().getProfileId()+".suspension");
        java.nio.file.Files.createDirectories(file.getParent());
        java.nio.file.Files.writeString(file,Integer.toString(action),java.nio.file.StandardOpenOption.CREATE_NEW);
    }catch(java.io.IOException e){
        System.getLogger("humanverification").log(System.Logger.Level.WARNING,"Cannot save suspension marker",e);
        return false;
    }
    ended=true; // Settle the delivered letter only.
    mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
    mc.disconnectWithSavingScreen();
    mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
    return true;
 }
 public static boolean ask(int a,Runnable resume){
    return ask(a,resume,null);
 }
 private static boolean ask(int a,Runnable resume,RetryGate.Target target){
    retry.clear();
    if(bypass==a){bypass=-1;return false;}
    Minecraft m=Minecraft.getInstance();
    Screen parent=m.gui.screen();
    if(parent instanceof VerificationScreen)return true;
    int service=p.request(a,now(),rng);
    if(service<0)return false;
    if(a==7)suspended=parent;
    try{
        var screen=new VerificationScreen(parent,a,data.draws.draw(service,a,rng),resume);
        screen.original=target;
        m.gui.setScreen(screen);
    }finally{suspended=null;}
    return true;
 }
 public static boolean mine(boolean fresh){
    var mc=Minecraft.getInstance();
    if(!(mc.hitResult instanceof BlockHitResult b)||b.getType()!=HitResult.Type.BLOCK)return false;
    var state=mc.level.getBlockState(b.getBlockPos());
    if(!fresh && miningWorld==mc.level&&state==miningState&&b.getBlockPos().equals(lastBlock))return false;
    miningWorld=mc.level;miningState=state;
    lastBlock=b.getBlockPos();
    if(fresh&&retry.consume(4,InteractionHand.MAIN_HAND))return false;
    return ask(4,null,blockTarget(4,InteractionHand.MAIN_HAND));
 }
 public static int classify(InteractionHand hand){
    var m=Minecraft.getInstance();var player=m.player;
    if(player==null||m.level==null||player.isUsingItem()||m.gameMode==null)return -1;
    if(m.hitResult instanceof EntityHitResult)return 8;
    if(!(m.hitResult instanceof BlockHitResult b)||b.getType()!=HitResult.Type.BLOCK)return -1;
    var pos=b.getBlockPos();var state=m.level.getBlockState(pos);var block=state.getBlock();
    boolean usable=state.getMenuProvider(m.level,pos)!=null||block instanceof BedBlock||block instanceof DoorBlock||block instanceof LeverBlock||block instanceof ButtonBlock||block instanceof TrapDoorBlock||block instanceof FenceGateBlock;
    if(!usable||player.isSecondaryUseActive()&&(!player.getMainHandItem().isEmpty()||!player.getOffhandItem().isEmpty()))return player.getItemInHand(hand).getItem() instanceof BlockItem?5:-1;
    return block instanceof BedBlock?9:6;
 }
 public static boolean use(InteractionHand hand,int a){
    if(a==5)return !retry.consume(5,hand)&&ask(a,null,blockTarget(a,hand));
    return ask(a,new PendingUse(hand));
 }
 boolean restoring;
 void restore(){restoring=true;minecraft.gui.setScreen(parent);}
 final Screen parent; final int action; final Runnable resume;
 final Object world,owner;int damage;
 private boolean hurtDuringCheck;
 public static void noteDamage(net.minecraft.world.entity.Entity player){
    if(Minecraft.getInstance().gui.screen() instanceof VerificationScreen screen
        &&screen.owner==player&&!screen.isPauseScreen())screen.hurtDuringCheck=true;
 }
 final long night;
 final Panel panel=new Panel(this);
 VerificationScreen(Screen from,int a,int kind,Runnable run){
    super(Component.translatable("screen.humanverification.title"));parent=from;action=a;resume=run;
    world=minecraft.level;owner=minecraft.player;damage=owner==null?0:minecraft.player.hurtTime;
    var level=minecraft.level;
    night=a==9&&level!=null&&level.dimension()==net.minecraft.world.level.Level.OVERWORLD
        ?TrustBook.bedNight(level.getOverworldClockTime(),level.isDarkOutside()):-1;
    panel.start(kind);panel.shell.open(now());
 }
 static VerificationScreen archive(Screen parent){
    var screen=new VerificationScreen(parent,-1,-1,null);
    screen.panel.trust.open();
    return screen;
 }
 @Override public boolean isPauseScreen(){return minecraft.getSingleplayerServer()!=null&&!minecraft.getSingleplayerServer().isPublished();}
 @Override public void tick(){
    if(world!=minecraft.level||owner!=minecraft.player||owner!=null&&!minecraft.player.isAlive()){minecraft.gui.setScreen(null);return;}
    if(action==7&&parent instanceof AbstractContainerScreen<?> c&&c.getMenu()!=minecraft.player.containerMenu){minecraft.gui.setScreen(null);return;}
    if(owner!=null&&!isPauseScreen()&&(hurtDuringCheck||minecraft.player.hurtTime>damage)){end(6);if(action>=0)p.protection=now()+p.settings[2]*1000L;restore();return;}
    if(owner!=null)damage=minecraft.player.hurtTime;
    if(closing){
        if(panel.shell.frame(now(),panel.mode()).closed()){
            if(passed)complete();else{end(5);if(action>=4&&!deliveredMail)p.pending|=1<<action;restore();}
        }
    }else panel.update();
 }
 boolean closing,passed,deliveredMail;
 void finish(){closing=passed=true;panel.shell.close(now());}
 private void complete(){
    if(minecraft.gui.screen()!=this)return;
    end(1);if(action>=4)p.success(now());
    restore();
    if(original!=null)retry.arm(original);
    if(resume!=null&&minecraft.level==world&&minecraft.player==owner){
        bypass=action;try{resume.run();}finally{bypass=-1;}
    }
 }
 @Override public void onClose(){requestClose(false);}
 void requestClose(boolean exitDetail){
    if(panel.welcome!=null&&!panel.welcome.ready())return;
    if(panel.welcome!=null)panel.welcome.dismiss();
    if(ended||passed||action>=0&&panel.phase==3)return;
    if(closing){closing=false;panel.shell.open(now());return;}
    if(panel.editingNumber())panel.finishNumber(true);
    if(!exitDetail&&panel.back())return;
    closing=true;panel.shell.close(now());
 }
 @Override public void removed(){
    resetMining();end(0);panel.close();
    if(!restoring&&action==7&&parent instanceof AbstractContainerScreen<?> c&&owner!=null&&owner==minecraft.player&&c.getMenu()==minecraft.player.containerMenu)c.removed();
 }

 @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics,int x,int y,float partial){
    // The vanilla menu texture otherwise survives the entire reverse animation.
    if(minecraft.level==null)extractPanorama(graphics,partial);
 }
 public PanelLayer layer(){return panel.layer;}
 public void draw(){var mouse=minecraft.mouseHandler;var window=minecraft.getWindow();
    panel.draw(width,height,mouse.getScaledXPos(window),mouse.getScaledYPos(window),mouse.isLeftPressed());}
 @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){if(!closing&&e.button()==InputConstants.MOUSE_BUTTON_LEFT)panel.click(e.x(),e.y());return true;}
 @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(!closing&&e.button()==InputConstants.MOUSE_BUTTON_LEFT)panel.drag(e.x(),e.y(),false);return true;}
 @Override public boolean mouseReleased(MouseButtonEvent e){if(!closing&&e.button()==InputConstants.MOUSE_BUTTON_LEFT)panel.drag(e.x(),e.y(),true);return true;}
 @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(!closing&&dy!=0)panel.turn(dy>0?-1:1);return true;}
 @Override public boolean charTyped(CharacterEvent e){
    if(!panel.editingNumber())return super.charTyped(e);
    panel.typeDigit(e.codepoint());return true;
 }
 @Override public boolean keyPressed(KeyEvent e){
    if(closing&&e.key()!=InputConstants.KEY_ESCAPE)return true;
    if(panel.welcome!=null){
        if(!panel.welcome.ready())return true;
        if(HumanVerificationClient.archive.matches(e)){panel.welcome.dismiss();minecraft.gui.setScreen(archive(parent));}
        else if(e.shortcutKey()==InputConstants.KEYCODE_RETURN)onClose();
        else return super.keyPressed(e);
        return true;
    }
    int step=e.hasShiftDown()?10:1;
    int delta=switch(e.shortcutKey()){
        case InputConstants.KEYCODE_LEFT->-step;
        case InputConstants.KEYCODE_RIGHT->step;
        case InputConstants.KEYCODE_HOME->-100;
        case InputConstants.KEYCODE_END->100;
        default->0;
    };
    if(delta!=0&&panel.adjustSlider(delta))return true;
    if(panel.editingNumber()){
        if(e.key()==InputConstants.KEY_ESCAPE)panel.finishNumber(false);
        else switch(e.shortcutKey()){
            case InputConstants.KEYCODE_RETURN,InputConstants.KEYCODE_NUMPADENTER->panel.finishNumber(true);
            case InputConstants.KEYCODE_BACKSPACE->panel.eraseNumber(false);
            case InputConstants.KEYCODE_DELETE->panel.eraseNumber(true);
        }
        return true;
    }
    switch(e.shortcutKey()){
    case InputConstants.KEYCODE_LEFT->panel.turn(-1);
    case InputConstants.KEYCODE_RIGHT->panel.turn(1);
    case InputConstants.KEYCODE_RETURN->panel.submit();
    default->{return super.keyPressed(e);}
 }return true;}
}
