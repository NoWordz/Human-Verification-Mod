package com.niuqu.humanverification;

import com.atom.lib.client.render.MinecraftRenderBridge;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

/** Render thread, before drawFrame. Static revisions identify the clean background, not the UI. */
final class HvKawase implements AutoCloseable {
    static final long DYNAMIC = Long.MIN_VALUE;
    private HvFilter filter;
    private boolean failed;

    void draw(HvShell.Frame frame, long revision, int amount) {
        if (failed || frame.strength() <= 0) return;
        RenderSystem.assertOnRenderThread();
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (target.width <= 0 || target.height <= 0) return;
        try {
            if (MinecraftRenderBridge.usesVulkan() || !(target.getColorTexture() instanceof GlTexture texture))
                throw new IllegalStateException("Kawase requires an OpenGL color target");
            if (filter == null) filter = new HvFilter();
            filter.render(texture.glId(), target.width, target.height, frame, revision, amount/2f);
        } catch (RuntimeException ex) {
            failed = true;
            System.getLogger("humanverification").log(System.Logger.Level.WARNING,
                "Kawase disabled until screen removal", ex);
        }
    }

    @Override public void close() {
        if (filter != null) {
            filter.close();
            filter = null;
        }
        failed = false;
    }
}
