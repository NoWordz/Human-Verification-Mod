package com.niuqu.humanverification;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import static net.minecraft.world.InteractionHand.*;
import static net.minecraft.world.InteractionResult.*;

// Exercise the transformed startUseItem and verification completion in a disposable client.
final class UseCheck extends MultiPlayerGameMode {
    static final class Lever {
        net.minecraft.core.BlockPos pos;
        void place(Minecraft mc){
            var p=mc.player;pos=p.blockPosition().south(2).above();
            var delta=Vec3.atCenterOf(pos).add(0,-0.25,0).subtract(p.getEyePosition());
            p.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
            p.setXRot((float)Math.toDegrees(Math.atan2(-delta.y,delta.horizontalDistance())));
            var server=mc.getSingleplayerServer();
            server.execute(()->{
                var level=server.overworld();
                level.setBlockAndUpdate(pos.north(),Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos,Blocks.LEVER.defaultBlockState().setValue(
                    net.minecraft.world.level.block.LeverBlock.FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            });
        }
        boolean aimed(Minecraft mc){return mc.hitResult instanceof BlockHitResult b&&pos.equals(b.getBlockPos())&&mc.level.getBlockState(pos).is(Blocks.LEVER);}
        boolean powered(Minecraft mc){return mc.level.getBlockState(pos).getValue(net.minecraft.world.level.block.LeverBlock.POWERED);}
        void click(Minecraft mc)throws Exception{
            VerificationScreen.p.resetSession();VerificationScreen.p.chance[6]=100;
            var use=Minecraft.class.getDeclaredMethod("startUseItem");use.setAccessible(true);use.invoke(mc);
            if(!(mc.gui.screen() instanceof VerificationScreen v)||v.action!=6||powered(mc))throw new AssertionError("lever not intercepted");
        }
    }
    String trace="",scenario;
    UseCheck(Minecraft mc){super(mc,mc.getConnection());}
    InteractionResult target(Player player,InteractionHand hand){
        trace+=hand==MAIN_HAND?"M":"O";
        if(scenario.equals("mutate"))player.setItemInHand(OFF_HAND,new ItemStack(Items.APPLE));
        return switch(scenario){case "success"->SUCCESS;case "fail"->FAIL;default->PASS;};
    }
    @Override public InteractionResult interact(Player p,Entity e,EntityHitResult hit,InteractionHand h){return target(p,h);}
    @Override public InteractionResult useItemOn(LocalPlayer p,InteractionHand h,BlockHitResult hit){return target(p,h);}
    @Override public InteractionResult useItem(Player p,InteractionHand h){
        trace+=h==MAIN_HAND?"m":"o";
        return scenario.equals("item")?SUCCESS:PASS;
    }
    static void run(Minecraft mc,Path dir)throws Exception{
        var use=Minecraft.class.getDeclaredMethod("startUseItem");use.setAccessible(true);
        var complete=VerificationScreen.class.getDeclaredMethod("complete");complete.setAccessible(true);
        var old=mc.gameMode;var mode=new UseCheck(mc);var p=mc.player;
        var pos=p.blockPosition().above();var state=mc.level.getBlockState(pos);
        var log=new StringBuilder();int errors=0;
        try{
            mc.gameMode=mode;
            for(int action:new int[]{6,8,9})for(String scenario:new String[]{"pass","empty","success","fail","item","mutate","swap","main","gone","far","shift","turn","move","retarget","off"}){
                mode.scenario=scenario;mode.trace="";
                p.setItemInHand(MAIN_HAND,scenario.equals("empty")?ItemStack.EMPTY:new ItemStack(Items.STICK));
                p.setItemInHand(OFF_HAND,new ItemStack(Items.CARROT));
                var pig=new Pig(EntityTypes.PIG,mc.level);pig.setPos(p.position());
                mc.level.setBlock(pos,(action==9?Blocks.BED.red():Blocks.LEVER).defaultBlockState(),2);
                mc.hitResult=action==8?new EntityHitResult(pig):new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
                VerificationScreen.p.resetSession();VerificationScreen.p.chance[action]=100;
                if(scenario.equals("off"))VerificationScreen.use(OFF_HAND,action);else use.invoke(mc);
                if(!(mc.gui.screen() instanceof VerificationScreen v)||v.action!=action||!mode.trace.isEmpty())throw new AssertionError("trigger "+action+scenario+mode.trace);
                float yaw=p.getYRot();var origin=p.position();var input=p.input.keyPresses;
                switch(scenario){
                    case "swap"->p.setItemInHand(OFF_HAND,new ItemStack(Items.APPLE));
                    case "main"->p.setItemInHand(MAIN_HAND,ItemStack.EMPTY);
                    case "gone"->{if(action==8)pig.discard();else mc.level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);}
                    case "turn"->p.setYRot(yaw+45);
                    case "move"->p.setPos(origin.add(1,0,0));
                    case "retarget"->mc.hitResult=null;
                    case "far"->p.setPos(origin.add(30,0,0));
                    case "shift"->p.input.keyPresses=new net.minecraft.world.entity.player.Input(false,false,false,false,false,true,false);
                }
                complete.invoke(v);p.setYRot(yaw);p.setPos(origin);p.input.keyPresses=input;
                String expected=switch(scenario){case "off"->"Oo";case "pass"->"MmOo";case "empty"->"MOo";case "success","mutate"->"M";case "fail"->action==8?"MmOo":"M";case "item"->"Mm";default->"";};
                if(!mode.trace.equals(expected))errors++;
                log.append(action+" "+scenario+" ["+mode.trace+"] expected ["+expected+"]\n");
            }
        }finally{mc.gameMode=old;mc.level.setBlock(pos,state,2);Files.writeString(dir.resolve("use.txt"),log);}
        if(errors!=0)throw new AssertionError(errors+" continuation mismatches");
    }
}
