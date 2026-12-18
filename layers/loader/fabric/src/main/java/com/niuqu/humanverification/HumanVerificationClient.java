package com.niuqu.humanverification;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class HumanVerificationClient implements ClientModInitializer {
    private boolean open;
    @Override public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
            dispatcher.register(ClientCommands.literal("hv").executes(context -> { open=true; return 1; })));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if(open){
                open=false;
                if(!(mc.gui.screen() instanceof VerificationScreen)) mc.gui.setScreen(new VerificationScreen(null,-1,-1,null));
            }
        });
        System.getLogger("humanverification").log(System.Logger.Level.INFO,
                "Human Verification: client bootstrap loaded");
    }
}
