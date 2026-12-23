package com.niuqu.humanverification.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.niuqu.humanverification.VerificationScreen;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiRenderer.class)
abstract class PanelLayerPass {
    @Shadow @Final private List<?> draws;

    // Finish the vanilla backdrop before sampling it, outside any open render pass.
    @WrapOperation(method="draw", at=@At(value="INVOKE", target="Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"))
    private void hv$paint(GuiRenderer renderer, Supplier<String> label, RenderTarget target,
                          GpuBufferSlice matrices, int first, int end, Operation<Void> draw) {
        if (Minecraft.getInstance().gui.screen() instanceof VerificationScreen screen && screen.layer().pending()) {
            for (int i=first; i<end; i++) {
                var view=((PanelDraw)draws.get(i)).hv$textures().texure0();
                if (!screen.layer().matches(view)) continue;
                if (first<i) draw.call(renderer,label,target,matrices,first,i);
                screen.draw();
                first=i;
                break;
            }
        }
        draw.call(renderer,label,target,matrices,first,end);
    }
}
