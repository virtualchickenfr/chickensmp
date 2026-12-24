package stu.mixin;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;
@Mixin(targets = "net.irisshaders.iris.uniforms.SystemTimeUniforms$Timer", remap = false) public abstract class MIris { @ModifyVariable(method = "beginFrame", at = @At("HEAD"), argsOnly = true, remap = false) private long stu(long t) { return stu.Rec.iris(t); } }
