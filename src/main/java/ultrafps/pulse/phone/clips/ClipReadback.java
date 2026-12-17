package ultrafps.pulse.phone.clips;

import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.*;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import org.joml.Vector4f;
import ultrafps.pulse.phone.AvatarCamera;

/** Copies only the primary Minecraft render target. No desktop, camera, or second world render. */
public final class ClipReadback {
    public record Size(int width,int height){}
    public interface Sink {boolean offer(Frame frame);void failed(String reason);}
    public static final class Frame {
        public final byte[] bgra;public final long nanos;
        private ClipReadback owner;
        Frame(ClipReadback owner,byte[] bgra,long nanos){this.owner=owner;this.bgra=bgra;this.nanos=nanos;}
        public synchronized void release(){ClipReadback old=owner;owner=null;if(old!=null)old.arrays.offer(bgra);}
    }
    private static final long INTERVAL=1_000_000_000L/30;
    private final int sourceWidth,sourceHeight,width,height;
    private final Object world;
    private final Sink sink;
    private final ArrayBlockingQueue<byte[]> arrays=new ArrayBlockingQueue<>(2);
    private TextureTarget target;
    private GpuBuffer readback;
    private volatile boolean closed;
    private boolean pending,reported;
    private long epoch,last;
    public long copied,dropped;
    public ClipReadback(int sourceWidth,int sourceHeight,Size output,Object world,Sink sink){
        if(world==null||sink==null||sourceWidth<1||sourceHeight<1||!sizeFor(sourceWidth,sourceHeight).equals(output))throw new IllegalArgumentException("Clip capture dimensions");
        this.sourceWidth=sourceWidth;this.sourceHeight=sourceHeight;width=output.width;height=output.height;this.world=world;this.sink=sink;
        arrays.add(new byte[width*height*4]);arrays.add(new byte[width*height*4]);
    }
    public static Size sizeFor(int width,int height){
        if(width<16||height<16||width>32768||height>32768)throw new IllegalArgumentException("Unsupported game window size");
        double scale=Math.min(1,Math.min(1280.0/width,720.0/height));
        int w=Math.max(16,((int)Math.floor(width*scale))&~1),h=Math.max(16,((int)Math.floor(height*scale))&~1);
        if(w>1280||h>720||(long)w*h>921600)throw new IllegalArgumentException("Clip capture size bound");return new Size(w,h);
    }
    public void render(GameRenderer renderer){
        if(closed||AvatarCamera.rendering||AvatarCamera.isAuxiliary(renderer))return;
        Minecraft mc=Minecraft.getInstance();if(renderer!=mc.gameRenderer)return;
        if(mc.level!=world||mc.player==null){fail("Recording ended when the world closed.");return;}
        RenderTarget main=renderer.mainRenderTarget();
        if(main.width!=sourceWidth||main.height!=sourceHeight){fail("Window size changed; the clip was stopped.");return;}
        // Menus and the phone may contain private text. Hold the last game frame while either is open.
        if(mc.gui.screen()!=null||fr.zeffut.mcphone.client.PhoneState.isOpen())return;
        long now=System.nanoTime();if(now-last<INTERVAL||pending)return;
        byte[] bytes=arrays.poll();if(bytes==null){dropped++;return;}last=now;
        try{
            if(target==null){target=new TextureTarget("Pulse clip downscale",width,height,GpuFormat.RGBA8_UNORM,null);readback=RenderSystem.getDevice().createBuffer(()->"Pulse bounded clip readback",GpuBuffer.USAGE_MAP_READ|GpuBuffer.USAGE_COPY_DST,(long)width*height*4);}
            try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Pulse clip downscale",target.getColorTextureView(),Optional.of(new Vector4f(0,0,0,1)),null,OptionalDouble.empty())){
                pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.TRACY_BLIT));RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("InSampler",main.getColorTextureView(),RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));pass.draw(3,1,0,0);
            }
            pending=true;long ticket=epoch;
            RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target.getColorTexture(),readback,0L,()->{
                Frame frame=null;
                try{
                    if(closed||ticket!=epoch||Minecraft.getInstance().level!=world){arrays.offer(bytes);return;}
                    try(var mapped=readback.map(true,false)){
                        var pixels=mapped.data();
                        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                            int from=((height-1-y)*width+x)*4,to=(y*width+x)*4;
                            bytes[to]=pixels.get(from+2);bytes[to+1]=pixels.get(from+1);bytes[to+2]=pixels.get(from);bytes[to+3]=(byte)255;
                        }
                    }
                    frame=new Frame(this,bytes,now);if(sink.offer(frame)){copied++;frame=null;}else{dropped++;frame.release();frame=null;}
                }catch(RuntimeException error){if(frame!=null)frame.release();else arrays.offer(bytes);fail("Game-frame capture stopped unexpectedly.");}
                finally{pending=false;if(closed)dispose();}
            },0);
        }catch(RuntimeException error){pending=false;arrays.offer(bytes);fail("Game-frame capture is unavailable.");}
    }
    private void fail(String message){if(!reported){reported=true;sink.failed(message);}}
    /** Called on the render thread. A late completion observes closed before mapping its buffer. */
    public void close(){
        if(closed)return;closed=true;epoch++;
        if(pending){try(var fence=RenderSystem.getDevice().createCommandEncoder().createFence()){
            if(!fence.awaitCompletion(1_000_000_000L))return;
        }catch(RuntimeException ignored){return;}pending=false;}
        dispose();
    }
    private void dispose(){if(readback!=null){readback.close();readback=null;}if(target!=null){target.destroyBuffers();target=null;}}
}
