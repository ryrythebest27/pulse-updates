/*
 * Decompiled with CFR 0.152.
 */
package ultrafps.pulse.gfx;

import java.awt.Color;

public final class Colors {
    public static final int DUST_OFF = -11923959;
    public static final int DUST_DIM = -9563123;
    public static final int DUST_ON = -1890790;
    public static final int DUST_HOT = -42436;
    public static final int GLOW = -50654;
    public static final int TORCH_STICK = -9745877;
    public static final int TORCH_STICK_DARK = -11914720;
    public static final int TORCH_HEAD_ON = -50402;
    public static final int TORCH_HEAD_CORE = -12112;
    public static final int TORCH_HEAD_OFF = -10806766;
    public static final int BG = -267119594;
    public static final int PANEL = -266724577;
    public static final int CARD = -14671578;
    public static final int CARD_HOVER = -14144976;
    public static final int EDGE = -16053491;
    public static final int LINE = -13881803;
    public static final int TEXT = -986894;
    public static final int TEXT_DIM = -6381144;
    public static final int TEXT_FAINT = -10262930;
    public static final int IRON_HI = -2499875;
    public static final int IRON = -4933958;
    public static final int IRON_LO = -7631470;

    private Colors() {
    }

    public static int alpha(int n, float f) {
        int n2 = Math.round((float)(n >>> 24) * Math.max(0.0f, Math.min(1.0f, f)));
        return n2 << 24 | n & 0xFFFFFF;
    }

    public static int withAlpha(int n, int n2) {
        return (n2 & 0xFF) << 24 | n & 0xFFFFFF;
    }

    public static int mix(int n, int n2, float f) {
        f = Math.max(0.0f, Math.min(1.0f, f));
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

    public static int dust(float f) {
        if (f <= 0.0f) {
            return -11923959;
        }
        return Colors.mix(-9563123, -1890790, f / 15.0f);
    }

    public static int hsv(float f, float f2, float f3) {
        return 0xFF000000 | Color.HSBtoRGB(f, f2, f3) & 0xFFFFFF;
    }
}

