/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.multiplayer.ClientLevel
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFpsConfig;

@Mixin(value={ClientLevel.class})
public abstract class ClientLevelMixin {
    @Inject(method={"tickWeatherEffects"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipWeatherEffects(CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideWeather) {
            callbackInfo.cancel();
        }
    }
}

