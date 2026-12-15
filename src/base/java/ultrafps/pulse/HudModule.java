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
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;

public abstract class HudModule
extends Module {
    public float px;
    public float py;
    public final float defX;
    public final float defY;
    public final Setting.Num scale;
    public float w = 40.0f;
    public float h = 12.0f;

    protected HudModule(String string, String string2, String string3, Item item, boolean bl, float f, float f2, Module.Cat ... catArray) {
        super(string, string2, string3, item, bl, -1, catArray);
        this.defX = f;
        this.defY = f2;
        this.px = f;
        this.py = f2;
        this.scale = this.num("scale", "Size", "How big this HUD element is (you can also scroll over it in the HUD editor).", 1.0, 0.5, 3.0, 0.05, "x");
    }

    @Override
    public String keyLabel() {
        return "Show / hide key";
    }

    public boolean shouldShow(Minecraft minecraft, boolean bl) {
        return true;
    }

    public abstract void layout(Draw var1, Minecraft var2, boolean var3);

    public abstract void draw(Draw var1, Minecraft var2, boolean var3);

    public boolean draggable() {
        return true;
    }

    public float screenX(float f) {
        return Math.round(this.px * Math.max(0.0f, f - this.w * this.scale.f()));
    }

    public float screenY(float f) {
        return Math.round(this.py * Math.max(0.0f, f - this.h * this.scale.f()));
    }

    public void moveTo(float f, float f2, float f3, float f4) {
        float f5 = Math.max(1.0f, f3 - this.w * this.scale.f());
        float f6 = Math.max(1.0f, f4 - this.h * this.scale.f());
        this.px = Math.max(0.0f, Math.min(1.0f, f / f5));
        this.py = Math.max(0.0f, Math.min(1.0f, f2 / f6));
        Pulse.markDirty();
    }

    public void resetPosition() {
        this.px = this.defX;
        this.py = this.defY;
        this.scale.reset();
        Pulse.markDirty();
    }
}

