package ultrafps.pulse.combat.mixin;
import net.minecraft.client.gui.components.ChatComponent;import net.minecraft.network.chat.*;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;import ultrafps.pulse.ascension.PersistentChat;
@Mixin(ChatComponent.class)
public class PersistentChatMixin {
 @ModifyConstant(method="addRecentChat",constant=@Constant(intValue=100))
 private int pulse$unlimited(int original){return Integer.MAX_VALUE;}
 @Inject(method="addMessage",at=@At("TAIL"))
 private void pulse$record(Component content,MessageSignature signature,net.minecraft.client.multiplayer.chat.GuiMessageSource source,net.minecraft.client.multiplayer.chat.GuiMessageTag tag,CallbackInfo ci){PersistentChat.remember(content);}
}

