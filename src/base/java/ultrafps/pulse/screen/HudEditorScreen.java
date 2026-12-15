/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.KeyEvent
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.network.chat.Component
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 */
package ultrafps.pulse.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Redstone;
import ultrafps.pulse.screen.PulseMenuScreen;

public final class HudEditorScreen
extends Screen {
    private static final float HANDLE = 5.0f;
    private final Draw d = new Draw();
    private HudModule selected;
    private HudModule dragging;
    private int corner = -1;
    private float offX;
    private float offY;
    private float anchorX;
    private float anchorY;
    private float guideX = -1.0f;
    private float guideY = -1.0f;
    private float buttonHover;
    private long lastFrame;
    private final List<Btn> toolbar = new ArrayList<Btn>();

    public HudEditorScreen() {
        super((Component)Component.literal((String)"Pulse"));
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        guiGraphicsExtractor.fill(0, 0, this.width, this.height, 0x30000000);
    }

    private float bw() {
        return 104.0f * PulseMenuScreen.menuScale();
    }

    private float bh() {
        return 24.0f * PulseMenuScreen.menuScale();
    }

    private float bx() {
        return ((float)this.width - this.bw()) / 2.0f;
    }

    private float by() {
        return ((float)this.height - this.bh()) / 2.0f;
    }

    private boolean onButton(double d, double d2) {
        return d >= (double)this.bx() && d < (double)(this.bx() + this.bw()) && d2 >= (double)this.by() && d2 < (double)(this.by() + this.bh());
    }

    private float ex(HudModule hudModule) {
        return hudModule.screenX(this.width);
    }

    private float ey(HudModule hudModule) {
        return hudModule.screenY(this.height);
    }

    private float ew(HudModule hudModule) {
        return hudModule.w * hudModule.scale.f();
    }

    private float eh(HudModule hudModule) {
        return hudModule.h * hudModule.scale.f();
    }

    private HudModule at(double d, double d2) {
        for (int i = Pulse.HUDS.size() - 1; i >= 0; --i) {
            HudModule hudModule = Pulse.HUDS.get(i);
            if (!hudModule.active() || !(d >= (double)(this.ex(hudModule) - 1.0f)) || !(d < (double)(this.ex(hudModule) + this.ew(hudModule) + 1.0f)) || !(d2 >= (double)(this.ey(hudModule) - 1.0f)) || !(d2 < (double)(this.ey(hudModule) + this.eh(hudModule) + 1.0f))) continue;
            return hudModule;
        }
        return null;
    }

    private int cornerAt(HudModule hudModule, double d, double d2) {
        if (hudModule == null) {
            return -1;
        }
        float f = this.ex(hudModule);
        float f2 = this.ey(hudModule);
        float f3 = f + this.ew(hudModule);
        float f4 = f2 + this.eh(hudModule);
        float[][] fArrayArray = new float[][]{{f, f2}, {f3, f2}, {f, f4}, {f3, f4}};
        for (int i = 0; i < 4; ++i) {
            if (!(Math.abs(d - (double)fArrayArray[i][0]) <= 5.0) || !(Math.abs(d2 - (double)fArrayArray[i][1]) <= 5.0)) continue;
            return i;
        }
        return -1;
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        Object object;
        float f2;
        float f3;
        float f4;
        float f5;
        super.extractRenderState(guiGraphicsExtractor, n, n2, f);
        long l = System.currentTimeMillis();
        float f6 = this.lastFrame == 0L ? 0.0f : Math.min(0.1f, (float)(l - this.lastFrame) / 1000.0f);
        this.lastFrame = l;
        if (this.selected != null && !this.selected.active()) {
            this.selected = null;
        }
        this.d.begin(guiGraphicsExtractor, 0, 0, this.width, this.height);
        Pulse.drawHuds(this.d, this.minecraft, true, this.width, this.height);
        HudModule hudModule = this.dragging != null ? this.dragging : this.at(n, n2);
        for (HudModule hudModule2 : Pulse.HUDS) {
            boolean bl;
            if (!hudModule2.active()) continue;
            f5 = this.ex(hudModule2);
            f4 = this.ey(hudModule2);
            f3 = this.ew(hudModule2);
            f2 = this.eh(hudModule2);
            boolean bl2 = hudModule2 == this.selected;
            boolean bl3 = bl = hudModule2 == hudModule;
            this.d.outline(f5 - 1.0f, f4 - 1.0f, f5 + f3 + 1.0f, f4 + f2 + 1.0f, 1.0f, bl2 ? -42436 : (bl ? -1890790 : 0x40FFFFFF));
            if (bl2 || bl) {
                int n3 = this.cornerAt(hudModule2, n, n2);
                float[][] corners = new float[][]{{f5 - 1.0f, f4 - 1.0f}, {f5 + f3 + 1.0f, f4 - 1.0f}, {f5 - 1.0f, f4 + f2 + 1.0f}, {f5 + f3 + 1.0f, f4 + f2 + 1.0f}};
                for (int i = 0; i < 4; ++i) {
                    boolean bl4 = n3 == i || this.dragging == hudModule2 && this.corner == i;
                    float f7 = bl4 ? 3.5f : 2.5f;
                    this.d.fill(corners[i][0] - f7 - 1.0f, corners[i][1] - f7 - 1.0f, corners[i][0] + f7 + 1.0f, corners[i][1] + f7 + 1.0f, -16053491);
                    this.d.fill(corners[i][0] - f7, corners[i][1] - f7, corners[i][0] + f7, corners[i][1] + f7, bl4 ? -12112 : -1890790);
                }
            }
            if (!bl || bl2) continue;
            String string = hudModule2.name;
            int n4 = this.d.width(string);
            float f8 = f4 - 13.0f < 0.0f ? f4 + f2 + 3.0f : f4 - 13.0f;
            this.d.fill(f5 - 1.0f, f8, f5 + (float)n4 + 5.0f, f8 + 11.0f, -535555050);
            this.d.fill(f5 - 1.0f, f8 + 10.0f, f5 + (float)n4 + 5.0f, f8 + 11.0f, -1890790);
            this.d.text(string, f5 + 2.0f, f8 + 2.0f, -1, false);
        }
        if (this.dragging != null) {
            if (this.guideX >= 0.0f) {
                this.d.fill(this.guideX - 0.5f, 0.0f, this.guideX + 0.5f, this.height, Colors.alpha(-1890790, 0.7f));
            }
            if (this.guideY >= 0.0f) {
                this.d.fill(0.0f, this.guideY - 0.5f, this.width, this.guideY + 0.5f, Colors.alpha(-1890790, 0.7f));
            }
        }
        this.drawToolbar(n, n2);
        float f9 = PulseMenuScreen.menuScale();
        boolean bl = this.onButton(n, n2) && this.dragging == null;
        this.buttonHover += ((bl ? 1.0f : 0.0f) - this.buttonHover) * Math.min(1.0f, f6 * 12.0f);
        f5 = 2.0f * f9;
        f4 = Redstone.logoWidth(f5);
        Redstone.logo(this.d, ((float)this.width - f4) / 2.0f, this.by() - Redstone.logoHeight(f5) - 10.0f, f5, l, 0.95f);
        f3 = this.bx();
        f2 = this.by();
        float f10 = this.bw();
        float f11 = this.bh();
        this.d.fill(f3 - 3.0f, f2 - 3.0f, f3 + f10 + 3.0f, f2 + f11 + 3.0f, Colors.alpha(-50654, 0.08f + 0.12f * this.buttonHover));
        this.d.fill(f3, f2, f3 + f10, f2 + f11, Colors.mix(-1720314608, -860872678, this.buttonHover));
        this.d.fill(f3, f2, f3 + f10, f2 + 1.0f, Colors.alpha(-42436, 0.8f));
        this.d.fill(f3, f2 + f11 - 2.0f, f3 + f10, f2 + f11, -1890790);
        float f12 = (float)(l % 1400L) / 1400.0f;
        this.d.fillTop(f3 + f12 * (f10 - 8.0f), f2 + f11 - 2.0f, f3 + f12 * (f10 - 8.0f) + 8.0f, f2 + f11, -12112);
        Redstone.torch(this.d, f3 + 8.0f, f2 + f11 - 3.0f, 1.0f, true, l);
        Redstone.torch(this.d, f3 + f10 - 10.0f, f2 + f11 - 3.0f, 1.0f, true, l + 300L);
        this.d.text("SETTINGS", f3 + f10 / 2.0f - (float)this.d.width("SETTINGS") * f9 / 2.0f, f2 + (f11 - 8.0f * f9) / 2.0f, -1, true, f9);
        object = this.selected == null ? "Click a HUD to select it  \u2022  Drag to move  \u2022  Pull a corner to resize  \u2022  Esc to finish" : "Drag to move  \u2022  Pull a corner (or scroll) to resize  \u2022  Click empty space to deselect";
        this.d.fill(0.0f, this.height - 14, this.width, this.height, -1879048192);
        this.d.textCentered((String)object, (float)this.width / 2.0f, this.height - 11, -6381144, false);
        Pulse.drawToastsOnly(this.d, this.width);
        this.d.end();
    }

    private void drawToolbar(int n, int n2) {
        this.toolbar.clear();
        HudModule hudModule = this.selected;
        if (hudModule == null || this.dragging != null && this.corner < 0) {
            return;
        }
        String string = Math.round(hudModule.scale.v * 100.0) + "%";
        float f = 17 + this.d.width(string) + 4 + 13 + 6 + 13 + 6 + this.d.width("RESET") + 8;
        float f2 = this.d.width(hudModule.name) + 10;
        float f3 = Math.max(f, f2);
        float f4 = Math.max(2.0f, Math.min((float)this.width - f3 - 2.0f, this.ex(hudModule)));
        float f5 = this.ey(hudModule) + this.eh(hudModule) + 5.0f;
        if (f5 + 26.0f > (float)(this.height - 16)) {
            f5 = this.ey(hudModule) - 31.0f;
        }
        if (f5 < 2.0f) {
            f5 = 2.0f;
        }
        this.d.fill(f4 - 1.0f, f5 - 1.0f, f4 + f3 + 1.0f, f5 + 27.0f, -16053491);
        this.d.fill(f4, f5, f4 + f3, f5 + 26.0f, -266724577);
        this.d.fill(f4, f5 + 25.0f, f4 + f3, f5 + 26.0f, -1890790);
        this.d.text(hudModule.name, f4 + 4.0f, f5 + 2.0f, -986894, false);
        float f6 = f4 + 3.0f;
        float f7 = f5 + 12.0f;
        f6 = this.button(f6, f7, "-", n, n2, () -> this.resize(hudModule, hudModule.scale.v - 0.05));
        this.d.text(string, f6 + 3.0f, f7 + 2.0f, -15770, false);
        f6 += (float)(this.d.width(string) + 6);
        f6 = this.button(f6, f7, "+", n, n2, () -> this.resize(hudModule, hudModule.scale.v + 0.05));
        f6 += 4.0f;
        f6 = this.button(f6, f7, "\u2022\u2022\u2022", n, n2, () -> this.minecraft.gui.setScreen((Screen)new PulseMenuScreen(this, hudModule)));
        this.button(f6 += 4.0f, f7, "RESET", n, n2, () -> {
            hudModule.resetPosition();
            Pulse.toast(hudModule.name + " reset", true);
        });
    }

    private float button(float f, float f2, String string, int n, int n2, Runnable runnable) {
        float f3 = Math.max(13, this.d.width(string) + 6);
        boolean bl = (float)n >= f && (float)n < f + f3 && (float)n2 >= f2 && (float)n2 < f2 + 11.0f;
        this.d.fill(f, f2, f + f3, f2 + 11.0f, bl ? -12960700 : -14276819);
        this.d.textCentered(string, f + f3 / 2.0f, f2 + 2.0f, bl ? -1 : -6381144, false);
        this.toolbar.add(new Btn(f, f2, f + f3, f2 + 11.0f, runnable));
        return f + f3;
    }

    private void resize(HudModule hudModule, double d) {
        float f = this.ew(hudModule);
        float f2 = this.eh(hudModule);
        float f3 = this.ex(hudModule);
        float f4 = this.ey(hudModule);
        hudModule.scale.set(d);
        if (hudModule.draggable()) {
            hudModule.moveTo(f3 + (f - this.ew(hudModule)) / 2.0f, f4 + (f2 - this.eh(hudModule)) / 2.0f, this.width, this.height);
        }
        Pulse.markDirty();
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        HudModule object;
        boolean bl2;
        double d = mouseButtonEvent.x();
        double d2 = mouseButtonEvent.y();
        boolean bl3 = bl2 = mouseButtonEvent.button() == 1;
        if (bl2) {
            for (Btn btn : this.toolbar) {
                if (!btn.in(d, d2)) continue;
                this.click(1.1f);
                btn.run().run();
                return true;
            }
            if (this.onButton(d, d2)) {
                this.click(1.0f);
                this.minecraft.gui.setScreen((Screen)new PulseMenuScreen(this, null));
                return true;
            }
            object = this.selected != null && this.cornerAt(this.selected, d, d2) >= 0 ? this.selected : this.at(d, d2);
            int n = this.cornerAt((HudModule)object, d, d2);
            if (object != null && n >= 0) {
                this.selected = object;
                this.dragging = object;
                this.corner = n;
                float f = this.ex((HudModule)object);
                float f2 = this.ey((HudModule)object);
                float f3 = f + this.ew((HudModule)object);
                float f4 = f2 + this.eh((HudModule)object);
                this.anchorX = n == 0 || n == 2 ? f3 : f;
                this.anchorY = n == 0 || n == 1 ? f4 : f2;
                return true;
            }
        }
        if ((object = this.at(d, d2)) == null) {
            if (bl2) {
                this.selected = null;
            }
            return super.mouseClicked(mouseButtonEvent, bl);
        }
        if (bl2) {
            this.selected = object;
            if (((HudModule)object).draggable()) {
                this.dragging = object;
                this.corner = -1;
                this.offX = (float)d - this.ex((HudModule)object);
                this.offY = (float)d2 - this.ey((HudModule)object);
            }
            return true;
        }
        if (mouseButtonEvent.button() == 3) {
            this.click(1.0f);
            this.minecraft.gui.setScreen((Screen)new PulseMenuScreen(this, (Module)object));
            return true;
        }
        return true;
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double d2) {
        if (this.dragging == null) {
            return super.mouseDragged(mouseButtonEvent, d, d2);
        }
        HudModule hudModule = this.dragging;
        float f = (float)mouseButtonEvent.x();
        float f2 = (float)mouseButtonEvent.y();
        if (this.corner >= 0) {
            float f3;
            float f4 = Math.abs(f - this.anchorX) / Math.max(1.0f, hudModule.w);
            float f5 = Math.abs(f2 - this.anchorY) / Math.max(1.0f, hudModule.h);
            hudModule.scale.set(Math.max(f4, f5));
            float f6 = hudModule.scale.f();
            float f7 = this.corner == 0 || this.corner == 2 ? this.anchorX - hudModule.w * f6 : this.anchorX;
            float f8 = f3 = this.corner == 0 || this.corner == 1 ? this.anchorY - hudModule.h * f6 : this.anchorY;
            if (hudModule.draggable()) {
                hudModule.moveTo(f7, f3, this.width, this.height);
            }
            Pulse.markDirty();
            return true;
        }
        float f9 = this.ew(hudModule);
        float f10 = this.eh(hudModule);
        float f11 = f - this.offX;
        float f12 = f2 - this.offY;
        this.guideX = -1.0f;
        this.guideY = -1.0f;
        float f13 = (float)this.width / 2.0f;
        float f14 = (float)this.height / 2.0f;
        if (Math.abs(f11 + f9 / 2.0f - f13) < 4.0f) {
            f11 = f13 - f9 / 2.0f;
            this.guideX = f13;
        }
        if (Math.abs(f12 + f10 / 2.0f - f14) < 4.0f) {
            f12 = f14 - f10 / 2.0f;
            this.guideY = f14;
        }
        if (Math.abs(f11) < 4.0f) {
            f11 = 0.0f;
        }
        if (Math.abs(f12) < 4.0f) {
            f12 = 0.0f;
        }
        if (Math.abs(f11 + f9 - (float)this.width) < 4.0f) {
            f11 = (float)this.width - f9;
        }
        if (Math.abs(f12 + f10 - (float)this.height) < 4.0f) {
            f12 = (float)this.height - f10;
        }
        for (HudModule hudModule2 : Pulse.HUDS) {
            if (hudModule2 == hudModule || !hudModule2.active()) continue;
            float f15 = this.ex(hudModule2);
            float f16 = this.ey(hudModule2);
            float f17 = this.ew(hudModule2);
            float f18 = this.eh(hudModule2);
            if (Math.abs(f11 - f15) < 3.0f) {
                f11 = f15;
                this.guideX = f15;
            } else if (Math.abs(f11 + f9 - (f15 + f17)) < 3.0f) {
                f11 = f15 + f17 - f9;
                this.guideX = f15 + f17;
            }
            if (Math.abs(f12 - (f16 + f18 + 2.0f)) < 3.0f) {
                this.guideY = f12 = f16 + f18 + 2.0f;
                continue;
            }
            if (!(Math.abs(f12 + f10 + 2.0f - f16) < 3.0f)) continue;
            f12 = f16 - f10 - 2.0f;
            this.guideY = f16;
        }
        hudModule.moveTo(f11, f12, this.width, this.height);
        return true;
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        if (this.dragging != null) {
            this.dragging = null;
            this.corner = -1;
            this.guideY = -1.0f;
            this.guideX = -1.0f;
            Pulse.markDirty();
            return true;
        }
        return super.mouseReleased(mouseButtonEvent);
    }

    public boolean mouseScrolled(double d, double d2, double d3, double d4) {
        HudModule hudModule = this.at(d, d2);
        if (hudModule == null) {
            hudModule = this.selected;
        }
        if (hudModule == null || d4 == 0.0) {
            return false;
        }
        this.resize(hudModule, hudModule.scale.v + (d4 > 0.0 ? 0.05 : -0.05));
        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == UltraFpsConfig.menuKey) {
            this.onClose();
            return true;
        }
        if (this.selected != null && (keyEvent.key() == 46 || keyEvent.key() == 45)) {
            this.resize(this.selected, this.selected.scale.v + (keyEvent.key() == 46 ? 0.05 : -0.05));
            return true;
        }
        return super.keyPressed(keyEvent);
    }

    public void onClose() {
        Pulse.save();
        this.minecraft.gui.setScreen(null);
    }

    private void click(float f) {
        this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.STONE_BUTTON_CLICK_ON, (float)f, (float)0.3f));
    }

    private record Btn(float x0, float y0, float x1, float y1, Runnable run) {
        boolean in(double d, double d2) {
            return d >= (double)this.x0 && d < (double)this.x1 && d2 >= (double)this.y0 && d2 < (double)this.y1;
        }
    }
}

