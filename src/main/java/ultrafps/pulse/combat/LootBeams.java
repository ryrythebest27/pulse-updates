package ultrafps.pulse.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

/** Projected world markers using Pulse's existing render batches. */
public final class LootBeams extends Module implements Pulse.Overlay {
    public final Setting.Num range = num("range", "Show distance", "Show dropped items within this distance. Only items loaded by the server can appear.", 64, 8, 128, 4, " blocks");
    public final Setting.Num height = num("height", "Beam height", "Height of the light column above each dropped item.", 4, 1, 12, 0.5, " blocks");
    public final Setting.Choice minimum = choice("minimum", "Minimum rarity", "Uses the item's Minecraft rarity, including rarity components sent by the server. Custom names alone do not determine rarity.", 0, "Common", "Uncommon", "Rare", "Epic");
    public final Setting.Bool throughWalls = bool("throughWalls", "Show through walls", "Keep markers visible when terrain hides the dropped item.", true);
    public final Setting.Bool labels = bool("labels", "Item labels", "Show item name, stack size, rarity and distance. Overlapping labels are hidden, prioritizing rare loot.", true);
    public final Setting.Num labelLimit = num("labelLimit", "Maximum labels", "Limit label clutter. Rare items take priority, then the nearest items.", 8, 0, 32, 1, "");
    public final Setting.Num beamLimit = num("beamLimit", "Maximum beams", "Limit rendering work in large piles of loot. Rare items take priority, then the nearest items.", 48, 8, 128, 8, "");
    public final Setting.Color common = color("common", "Common color", "Beam color for common items.", 0xFFE0E6F0);
    public final Setting.Color uncommon = color("uncommon", "Uncommon color", "Beam color for uncommon items.", 0xFFFFD65A);
    public final Setting.Color rare = color("rare", "Rare color", "Beam color for rare items.", 0xFF55E6FF);
    public final Setting.Color epic = color("epic", "Epic color", "Beam color for epic items.", 0xFFCF80FF);

    private List<ItemEntity> items = List.of();
    private ClientLevel owner;
    private final float[] base = new float[3];
    private final float[] tip = new float[3];
    private final float[] ringA = new float[3];
    private final float[] ringB = new float[3];
    private final List<float[]> labelBounds = new ArrayList<>();

    public LootBeams() {
        super("lootbeams", "Loot Beams", "Glowing rarity-colored columns above dropped items, with optional names and distances. Common is white, Uncommon gold, Rare cyan, Epic purple. Colors are customizable.", Items.BEACON, false, -1, Cat.SURVIVAL);
    }

    public static int tier(ItemStack stack) {
        return switch (stack.getRarity()) {
            case COMMON -> 0;
            case UNCOMMON -> 1;
            case RARE -> 2;
            case EPIC -> 3;
        };
    }

