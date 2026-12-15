package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import ultrafps.pulse.combat.SpinAssist;
@Mixin(MouseHandler.class)
public class SpinAssistMouseMixin {
    @ModifyArgs(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void pulse$catch(Args args){var motion=SpinAssist.mouse(Minecraft.getInstance(),args.get(0),args.get(1));args.set(0,motion.yaw());args.set(1,motion.pitch());}
}
