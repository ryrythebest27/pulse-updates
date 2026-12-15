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
package ultrafps.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Arrays;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

final class Mesh
implements GuiElementRenderState {
    private static final int STRIDE = 6;
    private int[] data = new int[3072];
    private int count;
    private ScreenRectangle bounds;
    private boolean clipping;
    private int clipX0;
    private int clipY0;
    private int clipX1;
    private int clipY1;

    Mesh() {
    }

    void begin(int n, int n2, int n3, int n4) {
        this.count = 0;
        this.clipping = false;
        this.bounds = new ScreenRectangle(n, n2, Math.max(1, n3 - n), Math.max(1, n4 - n2));
    }

    void clip(int n, int n2, int n3, int n4) {
        this.clipping = true;
        this.clipX0 = n;
        this.clipY0 = n2;
        this.clipX1 = n3;
        this.clipY1 = n4;
    }

    void noClip() {
        this.clipping = false;
    }

    void fill(int n, int n2, int n3, int n4, int n5) {
        this.grad(n, n2, n3, n4, n5, n5);
    }

    void grad(int n, int n2, int n3, int n4, int n5, int n6) {
        int n7;
        int n8;
        if (n > n3) {
            n8 = n;
            n = n3;
            n3 = n8;
        }
        if (n2 > n4) {
            n8 = n2;
            n2 = n4;
            n4 = n8;
            n7 = n5;
            n5 = n6;
            n6 = n7;
        }
        if ((n5 | n6) >>> 24 == 0) {
            return;
        }
        if (this.clipping) {
            n8 = n4 - n2;
            n7 = Math.max(n, this.clipX0);
            int n9 = Math.min(n3, this.clipX1);
            int n10 = Math.max(n2, this.clipY0);
            int n11 = Math.min(n4, this.clipY1);
            if (n7 >= n9 || n10 >= n11) {
                return;
            }
            if (n5 != n6 && n8 > 0 && (n10 != n2 || n11 != n4)) {
                int n12 = Mesh.lerp(n5, n6, (float)(n10 - n2) / (float)n8);
                int n13 = Mesh.lerp(n5, n6, (float)(n11 - n2) / (float)n8);
                n5 = n12;
                n6 = n13;
            }
            n = n7;
            n3 = n9;
            n2 = n10;
            n4 = n11;
        } else if (n == n3 || n2 == n4) {
            return;
        }
        n8 = this.count * 6;
        if (n8 + 6 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
        }
        this.data[n8] = n;
        this.data[n8 + 1] = n2;
        this.data[n8 + 2] = n3;
        this.data[n8 + 3] = n4;
        this.data[n8 + 4] = n5;
        this.data[n8 + 5] = n6;
        ++this.count;
    }

    int size() {
        return this.count;
    }

    private static int lerp(int n, int n2, float f) {
        int n3 = n >>> 24;
        int n4 = n >> 16 & 0xFF;
        int n5 = n >> 8 & 0xFF;
        int n6 = n & 0xFF;
        int n7 = n2 >>> 24;
        int n8 = n2 >> 16 & 0xFF;
        int n9 = n2 >> 8 & 0xFF;
        int n10 = n2 & 0xFF;
        return Math.round((float)n3 + (float)(n7 - n3) * f) << 24 | Math.round((float)n4 + (float)(n8 - n4) * f) << 16 | Math.round((float)n5 + (float)(n9 - n5) * f) << 8 | Math.round((float)n6 + (float)(n10 - n6) * f);
    }

    public void buildVertices(VertexConsumer vertexConsumer) {
        int[] nArray = this.data;
        int n = this.count * 6;
        for (int i = 0; i < n; i += 6) {
            float f = nArray[i];
            float f2 = nArray[i + 1];
            float f3 = nArray[i + 2];
            float f4 = nArray[i + 3];
            int n2 = nArray[i + 4];
            int n3 = nArray[i + 5];
            vertexConsumer.addVertex(f, f2, 0.0f).setColor(n2);
            vertexConsumer.addVertex(f, f4, 0.0f).setColor(n3);
            vertexConsumer.addVertex(f3, f4, 0.0f).setColor(n3);
            vertexConsumer.addVertex(f3, f2, 0.0f).setColor(n2);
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

