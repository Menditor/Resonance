package resonance;

import org.lwjgl.openal.*;
import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.ALC10.*;
import static org.lwjgl.openal.SOFTLoopback.*;

public class Check {
    static final Room.Point center=new Room.Point(.5,.5,.5);
    static Room measure(int samples,int radius,float material) {
        Room.Scan scan=new Room.Scan(center,samples);
        Room.Grid grid=(x,y,z)-> Math.max(Math.abs(x),Math.max(Math.abs(y),Math.abs(z)))>=radius?material:0;
        int ticks=1;
        while(!scan.advance(grid,256)) ticks++;
        assert ticks==(samples+255)/256;
        return scan.result();
    }
    public static void main(String[] args) {
        for(int n:Room.LEVELS) if(n>0) {
            Room small=measure(n,4,.84f), hall=measure(n,14,.84f), wool=measure(n,14,.12f);
            assert small.decay()<hall.decay() && small.delay()<hall.delay();
            assert wool.wet()<hall.wet() && wool.brightness()<hall.brightness();
            Room.Scan ground=new Room.Scan(center,n);
            ground.advance((x,y,z)->y<0?.84f:0,n);
            assert ground.result().wet()==0;
            System.out.println(n+" rays: "+hall);
        }
        assert Room.obstruction((x,y,z)->x==-2?.8f:0,center,new Room.Point(-5,.5,.5))>0;
        assert Room.obstruction((x,y,z)->0,center,new Room.Point(4,2,1))==0;
        assert Room.obstruction((x,y,z)->1,center,new Room.Point(5,.5,.5))==1;
        assert Mix.select("record","block.note_block.harp")==Mix.BLOCK;
        assert Mix.select("player","block.wood.step")==Mix.STEP;
        assert Mix.select("neutral","entity.pig.step")==Mix.MOB;
        assert Mix.select("hostile","entity.zombie.ambient")==Mix.MOB;
        assert Mix.select("weather","weather.rain")==Mix.AMBIENT;
        assert Mix.select("block","block.glass.break")==Mix.BLOCK;
        assert Mix.select("music","music.game")==Mix.BYPASS;
        assert Mix.select("master","ui.button.click")==Mix.BYPASS;
        assert Mix.select("record","music_disc.cat")==Mix.BYPASS;
        double dry=render(Room.OPEN,Mix.STEP), stone=render(measure(256,12,.84f),Mix.STEP);
        double wool=render(measure(256,12,.12f),Mix.STEP);
        double mob=render(measure(256,12,.84f),Mix.MOB);
        double voice=render(measure(256,12,.84f),Mix.VOICE);
        System.out.printf("Late energy open=%g stone=%g wool=%g mob=%g voice=%g%n",dry,stone,wool,mob,voice);
        assert stone>.00001 && stone>voice && voice>mob && stone>wool && stone>dry;
        System.out.println("PASS");
    }
    static double render(Room room,Mix mix) {
        long dev=alcLoopbackOpenDeviceSOFT((CharSequence)null);
        assert dev!=0;
        var caps=ALC.createCapabilities(dev);
        long ctx=alcCreateContext(dev,new int[]{ALC_FORMAT_CHANNELS_SOFT,ALC_STEREO_SOFT,
            ALC_FORMAT_TYPE_SOFT,ALC_FLOAT_SOFT,ALC_FREQUENCY,48000,0});
        if(!alcMakeContextCurrent(ctx)) throw new AssertionError();
        AL.createCapabilities(caps);
        int buffer=alGenBuffers(),source=alGenSources();
        short[] pulse=new short[480];
        for(int i=0;i<480;i++) pulse[i]=(short)(Math.sin(i*.23)*17000*Math.exp(-i*.01));
        alBufferData(buffer,AL_FORMAT_MONO16,pulse,48000);
        alSourcei(source,AL_BUFFER,buffer);
        var effects=new Effects("loopback");
        effects.apply(source,room,mix,0,1);
        alSourcePlay(source);
        float[] data=new float[96000];
        alcRenderSamplesSOFT(dev,data,48000);
        double tail=0;
        for(int i=4800;i<data.length;i++) tail+=data[i]*data[i];
        effects.apply(source,Room.OPEN,Mix.BYPASS,0,0);
        alDeleteSources(source); alDeleteBuffers(buffer);
        assert alGetError()==0;
        alcMakeContextCurrent(0); alcDestroyContext(ctx); alcCloseDevice(dev);
        return tail;
    }
}