    public int colorFor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> common.get();
            case UNCOMMON -> uncommon.get();
            case RARE -> rare.get();
            case EPIC -> epic.get();
        };
    }

    /** Query once per tick, then reuse the same bounded list for frame rendering. */
    @Override public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        owner = mc.level;
        Vec3 eye = mc.player.getEyePosition();
        double maxSq = range.v * range.v;
        ArrayList<ItemEntity> found = new ArrayList<>();
        for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(range.v), entity -> true)) {
            if (item.isRemoved() || item.getItem().isEmpty() || eye.distanceToSqr(item.position()) > maxSq
                || tier(item.getItem()) < minimum.v) continue;
            found.add(item);
        }
        found.sort(Comparator.<ItemEntity>comparingInt(item -> tier(item.getItem())).reversed()
            .thenComparingDouble(item -> eye.distanceToSqr(item.position())));
        items = List.copyOf(found.subList(0, Math.min(beamLimit.i(), found.size())));
    }

    @Override protected void onDisable() { clear(); }

    private void clear() { items = List.of(); owner = null; }

    @Override public void overlay(Draw draw, Minecraft mc, float width, float screenHeight) {
        if (mc.player == null || mc.level != owner || mc.gui.screen() != null) return;
        labelBounds.clear();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for (ItemEntity item : items) {
            if (item.isRemoved() || item.getItem().isEmpty()) continue;
            Vec3 pos = item.getPosition(partial).add(0, 0.08, 0);
            if (mc.player.getEyePosition().distanceToSqr(pos) > range.v * range.v) continue;
            if (!throughWalls.v && !CombatActions.visible(mc, pos)) continue;
            if (!Projector.project(pos.x, pos.y, pos.z, base)
                || !Projector.project(pos.x, pos.y + height.v, pos.z, tip)) continue;
            if (Math.max(base[0], tip[0]) < -20 || Math.min(base[0], tip[0]) > width + 20
                || Math.max(base[1], tip[1]) < -20 || Math.min(base[1], tip[1]) > screenHeight + 20) continue;
            ItemStack stack = item.getItem();
            int color = colorFor(stack.getRarity());
            float thickness = (float) Math.max(0.65, Math.min(2.2, 18 / Math.max(1, base[2])));
            // Layered glow surrounds a narrow, bright core. World projection anchors the beam.
            draw.line(base[0], base[1], tip[0], tip[1], 10 * thickness, alpha(color, 24));
            draw.line(base[0], base[1], tip[0], tip[1], 5 * thickness, alpha(color, 65));
            draw.line(base[0], base[1], tip[0], tip[1], 1.7f * thickness, alpha(color, 215));
            draw.line(base[0], base[1], tip[0], tip[1], 0.6f * thickness, 0xE6FFFFFF);
            ring(draw, pos, color);
            if (labels.v && labelBounds.size() < labelLimit.i() && base[0] > 0 && base[0] < width
                && base[1] > 0 && base[1] < screenHeight) {
                drawLabel(draw, stack, color, (int) Math.round(mc.player.getEyePosition().distanceTo(pos)), width, screenHeight);
            }
        }
    }

    private void ring(Draw draw, Vec3 pos, int color) {
        double radius = 0.28;
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, b = (i + 1) * Math.PI / 12;
            if (Projector.project(pos.x + Math.cos(a) * radius, pos.y, pos.z + Math.sin(a) * radius, ringA)
                && Projector.project(pos.x + Math.cos(b) * radius, pos.y, pos.z + Math.sin(b) * radius, ringB)) {
                draw.line(ringA[0], ringA[1], ringB[0], ringB[1], 2.5f, alpha(color, 50));
                draw.line(ringA[0], ringA[1], ringB[0], ringB[1], 1, alpha(color, 210));
            }
        }
    }

    private void drawLabel(Draw draw, ItemStack stack, int color, int distance, float width, float screenHeight) {
        String name = stack.getHoverName().getString();
        int maxNameWidth = (int) Math.min(180, width - 32);
        if (draw.width(name) > maxNameWidth) {
            int end = name.length();
            while (end > 0 && draw.width(name.substring(0, end) + "...") > maxNameWidth) end = name.offsetByCodePoints(end, -1);
            name = name.substring(0, end) + "...";
        }
        if (stack.getCount() > 1) name += " x" + stack.getCount();
        String[] rarities = {"Common", "Uncommon", "Rare", "Epic"};
        String detail = rarities[tier(stack)] + "  |  " + distance + "m";
        float w = Math.max(draw.width(name), draw.width(detail)) + 12;
        float x = Math.max(3, Math.min(width - w - 3, base[0] - w / 2));
        float y = Math.max(3, Math.min(screenHeight - 30, base[1] + 7));
        float[] bounds = {x, y, x + w, y + 26};
        for (float[] other : labelBounds) {
            if (bounds[0] < other[2] + 3 && bounds[2] > other[0] - 3
                && bounds[1] < other[3] + 3 && bounds[3] > other[1] - 3) return;
        }
        labelBounds.add(bounds);
        draw.fill(x, y, x + w, y + 26, 0xD9141822);
        draw.fill(x, y, x + 2, y + 26, color);
        draw.textCentered(name, x + w / 2 + 1, y + 4, 0xFFF3F5FB, true);
        draw.textCentered(detail, x + w / 2 + 1, y + 15, color, true);
    }

    private static int alpha(int color, int opacity) {
        return (color & 0xFFFFFF) | ((color >>> 24) * opacity / 255) << 24;
    }
}
