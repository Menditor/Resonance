package resonance.mixin;

import net.minecraft.class_4225;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import resonance.Effects;

@Mixin(value=class_4225.class,remap=false)
abstract class EngineClose {
    @Inject(method="method_19664",at=@At("HEAD"))
    private void resonance$close(CallbackInfo ci) { Effects.GAME.reset(); }
}
