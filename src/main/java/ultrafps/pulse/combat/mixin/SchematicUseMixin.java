package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.Schematics;

@Mixin(Minecraft.class)
public abstract class SchematicUseMixin {
    @Shadow private int rightClickDelay;
    @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
    private void pulse$easyPlace(CallbackInfo ci){
        var module=Schematics.instance;
        if(module!=null&&module.easyClick((Minecraft)(Object)this)){rightClickDelay=4;ci.cancel();}
    }
}
