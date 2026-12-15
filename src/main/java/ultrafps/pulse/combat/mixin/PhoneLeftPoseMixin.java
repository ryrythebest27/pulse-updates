package ultrafps.pulse.combat.mixin;
import fr.zeffut.mcphone.client.PhoneState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import ultrafps.pulse.phone.PhoneHook;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.PhoneRenderer",remap=false)
public abstract class PhoneLeftPoseMixin {
    @ModifyArg(method="render",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",ordinal=0),index=0)
    private static float pulse$offhandPhone(float x){return PhoneHook.leftPhone()?-x:x;}
    @ModifyArg(method="render",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/compat/Pose;rot(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/math/Axis;F)V",ordinal=0),index=2)
    private static float pulse$mirrorYaw(float angle){return PhoneHook.leftPhone()?-angle:angle;}
    @ModifyArg(method="render",at=@At(value="INVOKE",target="Lfr/zeffut/mcphone/compat/Pose;rot(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/math/Axis;F)V",ordinal=2),index=2)
    private static float pulse$mirrorLean(float angle){return PhoneHook.leftPhone()?-angle:angle;}
}
