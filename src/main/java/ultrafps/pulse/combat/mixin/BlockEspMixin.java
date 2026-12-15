package ultrafps.pulse.combat.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.Module;
import ultrafps.pulse.combat.BlockEspSupport;
import ultrafps.pulse.gfx.Draw;

@Mixin(targets="ultrafps.pulse.mods.EspMods$BlockEsp", remap=false)
public abstract class BlockEspMixin {
    @Unique private BlockEspSupport pulse$blocks;
    @Inject(method="<init>",at=@At("RETURN"))
    private void pulse$init(CallbackInfo ci) { pulse$blocks=new BlockEspSupport((Module)(Object)this); }
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void pulse$tick(Minecraft mc,CallbackInfo ci) { pulse$blocks.tick(mc); ci.cancel(); }
    @Inject(method="overlay",at=@At("HEAD"),cancellable=true)
    private void pulse$overlay(Draw draw,Minecraft mc,float width,float height,CallbackInfo ci) { pulse$blocks.overlay(draw,mc); ci.cancel(); }
    @Inject(method="onEnable",at=@At("HEAD"))
    private void pulse$reset(CallbackInfo ci) { pulse$blocks.reset(); }
}
