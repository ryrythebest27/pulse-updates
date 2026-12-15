/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.ItemLike
 */
package ultrafps.pulse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

public abstract class Module {
    public final String id;
    public final String name;
    public final String desc;
    public final Cat[] cats;
    private final Item iconItem;
    private ItemStack icon;
    public boolean enabled;
    public final boolean defaultEnabled;
    public final List<Setting> settings = new ArrayList<Setting>();
    public final Setting.Key key;
    public boolean failed;

    protected Module(String string, String string2, String string3, Item item, boolean bl, int n, Cat ... catArray) {
        this.id = string;
        this.name = string2;
        this.desc = string3;
        this.iconItem = item;
        this.cats = catArray;
        this.defaultEnabled = bl;
        this.enabled = bl;
        this.key = new Setting.Key("key", this.keyLabel(), "Key for this mod. Click, then press a key (Esc clears it).", n);
    }

    public ItemStack icon() {
        if (this.icon == null) {
            this.icon = new ItemStack((ItemLike)this.iconItem);
        }
        return this.icon;
    }

    public boolean in(Cat cat) {
        for (Cat cat2 : this.cats) {
            if (cat2 != cat) continue;
            return true;
        }
        return false;
    }

    public String keyLabel() {
        return "Toggle key";
    }

    public boolean toggleable() {
        return true;
    }

    public boolean usesKey() {
        return true;
    }

    public final void setEnabled(boolean bl) {
        if (bl == this.enabled) {
            return;
        }
        this.enabled = bl;
        try {
            if (bl) {
                this.onEnable();
            } else {
                this.onDisable();
            }
        }
        catch (Throwable throwable) {
            Pulse.fail(this, throwable);
        }
        Pulse.markDirty();
    }

    public final void toggle() {
        this.setEnabled(!this.enabled);
    }

    public boolean active() {
        return this.enabled && !this.failed;
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void tick(Minecraft minecraft) {
    }

    public void frame(Minecraft minecraft) {
    }

    public void onKey(Minecraft minecraft) {
        this.toggle();
        Pulse.toast(this.name + (this.enabled ? " ON" : " OFF"), this.enabled);
    }

    public void open(Minecraft minecraft) {
    }

    public void onAnyKey(Minecraft minecraft, int n) {
    }

    protected Setting.Bool bool(String string, String string2, String string3, boolean bl) {
        Setting.Bool bool = new Setting.Bool(string, string2, string3, bl);
        this.settings.add(bool);
        return bool;
    }

    protected Setting.Num num(String string, String string2, String string3, double d, double d2, double d3, double d4, String string4) {
        Setting.Num num = new Setting.Num(string, string2, string3, d, d2, d3, d4, string4);
        this.settings.add(num);
        return num;
    }

    protected Setting.Color color(String string, String string2, String string3, int n) {
        Setting.Color color = new Setting.Color(string, string2, string3, n);
        this.settings.add(color);
        return color;
    }

    protected Setting.Choice choice(String string, String string2, String string3, int n, String ... stringArray) {
        Setting.Choice choice = new Setting.Choice(string, string2, string3, n, stringArray);
        this.settings.add(choice);
        return choice;
    }

    protected Setting.Key keySetting(String string, String string2, String string3, int n) {
        Setting.Key key = new Setting.Key(string, string2, string3, n);
        this.settings.add(key);
        return key;
    }

    protected Setting.Text text(String string, String string2, String string3, String string4, int n) {
        Setting.Text text = new Setting.Text(string, string2, string3, string4, n);
        this.settings.add(text);
        return text;
    }

    protected Setting.Action action(String string, String string2, String string3, Supplier<String> supplier, Runnable runnable) {
        Setting.Action action = new Setting.Action(string, string2, string3, supplier, runnable);
        this.settings.add(action);
        return action;
    }

    public static boolean held(Setting.Key key) {
        return Pulse.isDown(key.v);
    }

    public static enum Cat {
        HUD("HUD"),
        CAMERA("CAMERA"),
        PVP("PVP"),
        SURVIVAL("SURVIVAL"),
        FPS("FPS BOOST");

        public final String label;

        private Cat(String string2) {
            this.label = string2;
        }
    }
}

