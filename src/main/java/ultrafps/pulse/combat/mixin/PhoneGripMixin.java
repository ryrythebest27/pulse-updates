package ultrafps.pulse.combat.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.PhoneHook;
/** Mirror only the arm geometry. The phone's screen never gets mirrored text. */
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.PhoneRenderer",remap=false)
public abstract class PhoneGripMixin {
    @Inject(method="submitArm",at=@At("HEAD"))
    private static void pulse$leftGrip(PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector collector,net.minecraft.client.player.AbstractClientPlayer player,int light,CallbackInfo ci){pose.pushPose();if(PhoneHook.leftPhone())pose.scale(-1,1,1);}
    @Inject(method="submitArm",at=@At("RETURN"))
    private static void pulse$restoreGrip(PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector collector,net.minecraft.client.player.AbstractClientPlayer player,int light,CallbackInfo ci){pose.popPose();}
}
