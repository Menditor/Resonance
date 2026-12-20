package probe;

import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.events.*;
import net.fabricmc.loader.api.FabricLoader;
import resonance.*;
import java.util.*;
import java.util.function.Consumer;
import java.lang.reflect.Proxy;
import org.lwjgl.openal.*;
import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.ALC10.*;
import static org.lwjgl.openal.SOFTLoopback.*;

public final class VoiceCheck {
    static final UUID id=UUID.randomUUID();
    @SuppressWarnings("unchecked")
    static <T> T event(Class<T> type, Map<String,Object> values) {
        return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},
            (o,m,a)->values.get(m.getName()));
    }
    public static void test() {
        var plugin=FabricLoader.getInstance().getEntrypoints("voicechat",VoicechatPlugin.class)
            .stream().filter(p->p.getPluginId().equals("resonance_acoustics")).findFirst().orElseThrow();
        Map<Class<?>,Consumer<Object>> callbacks=new HashMap<>();
        plugin.registerEvents(new EventRegistration(){
            public <T extends Event> void registerEvent(Class<T> key, Consumer<T> f, int order) {
                callbacks.put(key,e->f.accept(key.cast(e)));
            }
        });
        if(callbacks.size()!=3) throw new AssertionError("event registration");
        double group=play(callbacks,false,true), local=play(callbacks,true,true), off=play(callbacks,true,false);
        System.out.println("voice tails: static="+group+" spatial="+local+" disabled="+off);
        if(!(local>1e-5 && group==0 && off==0)) throw new AssertionError("voice routing");
    }
    static double play(Map<Class<?>,Consumer<Object>> callbacks, boolean spatial, boolean enabled) {
        long dev=alcLoopbackOpenDeviceSOFT((CharSequence)null);
        var caps=ALC.createCapabilities(dev);
        long ctx=alcCreateContext(dev,new int[]{ALC_FORMAT_CHANNELS_SOFT,ALC_STEREO_SOFT,
            ALC_FORMAT_TYPE_SOFT,ALC_FLOAT_SOFT,ALC_FREQUENCY,48000,0});
        if(!alcMakeContextCurrent(ctx)) throw new AssertionError();
        AL.createCapabilities(caps);
        int source=alGenSources(),buffer=alGenBuffers();
        Scene.frame=new Scene.Frame(new Room(.7f,2,.8f,.065f,.8f),1,enabled);
        callbacks.get(CreateOpenALContextEvent.class).accept(event(CreateOpenALContextEvent.class,Map.of()));
        Map<String,Object> values=new HashMap<>();
        values.put("getChannelId",id);
        values.put("getSource",source);
        if(spatial) values.put("getPosition",event(Position.class,Map.of("getX",1d,"getY",2d,"getZ",3d)));
        callbacks.get(OpenALSoundEvent.class).accept(event(OpenALSoundEvent.class,values));
        short[] pulse=new short[480]; pulse[0]=28000;
        alBufferData(buffer,AL_FORMAT_MONO16,pulse,48000);
        alSourcei(source,AL_BUFFER,buffer); alSourcePlay(source);
        float[] data=new float[96000];
        alcRenderSamplesSOFT(dev,data,48000);
        double tail=0;
        for(int i=4800;i<data.length;i++) tail+=data[i]*data[i];
        callbacks.get(DestroyOpenALContextEvent.class).accept(event(DestroyOpenALContextEvent.class,Map.of()));
        alDeleteSources(source); alDeleteBuffers(buffer);
        alcMakeContextCurrent(0); alcDestroyContext(ctx); alcCloseDevice(dev);
        return tail;
    }
}
