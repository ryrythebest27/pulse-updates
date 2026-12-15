/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.item.Item
 */
package ultrafps.pulse;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;

public abstract class TextHud
extends HudModule {
    public final Setting.Bool background = this.bool("background", "Background", "Dark box behind the text.", true);
    public final Setting.Color bgColor = this.color("bgColor", "Background colour", "Colour and see-through-ness of the box.", 0x6F000000);
    public final Setting.Color textColor = this.color("textColor", "Text colour", "Colour of the text.", -1);
    public final Setting.Bool shadow = this.bool("shadow", "Text shadow", "Small shadow under the text.", true);
    public final Setting.Bool brackets = this.bool("brackets", "Brackets", "Wrap the text in [ ].", false);
    public final Setting.Bool redstoneEdge = this.bool("redstoneEdge", "Redstone edge", "A thin redstone line under the box.", true);
    private String line = "";

    protected TextHud(String string, String string2, String string3, Item item, boolean bl, float f, float f2, Module.Cat ... catArray) {
        super(string, string2, string3, item, bl, f, f2, catArray);
    }

    protected abstract String text(Minecraft var1, boolean var2);

    protected int color(Minecraft minecraft) {
        return this.textColor.get();
    }

    @Override
    public void layout(Draw draw, Minecraft minecraft, boolean bl) {
        String string = this.text(minecraft, bl);
        if (string == null) {
            string = bl ? this.name : "";
        }
        this.line = this.brackets.v ? "[" + string + "]" : string;
        this.w = draw.width(this.line) + (this.background.v ? 8 : 0);
        this.h = this.background.v ? 16.0f : 9.0f;
    }

    @Override
    public void draw(Draw draw, Minecraft minecraft, boolean bl) {
        if (this.line.isEmpty()) {
            return;
        }
        if (this.background.v) {
            draw.fill(0.0f, 0.0f, this.w, this.h, this.bgColor.get());
            if (this.redstoneEdge.v) {
                draw.fill(0.0f, this.h - 1.0f, this.w, this.h, Colors.alpha(-1890790, 0.85f));
            }
            draw.text(this.line, 4.0f, 4.0f, this.color(minecraft), this.shadow.v);
        } else {
            draw.text(this.line, 0.0f, 0.0f, this.color(minecraft), this.shadow.v);
        }
    }
}

