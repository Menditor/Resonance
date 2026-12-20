package resonance;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.nio.file.*;
import java.io.IOException;
import static org.lwjgl.glfw.GLFW.*;
import resonance.Room.Point;

/** Only tick() and game-thread calls may read Minecraft world data. */
public final class Scene {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("resonance.properties");
    private static final Properties cfg=new Properties();
    private static final IdentityHashMap<class_2680,Float> materials=new IdentityHashMap<>();
    private static final class_2338.class_2339 cursor=new class_2338.class_2339();
    private static class_638 world;
    private static int lastChunkX=Integer.MIN_VALUE, lastChunkZ;
    private static boolean chunkReady;
    private static Point listener;
    private static Room.Scan scan;
    private static int level=3, tick, traces;
    private static boolean down, loaded, voice=true;
    private static float strength=1;
    private static Room smoothed=Room.OPEN;
    public record Frame(Room room,float amount,boolean voice) {}
    public static volatile Frame frame=new Frame(Room.OPEN,0,false);
    private static final ConcurrentHashMap<UUID,Point> requests=new ConcurrentHashMap<>();
    private static volatile Map<UUID,Float> shading=Map.of();

    private static void read() {
        loaded=true;
        if (!Files.exists(FILE)) { save(); return; }
        try(var in=Files.newInputStream(FILE)) {
            cfg.load(in);
            int n=Integer.parseInt(cfg.getProperty("samples","256"));
            for(int i=0;i<Room.LEVELS.length;i++) if(Room.LEVELS[i]==n) level=i;
            voice=Boolean.parseBoolean(cfg.getProperty("voice","true"));
            float gain=Float.parseFloat(cfg.getProperty("reverb","1"));
            if (Float.isFinite(gain)) strength=Math.min(1,Math.max(.01f,gain));
        } catch(IOException | IllegalArgumentException e) { System.err.println("[Resonance] Invalid config: "+e); }
    }
    private static void save() {
        cfg.setProperty("samples",""+Room.LEVELS[level]);
        cfg.setProperty("voice",""+voice);
        cfg.setProperty("reverb",""+strength);
        try(var out=Files.newOutputStream(FILE)) {
            cfg.store(out,"F8: 0/16/64/256/1024/2048. Shift+F8: voice. Reverb: 0.01 to 1.");
        } catch(IOException e) { System.err.println("[Resonance] Cannot save: "+e); }
    }
    private static float surface(int x,int y,int z) {
        if (lastChunkX!=(x>>4) || lastChunkZ!=(z>>4)) {
            lastChunkX=x>>4; lastChunkZ=z>>4;
            chunkReady=world.method_8393(lastChunkX,lastChunkZ);
        }
        if (!chunkReady) return -1;
        class_2680 state=world.method_8320(cursor.method_10103(x,y,z));
        if (state.method_26215()) return 0;
        return materials.computeIfAbsent(state,s->{
            if (s.method_28498(class_2741.field_12537) && s.method_11654(class_2741.field_12537)) return 0f;
            String id=class_7923.field_41175.method_10221(s.method_26204()).method_12832();
            return Mix.material(id,s.method_26225() || s.method_51367());
        });
    }
    public static void tick(class_310 mc) {
        if (!loaded) read();
        traces=0;
        lastChunkX=Integer.MIN_VALUE;
        if (world!=mc.field_1687) {
            world=mc.field_1687;
            scan=null; smoothed=Room.OPEN; listener=null;
            requests.clear(); shading=Map.of(); materials.clear();
            frame=new Frame(Room.OPEN,0,false);
        }
        if (world==null || mc.field_1724==null) return;
        long window=mc.method_22683().method_4490();
        boolean pressed=glfwGetKey(window,GLFW_KEY_F8)==GLFW_PRESS;
        if (pressed && !down && mc.field_1755==null && mc.method_1569()) {
            boolean shift=glfwGetKey(window,GLFW_KEY_LEFT_SHIFT)==GLFW_PRESS ||
                glfwGetKey(window,GLFW_KEY_RIGHT_SHIFT)==GLFW_PRESS;
            if (shift) voice=!voice;
            else level=(level+1)%Room.LEVELS.length;
            String label=level==0?"关闭":Room.LEVELS[level]+"×";
            mc.field_1724.method_7353(class_2561.method_43470("声境 · "+label+"  |  位置语音 "+(voice?"开":"关")),true);
            scan=null; save();
        }
        down=pressed;
        var cam=mc.field_1773.method_19418();
        if (!cam.method_19332() || level==0) {
            frame=new Frame(Room.OPEN,0,false); smoothed=Room.OPEN; scan=null;
            requests.clear(); shading=Map.of(); return;
        }
        var p=cam.method_19326();
        listener=new Point(p.field_1352,p.field_1351,p.field_1350);
        int count=Room.LEVELS[level];
        if (scan==null) scan=new Room.Scan(listener,count);
        if (scan.advance(Scene::surface,Math.min(count,256))) {
            smoothed=smoothed.blend(scan.result(),count>256?.84f:.46f);
            scan=null;
        }
        frame=new Frame(smoothed,strength,voice);
        if (++tick%2==0) {
            Map<UUID,Float> next=new HashMap<>();
            requests.forEach((id,at)->{
                if (requests.remove(id,at) && voice && next.size()<24)
                    next.put(id,Room.obstruction(Scene::surface,listener,at));
            });
            shading=next;
        }
    }
    public static float voiceLoss(UUID id, Point pos) {
        if (requests.size()<48) requests.put(id,pos);
        return shading.getOrDefault(id,0f);
    }
    public static float loss(class_1113 sound, Mix mix) {
        if (frame.amount()==0 || mix==Mix.BYPASS || sound.method_4787() ||
                listener==null || world==null || !class_310.method_1551().method_18854() || traces++>=96) return 0;
        return Room.obstruction(Scene::surface,listener,new Point(sound.method_4784(),sound.method_4779(),sound.method_4778()));
    }
}
