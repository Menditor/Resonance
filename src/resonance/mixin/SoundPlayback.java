package resonance.mixin;

import net.minecraft.*;
import java.util.Map;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import resonance.*;

@Mixin(value=class_1140.class,remap=false)
abstract class SoundPlayback {
    @Shadow @Final private Map<class_1113,class_4235.class_4236> field_18950;
    @Unique private int resonance$clock;

    // The manager has entered SoundSystem.sources but no buffer has started.
    @Inject(method="method_4854",at=@At(value="INVOKE",
        target="Lnet/minecraft/class_4235$class_4236;method_19735(Ljava/util/function/Consumer;)V"))
    private void resonance$start(class_1113 sound,CallbackInfo ci) {
        resonance$apply(sound,field_18950.get(sound));
    }
    @Inject(method="method_20185",at=@At("TAIL"))
    private void resonance$refresh(boolean paused,CallbackInfo ci) {
        if (!paused && ++resonance$clock%4==0) field_18950.forEach(this::resonance$apply);
    }
    @Unique private void resonance$apply(class_1113 sound,class_4235.class_4236 manager) {
        if (manager==null || manager.method_19732()) return;
        Mix kind=Mix.select(sound.method_4774().method_14840(),sound.method_4775().method_12832());
        if (kind==Mix.BYPASS) return;
        float loss=Scene.loss(sound,kind);
        var frame=Scene.frame;
        manager.method_19735(source->Effects.GAME.apply(((SourceId)(Object)source).resonance$id(),
            frame.room(),kind,loss,frame.amount()));
    }
}
