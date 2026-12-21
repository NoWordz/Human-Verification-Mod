package com.niuqu.humanverification;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class HumanVerificationClient implements ClientModInitializer {
    static net.minecraft.client.KeyMapping archive;
    private final Welcome welcome=new Welcome();
    private boolean open;
    @Override public void onInitializeClient() {
        archive=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(
            new net.minecraft.client.KeyMapping("key.humanverification.archive",com.mojang.blaze3d.platform.InputConstants.KEY_H,
                net.minecraft.client.KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","hv"))));
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> PanelFonts.prepare());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> PanelFonts.shutdown());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
            dispatcher.register(ClientCommands.literal("hv").executes(context -> { open=true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            welcome.tick(mc);
            while(archive.consumeClick()){
                if(mc.player!=null && mc.level!=null && mc.gui.screen()==null && mc.gui.overlay()==null)
                    mc.gui.setScreen(VerificationScreen.archive(null));
            }
            if(open){
                open=false;
                if(!(mc.gui.screen() instanceof VerificationScreen)) mc.gui.setScreen(new VerificationScreen(null,-1,-1,null));
            }
        });
        System.getLogger("humanverification").log(System.Logger.Level.INFO,
                "Human Verification: client bootstrap loaded");
    }
}
