package resonance;

import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.*;

/** Loaded by Simple Voice Chat only. No microphone or packet access. */
public final class VoiceBridge implements VoicechatPlugin {
    private final Effects effects=new Effects("voice");
    @Override public String getPluginId() { return "resonance_acoustics"; }
    @Override public void registerEvents(EventRegistration events) {
        events.registerEvent(CreateOpenALContextEvent.class,e->effects.reset());
        events.registerEvent(DestroyOpenALContextEvent.class,e->effects.reset());
        events.registerEvent(OpenALSoundEvent.class,this::play);
    }
    private void play(OpenALSoundEvent e) {
        var frame=Scene.frame;
        var pos=e.getPosition();
        var id=e.getChannelId();
        if (pos==null || id==null || !frame.voice() || frame.amount()==0) {
            effects.apply(e.getSource(),Room.OPEN,Mix.BYPASS,0,0); return;
        }
        float loss=Scene.voiceLoss(id,new Room.Point(pos.getX(),pos.getY(),pos.getZ()));
        effects.apply(e.getSource(),frame.room(),Mix.VOICE,loss,frame.amount());
    }
}
