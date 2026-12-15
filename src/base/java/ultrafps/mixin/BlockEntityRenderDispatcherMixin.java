/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher
 *  net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
 *  net.minecraft.client.renderer.feature.ModelFeatureRenderer$CrumblingOverlay
 *  net.minecraft.core.BlockPos
 *  net.minecraft.world.level.block.entity.BeaconBlockEntity
 *  net.minecraft.world.level.block.entity.BlockEntity
 *  net.minecraft.world.level.block.entity.StructureBlockEntity
 *  net.minecraft.world.level.block.entity.TestInstanceBlockEntity
 *  net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity
 *  net.minecraft.world.phys.Vec3
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;

@Mixin(value={BlockEntityRenderDispatcher.class})
public abstract class BlockEntityRenderDispatcherMixin {
    @Shadow
    private Vec3 cameraPos;

    @Inject(method={"tryExtractRenderState"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$cullFarBlockEntities(BlockEntity blockEntity, float f, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay, boolean bl, CallbackInfoReturnable<BlockEntityRenderState> callbackInfoReturnable) {
        double d;
        double d2;
        Vec3 vec3 = this.cameraPos;
        if (vec3 == null || crumblingOverlay != null) {
            return;
        }
        if (blockEntity instanceof BeaconBlockEntity && UltraFpsConfig.hideBeaconBeams) {
            callbackInfoReturnable.setReturnValue(null);
            return;
        }
        if (blockEntity instanceof BeaconBlockEntity || blockEntity instanceof TheEndGatewayBlockEntity || blockEntity instanceof StructureBlockEntity || blockEntity instanceof TestInstanceBlockEntity) {
            return;
        }
        BlockPos blockPos = blockEntity.getBlockPos();
        double d3 = (double)blockPos.getX() + 0.5 - vec3.x;
        if (d3 * d3 + (d2 = (double)blockPos.getY() + 0.5 - vec3.y) * d2 + (d = (double)blockPos.getZ() + 0.5 - vec3.z) * d > UltraFps.blockEntityDistSq) {
            callbackInfoReturnable.setReturnValue(null);
        }
    }
}

