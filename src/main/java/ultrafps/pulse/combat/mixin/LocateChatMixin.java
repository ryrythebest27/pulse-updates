package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.SeedFinder;
@Mixin(ClientPacketListener.class)
public class LocateChatMixin {
    @Inject(method="sendChat",at=@At("HEAD"),cancellable=true)
    private void pulse$locate(String message,CallbackInfo ci){
        if(SeedFinder.owns(message)){ci.cancel();SeedFinder.handle(Minecraft.getInstance(),message);}
    }
}
