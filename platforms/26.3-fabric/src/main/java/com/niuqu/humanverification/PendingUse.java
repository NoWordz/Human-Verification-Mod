package com.niuqu.humanverification;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import java.util.function.BooleanSupplier;

/** Resume at the intercepted target call, never replay a click or an earlier hand. */
final class PendingUse implements Runnable {
    private final Minecraft mc=Minecraft.getInstance();
    private final LocalPlayer player=mc.player;
    private final MultiPlayerGameMode mode=mc.gameMode;
    private final HitResult hit=mc.hitResult;
    private final Vec3 eye=player.getEyePosition();
    private final float yaw=player.getYRot(),pitch=player.getXRot();
    private final ItemStack main=player.getMainHandItem().copy(),off=player.getOffhandItem().copy();
    private final int slot=player.getInventory().getSelectedSlot();
    private final boolean secondary=player.isSecondaryUseActive();
    private final InteractionHand first;
    private final BooleanSupplier targetValid;

    PendingUse(InteractionHand hand){
        first=hand;
        var level=mc.level;
        if(hit instanceof EntityHitResult e){
            var target=e.getEntity();
            targetValid=()->mc.level==level&&target.level()==level&&target.isAlive()
                &&mc.hitResult instanceof EntityHitResult current&&current.getEntity()==target
                &&level.getWorldBorder().isWithinBounds(target.blockPosition())
                &&player.isWithinEntityInteractionRange(target,0);
        }else{
            var block=(BlockHitResult)hit;var pos=block.getBlockPos().immutable();
            var state=level.getBlockState(pos);var entity=level.getBlockEntity(pos);
            targetValid=()->mc.level==level&&level.getWorldBorder().isWithinBounds(pos)
                &&mc.hitResult instanceof BlockHitResult current&&current.getType()==HitResult.Type.BLOCK
                &&pos.equals(current.getBlockPos())&&block.getDirection()==current.getDirection()
                &&player.isWithinBlockInteractionRange(pos,0)&&level.getBlockState(pos)==state
                &&level.getBlockEntity(pos)==entity;
        }
    }

    private boolean valid(){
        return mc.player==player&&mc.gameMode==mode&&mc.gui.screen()==null&&player.isAlive()
            &&eye.equals(player.getEyePosition())&&yaw==player.getYRot()&&pitch==player.getXRot()
            &&!mode.isDestroying()&&!player.isHandsBusy()&&!player.isUsingItem()
            &&player.isSecondaryUseActive()==secondary&&player.getInventory().getSelectedSlot()==slot
            &&ItemStack.matches(main,player.getMainHandItem())&&ItemStack.matches(off,player.getOffhandItem())
            &&targetValid.getAsBoolean();
    }

    @Override public void run(){
        // 26.3 startUseItem: block FAIL stops; entity non-success falls through.
        for(var hand:InteractionHand.values()){
            if(first==InteractionHand.OFF_HAND&&hand==InteractionHand.MAIN_HAND)continue;
            if(!valid())return;
            var stack=player.getItemInHand(hand);
            if(!stack.isItemEnabled(mc.level.enabledFeatures()))return;
            var animation=stack.getInteractAnimation();int count=stack.getCount();
            var result=hit instanceof EntityHitResult e?mode.interact(player,e.getEntity(),e,hand)
                :mode.useItemOn(player,hand,(BlockHitResult)hit);
            if(result instanceof InteractionResult.Success success){
                if(success.swingSource()==InteractionResult.SwingSource.PREDICTED){
                    player.swing(hand,animation,false);
                    if(hit instanceof BlockHitResult&&!stack.isEmpty()&&(stack.getCount()!=count||player.hasInfiniteMaterials()))player.itemUsed(hand);
                }
                return;
            }
            if(hit instanceof BlockHitResult&&result instanceof InteractionResult.Fail)return;
            if(!stack.isEmpty()&&valid()&&mode.useItem(player,hand) instanceof InteractionResult.Success used){
                if(used.swingSource()==InteractionResult.SwingSource.PREDICTED)player.swing(hand,animation,false);
                player.itemUsed(hand);
                return;
            }
        }
    }
}
