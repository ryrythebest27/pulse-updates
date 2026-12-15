package ultrafps.pulse.combat.mixin;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.AvatarCamera;
@Mixin(GuiRenderer.class)
public abstract class PhoneCameraGuiMixin {
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void pulse$worldOnly(CallbackInfo ci){if(AvatarCamera.rendering)ci.cancel();}
}
