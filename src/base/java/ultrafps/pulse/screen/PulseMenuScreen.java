/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.CharacterEvent
 *  net.minecraft.client.input.KeyEvent
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package ultrafps.pulse.screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Redstone;

public final class PulseMenuScreen
extends Screen {
    private static final int CARD_W = 98;
    private static final int CARD_H = 68;
    private static final int GAP = 6;
    private static final int[] PALETTE = new int[]{-1, -1890790, -30148, -10166, -10682518, -11862048, -11884289, -3642369, -37944, -16777216};
    private final Screen parent;
    private final Draw d = new Draw();
    private Module.Cat category;
    private String search = "";
    private boolean searchFocus;
    private float scroll;
    private float targetScroll;
    private Module open;
    private float detailScroll;
    private float detailTarget;
    private long lastFrame;
    private final Map<Module, Float> power = new HashMap<Module, Float>();
    private final Map<Module, Float> torch = new HashMap<Module, Float>();
    private final Map<Module, Long> placedAt = new HashMap<Module, Long>();
    private final Map<Module, List<FormattedCharSequence>> nameLines = new HashMap<Module, List<FormattedCharSequence>>();
    private Setting.Key capturing;
    private boolean capturingModuleKey;
    private Setting.Text editing;
    private String editBuffer = "";
    private Setting.Num sliding;
    private float slideX0;
    private float slideW;
    private String status = "";
    private final List<Hit> hits = new ArrayList<Hit>();
    private float ui = 1.0f;
    private static final Module.Cat[] CATS = new Module.Cat[]{null, Module.Cat.HUD, Module.Cat.CAMERA, Module.Cat.PVP, Module.Cat.SURVIVAL, Module.Cat.FPS};

    public PulseMenuScreen(Screen screen, Module module) {
        super((Component)Component.literal((String)"Pulse"));
        this.parent = screen;
        this.open = module;
        for (Module module2 : Pulse.MODULES) {
            this.power.put(module2, Float.valueOf(module2.enabled ? 1.0f : 0.0f));
            this.torch.put(module2, Float.valueOf(module2.enabled ? 1.0f : 0.0f));
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public static float menuScale() {
        try {
            return Math.max(0.6f, Math.min(1.6f, Float.parseFloat(Pulse.EXTRA.getOrDefault("menuScale", "1.0"))));
        }
        catch (NumberFormatException numberFormatException) {
            return 1.0f;
        }
    }

    private void setMenuScale(float f) {
        f = (float)Math.round(Math.max(0.6f, Math.min(1.6f, f)) * 10.0f) / 10.0f;
        Pulse.EXTRA.put("menuScale", Float.toString(f));
        Pulse.markDirty();
    }

    private float W() {
        return (float)this.width / this.ui;
    }

    private float H() {
        return (float)this.height / this.ui;
    }

    private float pw() {
        return Math.min(this.W() - 20.0f, 540.0f);
    }

    private float ph() {
        return Math.min(this.H() - 20.0f, 330.0f);
    }

    private float px() {
        return (this.W() - this.pw()) / 2.0f;
    }

    private float py() {
        return (this.H() - this.ph()) / 2.0f;
    }

    protected void init() {
        super.init();
        this.minecraft.textInputManager().startTextInput((Object)this);
    }

    public void removed() {
        this.minecraft.textInputManager().stopTextInput((Object)this);
        super.removed();
    }

    private float cx0() {
        return this.px() + 100.0f;
    }

    private float cy0() {
        return this.py() + 38.0f;
    }

    private float cx1() {
        return this.px() + this.pw() - 8.0f;
    }

    private float cy1() {
        return this.py() + this.ph() - 20.0f;
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        guiGraphicsExtractor.fill(0, 0, this.width, this.height, -2013265920);
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        super.extractRenderState(guiGraphicsExtractor, n, n2, f);
        this.ui = PulseMenuScreen.menuScale();
        int n3 = (int)((float)n / this.ui);
        int n4 = (int)((float)n2 / this.ui);
        long l = System.currentTimeMillis();
        float f2 = this.lastFrame == 0L ? 0.0f : Math.min(0.1f, (float)(l - this.lastFrame) / 1000.0f);
        this.lastFrame = l;
        this.scroll += (this.targetScroll - this.scroll) * Math.min(1.0f, f2 * 14.0f);
        this.detailScroll += (this.detailTarget - this.detailScroll) * Math.min(1.0f, f2 * 14.0f);
        this.animate(f2, l);
        this.hits.clear();
        this.status = "";
        this.d.begin(guiGraphicsExtractor, 0, 0, this.width, this.height);
        this.d.origin(0.0f, 0.0f, this.ui);
        float f3 = this.px();
        float f4 = this.py();
        float f5 = this.pw();
        float f6 = this.ph();
        this.d.fill(f3 - 1.0f, f4 - 1.0f, f3 + f5 + 1.0f, f4 + f6 + 1.0f, -16053491);
        this.d.grad(f3, f4, f3 + f5, f4 + f6, -199549920, -200142059);
        this.edgePulse(f3, f4, f5, f6, l);
        Redstone.logo(this.d, f3 + 12.0f, f4 + 9.0f, 1.6f, l, 1.0f);
        this.d.text("client", f3 + 14.0f + Redstone.logoWidth(1.6f), f4 + 15.0f, -10262930, false);
        this.drawSearch(f3 + f5 - 172.0f, f4 + 10.0f, 140.0f, 15.0f, n3, n4);
        this.drawSizeControl(f3 + f5 - 172.0f - 76.0f, f4 + 10.0f, n3, n4);
        this.closeButton(f3 + f5 - 24.0f, f4 + 10.0f, n3, n4);
        this.d.fill(f3 + 6.0f, f4 + 32.0f, f3 + f5 - 6.0f, f4 + 33.0f, -13881803);
        this.drawSidebar(f3, f4, n3, n4, l);
        if (this.open == null) {
            this.drawGrid(n3, n4, l);
        } else {
            this.drawDetail(this.open, n3, n4, l);
        }
        this.d.fill(f3 + 6.0f, f4 + f6 - 17.0f, f3 + f5 - 6.0f, f4 + f6 - 16.0f, -13881803);
        String string = this.status.isEmpty() ? (this.open == null ? Pulse.MODULES.size() + " mods  \u2022  click a card for settings, the torch to switch it on/off" : "Esc to go back") : this.status;
        this.d.text(this.trim(string, (int)f5 - 20), f3 + 10.0f, f4 + f6 - 12.0f, -6381144, false);
        this.d.end();
    }

    private void animate(float f, long l) {
        for (Module module : Pulse.MODULES) {
            boolean bl;
            float f2 = this.torch.getOrDefault(module, Float.valueOf(0.0f)).floatValue();
            float f3 = this.power.getOrDefault(module, Float.valueOf(0.0f)).floatValue();
            boolean bl2 = bl = module.enabled && module.toggleable();
            if (bl) {
                if ((f2 = Math.min(1.0f, f2 + f / 0.18f)) >= 0.6f) {
                    f3 = Math.min(1.0f, f3 + f / 0.38f);
                }
            } else {
                f3 = Math.max(0.0f, f3 - f / 0.22f);
                f2 = Math.max(0.0f, f2 - f / 0.15f);
            }
            this.torch.put(module, Float.valueOf(f2));
            this.power.put(module, Float.valueOf(f3));
        }
    }

    private void edgePulse(float f, float f2, float f3, float f4, long l) {
        this.d.fill(f, f2, f + f3, f2 + 1.0f, -11923959);
        this.d.fill(f, f2 + f4 - 1.0f, f + f3, f2 + f4, -11923959);
        this.d.fill(f, f2, f + 1.0f, f2 + f4, -11923959);
        this.d.fill(f + f3 - 1.0f, f2, f + f3, f2 + f4, -11923959);
        float f5 = 2.0f * (f3 + f4);
        for (int i = 0; i < 2; ++i) {
            float f6 = ((float)l / 6000.0f + (float)i * 0.5f) % 1.0f * f5;
            for (int j = 0; j < 14; ++j) {
                float f7 = f6 - (float)j * 2.5f;
                if (f7 < 0.0f) {
                    f7 += f5;
                }
                float[] fArray = PulseMenuScreen.perimeter(f, f2, f3, f4, f7);
                int n = Colors.alpha(j == 0 ? -12112 : -1890790, 1.0f - (float)j / 14.0f);
                this.d.fillTop(fArray[0] - 1.0f, fArray[1] - 1.0f, fArray[0] + 1.0f, fArray[1] + 1.0f, n);
            }
        }
    }

    private static float[] perimeter(float f, float f2, float f3, float f4, float f5) {
        if (f5 < f3) {
            return new float[]{f + f5, f2};
        }
        if ((f5 -= f3) < f4) {
            return new float[]{f + f3, f2 + f5};
        }
        if ((f5 -= f4) < f3) {
            return new float[]{f + f3 - f5, f2 + f4};
        }
        return new float[]{f, f2 + f4 - Math.min(f4, f5 -= f3)};
    }

    private void drawSearch(float f, float f2, float f3, float f4, int n, int n2) {
        boolean bl;
        boolean bl2 = bl = (float)n >= f && (float)n < f + f3 && (float)n2 >= f2 && (float)n2 < f2 + f4;
        this.d.fill(f, f2, f + f3, f2 + f4, this.searchFocus ? -15855855 : (bl ? -14803165 : -15461096));
        this.d.fill(f, f2 + f4 - 1.0f, f + f3, f2 + f4, this.searchFocus ? -1890790 : -11923959);
        String string = this.search.isEmpty() && !this.searchFocus ? "Search mods..." : this.search + (this.searchFocus && System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");
        this.d.text(this.trim(string, (int)f3 - 8), f + 5.0f, f2 + 4.0f, this.search.isEmpty() && !this.searchFocus ? -10262930 : -986894, false);
        this.hits.add(new Hit(f, f2, f + f3, f2 + f4, () -> {
            this.searchFocus = true;
            this.commitEdit();
        }, () -> {
            this.search = "";
            this.targetScroll = 0.0f;
        }, "Type to filter mods (right-click clears)"));
    }

    private void drawSizeControl(float f, float f2, int n, int n2) {
        this.d.text("SIZE", f, f2 + 4.0f, -10262930, false);
        float f3 = f + 24.0f;
        boolean bl = (float)n >= f3 && (float)n < f3 + 13.0f && (float)n2 >= f2 && (float)n2 < f2 + 15.0f;
        boolean bl2 = (float)n >= f3 + 46.0f && (float)n < f3 + 59.0f && (float)n2 >= f2 && (float)n2 < f2 + 15.0f;
        this.d.fill(f3, f2, f3 + 13.0f, f2 + 15.0f, bl ? -14013390 : -14803165);
        this.d.textCentered("-", f3 + 6.5f, f2 + 4.0f, -986894, false);
        this.d.textCentered(Math.round(this.ui * 100.0f) + "%", f3 + 29.5f, f2 + 4.0f, -15770, false);
        this.d.fill(f3 + 46.0f, f2, f3 + 59.0f, f2 + 15.0f, bl2 ? -14013390 : -14803165);
        this.d.textCentered("+", f3 + 52.5f, f2 + 4.0f, -986894, false);
        this.hits.add(new Hit(f3, f2, f3 + 13.0f, f2 + 15.0f, () -> {
            this.setMenuScale(this.ui - 0.1f);
            this.click(0.9f);
        }, null, "Make the menu smaller"));
        this.hits.add(new Hit(f3 + 46.0f, f2, f3 + 59.0f, f2 + 15.0f, () -> {
            this.setMenuScale(this.ui + 0.1f);
            this.click(1.1f);
        }, null, "Make the menu bigger"));
    }

    private void closeButton(float f, float f2, int n, int n2) {
        boolean bl = (float)n >= f && (float)n < f + 15.0f && (float)n2 >= f2 && (float)n2 < f2 + 15.0f;
        this.d.fill(f, f2, f + 15.0f, f2 + 15.0f, bl ? -7466231 : -14803165);
        this.d.textCentered("x", f + 7.5f, f2 + 3.0f, bl ? -1 : -6381144, false);
        this.hits.add(new Hit(f, f2, f + 15.0f, f2 + 15.0f, this::onClose, null, "Close"));
    }

    private static ItemStack catIcon(Module.Cat cat) {
        if (cat == null) {
            return new ItemStack((ItemLike)Items.REDSTONE_LAMP);
        }
        return switch (cat) {
            default -> throw new MatchException(null, null);
            case Module.Cat.HUD -> new ItemStack((ItemLike)Items.ITEM_FRAME);
            case Module.Cat.CAMERA -> new ItemStack((ItemLike)Items.SPYGLASS);
            case Module.Cat.PVP -> new ItemStack((ItemLike)Items.IRON_SWORD);
            case Module.Cat.SURVIVAL -> new ItemStack((ItemLike)Items.MAP);
            case Module.Cat.FPS -> new ItemStack((ItemLike)Items.REDSTONE);
        };
    }

    private void drawSidebar(float f, float f2, int n, int n2, long l) {
        int n3;
        float f3 = f + 8.0f;
        float f4 = f2 + 40.0f;
        float f5 = f3 + 3.0f;
        this.d.fill(f5, f4 + 8.0f, f5 + 2.0f, f4 + 8.0f + (float)((CATS.length - 1) * 26), -11923959);
        int n4 = 0;
        for (n3 = 0; n3 < CATS.length; ++n3) {
            if (CATS[n3] != this.category) continue;
            n4 = n3;
        }
        this.d.fill(f5, f4 + 8.0f, f5 + 2.0f, f4 + 8.0f + (float)(n4 * 26), -1890790);
        for (n3 = 0; n3 < CATS.length; ++n3) {
            boolean bl;
            Module.Cat cat = CATS[n3];
            float f6 = f4 + (float)(n3 * 26);
            boolean bl2 = cat == this.category && this.open == null || this.open != null && cat == this.category;
            boolean bl3 = bl = (float)n >= f + 4.0f && (float)n < f + 94.0f && (float)n2 >= f6 - 2.0f && (float)n2 < f6 + 20.0f;
            if (bl2) {
                this.d.fill(f3 + 8.0f, f6 - 2.0f, f + 94.0f, f6 + 20.0f, -14276819);
                this.d.fill(f3 + 8.0f, f6 + 19.0f, f + 94.0f, f6 + 20.0f, -1890790);
                this.d.fill(f + 94.0f, f6 + 8.0f, this.cx0(), f6 + 10.0f, Colors.alpha(-1890790, 0.6f));
            } else if (bl) {
                this.d.fill(f3 + 8.0f, f6 - 2.0f, f + 94.0f, f6 + 20.0f, -14803164);
            }
            Redstone.lamp(this.d, f5 - 2.0f, f6 + 4.0f, 6.0f, bl2 ? 1.0f : 0.0f);
            this.d.item(PulseMenuScreen.catIcon(cat), f3 + 12.0f, f6 + 1.0f);
            this.d.text(cat == null ? "ALL" : cat.label, f3 + 32.0f, f6 + 6.0f, bl2 ? -986894 : (bl ? -986894 : -6381144), false);
            Module.Cat cat2 = cat;
            this.hits.add(new Hit(f + 4.0f, f6 - 2.0f, f + 94.0f, f6 + 20.0f, () -> {
                this.category = cat2;
                this.open = null;
                this.targetScroll = 0.0f;
                this.scroll = 0.0f;
                this.click(1.0f);
            }, null, (String)(cat == null ? "Every mod" : cat.label + " mods")));
        }
        this.d.text("Pulse " + PulseMenuScreen.version(), f + 10.0f, f2 + this.ph() - 30.0f, -10262930, false);
    }

    private static String version() {
        return FabricLoader.getInstance().getModContainer("pulse").map(modContainer -> modContainer.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private List<Module> visibleModules() {
        ArrayList<Module> arrayList = new ArrayList<Module>();
        String string = this.search.trim().toLowerCase(Locale.ROOT);
        for (Module module : Pulse.MODULES) {
            if (this.category != null && !module.in(this.category) || !string.isEmpty() && !module.name.toLowerCase(Locale.ROOT).contains(string) && !module.desc.toLowerCase(Locale.ROOT).contains(string)) continue;
            arrayList.add(module);
        }
        return arrayList;
    }

    private void drawGrid(int n, int n2, long l) {
        float f;
        float f2 = this.cx0();
        float f3 = this.cy0();
        float f4 = this.cx1();
        float f5 = this.cy1();
        List<Module> list = this.visibleModules();
        int n3 = Math.max(1, (int)((f4 - f2 + 6.0f) / 104.0f));
        float f6 = n3 * 98 + (n3 - 1) * 6;
        float f7 = f2 + (f4 - f2 - f6) / 2.0f;
        int n4 = (list.size() + n3 - 1) / n3;
        float f8 = n4 * 74;
        float f9 = Math.max(0.0f, f8 - (f5 - f3));
        this.targetScroll = Math.max(0.0f, Math.min(f9, this.targetScroll));
        this.scroll = Math.max(0.0f, Math.min(f9, this.scroll));
        if (list.isEmpty()) {
            this.d.textCentered("No mods match \"" + this.search + "\"", (f2 + f4) / 2.0f, f3 + 30.0f, -6381144, false);
        }
        this.d.scissorLocal(f2 - 2.0f, f3, f4 + 2.0f, f5);
        for (int i = 0; i < list.size(); ++i) {
            Module module = list.get(i);
            f = f7 + (float)(i % n3 * 104);
            float f10 = f3 + (float)(i / n3 * 74) - this.scroll;
            if (f10 + 68.0f < f3 || f10 > f5) continue;
            this.drawCard(module, f, f10, n, n2, l, (float)n2 >= f3 && (float)n2 < f5);
        }
        this.d.noScissor();
        if (f9 > 0.0f) {
            float f11 = f5 - f3;
            float f12 = Math.max(16.0f, f11 * f11 / (f11 + f9));
            f = f3 + (f11 - f12) * this.scroll / f9;
            this.d.fill(f4 + 2.0f, f3, f4 + 4.0f, f5, -15066337);
            this.d.fill(f4 + 2.0f, f, f4 + 4.0f, f + f12, -1890790);
        }
    }

    private void drawCard(Module module2, float f, float f2, int n, int n2, long l, boolean bl) {
        Object object;
        boolean bl2 = bl && (float)n >= f && (float)n < f + 98.0f && (float)n2 >= f2 && (float)n2 < f2 + 68.0f;
        float f3 = bl2 ? 1.0f : 0.0f;
        float f4 = this.power.getOrDefault(module2, Float.valueOf(0.0f)).floatValue();
        float f5 = this.torch.getOrDefault(module2, Float.valueOf(0.0f)).floatValue();
        this.d.fill(f - 1.0f, (f2 -= f3) - 1.0f, f + 98.0f + 1.0f, f2 + 68.0f + 1.0f, -16053491);
        this.d.grad(f, f2, f + 98.0f, f2 + 68.0f, bl2 ? -14013390 : -14671578, bl2 ? -14539992 : -15066337);
        if (f4 > 0.0f) {
            this.d.fill(f, f2, f + 98.0f, f2 + 68.0f, Colors.alpha(-50654, 0.05f * f4));
        }
        Redstone.wire(this.d, f + 2.0f, f2 + 2.0f, f + 98.0f - 2.0f, f2 + 68.0f - 2.0f, f4, l);
        this.d.item(module2.icon(), f + 49.0f - 8.0f, f2 + 9.0f);
        List list = this.nameLines.computeIfAbsent(module2, module -> {
            List<FormattedCharSequence> lines = this.font.split((FormattedText)Component.literal((String)module.name), 88);
            return lines.size() > 2 ? lines.subList(0, 2) : lines;
        });
        for (int i = 0; i < list.size(); ++i) {
            object = (FormattedCharSequence)list.get(i);
            this.d.text((FormattedCharSequence)object, f + (float)(98 - this.font.width((FormattedCharSequence)object)) / 2.0f, f2 + 29.0f + (float)(i * 10) - (float)((list.size() - 1) * 5), -986894, false);
        }
        float f6 = f2 + 68.0f - 17.0f;
        this.d.fill(f + 4.0f, f6, f + 98.0f - 4.0f, f6 + 12.0f, 0x60000000);
        if (module2.toggleable()) {
            boolean bl3;
            this.d.fill(f + 6.0f, f6 + 10.0f, f + 16.0f, f6 + 11.0f, -12960960);
            Redstone.torch(this.d, f + 10.0f, f6 + 10.0f, f5, true, l);
            object = this.placedAt.get(module2);
            if (object != null) {
                Redstone.sparks(this.d, f + 11.0f, f6 + 2.0f, (float)(l - (Long)object) / 450.0f, module2.id.hashCode());
            }
            this.d.text(module2.enabled ? "ON" : "OFF", f + 20.0f, f6 + 2.0f, module2.enabled ? -38320 : -10262930, false);
            float f7 = f + 98.0f - 20.0f;
            float f8 = f2 + 3.0f;
            float f9 = f + 98.0f - 3.0f;
            float f10 = f2 + 14.0f;
            boolean bl4 = bl3 = bl && (float)n >= f7 && (float)n < f9 && (float)n2 >= f8 && (float)n2 < f10;
            if (bl3) {
                this.d.fill(f7, f8, f9, f10, 0x40FFFFFF);
            }
            for (int i = 0; i < 3; ++i) {
                float f11 = f7 + 4.0f + (float)i * 4.5f;
                this.d.fill(f11, f8 + 5.0f, f11 + 2.0f, f8 + 7.0f, bl3 ? -986894 : -6381144);
            }
            this.hits.add(new Hit(f, f2, f + 98.0f, f2 + 68.0f, () -> this.toggle(module2), () -> this.openSettings(module2), module2.name + ": click to turn " + (module2.enabled ? "off" : "on") + ", \u2022\u2022\u2022 for settings"));
            this.hits.add(new Hit(f7, f8, f9, f10, () -> this.openSettings(module2), null, "Settings for " + module2.name));
        } else {
            this.d.textCentered("OPEN \u203a", f + 49.0f, f6 + 2.0f, -38320, false);
            this.hits.add(new Hit(f, f2, f + 98.0f, f2 + 68.0f, () -> {
                this.click(1.2f);
                module2.open(this.minecraft);
            }, null, module2.desc));
        }
    }

    private void toggle(Module module) {
        module.toggle();
        if (module.enabled) {
            this.placedAt.put(module, System.currentTimeMillis());
            this.click(1.1f);
            this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.STONE_PLACE, (float)1.4f, (float)0.25f));
        } else {
            this.placedAt.remove(module);
            this.click(0.8f);
        }
        if (module.failed && module.enabled) {
            module.failed = false;
        }
    }

    private void openSettings(Module module) {
        if (!module.toggleable()) {
            module.open(this.minecraft);
            return;
        }
        this.click(1.0f);
        this.open = module;
        this.detailTarget = 0.0f;
        this.detailScroll = 0.0f;
        this.commitEdit();
    }

    private void drawDetail(Module module, int n, int n2, long l) {
        HudModule hudModule;
        HudModule hudModule2;
        Object object2;
        float f = this.cx0();
        float f2 = this.cy0();
        float f3 = this.cx1();
        float f4 = this.cy1();
        boolean bl = (float)n >= f && (float)n < f + 44.0f && (float)n2 >= f2 && (float)n2 < f2 + 14.0f;
        this.d.fill(f, f2, f + 44.0f, f2 + 14.0f, bl ? -14013390 : -14803165);
        this.d.text("\u2039 BACK", f + 6.0f, f2 + 3.0f, bl ? -986894 : -6381144, false);
        this.hits.add(new Hit(f, f2, f + 44.0f, f2 + 14.0f, () -> {
            this.open = null;
            this.commitEdit();
            this.click(0.9f);
        }, null, "Back to all mods"));
        this.d.item(module.icon(), f + 52.0f, f2 - 1.0f);
        this.d.text(module.name, f + 72.0f, f2 + 3.0f, -986894, true, 1.25f);
        if (module.toggleable()) {
        float f5 = 62.0f;
        float f6 = f3 - f5 - 4.0f;
        float f7 = f2 - 1.0f;
        float f8 = this.power.getOrDefault(module, Float.valueOf(0.0f)).floatValue();
        float f9 = this.torch.getOrDefault(module, Float.valueOf(0.0f)).floatValue();
        boolean bl2 = (float)n >= f6 && (float)n < f6 + f5 && (float)n2 >= f7 && (float)n2 < f7 + 18.0f;
        this.d.fill(f6, f7, f6 + f5, f7 + 18.0f, bl2 ? -14013390 : -14803165);
        Redstone.wire(this.d, f6 + 1.0f, f7 + 1.0f, f6 + f5 - 1.0f, f7 + 17.0f, f8, l);
        Redstone.torch(this.d, f6 + 8.0f, f7 + 15.0f, f9, true, l);
        Long l2 = this.placedAt.get(module);
        if (l2 != null) {
            Redstone.sparks(this.d, f6 + 9.0f, f7 + 7.0f, (float)(l - l2) / 450.0f, module.id.hashCode());
        }
        this.d.text(module.enabled ? "ON" : "OFF", f6 + 22.0f, f7 + 5.0f, module.enabled ? -38320 : -6381144, false);
        this.hits.add(new Hit(f6, f7, f6 + f5, f7 + 18.0f, () -> this.toggle(module), null, module.enabled ? "Turn " + module.name + " off" : "Turn " + module.name + " on"));
        }
        List list = this.font.split((FormattedText)Component.literal((String)module.desc), (int)(f3 - f - 10.0f));
        float f10 = f2 + 22.0f;
        for (Object descriptionLine : list) {
            this.d.text((FormattedCharSequence)descriptionLine, f + 2.0f, f10, -6381144, false);
            f10 += 10.0f;
        }
        this.d.fill(f, f10 += 4.0f, f3, f10 + 1.0f, -13881803);
        float f11 = f10 + 4.0f;
        object2 = new ArrayList();
        float[] fArray = new float[]{f11 - this.detailScroll};
        float f12 = fArray[0];
        this.d.scissorLocal(f - 2.0f, f11, f3 + 2.0f, f4);
        if (module.usesKey()) {
            fArray[0] = this.keyRow(module.keyLabel(), module.key, "The key for this mod (Esc while choosing clears it).", f, f3, fArray[0], n, n2, f11, f4, true);
        }
        final HudModule currentHud = module instanceof HudModule h ? h : null;
        if (currentHud != null) {
            fArray[0] = this.buttonRow("Position", "RESET", "Put this HUD element back where it started.", f, f3, fArray[0], n, n2, f11, f4, () -> {
                currentHud.resetPosition();
                Pulse.toast(currentHud.name + " reset", true);
            });
        }
        hudModule2 = currentHud;
        for (Setting setting : module.settings) {
            if (hudModule2 != null && setting == hudModule2.scale || !setting.visible()) continue;
            fArray[0] = this.settingRow(setting, f, f3, fArray[0], n, n2, f11, f4);
        }
        if (hudModule2 != null) {
            fArray[0] = this.settingRow(hudModule2.scale, f, f3, fArray[0], n, n2, f11, f4);
        }
        fArray[0] = this.buttonRow("All settings", "RESET", "Put every setting of this mod back to default.", f, f3, fArray[0] + 4.0f, n, n2, f11, f4, () -> {
            for (Setting setting : module.settings) {
                setting.reset();
            }
            Pulse.markDirty();
            Pulse.toast(module.name + " settings reset", true);
        });
        this.d.noScissor();
        float f13 = fArray[0] - f12;
        float f14 = Math.max(0.0f, f13 - (f4 - f11));
        this.detailTarget = Math.max(0.0f, Math.min(f14, this.detailTarget));
        if (f14 > 0.0f) {
            float f15 = f4 - f11;
            float f16 = Math.max(16.0f, f15 * f15 / (f15 + f14));
            float f17 = f11 + (f15 - f16) * this.detailScroll / f14;
            this.d.fill(f3 + 2.0f, f11, f3 + 4.0f, f4, -15066337);
            this.d.fill(f3 + 2.0f, f17, f3 + 4.0f, f17 + f16, -1890790);
        }
    }

    private boolean rowHot(float f, float f2, float f3, float f4, int n, int n2, float f5, float f6) {
        return (float)n2 >= Math.max(f3, f5) && (float)n2 < Math.min(f3 + f4, f6) && (float)n >= f && (float)n < f2;
    }

    private void rowBg(float f, float f2, float f3, float f4, boolean bl) {
        if (bl) {
            this.d.fill(f, f3, f2, f3 + f4, 0x10FFFFFF);
        }
        this.d.fill(f + 2.0f, f3 + f4 - 1.0f, f2 - 2.0f, f3 + f4, -14671578);
    }

    private void clipHit(float f, float f2, float f3, float f4, float f5, float f6, Runnable runnable, Runnable runnable2, String string) {
        float f7 = Math.max(f2, f5);
        float f8 = Math.min(f4, f6);
        if (f8 > f7) {
            this.hits.add(new Hit(f, f7, f3, f8, runnable, runnable2, string));
        }
    }

    private float settingRow(Setting setting, float f, float f2, float f3, int n, int n2, float f4, float f5) {
        if (setting instanceof Setting.Listing) {
            Setting.Listing listing = (Setting.Listing)setting;
            return this.listingRows(listing, f, f2, f3, n, n2, f4, f5);
        }
        if (setting instanceof Setting.Key) {
            Setting.Key key = (Setting.Key)setting;
            return this.keyRow(setting.name, key, setting.desc, f, f2, f3, n, n2, f4, f5, false);
        }
        if (setting instanceof Setting.Action) {
            Setting.Action action = (Setting.Action)setting;
            return this.buttonRow(setting.name, action.label.get(), setting.desc, f, f2, f3, n, n2, f4, f5, action.run);
        }
        float f6 = 20.0f;
        boolean bl = this.rowHot(f, f2, f3, f6, n, n2, f4, f5);
        if (f3 + f6 < f4 || f3 > f5) {
            return f3 + f6;
        }
        this.rowBg(f, f2, f3, f6, bl);
        if (bl) {
            this.status = setting.name + ": " + setting.desc;
        }
        this.d.text(setting.name, f + 6.0f, f3 + 6.0f, -986894, false);
        float f7 = f2 - 8.0f;
        if (setting instanceof Setting.Bool) {
            Setting.Bool bool = (Setting.Bool)setting;
            float f8 = f7 - 30.0f;
            Redstone.lamp(this.d, f8, f3 + 5.0f, 10.0f, bool.v ? 1.0f : 0.0f);
            this.d.text(bool.v ? "ON" : "OFF", f8 + 14.0f, f3 + 6.0f, bool.v ? -15770 : -10262930, false);
            this.clipHit(f, f3, f2, f3 + f6, f4, f5, () -> {
                bool.v = !bool.v;
                Pulse.markDirty();
                this.click(bool.v ? 1.1f : 0.8f);
            }, null, setting.desc);
        } else if (setting instanceof Setting.Num) {
            Setting.Num num = (Setting.Num)setting;
            float f9 = 120.0f;
            float f10 = f7 - f9;
            float f11 = f3 + 9.0f;
            float f12 = (float)((num.v - num.min) / (num.max - num.min));
            this.d.fill(f10, f11, f10 + f9, f11 + 2.0f, -11923959);
            this.d.fill(f10, f11, f10 + f9 * f12, f11 + 2.0f, -1890790);
            float f13 = f10 + f9 * f12;
            this.d.fill(f13 - 3.0f, f3 + 4.0f, f13 + 4.0f, f3 + 16.0f, -16053491);
            this.d.grad(f13 - 2.0f, f3 + 5.0f, f13 + 3.0f, f3 + 15.0f, -2499875, -7631470);
            this.d.fill(f13 - 1.0f, f3 + 9.0f, f13 + 2.0f, f3 + 11.0f, -1890790);
            this.d.textRight(num.display(), f10 - 8.0f, f3 + 6.0f, -15770, false);
            float f14 = f10;
            this.clipHit(f10 - 6.0f, f3, f10 + f9 + 6.0f, f3 + f6, f4, f5, () -> {
                this.sliding = num;
                this.slideX0 = f14;
                this.slideW = f9;
            }, null, setting.desc);
        } else if (setting instanceof Setting.Color) {
            int n3;
            Setting.Color color = (Setting.Color)setting;
            float f15 = f7 - (float)(PALETTE.length * 10) - 70.0f;
            for (int i = 0; i < PALETTE.length; ++i) {
                float f16 = f15 + (float)(i * 10);
                int n4 = PALETTE[i];
                n3 = !color.chroma && (color.v & 0xFFFFFF) == (n4 & 0xFFFFFF) ? 1 : 0;
                this.d.fill(f16, f3 + 5.0f, f16 + 9.0f, f3 + 14.0f, n3 != 0 ? -1 : -16053491);
                this.d.fill(f16 + 1.0f, f3 + 6.0f, f16 + 8.0f, f3 + 13.0f, n4);
                int n5 = n4;
                this.clipHit(f16, f3 + 4.0f, f16 + 9.0f, f3 + 15.0f, f4, f5, () -> {
                    color.v = color.v & 0xFF000000 | n5 & 0xFFFFFF;
                    if (color.v >>> 24 == 0) {
                        color.v |= 0xFF000000;
                    }
                    color.chroma = false;
                    Pulse.markDirty();
                    this.click(1.2f);
                }, null, setting.desc);
            }
            float f17 = f15 + (float)(PALETTE.length * 10) + 4.0f;
            int n6 = Colors.hsv((float)(System.currentTimeMillis() % 3000L) / 3000.0f, 0.8f, 1.0f);
            this.d.fill(f17, f3 + 5.0f, f17 + 24.0f, f3 + 14.0f, color.chroma ? -1 : -16053491);
            this.d.fill(f17 + 1.0f, f3 + 6.0f, f17 + 23.0f, f3 + 13.0f, color.chroma ? n6 : -14013648);
            this.d.textCentered("RGB", f17 + 12.0f, f3 + 6.0f, color.chroma ? -16777216 : n6, false);
            this.clipHit(f17, f3 + 4.0f, f17 + 24.0f, f3 + 15.0f, f4, f5, () -> {
                color.chroma = !color.chroma;
                Pulse.markDirty();
                this.click(1.3f);
            }, null, "Chroma: cycle through every colour");
            float f18 = f17 + 28.0f;
            n3 = Math.round((float)(color.v >>> 24) / 255.0f * 100.0f);
            this.d.fill(f18, f3 + 5.0f, f18 + 34.0f, f3 + 14.0f, -14803165);
            this.d.textCentered(n3 + "%", f18 + 17.0f, f3 + 6.0f, -6381144, false);
            this.clipHit(f18, f3 + 4.0f, f18 + 34.0f, f3 + 15.0f, f4, f5, () -> {
                int alpha = color.v >>> 24;
                alpha = alpha >= 250 ? 64 : (alpha < 100 ? 128 : (alpha < 180 ? 192 : 255));
                color.v = alpha << 24 | color.v & 0xFFFFFF;
                Pulse.markDirty();
                this.click(1.0f);
            }, () -> {
                int alpha = color.v >>> 24;
                alpha = alpha <= 70 ? 255 : (alpha <= 130 ? 64 : (alpha <= 200 ? 128 : 192));
                color.v = alpha << 24 | color.v & 0xFFFFFF;
                Pulse.markDirty();
            }, "Opacity (click to change)");
        } else if (setting instanceof Setting.Choice) {
            Setting.Choice choice = (Setting.Choice)setting;
            String string = "\u2039 " + choice.current() + " \u203a";
            float f19 = Math.max(90, this.font.width(string) + 16);
            float f20 = f7 - f19;
            boolean bl2 = bl && (float)n >= f20;
            this.ironButton(f20, f3 + 3.0f, f19, 14.0f, bl2);
            this.d.textCentered(string, f20 + f19 / 2.0f, f3 + 6.0f, -15066337, false);
            this.clipHit(f20, f3, f7, f3 + f6, f4, f5, () -> {
                choice.cycle(1);
                Pulse.markDirty();
                this.click(1.0f);
            }, () -> {
                choice.cycle(-1);
                Pulse.markDirty();
                this.click(0.9f);
            }, setting.desc);
        } else if (setting instanceof Setting.Text) {
            Setting.Text text = (Setting.Text)setting;
            float f21 = 170.0f;
            float f22 = f7 - f21;
            boolean bl3 = this.editing == text;
            this.d.fill(f22, f3 + 3.0f, f22 + f21, f3 + 17.0f, bl3 ? -15855855 : -15263717);
            this.d.fill(f22, f3 + 16.0f, f22 + f21, f3 + 17.0f, bl3 ? -1890790 : -11923959);
            String string = bl3 ? this.editBuffer + (System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "") : (text.v.isEmpty() ? "(empty)" : text.v);
            this.d.text(this.trimLeft(string, (int)f21 - 8), f22 + 4.0f, f3 + 6.0f, text.v.isEmpty() && !bl3 ? -10262930 : -986894, false);
            this.clipHit(f22, f3, f7, f3 + f6, f4, f5, () -> {
                this.commitEdit();
                this.editing = text;
                this.editBuffer = text.v;
                this.searchFocus = false;
            }, null, setting.desc + " (Enter to save)");
        }
        return f3 + f6;
    }

    private float keyRow(String string, Setting.Key key, String string2, float f, float f2, float f3, int n, int n2, float f4, float f5, boolean bl) {
        float f6 = 20.0f;
        boolean bl2 = this.rowHot(f, f2, f3, f6, n, n2, f4, f5);
        if (f3 + f6 < f4 || f3 > f5) {
            return f3 + f6;
        }
        this.rowBg(f, f2, f3, f6, bl2);
        if (bl2) {
            this.status = string + ": " + string2;
        }
        this.d.text(string, f + 6.0f, f3 + 6.0f, -986894, false);
        float f7 = f2 - 8.0f;
        boolean bl3 = this.capturing == key;
        String string3 = bl3 ? "> press a key <" : Pulse.keyName(key.v);
        float f8 = Math.max(80, this.font.width(string3) + 16);
        float f9 = f7 - f8;
        this.d.fill(f9, f3 + 3.0f, f9 + f8, f3 + 17.0f, bl3 ? -10874356 : -14803165);
        this.d.fill(f9, f3 + 16.0f, f9 + f8, f3 + 17.0f, bl3 ? -42436 : -11923959);
        this.d.textCentered(string3, f9 + f8 / 2.0f, f3 + 6.0f, bl3 ? -1 : (key.v == -1 ? -10262930 : -15770), false);
        this.clipHit(f9, f3, f7, f3 + f6, f4, f5, () -> {
            this.commitEdit();
            this.capturing = key;
            this.capturingModuleKey = bl;
            this.click(1.2f);
        }, () -> {
            key.v = -1;
            Pulse.markDirty();
        }, string2 + " (right-click to clear)");
        return f3 + f6;
    }

    private float buttonRow(String string, String string2, String string3, float f, float f2, float f3, int n, int n2, float f4, float f5, Runnable runnable) {
        float f6 = 20.0f;
        boolean bl = this.rowHot(f, f2, f3, f6, n, n2, f4, f5);
        if (f3 + f6 < f4 || f3 > f5) {
            return f3 + f6;
        }
        this.rowBg(f, f2, f3, f6, bl);
        if (bl) {
            this.status = string + ": " + string3;
        }
        this.d.text(string, f + 6.0f, f3 + 6.0f, -986894, false);
        float f7 = f2 - 8.0f;
        float f8 = Math.max(70, this.font.width(string2) + 16);
        float f9 = f7 - f8;
        this.ironButton(f9, f3 + 3.0f, f8, 14.0f, bl && (float)n >= f9);
        this.d.textCentered(string2, f9 + f8 / 2.0f, f3 + 6.0f, -15066337, false);
        this.clipHit(f9, f3, f7, f3 + f6, f4, f5, () -> {
            runnable.run();
            Pulse.markDirty();
            this.click(1.1f);
        }, null, string3);
        return f3 + f6;
    }

    private float listingRows(Setting.Listing listing, float f, float f2, float f3, int n, int n2, float f4, float f5) {
        if (f3 + 16.0f >= f4 && f3 <= f5) {
            this.d.text(listing.name, f + 6.0f, f3 + 6.0f, -6381144, false);
        }
        f3 += 18.0f;
        List<Setting.Listing.Entry> list = listing.entries.get();
        if (list.isEmpty()) {
            if (f3 + 14.0f >= f4 && f3 <= f5) {
                this.d.text("Nothing yet.", f + 12.0f, f3 + 2.0f, -10262930, false);
            }
            return f3 + 16.0f;
        }
        for (Setting.Listing.Entry entry : list) {
            float f6 = 18.0f;
            if (f3 + f6 >= f4 && f3 <= f5) {
                boolean bl = this.rowHot(f, f2, f3, f6, n, n2, f4, f5);
                this.rowBg(f, f2, f3, f6, bl);
                this.d.fill(f + 8.0f, f3 + 5.0f, f + 15.0f, f3 + 12.0f, entry.color());
                this.d.text(entry.title(), f + 20.0f, f3 + 5.0f, entry.shown() ? -986894 : -10262930, false);
                this.d.text(entry.sub(), f + 26.0f + (float)this.font.width(entry.title()), f3 + 5.0f, -10262930, false);
                float f7 = f2 - 8.0f;
                Redstone.lamp(this.d, f7 - 34.0f, f3 + 4.0f, 9.0f, entry.shown() ? 1.0f : 0.0f);
                this.clipHit(f7 - 38.0f, f3, f7 - 20.0f, f3 + f6, f4, f5, () -> {
                    entry.toggle().run();
                    this.click(1.0f);
                }, null, "Show / hide this waypoint");
                boolean bl2 = bl && (float)n >= f7 - 14.0f;
                this.d.fill(f7 - 14.0f, f3 + 3.0f, f7, f3 + 15.0f, bl2 ? -7466231 : -14803165);
                this.d.textCentered("x", f7 - 7.0f, f3 + 5.0f, -986894, false);
                this.clipHit(f7 - 14.0f, f3, f7, f3 + f6, f4, f5, () -> {
                    entry.delete().run();
                    this.click(0.7f);
                }, null, "Delete");
            }
            f3 += f6;
        }
        return f3;
    }

    private void ironButton(float f, float f2, float f3, float f4, boolean bl) {
        this.d.fill(f, f2, f + f3, f2 + f4, -16053491);
        this.d.grad(f + 1.0f, f2 + 1.0f, f + f3 - 1.0f, f2 + f4 - 1.0f, bl ? -723466 : -2499875, bl ? -4933958 : -7631470);
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        boolean bl2;
        double d = mouseButtonEvent.x() / (double)this.ui;
        double d2 = mouseButtonEvent.y() / (double)this.ui;
        boolean bl3 = mouseButtonEvent.button() == 1;
        boolean bl4 = bl2 = mouseButtonEvent.button() == 3;
        if (this.capturing != null) {
            if (!bl3) {
                this.capturing.v = 1000 + mouseButtonEvent.button();
                this.capturing = null;
                Pulse.markDirty();
                return true;
            }
            this.capturing = null;
        }
        boolean bl5 = this.searchFocus;
        for (int i = this.hits.size() - 1; i >= 0; --i) {
            boolean bl6;
            Hit hit = this.hits.get(i);
            if (!hit.in(d, d2)) continue;
            boolean bl7 = bl6 = hit.tip != null && hit.tip.startsWith("Type to filter");
            if (bl5 && !bl6) {
                this.searchFocus = false;
            }
            if (bl3 && hit.left != null) {
                this.commitEdit();
                hit.left.run();
                return true;
            }
            if (bl2 && hit.right != null) {
                this.commitEdit();
                hit.right.run();
                return true;
            }
            return true;
        }
        this.commitEdit();
        this.searchFocus = false;
        return super.mouseClicked(mouseButtonEvent, bl);
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double d2) {
        if (this.sliding != null) {
            double d3 = (mouseButtonEvent.x() / (double)this.ui - (double)this.slideX0) / (double)this.slideW;
            this.sliding.set(this.sliding.min + Math.max(0.0, Math.min(1.0, d3)) * (this.sliding.max - this.sliding.min));
            Pulse.markDirty();
            return true;
        }
        return super.mouseDragged(mouseButtonEvent, d, d2);
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        if (this.sliding != null) {
            double d = (mouseButtonEvent.x() / (double)this.ui - (double)this.slideX0) / (double)this.slideW;
            this.sliding.set(this.sliding.min + Math.max(0.0, Math.min(1.0, d)) * (this.sliding.max - this.sliding.min));
            this.sliding = null;
            Pulse.markDirty();
            this.click(1.0f);
            return true;
        }
        return super.mouseReleased(mouseButtonEvent);
    }

    public boolean mouseScrolled(double d, double d2, double d3, double d4) {
        if (d4 == 0.0) {
            return false;
        }
        if (this.open == null) {
            this.targetScroll -= (float)d4 * 30.0f;
        } else {
            this.detailTarget -= (float)d4 * 24.0f;
        }
        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        int n = keyEvent.key();
        if (this.capturing != null) {
            this.capturing.v = n == 41 ? -1 : n;
            this.capturing = null;
            Pulse.markDirty();
            this.click(1.3f);
            return true;
        }
        if (this.editing != null || this.searchFocus) {
            if (n == 41) {
                if (this.editing != null) {
                    this.editing = null;
                }
                this.searchFocus = false;
                return true;
            }
            if (n == 40) {
                this.commitEdit();
                this.searchFocus = false;
                return true;
            }
            if (n == 42) {
                if (this.editing != null && !this.editBuffer.isEmpty()) {
                    this.editBuffer = this.editBuffer.substring(0, this.editBuffer.length() - 1);
                }
                if (this.editing == null && !this.search.isEmpty()) {
                    this.search = this.search.substring(0, this.search.length() - 1);
                    this.targetScroll = 0.0f;
                }
                return true;
            }
            if (keyEvent.isPaste()) {
                String string = this.minecraft.keyboardHandler.getClipboard();
                if (string != null) {
                    this.type(string.replace("\n", " "));
                }
                return true;
            }
            return true;
        }
        if (n == 41 && this.open != null) {
            this.open = null;
            return true;
        }
        if (n == UltraFpsConfig.menuKey) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.capturing != null) {
            return true;
        }
        String string = characterEvent.codepointAsString();
        if (this.editing != null || this.searchFocus) {
            this.type(string);
            return true;
        }
        if (this.open == null && characterEvent.isAllowedChatCharacter() && !string.isBlank()) {
            this.searchFocus = true;
            this.type(string);
            return true;
        }
        return super.charTyped(characterEvent);
    }

    private void type(String string) {
        if (this.editing != null) {
            if (this.editBuffer.length() + string.length() <= this.editing.maxLength) {
                this.editBuffer = this.editBuffer + string;
            }
        } else if (this.searchFocus) {
            if (this.search.length() < 32) {
                this.search = this.search + string;
            }
            this.targetScroll = 0.0f;
        }
    }

    private void commitEdit() {
        if (this.editing != null) {
            this.editing.v = this.editBuffer;
            this.editing = null;
            Pulse.markDirty();
        }
    }

    public void onClose() {
        this.commitEdit();
        Pulse.save();
        this.minecraft.gui.setScreen(this.parent);
    }

    private void click(float f) {
        this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.LEVER_CLICK, (float)f, (float)0.22f));
    }

    private String trim(String string, int n) {
        if (this.font.width(string) <= n) {
            return string;
        }
        while (string.length() > 1 && this.font.width(string + "...") > n) {
            string = string.substring(0, string.length() - 1);
        }
        return string + "...";
    }

    private String trimLeft(String string, int n) {
        if (this.font.width(string) <= n) {
            return string;
        }
        while (string.length() > 1 && this.font.width("..." + string) > n) {
            string = string.substring(1);
        }
        return "..." + string;
    }

    private record Hit(float x0, float y0, float x1, float y1, Runnable left, Runnable right, String tip) {
        boolean in(double d, double d2) {
            return d >= (double)this.x0 && d < (double)this.x1 && d2 >= (double)this.y0 && d2 < (double)this.y1;
        }
    }
}

