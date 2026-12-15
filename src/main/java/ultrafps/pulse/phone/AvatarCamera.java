package ultrafps.pulse.phone;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.*;
import net.minecraft.client.*;
import net.minecraft.client.renderer.GameRenderer;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.combat.mixin.PhoneWorldRendererAccess;

/** A bounded front-camera world pass, restored before normal gameplay extraction. */
public final class AvatarCamera {
    private static TextureTarget target;
    private static Consumer<BufferedImage> consumer;
    private static int height=480;
    private static long wanted,last;
    private static boolean pending,reported;
    public static long frames;
    public static boolean rendering;
    public static int pixelsWidth=225,pixelsHeight=480;
    private AvatarCamera(){}
    public static boolean request(int pixels,Consumer<BufferedImage> callback){if(PhoneHook.instance==null||!PhoneHook.instance.avatar.v)return false;height=Math.max(216,Math.min(640,pixels));consumer=callback;wanted=System.currentTimeMillis();return true;}
    public static void capture(GameRenderer renderer,DeltaTracker delta,boolean advance){
        long now=System.currentTimeMillis();Minecraft mc=Minecraft.getInstance();
        if(PhoneHook.instance==null||!PhoneHook.instance.avatar.v||rendering||!advance||mc.player==null||mc.level==null||!mc.isGameLoadFinished()||!renderer.gameRenderState().shouldRenderLevel||consumer==null||now-wanted>500||now-last<120||pending)return;
        if(PhoneHook.inCall()&&!fr.zeffut.mcphone.client.net.Calls.get().cameraOn())return;
        last=now;int h=height,w=(int)(h*280.0/597.0);
        RenderTarget original=renderer.mainRenderTarget();CameraType previous=mc.options.getCameraType();
        var access=(PhoneWorldRendererAccess)(Object)renderer;
        try{
            if(target==null||target.width!=w||target.height!=h){if(target!=null)target.destroyBuffers();target=new TextureTarget("Pulse call camera",w,h,GpuFormat.RGBA8_UNORM,GpuFormat.D32_FLOAT);}
            pixelsWidth=w;pixelsHeight=h;rendering=true;
            access.pulse$target(target);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            renderer.mainCamera().update(delta);
            access.pulse$window();access.pulse$options();access.pulse$camera(delta,delta.getGameTimeDeltaPartialTick(false));
            mc.levelExtractor.extract(delta,renderer.mainCamera(),delta.getGameTimeDeltaPartialTick(false));
            renderer.render();
            readback(w,h,consumer);
        }catch(Exception e){if(!reported){reported=true;Pulse.LOG.warn("Front call camera could not render",e);}}
        finally{access.pulse$target(original);mc.options.setCameraType(previous);rendering=false;renderer.mainCamera().update(delta);}
    }
    private static void readback(int w,int h,Consumer<BufferedImage> callback){
        GpuBuffer pixels=RenderSystem.getDevice().createBuffer(()->"Pulse call camera readback",GpuBuffer.USAGE_MAP_READ|GpuBuffer.USAGE_COPY_DST,(long)w*h*4);pending=true;
        RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target.getColorTexture(),pixels,0L,()->{
            try(GpuBufferSlice.MappedView view=pixels.map(true,false)){
                var data=view.data();BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){int o=((h-1-y)*w+x)*4;image.setRGB(x,y,((data.get(o)&255)<<16)|((data.get(o+1)&255)<<8)|(data.get(o+2)&255));}
                frames++;callback.accept(image);
            }catch(Exception e){if(!reported){reported=true;Pulse.LOG.warn("Front call camera could not read its frame",e);}}finally{pending=false;pixels.close();}
        },0);
    }
}
