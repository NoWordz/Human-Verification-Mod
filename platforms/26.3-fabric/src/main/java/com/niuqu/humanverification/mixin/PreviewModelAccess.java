package com.niuqu.humanverification.mixin;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Restore the renderer's selected variant after a preview-only submission. */
@Mixin(LivingEntityRenderer.class)
public interface PreviewModelAccess {
    @Accessor("model") void hv$restoreModel(EntityModel<?> model);
}
