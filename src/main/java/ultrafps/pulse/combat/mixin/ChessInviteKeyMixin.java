package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;import net.minecraft.client.KeyboardHandler;import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.chess.ChessClient;
@Mixin(value=KeyboardHandler.class,priority=1600)
public class ChessInviteKeyMixin {
 @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
 private void pulse$invite(long handle,int action,KeyEvent event,CallbackInfo ci){if(handle==Minecraft.getInstance().getWindow().handle()&&action==1&&ultrafps.pulse.phone.PhoneHook.key(event.key())){ci.cancel();return;}var chess=ChessClient.instance;if(chess==null||ChessClient.invite==null||handle!=Minecraft.getInstance().getWindow().handle()||action!=1)return;if(event.key()==chess.accept.v){ChessClient.respond(true);ci.cancel();}else if(event.key()==chess.decline.v){ChessClient.respond(false);ci.cancel();}}
}
