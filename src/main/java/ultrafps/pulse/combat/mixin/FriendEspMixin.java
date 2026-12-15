package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.combat.Friends;
import ultrafps.pulse.combat.UtilityModules;
import ultrafps.pulse.gfx.Draw;

@Mixin(targets = "ultrafps.pulse.mods.EspMods$EntityEsp", remap = false)
public abstract class FriendEspMixin {
    @Inject(method = "colorFor", at = @At("RETURN"), cancellable = true)
    private void pulse$friendColor(Minecraft mc, Entity entity, CallbackInfoReturnable<Integer> ci) {
        if (ci.getReturnValue() != 0 && Friends.isFriend(entity)) ci.setReturnValue(UtilityModules.friends.color.get());
    }
    @ModifyArgs(method = "tracer", at = @At(value = "INVOKE", target = "Lultrafps/pulse/gfx/Draw;line(FFFFFI)V", ordinal = 1))
    private void pulse$friendTracer(Args args, Draw draw, Minecraft mc, LivingEntity target, int color, float partial, float width, float height) {
        if (Friends.isFriend(target)) args.set(5, ((int)args.get(5) & 0xff000000) | (UtilityModules.friends.color.get() & 0xffffff));
    }
    @ModifyArgs(method = "tracer", at = @At(value = "INVOKE", target = "Lultrafps/pulse/gfx/Draw;fill(FFFFI)V"))
    private void pulse$friendMarker(Args args, Draw draw, Minecraft mc, LivingEntity target, int color, float partial, float width, float height) {
        if (Friends.isFriend(target)) args.set(4, ((int)args.get(4) & 0xff000000) | (UtilityModules.friends.color.get() & 0xffffff));
    }
}
