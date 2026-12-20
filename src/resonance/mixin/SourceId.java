package resonance.mixin;

import net.minecraft.class_4224;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=class_4224.class,remap=false)
public interface SourceId {
    @Accessor("field_18893") int resonance$id();
}
