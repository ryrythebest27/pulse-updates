package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.Macros;
@Mixin(Minecraft.class)
public class MacroModifiersMixin {
    @Inject(method="hasShiftDown",at=@At("HEAD"),cancellable=true)
    private void pulse$shift(CallbackInfoReturnable<Boolean> ci){override(ci,3);}
    @Inject(method="hasControlDown",at=@At("HEAD"),cancellable=true)
    private void pulse$control(CallbackInfoReturnable<Boolean> ci){override(ci,192);}
    @Inject(method="hasAltDown",at=@At("HEAD"),cancellable=true)
    private void pulse$alt(CallbackInfoReturnable<Boolean> ci){override(ci,768);}
    private static void override(CallbackInfoReturnable<Boolean> ci,int mask){var m=Macros.instance;if(m!=null&&(m.playing()||m.synthetic))ci.setReturnValue((m.modifiers&mask)!=0);}
}
