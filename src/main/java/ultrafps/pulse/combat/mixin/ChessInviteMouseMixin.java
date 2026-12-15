package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;import net.minecraft.client.MouseHandler;import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.chess.ChessClient;
@Mixin(value=MouseHandler.class,priority=1600)
public class ChessInviteMouseMixin {
 @Inject(method="onButton",at=@At("HEAD"),cancellable=true)
 private void pulse$invite(long handle,MouseButtonInfo button,int action,CallbackInfo ci){Minecraft mc=Minecraft.getInstance();if(handle==mc.getWindow().handle()&&action==1&&button.button()==1&&(ultrafps.pulse.phone.PhoneHook.click(mc.mouseHandler.getScaledXPos(mc.getWindow()),mc.mouseHandler.getScaledYPos(mc.getWindow()))||ChessClient.overlayClick(mc.mouseHandler.getScaledXPos(mc.getWindow()),mc.mouseHandler.getScaledYPos(mc.getWindow()))))ci.cancel();}
}
