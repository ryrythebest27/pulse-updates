package ultrafps.pulse.combat.mixin;
import ultrafps.pulse.mods.SurvivalMods;import ultrafps.pulse.ascension.PersistentChat;import net.minecraft.network.chat.Component;import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=SurvivalMods.class,remap=false)
public class UnlimitedChatMixin {
 @Inject(method="chatHistory",at=@At("HEAD"),cancellable=true)
 private static void pulse$unlimited(int original,CallbackInfoReturnable<Integer> ci){ci.setReturnValue(Integer.MAX_VALUE);}
 @WrapMethod(method="stampChat")
 private static Component pulse$restore(Component original,Operation<Component> operation){return PersistentChat.restoring?original:operation.call(original);}
}
