/*
 * Decompiled with CFR 0.152.
 */
package ultrafps.pulse.gfx;

import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;

public final class Redstone {
    private static final String[][] FONT = new String[][]{{"11110", "10001", "10001", "11110", "10000", "10000", "10000"}, {"10001", "10001", "10001", "10001", "10001", "10001", "01110"}, {"10000", "10000", "10000", "10000", "10000", "10000", "11111"}, {"01111", "10000", "10000", "01110", "00001", "00001", "11110"}, {"11111", "10000", "10000", "11110", "10000", "10000", "11111"}};

    private Redstone() {
    }

    public static float logoWidth(float f) {
        return 31.0f * f;
    }

    public static float logoHeight(float f) {
        return 12.5f * f;
    }

    public static void logo(Draw draw, float f, float f2, float f3, long l, float f4) {
        float f5;
        float f6;
        int n;
        float f7 = f;
        for (String[] stringArray : FONT) {
            for (n = 0; n < 7; ++n) {
                String string = stringArray[n];
                for (int i = 0; i < 5; ++i) {
                    if (string.charAt(i) != '1') continue;
                    f6 = f7 + (float)i * f3;
                    f5 = f2 + (float)n * f3;
                    draw.fill(f6, f5, f6 + f3, f5 + f3, Colors.alpha(-1890790, f4));
                    draw.fill(f6, f5, f6 + f3, f5 + Math.max(1.0f, f3 * 0.28f), Colors.alpha(-42436, f4));
                    draw.fill(f6, f5 + f3 - Math.max(1.0f, f3 * 0.22f), f6 + f3, f5 + f3, Colors.alpha(-7466231, f4));
                }
            }
            f7 += 6.5f * f3;
        }
        float f8 = Redstone.logoWidth(f3);
        float f9 = f2 + 10.0f * f3;
        float[][] fArrayArray = new float[][]{{0.0f, 0.0f}, {0.3f, 0.0f}, {0.36f, -0.8f}, {0.4f, 0.0f}, {0.46f, 0.0f}, {0.5f, -2.4f}, {0.55f, 1.8f}, {0.59f, 0.0f}, {0.66f, 0.0f}, {0.7f, -0.6f}, {0.74f, 0.0f}, {1.0f, 0.0f}};
        float f10 = (float)(l % 1800L) / 1800.0f;
        n = 0;
        while (n + 1 < fArrayArray.length) {
            float f11 = f + fArrayArray[n][0] * f8;
            float f12 = f9 + fArrayArray[n][1] * f3;
            f6 = f + fArrayArray[n + 1][0] * f8;
            f5 = f9 + fArrayArray[n + 1][1] * f3;
            draw.line(f11, f12, f6, f5, Math.max(1.0f, f3 * 0.55f), Colors.alpha(-9563123, f4));
            ++n;
        }
        for (n = 0; n < 10; ++n) {
            float f13 = f10 - (float)n * 0.012f;
            if (f13 < 0.0f) continue;
            float[] fArray = Redstone.along(fArrayArray, f13);
            f6 = Math.max(1.0f, f3 * (0.9f - (float)n * 0.07f));
            int n2 = Colors.alpha(n == 0 ? -7984 : -42436, f4 * (1.0f - (float)n / 10.0f));
            draw.fillTop(f + fArray[0] * f8 - f6 / 2.0f, f9 + fArray[1] * f3 - f6 / 2.0f, f + fArray[0] * f8 + f6 / 2.0f, f9 + fArray[1] * f3 + f6 / 2.0f, n2);
        }
    }

    private static float[] along(float[][] fArray, float f) {
        int n = 0;
        while (n + 1 < fArray.length) {
            if (f <= fArray[n + 1][0]) {
                float f2 = (f - fArray[n][0]) / Math.max(1.0E-5f, fArray[n + 1][0] - fArray[n][0]);
                return new float[]{f, fArray[n][1] + (fArray[n + 1][1] - fArray[n][1]) * f2};
            }
            ++n;
        }
        return new float[]{1.0f, 0.0f};
    }

