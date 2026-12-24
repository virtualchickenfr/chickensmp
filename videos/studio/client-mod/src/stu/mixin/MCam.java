package stu.mixin;
import net.minecraft.*;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(class_4184.class) public abstract class MCam {
    @Shadow protected abstract void method_19325(float a, float b); @Shadow protected abstract void method_19327(double x, double y, double z); @Shadow @Final private org.joml.Quaternionf field_21518;
    @Inject(method = "method_19321", at = @At("TAIL")) private void stu(CallbackInfo ci) { float[] c = stu.Rec.cam(); if (c == null) return; method_19325(c[3], c[4]); method_19327(c[0], c[1], c[2]); if (c.length > 6 && c[6] != 0) field_21518.rotateZ((float) Math.toRadians(c[6])); }
}
