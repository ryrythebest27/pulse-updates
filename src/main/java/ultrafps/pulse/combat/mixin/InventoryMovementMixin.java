package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.InventoryMovement;

@Mixin(KeyboardInput.class)
public abstract class InventoryMovementMixin extends ClientInput {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void pulse$inventoryKeys(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        Input keys = InventoryMovement.readMenuInput(mc, InventoryMovement::physical);
        if (keys == null) return;
        keyPresses = keys;
        float forward = (keyPresses.forward() ? 1 : 0) - (keyPresses.backward() ? 1 : 0);
        float left = (keyPresses.left() ? 1 : 0) - (keyPresses.right() ? 1 : 0);
        moveVector = new Vec2(left, forward).normalized();
        ci.cancel();
    }
}
