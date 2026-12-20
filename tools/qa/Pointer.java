package hvqa.mixin;

import com.niuqu.humanverification.Probe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(targets="com.niuqu.humanverification.VerificationScreen",remap=false)
abstract class Pointer {
    @ModifyArgs(method="draw",at=@At(value="INVOKE",target="Lcom/niuqu/humanverification/Panel;draw(IIDDZ)V"))
    private void qa$pointer(Args args){Probe.pointer(this,args);}
}
