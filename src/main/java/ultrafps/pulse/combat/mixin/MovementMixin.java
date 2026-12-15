package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.MovementModules;
import ultrafps.pulse.combat.FunExtras;
import ultrafps.pulse.combat.EndCombatModules;
@Mixin(LocalPlayer.class)
public class MovementMixin {
    @WrapMethod(method="move")
    private void pulse$move(MoverType type, Vec3 delta, Operation<Void> original) {
        LocalPlayer player=(LocalPlayer)(Object)this;
        Vec3 motion=MovementModules.movement(player,type,delta);
        if(type==MoverType.SELF&&MovementModules.available(net.minecraft.client.Minecraft.getInstance(),player))motion=EndCombatModules.constrain(player,ultrafps.pulse.combat.SuperSpear.movement(player,ultrafps.pulse.combat.ProjectileBoosts.movement(player,FunExtras.movement(player,motion))));
        if(type==MoverType.SELF)motion=ultrafps.pulse.combat.Spider.movement(player,motion);
        original.call(type,motion);
    }
    @Inject(method="aiStep", at=@At(value="INVOKE", target="Lnet/minecraft/client/player/ClientInput;tick()V", shift=At.Shift.AFTER))
    private void pulse$jump(CallbackInfo ci) { MovementModules.inputTick((LocalPlayer)(Object)this); }
}
