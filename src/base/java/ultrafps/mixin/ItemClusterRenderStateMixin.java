/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.entity.state.ItemClusterRenderState
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.UltraFpsConfig;

@Mixin(value={ItemClusterRenderState.class})
public abstract class ItemClusterRenderStateMixin {
    @Inject(method={"getRenderedAmount"}, at={@At(value="HEAD")}, cancellable=true)
    private static void ultrafps$oneModel(int n, CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if (UltraFpsConfig.singleItemModels && n > 0) {
            callbackInfoReturnable.setReturnValue(1);
        }
    }
}

