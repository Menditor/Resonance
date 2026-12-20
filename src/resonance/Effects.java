package resonance;

import org.lwjgl.openal.AL;
import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.AL11.alSource3i;
import static org.lwjgl.openal.EXTEfx.*;
import java.util.HashSet;

/** One mixer per OpenAL context. Run only on that context's audio thread.
 * EFX copies filter properties onto the source, so two scratch filters suffice. */
public final class Effects {
    public static final Effects GAME = new Effects("game");
    private final String name;
    private final HashSet<Integer> attached = new HashSet<>();
    private int effect, slot, direct, send;
    private boolean unavailable;
    private Room previous;
    public Effects(String name) { this.name=name; }

    public synchronized void apply(int source, Room room, Mix mix, float blocked, float strength) {
        if (unavailable || source<=0) return;
        try {
            if (mix==Mix.BYPASS || strength<=0) {
                if (attached.remove(source)) {
                    alSourcei(source,AL_DIRECT_FILTER,0);
                    alSource3i(source,AL_AUXILIARY_SEND_FILTER,0,0,0);
                }
                return;
            }
            if (slot==0) {
                if (!AL.getCapabilities().ALC_EXT_EFX) {
                    disable("EFX unavailable"); return;
                }
                effect=alGenEffects();
                alEffecti(effect,AL_EFFECT_TYPE,AL_EFFECT_REVERB);
                slot=alGenAuxiliaryEffectSlots();
                direct=filter(); send=filter();
                if (!ok()) return;
                System.out.println("[Resonance] "+name+" EFX ready");
            }
            if (!room.equals(previous)) {
                alEffectf(effect,AL_REVERB_GAIN,room.wet());
                alEffectf(effect,AL_REVERB_GAINHF,room.brightness());
                alEffectf(effect,AL_REVERB_DECAY_TIME,room.decay());
                alEffectf(effect,AL_REVERB_DECAY_HFRATIO,.42f+.54f*room.brightness());
                alEffectf(effect,AL_REVERB_DIFFUSION,room.diffusion());
                alEffectf(effect,AL_REVERB_REFLECTIONS_GAIN,1.05f);
                alEffectf(effect,AL_REVERB_REFLECTIONS_DELAY,room.delay());
                alEffectf(effect,AL_REVERB_LATE_REVERB_DELAY,Math.min(.09f,.009f+room.delay()*.42f));
                alEffectf(effect,AL_REVERB_LATE_REVERB_GAIN,1.46f);
                alAuxiliaryEffectSloti(slot,AL_EFFECTSLOT_EFFECT,effect);
                previous=room;
            }
            float shade=blocked*mix.shade;
            alFilterf(direct,AL_LOWPASS_GAIN,(mix==Mix.MOB ? .82f:1f)*(1-.49f*shade));
            alFilterf(direct,AL_LOWPASS_GAINHF,(1-.89f*shade)*(1-.6f*shade));
            alFilterf(send,AL_LOWPASS_GAIN,Math.min(1,strength*mix.send)*(1-.38f*shade));
            alFilterf(send,AL_LOWPASS_GAINHF,1-.62f*shade);
            alSourcei(source,AL_DIRECT_FILTER,direct);
            alSource3i(source,AL_AUXILIARY_SEND_FILTER,slot,0,send);
            attached.add(source);
            ok();
        } catch (RuntimeException | LinkageError e) { disable(e.toString()); }
    }
    private int filter() {
        int id=alGenFilters();
        alFilteri(id,AL_FILTER_TYPE,AL_FILTER_LOWPASS);
        return id;
    }
    private boolean ok() {
        int error=alGetError();
        if (error!=AL_NO_ERROR) disable("OpenAL error "+error);
        return !unavailable;
    }
    private void disable(String reason) {
        unavailable=true;
        System.err.println("[Resonance] "+name+" effects disabled: "+reason);
    }
    // Called just before the native context is destroyed. It owns all objects.
    public synchronized void reset() {
        effect=slot=direct=send=0;
        unavailable=false; previous=null; attached.clear();
    }
}
