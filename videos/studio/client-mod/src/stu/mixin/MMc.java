package stu.mixin;
import net.minecraft.*;import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(class_310.class) public abstract class MMc { @Inject(method = "method_1574", at = @At("TAIL")) private void stu(CallbackInfo ci) { stu.Rec.tick(); } }
