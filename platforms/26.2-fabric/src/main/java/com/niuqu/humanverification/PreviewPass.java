package com.niuqu.humanverification;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Vector4f;

final class PreviewPass {
    static void draw(Minecraft mc, SubmitNodeStorage queue, TextureTarget target) {
        var color = RenderSystem.outputColorTextureOverride;
        var depth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = target.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
        try {
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    target.getColorTexture(), new Vector4f(0, 0, 0, 0), target.getDepthTexture(), 0.0);
            try (var features = new FeatureRenderDispatcher(mc.gameRenderer.renderBuffers(), mc.getModelManager(),
                    mc.getAtlasManager(), mc.font, mc.gameRenderer.gameRenderState())) {
                features.renderAllFeatures(queue);
            }
        } finally {
            RenderSystem.outputColorTextureOverride = color;
            RenderSystem.outputDepthTextureOverride = depth;
        }
    }
}
