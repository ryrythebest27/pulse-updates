package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

public final class FallDefense extends Module implements Pulse.Overlay {
    public final Setting.Num height = num("height", "Trigger height", "Maximum height above you to react to a descending player.", 20, 3, 64, 1, " blocks");
    public final Setting.Num speed = num("speed", "Minimum fall speed", "React when a nearby player falls at least this fast, even if they have not switched to a mace yet.", 12, 2, 60, 1, " blocks/s");
    public final Setting.Num radius = num("radius", "Approach radius", "Predicted horizontal distance from you when the player reaches attack height. Lower values reduce false alarms.", 3.5, 1, 8, 0.5, " blocks");
    public final Setting.Bool maceOnly = bool("maceOnly", "Require a visible mace", "Off detects fast-falling players holding any item, including last-second weapon swaps.", false);
    public final Setting.Choice mode = choice("mode", "Response", "Pearl escapes fall back to double webs if pearls are unavailable, cooling down or no clear landing is found. Shield remains in your main hand while guarding.", 1, "Pearl", "Double web", "Shield");
    public final Setting.Bool web = bool("web", "Automatic defense", "Use the selected response. Turning this off leaves warnings only. Webs and shields must be in the hotbar.", true);
    public final Setting.Num escape = num("escape", "Pearl distance", "Preferred escape distance. Checks the visible trajectory and landing space; does not guarantee arrival before impact.", 8, 4, 24, 1, " blocks");
    public final Setting.Num turn = num("turn", "Shield aim speed", "Camera turning speed toward the falling player while holding a main-hand shield.", 1440, 90, 1800, 90, " deg/s");
    public final Setting.Bool intent = bool("intent", "Looking at me or nearby", "Only react when the falling player faces you or is close horizontally. The falling trajectory check still applies.", true);
    public final Setting.Num near = num("near", "Nearby horizontally", "Players directly above this radius can trigger defense even while looking elsewhere.", 2.5, 1, 8, .5, " blocks");
    public final Setting.Num cone = num("cone", "Looking-at-me angle", "Maximum angle between the attacker's view and your body. Smaller values are stricter.", 35, 5, 90, 5, " deg");
    public final Setting.Text ignoreName = text("ignoreName", "Ignore player", "Enter a Minecraft username, then click Add ignored player.", "", 16);
    public final Setting.Text ignored = text("ignored", "Ignored names", "Saved Anti Mace exclusions, independent of the Friends toggle.", "", 8192);
    public final Setting.Bool sound = bool("sound", "Warning sound", "Play a short ping when a falling threat approaches.", true);
    public final Setting.Bool warning = bool("warning", "Show warning", "Show the threat banner and direction arrow. Detection and web placement can run without the banner.", true);
    public final Setting.Num cooldown = num("cooldown", "Defense cooldown", "Minimum time between pearl or double-web attempts. Shields track continuously while a threat remains.", 2, 0.5, 10, 0.5, " s");
    private final ShieldGuard shield = new ShieldGuard();
    private int previousMode = -1;
    private record Motion(Vec3 position, Vec3 velocity, int tick) {}
    public record Threat(Player player, double ticks, double height, double speed) {}
    private final Map<UUID, Motion> motion = new HashMap<>();
    private ClientLevel owner;
    private LocalPlayer playerOwner;
    private Threat threat;
    private BlockPos pending;
    private int deadline, nextDefense = -100, nextSound = -100;
    private final float[] direction = new float[2];
    private String webStatus = "";
    public FallDefense() {
        super("falldefense", "Anti Mace", "Detects fast-falling players, including last-second mace swaps. Choose pearl escape, double self-web or a main-hand shield with aim assist. Uses real items and predicted movement; defenses do not cancel damage.", Items.MACE, false, -1, Cat.PVP);
        escape.when(() -> mode.v == 0); turn.when(() -> mode.v == 2);
        near.when(() -> intent.v); cone.when(() -> intent.v); ignored.when(() -> false);
        action("ignoreAdd", "Add ignored player", "Exclude this username from Anti Mace only.", () -> "ADD IGNORED PLAYER", () -> {
            if (addIgnored(ignoreName.v)) { ignoreName.v = ""; Pulse.toast("Anti Mace: player ignored", true); }
            else Pulse.toast("Enter a valid Minecraft username", false);
        });
        settings.add(new Setting.Listing("ignoreList", "Ignored players", "Click X to remove an exclusion.", () -> ignoredNames().stream()
            .map(n -> new Setting.Listing.Entry(n, "Anti Mace only", 0xffaaaaaa, true, () -> {}, () -> removeIgnored(n))).toList()));
    }
    public List<String> ignoredNames() { return Arrays.stream(ignored.v.split(";")).filter(Friends::validName).distinct().toList(); }
    public boolean ignores(String name) { return ignoredNames().stream().anyMatch(n -> n.equalsIgnoreCase(name)); }
    public boolean addIgnored(String name) {
        String clean = name.strip(); if (!Friends.validName(clean)) return false;
        if (!ignores(clean)) { ignored.v = String.join(";", ignoredNames()) + (ignoredNames().isEmpty() ? "" : ";") + clean; Pulse.markDirty(); }
        return true;
    }
    public void removeIgnored(String name) { ignored.v = String.join(";", ignoredNames().stream().filter(n -> !n.equalsIgnoreCase(name)).toList()); Pulse.markDirty(); }
    public static boolean aimedOrNear(Vec3 self, Vec3 enemy, Vec3 enemyEye, Vec3 view, double near, double angle) {
        return self.subtract(enemy).horizontalDistanceSqr() <= near * near
            || view.normalize().dot(self.add(0, .9, 0).subtract(enemyEye).normalize()) >= Math.cos(Math.toRadians(angle));
    }
    public static double approach(Vec3 self, Vec3 enemy, Vec3 velocity, double maxHeight, double minSpeed, double radius) {
        double difference = enemy.y - self.y;
        if (difference < 1.5 || difference > maxHeight || -velocity.y * 20 < minSpeed) return -1;
        Vec3 position = enemy, movement = velocity;
        int ticks = 0;
        while (position.y - self.y > 3 && ticks < 60) {
            position = position.add(movement);
            movement = new Vec3(movement.x * 0.98, (movement.y - 0.08) * 0.98, movement.z * 0.98);
            ticks++;
        }
        double dx = position.x - self.x, dz = position.z - self.z;
        return ticks < 60 && dx * dx + dz * dz <= radius * radius ? ticks : -1;
    }
    @Override public void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) { clear(); return; }
        if (owner != mc.level || playerOwner != mc.player) { clear(); owner = mc.level; playerOwner = mc.player; }
        int tick = mc.player.tickCount;
        Threat best = null;
        Set<UUID> present = new HashSet<>();
        for (Player player : mc.level.players()) {
            if (player == mc.player || !player.isAlive() || player.isSpectator() || Friends.isFriend(player) || mc.player.isAlliedTo(player)
                || ignores(player.getGameProfile().name())) continue;
            UUID id = player.getUUID(); present.add(id);
            Vec3 pos = player.position(); Motion old = motion.get(id);
            Vec3 velocity = old == null || tick <= old.tick() ? Vec3.ZERO : pos.subtract(old.position()).scale(1.0 / (tick - old.tick()));
            if (old != null && velocity.lengthSqr() < 64) velocity = old.velocity().lerp(velocity, 0.6);
            else velocity = Vec3.ZERO;
            if (player.onGround()) velocity = Vec3.ZERO;
            motion.put(id, new Motion(pos, velocity, tick));
            if (player.onGround() || maceOnly.v && !player.getMainHandItem().is(Items.MACE)) continue;
            if (intent.v && !aimedOrNear(mc.player.position(), pos, player.getEyePosition(), player.getViewVector(1), near.v, cone.v)) continue;
            double arrival = approach(mc.player.position(), pos, velocity, height.v, speed.v, radius.v);
            if (arrival >= 0 && (best == null || arrival < best.ticks())) best = new Threat(player, arrival, pos.y - mc.player.getY(), -velocity.y * 20);
        }
        motion.keySet().retainAll(present);
        threat = best;
        if (!CombatActions.playing(mc)) { pending = null; shield.release(mc); return; }
        if (previousMode != mode.v) { pending = null; shield.release(mc); previousMode = mode.v; }
        if (best != null && sound.v && tick >= nextSound) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f, 0.45f));
            nextSound = tick + 30;
        }
        if (!web.v) { pending = null; shield.release(mc); return; }
        if (mode.v == 2) {
            pending = null;
            if (best == null) { shield.release(mc); webStatus = ""; }
            else webStatus = shield.guard(mc, best.player().getBoundingBox().getCenter(), turn.v) ? "Shield guarding" : "Need available hotbar shield";
            return;
        }
        shield.release(mc);
        if (best == null) { pending = null; webStatus = ""; return; }
        if (mode.v == 0 && pending == null && tick >= nextDefense && PearlEscape.attempt(mc, best.player(), escape.v)) {
            nextDefense = tick + (int)(cooldown.v * 20); webStatus = "Pearl thrown"; return;
        }
        if (pending == null && best != null && tick >= nextDefense) {
            BlockPos base = mc.player.blockPosition();
            int missing = (mc.level.getBlockState(base).is(Blocks.COBWEB) ? 0 : 1) + (mc.level.getBlockState(base.above()).is(Blocks.COBWEB) ? 0 : 1);
            if (missing > 0 && WebPlacement.available(mc) >= missing) { pending = base; deadline = tick + 10; nextDefense = tick + (int) (cooldown.v * 20); webStatus = "Placing webs"; }
            else { webStatus = missing == 0 ? "Webs in place" : "Need " + missing + " hotbar cobwebs"; nextDefense = tick + 10; }
        }
        if (pending != null) {
            if (tick > deadline || !pending.equals(mc.player.blockPosition())) { pending = null; webStatus = "Placement interrupted"; return; }
            if (!mc.level.getBlockState(pending).is(Blocks.COBWEB)) { if (!WebPlacement.place(mc, pending)) webStatus = "No valid web placement"; }
            else if (!mc.level.getBlockState(pending.above()).is(Blocks.COBWEB)) { if (!WebPlacement.place(mc, pending.above())) webStatus = "No valid head placement"; }
            else { pending = null; webStatus = "Webs in place"; }
        }
    }
    @Override public void overlay(Draw draw, Minecraft mc, float width, float height) {
        if (!warning.v || threat == null || !CombatActions.playing(mc)) return;
        boolean urgent = threat.ticks() <= 6;
        int tint = urgent ? 0xffff5555 : 0xffffc45c;
        float center = width / 2, y = height * 0.2f;
        draw.fill(center - 100, y - 4, center + 100, y + 34, 0xc0141519);
        draw.fill(center - 100, y - 4, center + 100, y - 2, tint);
        draw.textCentered("ANTI MACE  " + Math.round(threat.height()) + "m above", center, y + 1, tint, true);
        draw.textCentered(threat.player().getName().getString() + "  " + Math.round(threat.speed()) + " blocks/s", center, y + 12, 0xffeeeeee, false);
        if (web.v) draw.textCentered(webStatus, center, y + 23, 0xffbbbbbb, false);
        Vec3 point = threat.player().getBoundingBox().getCenter();
        if (Projector.direction(point.x, point.y, point.z, direction)) {
            float dx = direction[0], dy = direction[1], x = center + dx * 26, ay = height / 2 + dy * 26;
            draw.line(x, ay, x - dx * 6 - dy * 4, ay - dy * 6 + dx * 4, 2, tint);
            draw.line(x, ay, x - dx * 6 + dy * 4, ay - dy * 6 - dx * 4, 2, tint);
        }
    }
    public Threat threat() { return threat; }
    private void clear() { shield.release(Minecraft.getInstance()); motion.clear(); owner = null; playerOwner = null; threat = null; pending = null; nextDefense = nextSound = -100; previousMode = -1; webStatus = ""; }
    @Override protected void onDisable() { clear(); }
}
