package stu.mixin;
import net.minecraft.*;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(class_1041.class) public abstract class MWin { @Inject(method = "method_15998", at = @At("HEAD")) private void stu(CallbackInfo ci) { stu.Rec.frame(); } }
