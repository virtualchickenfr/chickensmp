package stu.mixin;
import net.minecraft.*;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(class_757.class) public abstract class MGr {
    @Inject(method = "method_3196", at = @At("HEAD"), cancellable = true) private void stu(CallbackInfoReturnable<Float> ci) { float[] c = stu.Rec.cam(); if (c != null) ci.setReturnValue(c[5]); }
}
