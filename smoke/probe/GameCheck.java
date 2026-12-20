package probe;

import java.util.Arrays;
import net.minecraft.*;
import resonance.*;
import org.lwjgl.openal.*;
import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.ALC10.*;
import static org.lwjgl.openal.SOFTLoopback.*;

final class GameCheck {
    static void test() throws Exception {
        class_155.method_36208();
        class_2966.method_12851();
        long dev=alcLoopbackOpenDeviceSOFT((CharSequence)null);
        var caps=ALC.createCapabilities(dev);
        long ctx=alcCreateContext(dev,new int[]{ALC_FORMAT_CHANNELS_SOFT,ALC_STEREO_SOFT,
            ALC_FORMAT_TYPE_SOFT,ALC_FLOAT_SOFT,ALC_FREQUENCY,48000,0});
        if(!alcMakeContextCurrent(ctx)) throw new AssertionError();
        AL.createCapabilities(caps);
        int source=alGenSources(),buffer=alGenBuffers();
        var constructor=class_4224.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        var manager=new class_4235(null,Runnable::run).new class_4236(constructor.newInstance(source));
        var system=new class_1140(null,null,null);
        var sound=new class_1109(class_3417.field_14921,class_3419.field_15248,
            1,1,class_1113.method_43221(),0,1,0);
        Scene.frame=new Scene.Frame(new Room(.7f,2,.8f,.065f,.8f),1,true);
        var apply=Arrays.stream(class_1140.class.getDeclaredMethods())
            .filter(m->m.getName().contains("resonance$apply") && m.getParameterCount()==2)
            .findFirst().orElseThrow();
        apply.setAccessible(true);
        apply.invoke(system,sound,manager);
        short[] pulse=new short[480]; pulse[0]=28000;
        alBufferData(buffer,AL_FORMAT_MONO16,pulse,48000);
        alSourcei(source,AL_BUFFER,buffer); alSourcePlay(source);
        float[] data=new float[96000];
        alcRenderSamplesSOFT(dev,data,48000);
        double tail=0;
        for(int i=4800;i<data.length;i++) tail+=data[i]*data[i];
        if(!(tail>1e-5)) throw new AssertionError("no tail from SoundSystem");
        System.out.println("Fabric SoundSystem tail="+tail);
        alDeleteSources(source); alDeleteBuffers(buffer);
        alcMakeContextCurrent(0); alcDestroyContext(ctx); alcCloseDevice(dev);
    }
}
