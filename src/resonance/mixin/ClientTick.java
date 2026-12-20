package resonance.mixin;

import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import resonance.Scene;

@Mixin(value=class_310.class,remap=false)
abstract class ClientTick {
    @Inject(method="method_1574",at=@At("TAIL"))
    private void resonance$tick(CallbackInfo ci) { Scene.tick((class_310)(Object)this); }
}
