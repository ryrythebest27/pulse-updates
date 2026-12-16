package ultrafps.pulse.ascension;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** A real image glyph, with a serializable font ID and no inherited name formatting. */
public final class PulseBadgeText {
    public static final String GLYPH="\uE001";
    public static final FontDescription.Resource FONT=new FontDescription.Resource(Identifier.fromNamespaceAndPath("pulse","badge"));
    private static final Style ICON_STYLE=Style.EMPTY.withFont(FONT).withColor(0xffffff)
        .withBold(false).withItalic(false).withUnderlined(false).withStrikethrough(false).withObfuscated(false);
    private PulseBadgeText(){}

    /** The attachment is larger than Minecraft's 256px bitmap-font pages. Resolve
     * only our named font through its existing GUI sprite; components still carry
     * the ordinary Resource descriptor that survives their standard codec. */
    public static FontDescription renderFont(FontDescription description){
        return FONT.equals(description)?new FontDescription.AtlasSprite(net.minecraft.data.AtlasIds.GUI,
            Identifier.fromNamespaceAndPath("pulse","badge")):description;
    }

    public static boolean prefixed(Component text){
        if(text==null)return false;
        // A server's private-use glyph in another font is not our icon.
        return text.<Boolean>visit((style,value)->value.isEmpty()?Optional.empty():
            Optional.of(value.startsWith(GLYPH)&&FONT.equals(style.getFont())),Style.EMPTY).orElse(false);
    }
    public static Component prepend(Component name){
        if(name==null)return Component.empty();
        if(prefixed(name))return name;
        return Component.empty().append(Component.literal(GLYPH).withStyle(ICON_STYLE))
            .append(Component.literal(" ")).append(name.copy());
    }
}
