package probe;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.class_4224;
import resonance.mixin.SourceId;
import java.util.Arrays;

/** Test-only Fabric entrypoint. Stops this disposable JVM before Minecraft opens a window. */
public final class LoaderCheck implements PreLaunchEntrypoint {
    @Override public void onPreLaunch() {
        try {
            for(String id:new String[]{"310","1140","4224","4225"}) {
                Class<?> c=Class.forName("net.minecraft.class_"+id,false,getClass().getClassLoader());
                long hooks=Arrays.stream(c.getDeclaredMethods()).filter(m->m.getName().contains("resonance")).count();
                System.out.println("transformed "+id+" hooks="+hooks);
                if(hooks==0) throw new AssertionError(id);
            }
            if(!SourceId.class.isAssignableFrom(class_4224.class)) throw new AssertionError("source accessor");
            GameCheck.test();
            if(Boolean.getBoolean("probe.voice")) VoiceCheck.test();
            System.out.println("RESONANCE SMOKE PASS");
            System.exit(0);
        } catch(Throwable t) {
            t.printStackTrace();
            System.exit(2);
        }
    }
}
