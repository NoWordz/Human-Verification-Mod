package com.niuqu.humanverification;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Vector4f;
import java.util.*;

final class PreviewPass {
    static void draw(Minecraft mc, SubmitNodeStorage queue, TextureTarget target) {
        var encoder=RenderSystem.getDevice().createCommandEncoder();
        try(var features=new FeatureRenderDispatcher(mc.gameRenderer.renderBuffers(),mc.getModelManager(),mc.getAtlasManager(),mc.font,mc.gameRenderer.gameRenderState());
            var frame=features.prepareFrame(queue);
            var pass=encoder.createRenderPass(()->"HV preview",target.getColorTextureView(),Optional.of(new Vector4f(0,0,0,0)),
                    target.getDepthTextureView(),OptionalDouble.of(0))){
            RenderSystem.bindDefaultUniforms(pass);
            FeatureRenderDispatcher.renderAllFeatures(pass,frame);
        }
    }
}
