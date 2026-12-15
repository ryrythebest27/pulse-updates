/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.buffers.Std140Builder
 *  com.mojang.blaze3d.framegraph.FrameGraphBuilder
 *  com.mojang.blaze3d.pipeline.RenderTarget
 *  com.mojang.blaze3d.resource.ResourceHandle
 *  com.mojang.renderpearl.api.buffers.GpuBuffer
 *  com.mojang.renderpearl.api.buffers.GpuBufferSlice
 *  com.mojang.renderpearl.api.buffers.GpuBufferSlice$MappedView
 *  net.minecraft.client.renderer.MappableRingBuffer
 *  net.minecraft.client.renderer.PostPass
 *  net.minecraft.resources.Identifier
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import java.util.Map;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.MotionBlur;

@Mixin(value={PostPass.class})
public abstract class PostPassMixin {
    @Shadow
    @Final
    private Map<String, GpuBuffer> customUniforms;
    @Unique
    private MappableRingBuffer ultrafps$motionUbo;
    @Unique
    private GpuBuffer ultrafps$jsonUbo;
    @Unique
    private boolean ultrafps$checked;

    @Inject(method={"addToFrame"}, at={@At(value="HEAD")})
    private void ultrafps$feedMotionBlur(FrameGraphBuilder frameGraphBuilder, Map<Identifier, ResourceHandle<RenderTarget>> map, GpuBufferSlice gpuBufferSlice, CallbackInfo callbackInfo) {
        MappableRingBuffer mappableRingBuffer;
        if (!this.ultrafps$checked) {
            this.ultrafps$checked = true;
            GpuBuffer original = this.customUniforms.get("UltraMotionBlur");
            if (original != null) {
                this.ultrafps$jsonUbo = original;
                this.ultrafps$motionUbo = new MappableRingBuffer(() -> "UltraFPS motion blur", 130, 16);
            }
        }
        if ((mappableRingBuffer = this.ultrafps$motionUbo) == null) {
            return;
        }
        mappableRingBuffer.rotate();
        GpuBuffer gpuBuffer = mappableRingBuffer.currentBuffer();
        try (GpuBufferSlice.MappedView mappedView = gpuBuffer.map(false, true);){
            Std140Builder.intoBuffer((ByteBuffer)mappedView.data()).putVec2(MotionBlur.velocityX(), MotionBlur.velocityY());
        }
        this.customUniforms.put("UltraMotionBlur", gpuBuffer);
    }

    @Inject(method={"close"}, at={@At(value="HEAD")})
    private void ultrafps$closeMotionBlur(CallbackInfo callbackInfo) {
        if (this.ultrafps$motionUbo != null) {
            this.customUniforms.put("UltraMotionBlur", this.ultrafps$jsonUbo);
            this.ultrafps$motionUbo.close();
            this.ultrafps$motionUbo = null;
        }
    }
}

