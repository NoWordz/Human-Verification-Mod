package com.niuqu.humanverification;

import com.atom.lib.client.render.BorrowedFramePainter;
import com.atom.lib.client.render.MinecraftRenderBridge;

public final class PanelLayer implements AutoCloseable {
    public boolean enabled() { return false; }
    public void reserve() {}
    void paint(HvShell.Frame frame, int amount, BorrowedFramePainter painter) {
        MinecraftRenderBridge.get().drawFrame(painter);
    }
    public void close() {}
}
