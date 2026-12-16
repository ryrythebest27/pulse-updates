package ultrafps.pulse.combat.mixin;

import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ultrafps.pulse.ascension.PulseBadgeText;

/** Keep badge components serializable while drawing their full-color atlas image. */
@Mixin(targets="net.minecraft.client.gui.font.FontManager$CachedFontProvider")
public abstract class PulseBadgeFontMixin {
    @ModifyVariable(method="getGlyphSource",at=@At("HEAD"),argsOnly=true)
    private FontDescription pulse$badgeImage(FontDescription description){return PulseBadgeText.renderFont(description);}
}
