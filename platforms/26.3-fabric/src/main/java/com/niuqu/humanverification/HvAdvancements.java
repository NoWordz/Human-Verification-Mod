package com.niuqu.humanverification;

import com.niuqu.humanverification.HvAdvancementServer.Snapshot;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

final class HvAdvancements {
    private static ClientPacketListener pendingConnection;
    private static Snapshot pending;

    static {
        // Joining a world may precede the server's channel advertisement.
        ServerboundPlayChannelEvents.REGISTER.register((connection, sender, client, channels) -> {
            if (channels.contains(Snapshot.TYPE.id())) client.execute(() -> flush(connection));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((connection, client) -> {
            if (connection == pendingConnection) clear();
        });
    }

    static void sync(TrustBook book) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || book == null) return;
        int bits = 0;
        for (int[] branch : TrustBook.BRANCHES) {
            for (int id : branch) if (book.earned(id)) bits |= 1 << id;
        }
        pendingConnection = connection;
        pending = new Snapshot(bits);
        flush(connection);
    }

    private static void flush(ClientPacketListener connection) {
        if (connection != pendingConnection || connection != Minecraft.getInstance().getConnection()
                || !ClientPlayNetworking.canSend(Snapshot.TYPE)) return;
        ClientPlayNetworking.send(pending);
        clear();
    }

    private static void clear() {
        pendingConnection = null;
        pending = null;
    }
}
