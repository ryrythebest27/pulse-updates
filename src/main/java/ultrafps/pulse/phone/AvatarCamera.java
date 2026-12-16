package ultrafps.pulse.phone;

import java.awt.image.*;
import java.util.function.Consumer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.*;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.extract.LevelExtractor;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.combat.mixin.*;
import ultrafps.pulse.phone.call.*;

/** A persistent, small front scene. Never extracts or renders through the primary terrain renderer. */
public final class AvatarCamera {
    private static Scene scene,closing;
    private static Consumer<BufferedImage> consumer;
    private static int height=480;
    private static long wanted,last,retryAt,generation;
    private static boolean reported,invalid,reportedPending;
    private static final CameraReadbackState copies=new CameraReadbackState();
    private static double renderMs;
    public static long frames,createdScenes,closedScenes;
    public static boolean rendering;
    public static int pixelsWidth=224,pixelsHeight=480;
    private AvatarCamera(){}
    private static boolean streaming(){return PhoneHook.instance!=null&&PhoneHook.instance.avatar.v&&PhoneHook.inCall()&&fr.zeffut.mcphone.client.net.Calls.get().cameraOn();}
    public static boolean request(int pixels,Consumer<BufferedImage> callback){if(!streaming()||callback==null)return false;height=CallVideoPolicy.height(pixels);consumer=callback;wanted=System.currentTimeMillis();return true;}
    public static boolean isAuxiliary(Object object){return matches(scene,object)||matches(closing,object);}
    private static boolean matches(Scene value,Object object){return value!=null&&(value.game==object||value.level==object||value.extractor==object);}
    public static void invalidate(){invalid=true;generation++;}
    /** Also checked at GPU completion, since world/resource changes can precede the next extraction. */
    static boolean frameIsCurrent(long epoch,Object capturedWorld,Object currentWorld,boolean sameScene,boolean streaming){return epoch==generation&&!invalid&&capturedWorld!=null&&capturedWorld==currentWorld&&sameScene&&streaming;}
    public static LevelExtractor auxiliaryExtractor(){return scene==null?null:scene.extractor;}
    public static void forwardSectionDirty(int x,int y,int z){var mc=Minecraft.getInstance();if(rendering||scene==null||scene.detached||scene.world!=mc.level||mc.player==null)return;var center=mc.player.chunkPosition();if(Math.abs(x-center.x())>CallVideoPolicy.TERRAIN_RADIUS+1||Math.abs(z-center.z())>CallVideoPolicy.TERRAIN_RADIUS+1)return;Scene owner=scene;withSceneBindings(owner,()->owner.extractor.setSectionDirty(x,y,z));CameraTerrainAudit.dirtyForwards++;}
    public static void forwardDirtyArea(int x0,int y0,int z0,int x1,int y1,int z1){var mc=Minecraft.getInstance();if(rendering||scene==null||scene.detached||scene.world!=mc.level||mc.player==null)return;Scene owner=scene;var center=mc.player.chunkPosition();int radius=CallVideoPolicy.TERRAIN_RADIUS+1,minX=Math.max(center.x()-radius,net.minecraft.core.SectionPos.blockToSectionCoord(x0)),maxX=Math.min(center.x()+radius,net.minecraft.core.SectionPos.blockToSectionCoord(x1)),minZ=Math.max(center.z()-radius,net.minecraft.core.SectionPos.blockToSectionCoord(z0)),maxZ=Math.min(center.z()+radius,net.minecraft.core.SectionPos.blockToSectionCoord(z1)),minY=Math.max(owner.world.getMinSectionY(),net.minecraft.core.SectionPos.blockToSectionCoord(y0)),maxY=Math.min(owner.world.getMaxSectionY()-1,net.minecraft.core.SectionPos.blockToSectionCoord(y1));withSceneBindings(owner,()->{for(int z=minZ;z<=maxZ;z++)for(int x=minX;x<=maxX;x++)for(int y=minY;y<=maxY;y++){owner.extractor.setSectionDirty(x,y,z);CameraTerrainAudit.dirtyForwards++;}});}
    public static boolean readbackPending(){return copies.pending();}
    public static void close(){consumer=null;wanted=0;invalidate();if(scene!=null)scene.detachWorld();if(copies.pending()){
        // Stop Sodium's CPU workers even if no more frames will poll its readback callback.
        // Only release the copy's GPU resources after an explicit bounded completion wait.
        try(var fence=RenderSystem.getDevice().createCommandEncoder().createFence()){if(!fence.awaitCompletion(1_000_000_000L)){if(!reportedPending){reportedPending=true;Pulse.LOG.warn("Phone camera GPU copy is still pending; its world has detached and GPU cleanup is deferred");}return;}copies.cancelAfterFence();}
    }dispose();}
    private static void withSceneBindings(Scene owner,Runnable action){Minecraft mc=Minecraft.getInstance();var access=(PhoneCameraMinecraftAccess)(Object)mc;GameRenderer game=mc.gameRenderer;LevelRenderer level=mc.levelRenderer;LevelExtractor extractor=mc.levelExtractor;boolean wasRendering=rendering;Scene wasClosing=closing;try{rendering=true;closing=owner;access.pulse$cameraRenderer(owner.game);if(owner.level!=null)access.pulse$cameraLevelRenderer(owner.level);if(owner.extractor!=null)access.pulse$cameraExtractor(owner.extractor);action.run();}finally{access.pulse$cameraRenderer(game);access.pulse$cameraLevelRenderer(level);access.pulse$cameraExtractor(extractor);rendering=wasRendering;closing=wasClosing;}}
    private static void dispose(){Scene old=scene;scene=null;if(old!=null){closing=old;try{old.close();closedScenes++;}finally{closing=null;}}invalid=false;renderMs=0;}
    public static void capture(GameRenderer primary,DeltaTracker delta,boolean advance){
        if(rendering)return;
        long now=System.currentTimeMillis();Minecraft mc=Minecraft.getInstance();
        if(!streaming()||mc.player==null||mc.level==null||consumer==null||now-wanted>500){if(scene!=null)close();return;}
        if(scene!=null&&scene.world!=mc.level&&!invalid)invalidate();
        if(scene!=null&&invalid){if(copies.pending())return;dispose();}
        if(!advance||!mc.isGameLoadFinished()||!primary.gameRenderState().shouldRenderLevel||copies.pending()||now<retryAt)return;
        var calls=fr.zeffut.mcphone.client.net.Calls.get();boolean group=calls.current()!=null&&calls.current().group();
        if(now-last<CallVideoPolicy.interval(calls.direct(),group,renderMs))return;
        last=now;long started=System.nanoTime();GameRenderer oldGame=mc.gameRenderer;LevelRenderer oldLevel=mc.levelRenderer;LevelExtractor oldExtractor=mc.levelExtractor;
        PhoneCameraMinecraftAccess access=(PhoneCameraMinecraftAccess)(Object)mc;int h=height,w=CallVideoPolicy.width(h);pixelsWidth=w;pixelsHeight=h;
        try{
            rendering=true;
            if(scene==null){invalid=false;scene=new Scene(mc,access,w,h);createdScenes++;}
            access.pulse$cameraRenderer(scene.game);access.pulse$cameraLevelRenderer(scene.level);access.pulse$cameraExtractor(scene.extractor);
            scene.resize(w,h);scene.updates.collect(mc.level.getChunkSource(),scene.world);scene.game.tick();scene.game.mainCamera().update(delta);
            var rendererAccess=(PhoneWorldRendererAccess)(Object)scene.game;var state=scene.game.gameRenderState();state.shouldRenderLevel=true;
            rendererAccess.pulse$window();rendererAccess.pulse$options();rendererAccess.pulse$lightExtractor().extract(state.lightmapRenderState,1);
            rendererAccess.pulse$camera(delta,delta.getGameTimeDeltaPartialTick(false));
            // Fabric normally prepares this at GameRenderer.extract HEAD. This independent scene
            // deliberately bypasses GUI extraction, so preserve that contract before mod callbacks.
            CameraFabricContext.extract((net.fabricmc.fabric.impl.client.rendering.LevelRendererExtensions)scene.extractor,delta,()->scene.extractor.extract(delta,scene.game.mainCamera(),delta.getGameTimeDeltaPartialTick(false)));
            scene.updates.apply(state.levelRenderState.chunkLoadingRenderState);scene.game.render();
            readback(scene,w,h,consumer,generation);
        }catch(Exception failure){retryAt=now+2000;invalid=true;if(!reported){reported=true;Pulse.LOG.warn("Independent phone camera could not render",failure);}}
        finally{access.pulse$cameraRenderer(oldGame);access.pulse$cameraLevelRenderer(oldLevel);access.pulse$cameraExtractor(oldExtractor);rendering=false;renderMs=renderMs==0?(System.nanoTime()-started)/1e6:renderMs*.8+(System.nanoTime()-started)/1e6*.2;}
    }
    public static void copyChunkUpdates(net.minecraft.client.multiplayer.ClientChunkCache cache){if(scene!=null&&!rendering)scene.updates.collect(cache,scene.world);}
    private static void readback(Scene owner,int w,int h,Consumer<BufferedImage> callback,long epoch){
        if(owner.readback==null)owner.readback=RenderSystem.getDevice().createBuffer(()->"Pulse independent call readback",GpuBuffer.USAGE_MAP_READ|GpuBuffer.USAGE_COPY_DST,(long)w*h*4);
        GpuBuffer pixels=owner.readback;long ticket=copies.begin();
        try{RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(owner.game.mainRenderTarget().getColorTexture(),pixels,0L,()->{
            try{
                if(!copies.current(ticket)||!frameIsCurrent(epoch,owner.world,Minecraft.getInstance().level,scene==owner,streaming()))return;
                BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);int[] rgb=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
                try(GpuBufferSlice.MappedView view=pixels.map(true,false)){
                    var data=view.data();
                    for(int y=0;y<h;y++)for(int x=0;x<w;x++){int o=((h-1-y)*w+x)*4;rgb[y*w+x]=((data.get(o)&255)<<16)|((data.get(o+1)&255)<<8)|(data.get(o+2)&255);}
                }
                // A callback may end the call; no mapped GPU view remains open while it runs.
                if(copies.current(ticket)&&frameIsCurrent(epoch,owner.world,Minecraft.getInstance().level,scene==owner,streaming())){frames++;callback.accept(image);}
            }catch(Exception failure){if(!reported){reported=true;Pulse.LOG.warn("Independent phone camera readback failed",failure);}}
            finally{if(copies.finish(ticket)&&(invalid||consumer==null))dispose();}
        },0);}catch(RuntimeException failure){copies.finish(ticket);throw failure;}
    }
    private static final class Scene implements AutoCloseable {
        final ClientLevel world;final GameRenderer game;LevelRenderer level;LevelExtractor extractor;final CameraChunkUpdates updates=new CameraChunkUpdates();GpuBuffer readback;boolean detached,closed;
        Scene(Minecraft mc,PhoneCameraMinecraftAccess access,int width,int height){
            world=mc.level;game=new GameRenderer(mc,new FirstPersonHandsAndItemsRenderer(mc),mc.getModelManager(),mc.getItemModelResolver());access.pulse$cameraRenderer(game);
            try{level=new LevelRenderer(mc.getEntityRenderDispatcher(),mc.getBlockEntityRenderDispatcher(),mc.getModelManager(),mc.getTextureManager(),mc.getAtlasManager(),mc.getShaderManager(),game,width,height);
            extractor=new LevelExtractor(mc,game.gameRenderState().levelRenderState,level);access.pulse$cameraLevelRenderer(level);access.pulse$cameraExtractor(extractor);game.mainCamera().setLevel(world);game.mainCamera().setEntity(mc.player);extractor.setLevel(world);extractor.onResourceManagerReload(mc.getResourceManager());updates.initialize(world,mc.player.chunkPosition());}catch(RuntimeException failure){try{close();}catch(RuntimeException cleanup){failure.addSuppressed(cleanup);}throw failure;}
        }
        void resize(int width,int height){RenderTarget target=game.mainRenderTarget();if(target.width==width&&target.height==height)return;if(readback!=null){readback.close();readback=null;}game.resize(width,height);}
        private void detachBound(){if(detached)return;if(extractor!=null)extractor.setLevel(null);detached=true;}
        void detachWorld(){if(!detached)withSceneBindings(this,this::detachBound);}
        @Override public void close(){if(closed)return;closed=true;withSceneBindings(this,()->{try{detachBound();}finally{try{if(readback!=null){readback.close();readback=null;}}finally{try{if(level!=null)level.close();}finally{game.close();}}}});}
    }
}
