/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.Font
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.navigation.ScreenRectangle
 *  net.minecraft.client.renderer.RenderPipelines
 *  net.minecraft.client.renderer.state.gui.GuiElementRenderState
 *  net.minecraft.client.renderer.state.gui.GuiRenderState
 *  net.minecraft.client.renderer.state.gui.GuiTextRenderState
 *  net.minecraft.locale.Language
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.resources.Identifier
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.world.item.ItemStack
 *  org.joml.Matrix3x2f
 *  org.joml.Matrix3x2fStack
 *  org.joml.Matrix3x2fc
 */
package ultrafps.pulse.gfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import ultrafps.mixin.GuiGraphicsExtractorAccessor;
import ultrafps.pulse.gfx.Batch;

public final class Draw {
    private static final Matrix3x2f IDENTITY = new Matrix3x2f();
    private final List<Batch[]> pool = new ArrayList<Batch[]>();
    private int parity;
    private int layer;
    private GuiGraphicsExtractor g;
    private GuiRenderState rs;
    public Font font;
    private Batch base;
    private Batch top;
    private int bx0;
    private int by0;
    private int bx1;
    private int by1;
    private HashMap<TextKey, GuiTextRenderState> textNow = new HashMap();
    private HashMap<TextKey, GuiTextRenderState> textPrev = new HashMap();
    private boolean reuse;
    private ScreenRectangle scissor;
    private int scissorDepth;
    private float ox;
    private float oy;
    private float s = 1.0f;

    public GuiGraphicsExtractor g() {
        return this.g;
    }

    public void begin(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, int n3, int n4) {
        Minecraft minecraft = Minecraft.getInstance();
        this.g = guiGraphicsExtractor;
        this.rs = ((GuiGraphicsExtractorAccessor)guiGraphicsExtractor).ultrafps$renderState();
        this.font = minecraft.font;
        this.reuse = minecraft.gui.overlay() == null;
        HashMap<TextKey, GuiTextRenderState> hashMap = this.textPrev;
        this.textPrev = this.textNow;
        this.textNow = hashMap;
        this.textNow.clear();
        if (!this.reuse) {
            this.textPrev.clear();
        }
        this.parity ^= 1;
        this.layer = -1;
        this.scissor = null;
        this.scissorDepth = 0;
        this.bx0 = n;
        this.by0 = n2;
        this.bx1 = n3;
        this.by1 = n4;
        this.origin(0.0f, 0.0f, 1.0f);
        this.newLayer();
    }

    private void newLayer() {
        ++this.layer;
        while (this.pool.size() <= this.layer) {
            this.pool.add(new Batch[]{new Batch(), new Batch(), new Batch(), new Batch()});
        }
        Batch[] batchArray = this.pool.get(this.layer);
        this.base = batchArray[this.parity * 2];
        this.top = batchArray[this.parity * 2 + 1];
        this.base.begin(this.bx0, this.by0, this.bx1, this.by1);
        this.top.begin(this.bx0, this.by0, this.bx1, this.by1);
        this.rs.addGuiElement((GuiElementRenderState)this.base);
    }

    public void layer() {
        this.flushTop();
        this.g.nextStratum();
        this.newLayer();
    }

    private void flushTop() {
        if (this.top.size() > 0) {
            this.rs.addGuiElement((GuiElementRenderState)this.top);
        }
    }

    public void end() {
        while (this.scissorDepth > 0) {
            this.noScissor();
        }
        this.flushTop();
    }

    public void origin(float f, float f2, float f3) {
        this.ox = f;
        this.oy = f2;
        this.s = f3;
    }

    public float sx(float f) {
        return this.ox + f * this.s;
    }

    public float sy(float f) {
        return this.oy + f * this.s;
    }

    public void scissor(int n, int n2, int n3, int n4) {
        this.scissor = new ScreenRectangle(n, n2, Math.max(0, n3 - n), Math.max(0, n4 - n2));
        this.base.clip(n, n2, n3, n4);
        this.top.clip(n, n2, n3, n4);
        this.g.enableScissor(n, n2, n3, n4);
        ++this.scissorDepth;
    }

    public void scissorLocal(float f, float f2, float f3, float f4) {
        this.scissor(Math.round(this.sx(f)), Math.round(this.sy(f2)), Math.round(this.sx(f3)), Math.round(this.sy(f4)));
    }

    public void noScissor() {
        if (this.scissorDepth == 0) {
            return;
        }
        this.scissor = null;
        this.base.noClip();
        this.top.noClip();
        this.g.disableScissor();
        --this.scissorDepth;
    }

    public void fill(float f, float f2, float f3, float f4, int n) {
        this.base.rect(this.sx(f), this.sy(f2), this.sx(f3), this.sy(f4), n, n);
    }

    public void grad(float f, float f2, float f3, float f4, int n, int n2) {
        this.base.rect(this.sx(f), this.sy(f2), this.sx(f3), this.sy(f4), n, n2);
    }

    public void fillTop(float f, float f2, float f3, float f4, int n) {
        this.top.rect(this.sx(f), this.sy(f2), this.sx(f3), this.sy(f4), n, n);
    }

