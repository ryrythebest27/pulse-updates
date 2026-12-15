package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import ultrafps.pulse.combat.AttributeSwap;
@Mixin(Minecraft.class)
public class AttributeSwingMixin {
    @WrapMethod(method="startAttack")
    private boolean pulse$airCycle(Operation<Boolean> original){var cycle=AttributeSwap.manualAir(Minecraft.getInstance());try{return original.call();}finally{if(cycle!=null)cycle.close();}}
}
