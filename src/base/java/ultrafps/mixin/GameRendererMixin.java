/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.GameRenderer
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

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.MotionBlur;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.Pulse;

@Mixin(value={GameRenderer.class})
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private List<Identifier> requestedPostEffects;
    @Unique
    private static final Identifier BLOOM_VIVID = Identifier.fromNamespaceAndPath((String)"ultrafps", (String)"cinematic_bloom_vivid");
    @Unique
    private static final Identifier BLOOM = Identifier.fromNamespaceAndPath((String)"ultrafps", (String)"cinematic_bloom");
    @Unique
    private static final Identifier VIVID = Identifier.fromNamespaceAndPath((String)"ultrafps", (String)"cinematic_vivid");
    @Unique
    private static final Identifier MOTION_BLUR = Identifier.fromNamespaceAndPath((String)"ultrafps", (String)"motion_blur");

    @Inject(method={"update"}, at={@At(value="TAIL")})
    private void ultrafps$addEffects(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.bloom && UltraFpsConfig.vividColors) {
            this.requestedPostEffects.add(BLOOM_VIVID);
        } else if (UltraFpsConfig.bloom) {
            this.requestedPostEffects.add(BLOOM);
        } else if (UltraFpsConfig.vividColors) {
            this.requestedPostEffects.add(VIVID);
        }
        Pulse.frame(Minecraft.getInstance());
        if (UltraFpsConfig.motionBlur) {
            if (MotionBlur.update(Minecraft.getInstance())) {
                this.requestedPostEffects.add(MOTION_BLUR);
            }
        } else {
            MotionBlur.reset();
        }
    }
}

