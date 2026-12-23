package com.niuqu.humanverification;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

final class PreviewPass {
    static void draw(Minecraft mc, SubmitNodeStorage queue, TextureTarget target) {
        var color = RenderSystem.outputColorTextureOverride;
        var depth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = target.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
        try {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    target.getColorTexture(), 0, target.getDepthTexture(), 1.0);
            var buffers = mc.renderBuffers();
            try (var features = new FeatureRenderDispatcher(queue, mc.getModelManager(), buffers.bufferSource(),
                    mc.getAtlasManager(), buffers.outlineBufferSource(), buffers.crumblingBufferSource(),
                    mc.font, mc.gameRenderer.getGameRenderState())) {
                features.renderAllFeatures();
                buffers.bufferSource().endBatch();
            }
        } finally {
            RenderSystem.outputColorTextureOverride = color;
            RenderSystem.outputDepthTextureOverride = depth;
        }
    }
}
