/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  com.mojang.renderpearl.api.pipeline.RenderPipeline
 *  net.minecraft.client.gui.navigation.ScreenRectangle
 *  net.minecraft.client.gui.render.TextureSetup
 *  net.minecraft.client.renderer.RenderPipelines
 *  net.minecraft.client.renderer.state.gui.GuiElementRenderState
 */
package ultrafps.pulse.gfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Arrays;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import ultrafps.pulse.gfx.Colors;

public final class Batch
implements GuiElementRenderState {
    private float[] xy = new float[4096];
    private int[] col = new int[2048];
    private int quads;
    private ScreenRectangle bounds;
    private boolean clip;
    private float cx0;
    private float cy0;
    private float cx1;
    private float cy1;

    public void begin(int n, int n2, int n3, int n4) {
        this.quads = 0;
        this.clip = false;
        this.bounds = new ScreenRectangle(n, n2, Math.max(1, n3 - n), Math.max(1, n4 - n2));
    }

    public void clip(float f, float f2, float f3, float f4) {
        this.clip = true;
        this.cx0 = f;
        this.cy0 = f2;
        this.cx1 = f3;
        this.cy1 = f4;
    }

    public void noClip() {
        this.clip = false;
    }

    public int size() {
        return this.quads;
    }

    public void rect(float f, float f2, float f3, float f4, int n, int n2) {
        float f5;
        if (f > f3) {
            f5 = f;
            f = f3;
            f3 = f5;
        }
        if (f2 > f4) {
            f5 = f2;
            f2 = f4;
            f4 = f5;
            int n3 = n;
            n = n2;
            n2 = n3;
        }
        if ((n | n2) >>> 24 == 0) {
            return;
        }
        if (this.clip) {
            f5 = f4 - f2;
            float f6 = Math.max(f, this.cx0);
            float f7 = Math.min(f3, this.cx1);
            float f8 = Math.max(f2, this.cy0);
            float f9 = Math.min(f4, this.cy1);
            if (f6 >= f7 || f8 >= f9) {
                return;
            }
            if (n != n2 && f5 > 0.0f && (f8 != f2 || f9 != f4)) {
                int n4 = Colors.mix(n, n2, (f8 - f2) / f5);
                int n5 = Colors.mix(n, n2, (f9 - f2) / f5);
                n = n4;
                n2 = n5;
            }
            f = f6;
            f3 = f7;
            f2 = f8;
            f4 = f9;
        } else if (f == f3 || f2 == f4) {
            return;
        }
        this.quad(f, f2, f, f4, f3, f4, f3, f2, n, n2, n2, n);
    }

    public void quad(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int n, int n2, int n3, int n4) {
        int n5 = this.quads * 8;
        int n6 = this.quads * 4;
        if (n5 + 8 > this.xy.length) {
            this.xy = Arrays.copyOf(this.xy, this.xy.length * 2);
            this.col = Arrays.copyOf(this.col, this.col.length * 2);
        }
        this.xy[n5] = f;
        this.xy[n5 + 1] = f2;
        this.xy[n5 + 2] = f3;
        this.xy[n5 + 3] = f4;
        this.xy[n5 + 4] = f5;
        this.xy[n5 + 5] = f6;
        this.xy[n5 + 6] = f7;
        this.xy[n5 + 7] = f8;
        this.col[n6] = n;
        this.col[n6 + 1] = n2;
        this.col[n6 + 2] = n3;
        this.col[n6 + 3] = n4;
        ++this.quads;
    }

    public void buildVertices(VertexConsumer vertexConsumer) {
        if (this.quads == 0) {
            for (int i = 0; i < 4; ++i) {
                vertexConsumer.addVertex(0.0f, 0.0f, 0.0f).setColor(0);
            }
            return;
        }
        float[] fArray = this.xy;
        int[] nArray = this.col;
        for (int i = 0; i < this.quads; ++i) {
            int n = i * 8;
            int n2 = i * 4;
            vertexConsumer.addVertex(fArray[n], fArray[n + 1], 0.0f).setColor(nArray[n2]);
            vertexConsumer.addVertex(fArray[n + 2], fArray[n + 3], 0.0f).setColor(nArray[n2 + 1]);
            vertexConsumer.addVertex(fArray[n + 4], fArray[n + 5], 0.0f).setColor(nArray[n2 + 2]);
            vertexConsumer.addVertex(fArray[n + 6], fArray[n + 7], 0.0f).setColor(nArray[n2 + 3]);
        }
    }

    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    public ScreenRectangle scissorArea() {
        return null;
    }

    public ScreenRectangle bounds() {
        return this.bounds;
    }
}

