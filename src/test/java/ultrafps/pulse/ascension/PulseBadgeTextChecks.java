package ultrafps.pulse.ascension;

import com.mojang.serialization.JsonOps;
import java.util.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;

/** Component checks use Minecraft's real font/style codec, without starting a client. */
public final class PulseBadgeTextChecks {
    private static int checks;
    private static void check(boolean ok,String description){if(!ok)throw new AssertionError(description);checks++;}
    public static void main(String[] ignored){
        net.minecraft.SharedConstants.tryDetectVersion();net.minecraft.server.Bootstrap.bootStrap();
        Component name=Component.literal("[Team] ").withStyle(s->s.withColor(0x22ff55))
            .append(Component.literal("PlayerOne").withStyle(s->s.withBold(true).withItalic(true).withObfuscated(true)));
        String before=name.toString();Component tagged=PulseBadgeText.prepend(name);
        check(tagged.getString().equals("\uE001 [Team] PlayerOne"),"One glyph and space precede the original name");
        check(name.toString().equals(before),"Name tree is never mutated");
        check(PulseBadgeText.prefixed(tagged),"Resource-font badge is recognized");
        check(PulseBadgeText.prepend(tagged)==tagged,"Repeated hooks do not stack badges");
        List<Component> flat=tagged.toFlatList();Component icon=flat.stream().filter(c->c.getString().equals("\uE001")).findFirst().orElseThrow();
        Style style=icon.getStyle();check(style.getFont().equals(PulseBadgeText.FONT),"Logo uses its serializable named font");
        check(style.getColor().getValue()==0xffffff,"Image is not tinted by team color");
        check(!style.isBold()&&!style.isItalic()&&!style.isObfuscated()&&!style.isUnderlined()&&!style.isStrikethrough(),"Logo cannot inherit name effects");
        Component player=flat.stream().filter(c->c.getString().equals("PlayerOne")).findFirst().orElseThrow();
        check(player.getStyle().isBold()&&player.getStyle().isItalic()&&player.getStyle().isObfuscated(),"Original player styling is preserved");
        check(player.getStyle().getColor().getValue()==0x22ff55,"Inherited team color stays on the name");
        var json=ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE,tagged).getOrThrow();
        Component restored=ComponentSerialization.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow();
        check(PulseBadgeText.prefixed(restored),"Logo survives actual component serialization");
        check(restored.getString().equals(tagged.getString()),"Serialized name has identical text");
        check(FontDescription.CODEC.encodeStart(JsonOps.INSTANCE,PulseBadgeText.FONT).isSuccess(),"New font descriptor is supported by the codec");
        var legacy=new FontDescription.AtlasSprite(Identifier.fromNamespaceAndPath("minecraft","gui"),Identifier.fromNamespaceAndPath("pulse","badge"));
        check(!FontDescription.CODEC.encodeStart(JsonOps.INSTANCE,legacy).isSuccess(),"Regression: old atlas descriptor cannot be serialized");
        FontDescription render=PulseBadgeText.renderFont(PulseBadgeText.FONT);
        check(render instanceof FontDescription.AtlasSprite sprite&&sprite.atlasId().equals(net.minecraft.data.AtlasIds.GUI)&&sprite.spriteId().equals(Identifier.fromNamespaceAndPath("pulse","badge")),"Our font resolves to the existing full-color GUI image");
        check(PulseBadgeText.renderFont(FontDescription.DEFAULT)==FontDescription.DEFAULT,"Vanilla fonts are untouched");
        var otherFont=new FontDescription.Resource(Identifier.fromNamespaceAndPath("pulse","ui_test"));
        check(PulseBadgeText.renderFont(otherFont)==otherFont,"Other Pulse fonts are untouched");
        check(PulseBadgeText.renderFont(legacy)==legacy,"Other sprite descriptors are untouched");
        Component serverIcon=Component.literal("\uE001 ServerRank Player");
        check(!PulseBadgeText.prefixed(serverIcon),"Other private-use glyphs do not hide the Pulse badge");
        check(PulseBadgeText.prepend(serverIcon).getString().equals("\uE001 \uE001 ServerRank Player"),"Server rank remains intact");
        check(PulseBadgeText.prepend(null).getString().isEmpty(),"Null name is safe");
        check(!PulseBadgeText.prefixed(Component.empty()),"Empty name has no prefix");
        Component inherited=Component.empty().withStyle(s->s.withBold(true).withItalic(true).withObfuscated(true).withColor(0x000001)).append(tagged);
        Style outerIcon=inherited.toFlatList().stream().filter(c->c.getString().equals("\uE001")).findFirst().orElseThrow().getStyle();
        check(!outerIcon.isBold()&&!outerIcon.isItalic()&&!outerIcon.isObfuscated()&&outerIcon.getColor().getValue()==0xffffff,"Even external parent styles cannot distort the icon");
        System.out.println("ALL "+checks+" PULSE BADGE COMPONENT CHECKS PASSED");
    }
}
