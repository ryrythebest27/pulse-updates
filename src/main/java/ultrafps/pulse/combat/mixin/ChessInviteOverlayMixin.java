package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;import net.minecraft.client.gui.Gui;import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.chess.ChessClient;
@Mixin(Gui.class)
public class ChessInviteOverlayMixin {
 @Inject(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;applyCursor(Lcom/mojang/blaze3d/platform/Window;)V"))
 private void pulse$invite(DeltaTracker tracker,boolean level,boolean loaded,CallbackInfo ci,@Local GuiGraphicsExtractor graphics){if(loaded){ChessClient.overlay(graphics);ultrafps.pulse.phone.PhoneHook.overlay(graphics);ultrafps.pulse.combat.AttributeSwap.overlay(graphics);ultrafps.pulse.phone.clips.ClipsClient.overlay(graphics);}}
}