    public static void torch(Draw draw, float f, float f2, float f3, boolean bl, long l) {
        if (f3 <= 0.0f) {
            return;
        }
        float f4 = (1.0f - Redstone.ease(f3)) * -10.0f;
        float f5 = f3 < 1.0f ? 1.0f + (float)Math.sin((double)f3 * Math.PI) * 0.15f : 1.0f;
        float f6 = 8.0f / f5;
        float f7 = f2 - f6 - 3.0f + f4;
        if (bl) {
            float f8 = 0.75f + 0.25f * (float)Math.sin((double)l / 90.0 + (double)f);
            draw.fill(f - 4.0f, f7 - 4.0f, f + 6.0f, f7 + 6.0f, Colors.alpha(-50654, 0.18f * f8 * f3));
            draw.fill(f - 2.0f, f7 - 2.0f, f + 4.0f, f7 + 4.0f, Colors.alpha(-50654, 0.3f * f8 * f3));
        }
        draw.fill(f, f7 + 3.0f, f + 2.0f, f2 + f4, Colors.alpha(-9745877, f3));
        draw.fill(f + 1.0f, f7 + 3.0f, f + 2.0f, f2 + f4, Colors.alpha(-11914720, f3));
        draw.fill(f - 0.5f, f7, f + 2.5f, f7 + 3.0f, Colors.alpha(bl ? -50402 : -10806766, f3));
        if (bl) {
            draw.fill(f + 0.5f, f7 + 0.5f, f + 1.5f, f7 + 1.5f, Colors.alpha(-12112, f3));
        }
    }

    private static float ease(float f) {
        if (f >= 1.0f) {
            return 1.0f;
        }
        float f2 = 1.0f - (1.0f - f) * (1.0f - f);
        return f2 + (float)Math.sin((double)f * Math.PI) * 0.08f;
    }

    public static void wire(Draw draw, float f, float f2, float f3, float f4, float f5, long l) {
        float f6 = f3 - f;
        float f7 = f4 - f2;
        float f8 = f6 + f7;
        float f9 = f5 * f8;
        Redstone.seg(draw, f, f4 - 1.0f, f3, f4, f6, 0.0f, f9, true, l);
        Redstone.seg(draw, f3 - 1.0f, f2, f3, f4, f7, f6, f9, false, l);
        Redstone.seg(draw, f, f2, f + 1.0f, f4, f7, 0.0f, f9, false, l);
        Redstone.seg(draw, f, f2, f3, f2 + 1.0f, f6, f7, f9, true, l);
    }

    private static void seg(Draw draw, float f, float f2, float f3, float f4, float f5, float f6, float f7, boolean bl, long l) {
        float f8 = Math.max(0.0f, Math.min(f5, f7 - f6));
        if (bl) {
            float f9 = f + f8;
            if (f8 > 0.0f) {
                float f10 = 1.0f - f6 / Math.max(1.0f, f5 * 2.0f) * 0.35f;
                draw.fill(f, f2, f9, f4, Colors.mix(-9563123, -1890790, f10));
                draw.fill(f, f2 - 1.0f, f9, f2, Colors.alpha(-50654, 0.22f));
            }
            if (f9 < f3) {
                draw.fill(f9, f2, f3, f4, -11923959);
            }
        } else {
            float f11 = f4 - f8;
            if (f8 > 0.0f) {
                float f12 = 1.0f - f6 / Math.max(1.0f, f5 * 2.0f) * 0.35f;
                draw.fill(f, f11, f3, f4, Colors.mix(-9563123, -1890790, f12));
            }
            if (f11 > f2) {
                draw.fill(f, f2, f3, f11, -11923959);
            }
        }
    }

    public static void sparks(Draw draw, float f, float f2, float f3, int n) {
        if (f3 < 0.0f || f3 > 1.0f) {
            return;
        }
        for (int i = 0; i < 6; ++i) {
            long l = (long)n * 31L + (long)i * 7919L & 0xFFFFL;
            float f4 = (float)(l % 628L) / 100.0f;
            float f5 = 6.0f + (float)(l % 7L);
            float f6 = f + (float)Math.cos(f4) * f5 * f3;
            float f7 = f2 - f3 * 10.0f - (float)Math.abs(Math.sin(f4)) * f5 * f3;
            float f8 = 1.0f - f3;
            draw.fillTop(f6, f7, f6 + 1.2f, f7 + 1.2f, Colors.alpha(i % 2 == 0 ? -42436 : -12112, f8));
        }
    }

    public static void lamp(Draw draw, float f, float f2, float f3, float f4) {
        if (f4 > 0.05f) {
            draw.fill(f - 2.0f, f2 - 2.0f, f + f3 + 2.0f, f2 + f3 + 2.0f, Colors.alpha(-24512, 0.18f * f4));
        }
        draw.fill(f, f2, f + f3, f2 + f3, -14018030);
        draw.fill(f + 1.0f, f2 + 1.0f, f + f3 - 1.0f, f2 + f3 - 1.0f, Colors.mix(-11915746, -19366, f4));
        float f5 = f3 / 3.0f;
        draw.fill(f + f5, f2 + f5, f + f3 - f5, f2 + f3 - f5, Colors.mix(-12966890, -3904, f4));
    }
}

