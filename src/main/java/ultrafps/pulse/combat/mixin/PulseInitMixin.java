package ultrafps.pulse.combat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.combat.CombatModules;

@Mixin(value = Pulse.class, remap = false)
public abstract class PulseInitMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private static void pulseCombat$omitRetired(Module module, CallbackInfoReturnable<Module> ci) {
        // Skip every registry before saved settings load. Legacy movement helper
        // references remain initialized, but these modules receive no ticks/keys.
        if (module.id.equals("speed") || module.id.equals("bunnyhop") || module.id.equals("orbitstrafe"))
            ci.setReturnValue(module);
    }
    @Inject(method = "init", at = @At(value = "INVOKE", target = "Lultrafps/pulse/Pulse;load()V"))
    private static void pulseCombat$register(CallbackInfo ci) {
        CombatModules.register();
    }
    @Inject(method = "load", at = @At("RETURN"))
    private static void pulseCombat$migrate(CallbackInfo ci) {
        ultrafps.pulse.combat.SettingsMigration.migrate(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pulse.properties"));
    }
}
