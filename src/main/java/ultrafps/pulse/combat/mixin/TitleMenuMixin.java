package ultrafps.pulse.combat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TitleScreen.class)
public class TitleMenuMixin {
    @ModifyExpressionValue(method="init",at=@At(value="FIELD",target="Lnet/minecraft/client/gui/screens/TitleScreen;COPYRIGHT_TEXT:Lnet/minecraft/network/chat/Component;"))
    private Component pulse$footer(Component original){return Component.literal("pulse.");}
}
