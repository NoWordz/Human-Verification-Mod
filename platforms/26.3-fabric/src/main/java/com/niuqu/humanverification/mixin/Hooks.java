package com.niuqu.humanverification.mixin;
import com.niuqu.humanverification.VerificationScreen;
import net.minecraft.client.Minecraft;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.inventory.*;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(WorldOpenFlows.class) abstract class Open {
 @Inject(method="openWorld",at=@At("HEAD"),cancellable=true)
 private void hv$open(String id,Runnable back,CallbackInfo c){
    if(VerificationScreen.ask(0,()->((WorldOpenFlows)(Object)this).openWorld(id,back)))c.cancel();
 }
}
@Mixin(CreateWorldScreen.class) abstract class Create {
 @Inject(method="openFresh(Lnet/minecraft/client/Minecraft;Ljava/lang/Runnable;Lnet/minecraft/client/gui/screens/worldselection/CreateWorldCallback;)V",at=@At("HEAD"),cancellable=true)
 private static void hv$new(Minecraft m,Runnable back,CreateWorldCallback cb,CallbackInfo c){
    if(VerificationScreen.ask(1,()->CreateWorldScreen.openFresh(m,back,cb)))c.cancel();
 }
}
@Mixin(ConnectScreen.class) abstract class Join {
 @Inject(method="startConnecting",at=@At("HEAD"),cancellable=true)
 private static void hv$join(Screen parent,Minecraft m,ServerAddress addr,ServerData data,boolean quick,TransferState t,CallbackInfo c){
    if(VerificationScreen.ask(2,()->ConnectScreen.startConnecting(parent,m,addr,data,quick,t)))c.cancel();
 }
}
@Mixin(WorldSelectionList.WorldListEntry.class) abstract class Delete {
 @Inject(method="deleteWorld",at=@At("HEAD"),cancellable=true)
 private void hv$delete(CallbackInfo c){if(VerificationScreen.ask(3,()->((WorldSelectionList.WorldListEntry)(Object)this).deleteWorld()))c.cancel();}
}
// Damage and health updates can both reset hurtTime to the same value between ticks.
@Mixin(ClientPacketListener.class) abstract class DamageEvents {
 @Inject(method="handleDamageEvent",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;handleDamageEvent(Lnet/minecraft/world/damagesource/DamageSource;)V"))
 private void hv$damage(net.minecraft.network.protocol.game.ClientboundDamageEventPacket packet,CallbackInfo ci,
                        @Local net.minecraft.world.entity.Entity target){VerificationScreen.noteDamage(target);}
}
@Mixin(net.minecraft.client.player.LocalPlayer.class) abstract class HealthLoss {
 @Inject(method="hurtTo",at=@At(value="FIELD",opcode=org.objectweb.asm.Opcodes.PUTFIELD,target="Lnet/minecraft/client/player/LocalPlayer;hurtTime:I"))
 private void hv$health(float health,CallbackInfo ci){VerificationScreen.noteDamage((net.minecraft.client.player.LocalPlayer)(Object)this);}
}
@Mixin(Minecraft.class) abstract class Game {
 @Inject(method="tick",at=@At("HEAD"))
 private void hv$validate(CallbackInfo c){VerificationScreen.checkRetry();}
 @Inject(method="startAttack",at=@At("HEAD"))
 private void hv$attack(CallbackInfoReturnable<Boolean> c){
    VerificationScreen.checkRetry();
    if(!VerificationScreen.waitingFor(4))VerificationScreen.discardRetry();
 }
 @Inject(method="startAttack",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"),cancellable=true)
 private void hv$mine(CallbackInfoReturnable<Boolean> c){if(VerificationScreen.mine(true))c.setReturnValue(false);}
 @Inject(method="continueAttack",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"),cancellable=true)
 private void hv$more(boolean held,CallbackInfo c){
    if(VerificationScreen.waitingFor(4)||VerificationScreen.mine(false))c.cancel();
 }
 @Inject(method="continueAttack",at=@At("HEAD"))
 private void hv$release(boolean held,CallbackInfo c){if(!held)VerificationScreen.resetMining();}
 @Unique private boolean hv$checked;
 // 26.3: the first invocation consumes a click, the second repeats held use.
 @Inject(method="handleKeybinds",at=@At(value="INVOKE",target="Lnet/minecraft/client/Minecraft;startUseItem()V",ordinal=1))
 private void hv$repeat(CallbackInfo c){hv$heldUse=true;}
 @Unique private boolean hv$heldUse;
 @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
 private void hv$begin(CallbackInfo c){
    boolean held=hv$heldUse;
    hv$heldUse=false;hv$checked=false;
    VerificationScreen.checkRetry();
    if(held&&VerificationScreen.waitingFor(5)){c.cancel();return;}
    if(!held&&!VerificationScreen.waitingFor(5))VerificationScreen.discardRetry();
 }
 @Inject(method="startUseItem",at={
    @At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"),
    @At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;")},require=2,cancellable=true)
 private void hv$use(CallbackInfo c,@Local(ordinal=0) InteractionHand hand){
    if(hv$checked)return;
    int action=VerificationScreen.classify(hand);
    if(action<0)return;
    hv$checked=true;
    if(VerificationScreen.use(hand,action))c.cancel();
 }
}
@Mixin(AbstractContainerScreen.class) abstract class Craft {
 @Inject(method="removed",at=@At("HEAD"),cancellable=true)
 private void hv$suspend(CallbackInfo c){if(VerificationScreen.suspended==(Object)this)c.cancel();}
 @Inject(method="slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",at=@At("HEAD"),cancellable=true)
 private void hv$craft(Slot slot,int i,int b,ContainerInput input,CallbackInfo c){if(VerificationScreen.craft(slot,i,b,input))c.cancel();}
}
@Mixin(GameRenderer.class) abstract class Render {
 @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
 private void hv$reserve(CallbackInfo c){if(Minecraft.getInstance().gui.screen() instanceof VerificationScreen v)v.layer().reserve();}
 @Inject(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/render/GuiRenderer;render()V",shift=At.Shift.AFTER))
 private void hv$draw(CallbackInfo c){if(Minecraft.getInstance().gui.screen() instanceof VerificationScreen v&&!v.layer().enabled())v.draw();}
}
