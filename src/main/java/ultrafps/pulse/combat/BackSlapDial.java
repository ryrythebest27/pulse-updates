package ultrafps.pulse.combat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.gfx.Draw;

/** Inventory widget, positioned from the container's actual bounds (including recipe-book shifts). */
public final class BackSlapDial {
    private final Draw draw = new Draw();
    private float x;
    private float y;
    private float scale = 1;
    private boolean dragging;
    private static final float WIDTH = 106;
    private static final float HEIGHT = 137;
    private static final float CX = 53;
    private static final float CY = 69;
    private static final float RADIUS = 33;

    public boolean visible() {
        return CombatModules.backSlap != null && CombatModules.backSlap.dial.v;
    }

    public void layout(int screenWidth, int screenHeight, int left, int top, int inventoryWidth, int inventoryHeight) {
        float available = screenWidth - left - inventoryWidth - 10;
        scale = Math.min(1, Math.max(0.35f, available / WIDTH));
        x = Math.min(screenWidth - WIDTH * scale - 3, left + inventoryWidth + 6);
        y = Math.max(3, Math.min(screenHeight - HEIGHT * scale - 3, top + inventoryHeight - HEIGHT * scale));
    }

    public void render(GuiGraphicsExtractor graphics) {
        if (!visible()) return;
        graphics.nextStratum();
        draw.begin(graphics, 0, 0, graphics.guiWidth(), graphics.guiHeight());
        draw.origin(x, y, scale);
        boolean on = CombatModules.backSlap.active();
        int accent = on ? 0xFFFF5A3C : 0xFF8B7774;
        draw.fill(0, 0, WIDTH, HEIGHT, 0xF21A1B1F);
        draw.outline(0, 0, WIDTH, HEIGHT, 1, 0xFF65666B);
        draw.fill(1, 1, WIDTH - 1, 20, 0xFF292A30);
        draw.text("BACKSLAP", 6, 7, 0xFFF0F0F2, true);
        draw.fill(89, 6, 99, 15, on ? 0xFFFF3B1E : 0xFF4A0E09);
        draw.textCentered("FWD", CX, 25, 0xFFB4B6BA, false);
        for (int row = -33; row <= 33; row++) {
            float half = (float) Math.sqrt(RADIUS * RADIUS - row * row);
            int shade = 42 + Math.round((33 - row) * 0.45f);
            int color = 0xFF000000 | shade << 16 | (shade + 2) << 8 | (shade + 7);
            draw.fill(CX - half, CY + row, CX + half, CY + row + 1, color);
        }
        for (int degrees = 0; degrees < 360; degrees += 10) {
            double radians = Math.toRadians(degrees);
            float dx = (float) Math.sin(radians);
            float dy = (float) -Math.cos(radians);
            float inner = degrees % 90 == 0 ? 28 : 31;
            draw.line(CX + dx * inner, CY + dy * inner, CX + dx * 33, CY + dy * 33, 1, accent);
        }
        draw.line(CX - 21, CY, CX + 21, CY, 0.5f, 0x445D5F69);
        draw.line(CX, CY - 21, CX, CY + 21, 0.5f, 0x445D5F69);
        double radians = Math.toRadians(CombatModules.backSlap.angle.v);
        float dx = (float) Math.sin(radians);
        float dy = (float) -Math.cos(radians);
        float markerX = CX + dx * 25;
        float markerY = CY + dy * 25;
        draw.line(CX, CY, markerX, markerY, 2, accent);
        draw.tri(markerX + dx * 3, markerY + dy * 3,
            markerX - dx * 4 - dy * 3, markerY - dy * 4 + dx * 3,
            markerX - dx * 4 + dy * 3, markerY - dy * 4 - dx * 3, 0xFFFFD8CC);
        draw.fill(CX - 2, CY - 2, CX + 2, CY + 2, 0xFFF0F0F2);
        draw.text("L", 7, CY - 3, 0xFFB4B6BA, false);
        draw.text("R", 94, CY - 3, 0xFFB4B6BA, false);
        draw.textCentered("BACK", CX, 106, 0xFFB4B6BA, false);
        draw.textCentered(Math.round(CombatModules.backSlap.angle.v) + " deg", CX, 119, accent, true);
        draw.fill(5, HEIGHT - 3, WIDTH - 5, HEIGHT - 2, on ? 0xFFE3261A : 0xFF4A0E09);
        draw.end();
    }

    public boolean contains(double mouseX, double mouseY) {
        return visible() && mouseX >= x && mouseY >= y && mouseX < x + WIDTH * scale && mouseY < y + HEIGHT * scale;
    }

    public boolean click(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) return false;
        if (button != 1) return true;
        float localY = (float) (mouseY - y) / scale;
        if (localY < 20) CombatModules.backSlap.toggle();
        else {
            dragging = true;
            update(mouseX, mouseY);
        }
        return true;
    }

    public boolean drag(double mouseX, double mouseY) {
        if (!dragging || !visible()) return false;
        update(mouseX, mouseY);
        return true;
    }

    public boolean release(double mouseX, double mouseY) {
        boolean handled = dragging || contains(mouseX, mouseY);
        dragging = false;
        return handled;
    }

    private void update(double mouseX, double mouseY) {
        double dx = (mouseX - x) / scale - CX;
        double dy = (mouseY - y) / scale - CY;
        CombatModules.backSlap.angle.set(Math.hypot(dx, dy) < 6 ? 0 : Math.toDegrees(Math.atan2(dx, -dy)));
        Pulse.markDirty();
    }
}
