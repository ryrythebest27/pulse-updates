/*
 * Decompiled with CFR 0.152.
 */
package ultrafps.pulse;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public abstract class Setting {
    public final String id;
    public final String name;
    public final String desc;
    private BooleanSupplier visible = () -> true;

    protected Setting(String string, String string2, String string3) {
        this.id = string;
        this.name = string2;
        this.desc = string3;
    }

    public Setting when(BooleanSupplier booleanSupplier) {
        this.visible = booleanSupplier;
        return this;
    }

    public boolean visible() {
        return this.visible.getAsBoolean();
    }

    public abstract String save();

    public abstract void load(String var1);

    public abstract void reset();

    public static final class Action
    extends Setting {
        public final Runnable run;
        public final Supplier<String> label;

        public Action(String string, String string2, String string3, Supplier<String> supplier, Runnable runnable) {
            super(string, string2, string3);
            this.run = runnable;
            this.label = supplier;
        }

        @Override
        public String save() {
            return "";
        }

        @Override
        public void load(String string) {
        }

        @Override
        public void reset() {
        }
    }

    public static final class Listing
    extends Setting {
        public final Supplier<List<Entry>> entries;

        public Listing(String string, String string2, String string3, Supplier<List<Entry>> supplier) {
            super(string, string2, string3);
            this.entries = supplier;
        }

        @Override
        public String save() {
            return "";
        }

        @Override
        public void load(String string) {
        }

        @Override
        public void reset() {
        }

        public record Entry(String title, String sub, int color, boolean shown, Runnable toggle, Runnable delete) {
        }
    }

    public static final class Text
    extends Setting {
        public String v;
        public final String def;
        public final int maxLength;

        public Text(String string, String string2, String string3, String string4, int n) {
            super(string, string2, string3);
            this.def = string4;
            this.v = string4;
            this.maxLength = n;
        }

        @Override
        public String save() {
            return this.v.replace("\\", "\\\\").replace("\n", "\\n");
        }

        @Override
        public void load(String string) {
            String decoded = string.replace("\\n", "\n").replace("\\\\", "\\");
            this.v = decoded.substring(0, Math.min(decoded.length(), this.maxLength));
        }

        @Override
        public void reset() {
            this.v = this.def;
        }
    }

    public static final class Key
    extends Setting {
        public static final int NONE = -1;
        public static final int MOUSE_BASE = 1000;
        public int v;
        public final int def;

        public Key(String string, String string2, String string3, int n) {
            super(string, string2, string3);
            this.def = n;
            this.v = n;
        }

        @Override
        public String save() {
            return Integer.toString(this.v);
        }

        @Override
        public void load(String string) {
            try {
                this.v = Integer.parseInt(string.trim());
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }

        @Override
        public void reset() {
            this.v = this.def;
        }
    }

    public static final class Choice
    extends Setting {
        public int v;
        public final int def;
        public final String[] options;

        public Choice(String string, String string2, String string3, int n, String ... stringArray) {
            super(string, string2, string3);
            this.def = n;
            this.v = n;
            this.options = stringArray;
        }

        public String current() {
            return this.options[Math.max(0, Math.min(this.options.length - 1, this.v))];
        }

        public void cycle(int n) {
            this.v = Math.floorMod(this.v + n, this.options.length);
        }

        @Override
        public String save() {
            return this.current();
        }

        @Override
        public void load(String string) {
            for (int i = 0; i < this.options.length; ++i) {
                if (!this.options[i].equalsIgnoreCase(string.trim())) continue;
                this.v = i;
                return;
            }
        }

        @Override
        public void reset() {
            this.v = this.def;
        }
    }

    public static final class Color
    extends Setting {
        public int v;
        public boolean chroma;
        public final int def;

        public Color(String string, String string2, String string3, int n) {
            super(string, string2, string3);
            this.def = n;
            this.v = n;
        }

        public int get() {
            if (!this.chroma) {
                return this.v;
            }
            float f = (float)(System.currentTimeMillis() % 4000L) / 4000.0f;
            return this.v & 0xFF000000 | java.awt.Color.HSBtoRGB(f, 0.75f, 1.0f) & 0xFFFFFF;
        }

        @Override
        public String save() {
            return Integer.toHexString(this.v) + (this.chroma ? ",chroma" : "");
        }

        @Override
        public void load(String string) {
            String[] stringArray = string.trim().split(",");
            try {
                this.v = (int)Long.parseLong(stringArray[0], 16);
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
            this.chroma = stringArray.length > 1 && stringArray[1].equals("chroma");
        }

        @Override
        public void reset() {
            this.v = this.def;
            this.chroma = false;
        }
    }

    public static final class Num
    extends Setting {
        public double v;
        public final double def;
        public final double min;
        public final double max;
        public final double step;
        public final String unit;

        public Num(String string, String string2, String string3, double d, double d2, double d3, double d4, String string4) {
            super(string, string2, string3);
            this.def = d;
            this.min = d2;
            this.max = d3;
            this.step = d4;
            this.unit = string4;
            this.v = d;
        }

        public void set(double d) {
            if (!Double.isFinite(d)) d = this.def;
            double d2 = Math.max(this.min, Math.min(this.max, d));
            if (this.step > 0.0) {
                d2 = this.min + (double)Math.round((d2 - this.min) / this.step) * this.step;
            }
            this.v = Math.max(this.min, Math.min(this.max, d2));
        }

        public float f() {
            return (float)this.v;
        }

        public int i() {
            return (int)Math.round(this.v);
        }

        public String display() {
            String string = this.step >= 1.0 ? Integer.toString(this.i()) : (this.step >= 0.1 ? String.format(Locale.ROOT, "%.1f", this.v) : String.format(Locale.ROOT, "%.2f", this.v));
            return string + this.unit;
        }

        @Override
        public String save() {
            return Double.toString(this.v);
        }

        @Override
        public void load(String string) {
            try {
                this.set(Double.parseDouble(string.trim()));
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }

        @Override
        public void reset() {
            this.v = this.def;
        }
    }

    public static final class Bool
    extends Setting {
        public boolean v;
        public final boolean def;

        public Bool(String string, String string2, String string3, boolean bl) {
            super(string, string2, string3);
            this.def = bl;
            this.v = bl;
        }

        @Override
        public String save() {
            return Boolean.toString(this.v);
        }

        @Override
        public void load(String string) {
            this.v = Boolean.parseBoolean(string.trim());
        }

        @Override
        public void reset() {
            this.v = this.def;
        }
    }
}

