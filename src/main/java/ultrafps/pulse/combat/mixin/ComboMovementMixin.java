package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.CooldownSpacing;
@Mixin(KeyboardInput.class)
public abstract class ComboMovementMixin extends ClientInput {
    @Inject(method="tick",at=@At("TAIL"))
    private void pulse$comboMovement(CallbackInfo ci){var movement=CooldownSpacing.input(Minecraft.getInstance(),moveVector);if(movement==null)return;
        moveVector=movement;keyPresses=new Input(movement.y>.05,movement.y<-.05,movement.x>.05,movement.x<-.05,keyPresses.jump(),keyPresses.shift(),false);
    }
}
