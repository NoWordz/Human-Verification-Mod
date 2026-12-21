package com.niuqu.humanverification;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class HvAdvancementServer implements ModInitializer {
    // Wire bits follow TrustBook IDs. Bit 3 is a retired badge.
    private static final int VALID = ((1 << 28) - 1) & ~(1 << 3);
    private static final Identifier[] IDS = new Identifier[28];
    static {
        for (int i = 0; i < IDS.length; i++) {
            if ((VALID & (1 << i)) != 0) IDS[i] = id("trust/award_" + i);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("humanverification", path);
    }

    record Snapshot(int bits) implements CustomPacketPayload {
        static final Type<Snapshot> TYPE = new Type<>(HvAdvancementServer.id("trust_sync_v1"));
        @Override public Type<Snapshot> type() { return TYPE; }
    }

    @Override public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Snapshot.TYPE,
            StreamCodec.composite(ByteBufCodecs.INT, Snapshot::bits, Snapshot::new));
        ServerPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (snapshot, context) -> {
            if ((snapshot.bits() & ~VALID) != 0) return;
            var manager = context.server().getAdvancements();
            var progress = context.player().getAdvancements();
            for (int i = 0; i < IDS.length; i++) {
                if (IDS[i] == null) continue;
                var award = manager.get(IDS[i]);
                if (award == null) continue; // Disabled by the world's data packs.
                boolean earned = (snapshot.bits() & (1 << i)) != 0;
                if (progress.getOrStartProgress(award).isDone() == earned) continue;
                if (earned) progress.award(award, "earned");
                else progress.revoke(award, "earned");
            }
        });
    }
}