    public void outline(float f, float f2, float f3, float f4, float f5, int n) {
        this.fill(f, f2, f3, f2 + f5, n);
        this.fill(f, f4 - f5, f3, f4, n);
        this.fill(f, f2 + f5, f + f5, f4 - f5, n);
        this.fill(f3 - f5, f2 + f5, f3, f4 - f5, n);
    }

    public void line(float f, float f2, float f3, float f4, float f5, int n) {
        this.line(f, f2, f3, f4, f5, n, false);
    }

    public void line(float f, float f2, float f3, float f4, float f5, int n, boolean bl) {
        float f6;
        float f7;
        float f8 = this.sx(f);
        float f9 = this.sy(f2);
        float f10 = this.sx(f3);
        float f11 = f10 - f8;
        float f12 = (float)Math.sqrt(f11 * f11 + (f7 = (f6 = this.sy(f4)) - f9) * f7);
        if (f12 < 1.0E-4f) {
            return;
        }
        float f13 = -f7 / f12 * f5 * this.s * 0.5f;
        float f14 = f11 / f12 * f5 * this.s * 0.5f;
        (bl ? this.top : this.base).quad(f8 + f13, f9 + f14, f8 - f13, f9 - f14, f10 - f13, f6 - f14, f10 + f13, f6 + f14, n, n, n, n);
    }

    public void tri(float f, float f2, float f3, float f4, float f5, float f6, int n) {
        this.base.quad(this.sx(f), this.sy(f2), this.sx(f3), this.sy(f4), this.sx(f5), this.sy(f6), this.sx(f5), this.sy(f6), n, n, n, n);
    }

    public int width(String string) {
        return this.font.width(string);
    }

    public void text(String string, float f, float f2, int n, boolean bl) {
        this.addText(string, this.sx(f), this.sy(f2), n, this.s, bl);
    }

    public void text(String string, float f, float f2, int n, boolean bl, float f3) {
        this.addText(string, this.sx(f), this.sy(f2), n, this.s * f3, bl);
    }

    public void text(FormattedCharSequence formattedCharSequence, float f, float f2, int n, boolean bl) {
        this.addText(formattedCharSequence, this.sx(f), this.sy(f2), n, this.s, bl);
    }

    public void textCentered(String string, float f, float f2, int n, boolean bl) {
        this.text(string, f - (float)this.font.width(string) / 2.0f, f2, n, bl);
    }

    public void textRight(String string, float f, float f2, int n, boolean bl) {
        this.text(string, f - (float)this.font.width(string), f2, n, bl);
    }

    private void addText(Object object, float f, float f2, int n, float f3, boolean bl) {
        if (n >>> 24 == 0) {
            return;
        }
        if (f3 == 1.0f) {
            f = Math.round(f);
            f2 = Math.round(f2);
        }
        TextKey textKey = new TextKey(object, f, f2, n, f3, bl, this.scissor);
        GuiTextRenderState guiTextRenderState = null;
        if (this.reuse && (guiTextRenderState = this.textPrev.get(textKey)) == null) {
            guiTextRenderState = this.textNow.get(textKey);
        }
        if (guiTextRenderState == null) {
            FormattedCharSequence formattedCharSequence;
            String string;
            if (object instanceof String) {
                string = (String)object;
                formattedCharSequence = Language.getInstance().getVisualOrder(FormattedText.of((String)string));
            } else {
                formattedCharSequence = (FormattedCharSequence)object;
            }
            if (f3 == 1.0f && f == (float)((int)f) && f2 == (float)((int)f2)) {
                guiTextRenderState = new GuiTextRenderState(this.font, formattedCharSequence, (Matrix3x2fc)IDENTITY, (int)f, (int)f2, n, 0, bl, false, this.scissor);
            } else {
                Matrix3x2f matrix = new Matrix3x2f().translate(f, f2).scale(f3);
                guiTextRenderState = new GuiTextRenderState(this.font, formattedCharSequence, (Matrix3x2fc)matrix, 0, 0, n, 0, bl, false, this.scissor);
            }
        }
        if (this.reuse) {
            this.textNow.put(textKey, guiTextRenderState);
        }
        this.rs.addText(guiTextRenderState);
    }

    public void item(ItemStack itemStack, float f, float f2) {
        this.item(itemStack, f, f2, 1.0f, false);
    }

    public void item(ItemStack itemStack, float f, float f2, float f3, boolean bl) {
        if (itemStack == null || itemStack.isEmpty()) {
            return;
        }
        Matrix3x2fStack matrix3x2fStack = this.g.pose();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate(this.sx(f), this.sy(f2));
        matrix3x2fStack.scale(this.s * f3);
        this.g.item(itemStack, 0, 0);
        if (bl) {
            this.g.itemDecorations(this.font, itemStack, 0, 0);
        }
        matrix3x2fStack.popMatrix();
    }

    public void sprite(Identifier identifier, float f, float f2, int n, int n2) {
        Matrix3x2fStack matrix3x2fStack = this.g.pose();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate(this.sx(f), this.sy(f2));
        matrix3x2fStack.scale(this.s);
        this.g.blitSprite(RenderPipelines.GUI_TEXTURED, identifier, 0, 0, n, n2);
        matrix3x2fStack.popMatrix();
    }

    public float scale() {
        return this.s;
    }

    private record TextKey(Object text, float x, float y, int color, float scale, boolean shadow, ScreenRectangle scissor) {
    }
}

