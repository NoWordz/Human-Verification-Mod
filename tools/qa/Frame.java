package hvqa.mixin;
import com.niuqu.humanverification.Probe;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class Frame {
    @Inject(method="runTick",at=@At("TAIL"))
    private void qa$after(boolean tick, CallbackInfo ci){Probe.frame((Minecraft)(Object)this);}
}

@Mixin(Minecraft.class)
abstract class Submit {
    @Inject(method="renderFrame",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/GameRenderer;render()V"))
    private void qa$begin(boolean tick, CallbackInfo ci){Probe.render(true);}
    @Inject(method="renderFrame",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/GameRenderer;render()V",shift=At.Shift.AFTER))
    private void qa$end(boolean tick, CallbackInfo ci){Probe.render(false);}
}
