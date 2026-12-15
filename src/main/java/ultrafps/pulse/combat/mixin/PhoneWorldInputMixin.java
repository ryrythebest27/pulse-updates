package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import ultrafps.pulse.phone.PhoneHook;
@Mixin(Minecraft.class)
public abstract class PhoneWorldInputMixin {
    @WrapMethod(method="startAttack")
    private boolean pulse$phoneAttack(Operation<Boolean> original){PhoneHook.worldInput++;try{return original.call();}finally{PhoneHook.worldInput--;}}
    @WrapMethod(method="continueAttack")
    private void pulse$phoneMining(boolean down,Operation<Void> original){PhoneHook.worldInput++;try{original.call(down);}finally{PhoneHook.worldInput--;}}
    @WrapMethod(method="startUseItem")
    private void pulse$phoneUse(Operation<Void> original){PhoneHook.worldInput++;try{original.call();}finally{PhoneHook.worldInput--;}}
}
