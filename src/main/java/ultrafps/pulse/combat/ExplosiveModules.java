package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.*;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;

public final class ExplosiveModules {
    public static AntiCrystal antiCrystal;
    public static AutoCrystal autoCrystal;
    public static AutoAnchor autoAnchor;
    private static ClientLevel actionLevel;
    private static Player actionPlayer;
    private static int nextAction;
    private ExplosiveModules() {}
    public static void register() {
        antiCrystal = Pulse.add(new AntiCrystal()); autoCrystal = Pulse.add(new AutoCrystal()); autoAnchor = Pulse.add(new AutoAnchor());
    }
    private static boolean ready(Minecraft mc) {
        if (!BlockActions.ready(mc)) return false;
        if (actionLevel != mc.level || actionPlayer != mc.player) { actionLevel = mc.level; actionPlayer = mc.player; nextAction = 0; }
        return mc.player.tickCount >= nextAction;
    }
    private static void acted(Minecraft mc, int delay) { nextAction = mc.player.tickCount + Math.max(1, delay); }
    public static List<Player> opponents(Minecraft mc, double range) {
        return mc.level.players().stream().filter(p -> p != mc.player && p.isAlive() && !p.isSpectator() && !p.isCreative()
            && !Friends.isFriend(p) && !mc.player.isAlliedTo(p) && mc.player.distanceToSqr(p) <= range * range).map(p -> (Player)p).toList();
    }
    public static boolean anchorExplodes(Minecraft mc, BlockPos pos) {
        return !mc.level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, pos);
    }
    private static boolean breakCrystal(Minecraft mc, EndCrystal crystal) {
        Vec3 point = crystal.getBoundingBox().getCenter();
        if (mc.player.getEyePosition().distanceToSqr(point) > Math.pow(mc.player.entityInteractionRange(), 2) || !CombatActions.visible(mc, point)) return false;
        float[] aim = CombatActions.angles(mc.player.getEyePosition(), point);
        try (CombatActions.Rotation rotation = new CombatActions.Rotation(mc.player, aim[0], aim[1])) { mc.gameMode.attack(mc.player, crystal); }
        return true;
    }
    public static abstract class Explosive extends Module implements Pulse.Overlay {
        public final Setting.Num maxSelf = num("maxSelf", "Maximum self damage", "Estimated vanilla damage after known armor, with no enchantment, resistance, shield or totem discount. 2 points = 1 heart. Lower values require better cover; server plugins may change damage.", 6, 0, 20, 1, " HP");
        public final Setting.Num healthFloor = num("healthFloor", "Health to keep", "Do not detonate if the predicted remaining health plus absorption would be below this value.", 8, 2, 20, 1, " HP");
        public final Setting.Num interval = num("interval", "Action interval", "Ticks between placements/uses. After a detonation, wait at least 10 ticks for health and world updates.", 3, 1, 20, 1, " ticks");
        public final Setting.Bool status = bool("status", "Show status", "Show why this module is waiting or which action it is performing.", true);
        protected String message = "Waiting";
        protected Explosive(String id, String name, String desc, net.minecraft.world.item.Item icon) { super(id, name, desc, icon, false, -1, Cat.PVP); }
        protected boolean safe(Minecraft mc, Vec3 center, double power, BlockPos removed) { return ExplosionSafety.safe(mc, center, power, removed, maxSelf.v, healthFloor.v); }
        public String statusText() { return message; }
        @Override public void overlay(Draw draw, Minecraft mc, float width, float height) {
            if (!status.v || !CombatActions.playing(mc)) return;
            float y = height - 64 - (this == antiCrystal ? 24 : this == autoCrystal ? 12 : 0);
            draw.textCentered(name + ": " + message, width / 2, y, 0xffdddddd, true);
        }
    }
    public static final class AntiCrystal extends Explosive {
        public final Setting.Choice mode = choice("mode", "Defense", "Raise a main-hand shield and turn toward the crystal, or place obsidian/crying obsidian/netherite cover from your hotbar.", 0, "Shield", "Block cover");
        public final Setting.Num radius = num("radius", "Threat radius", "Check visible crystals around, above and below you.", 6, 2, 12, .5, " blocks");
        public final Setting.Bool clear = bool("clear", "Remove safe crystals", "After cover, break reachable crystals only when the damage budget allows it. Breaking a crystal detonates it.", true);
        private final ShieldGuard guard = new ShieldGuard();
        AntiCrystal() { super("anticrystal", "Anti Crystal", "Defend against nearby crystals using a shield or solid blast-resistant cover. Optional removal checks damage first. A shield needs time to raise and cover needs a valid support; neither guarantees survival.", Items.SHIELD); }
        @Override public void tick(Minecraft mc) {
            if (!CombatActions.playing(mc)) { guard.release(mc); return; }
            List<EndCrystal> threats = mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(radius.v), e -> e.isAlive() && mc.player.distanceToSqr(e) <= radius.v * radius.v
                && !(autoCrystal.active() && safe(mc, e.position(), 6, null)));
            threats.sort(Comparator.comparingDouble(mc.player::distanceToSqr));
            EndCrystal threat = threats.isEmpty() ? null : threats.getFirst();
            if (threat == null) { guard.release(mc); message = "No nearby crystal"; return; }
            if (mode.v == 0) {
                message = guard.guard(mc, threat.getBoundingBox().getCenter(), 1800) ? "Shield toward crystal" : "Need available hotbar shield";
                return;
            }
            guard.release(mc);
            if (!ready(mc)) return;
            if (clear.v && safe(mc, threat.position(), 6, null) && breakCrystal(mc, threat)) { acted(mc, Math.max(10, interval.i())); message = "Removing crystal within damage limit"; return; }
            int slot = BlockActions.slot(mc, Items.OBSIDIAN);
            if (slot < 0) slot = BlockActions.slot(mc, Items.CRYING_OBSIDIAN);
            if (slot < 0) slot = BlockActions.slot(mc, Items.NETHERITE_BLOCK);
            if (slot < 0) { message = "Need hotbar obsidian or other cover"; return; }
            BlockPos base = mc.player.blockPosition();
            List<BlockPos> positions = new ArrayList<>();
            for (Direction side : Direction.Plane.HORIZONTAL) { positions.add(base.relative(side)); positions.add(base.relative(side).above()); positions.add(base.relative(side).above(2)); }
            positions.add(base.below()); positions.add(base.above(2));
            Vec3 direction = threat.position().subtract(mc.player.position()).normalize();
            positions.sort(Comparator.comparingDouble(p -> -Vec3.atCenterOf(p).subtract(mc.player.position().add(0, .8, 0)).normalize().dot(direction)));
            for (BlockPos pos : positions) if (BlockActions.place(mc, pos, slot)) { acted(mc, interval.i()); message = "Placing blast-resistant cover"; return; }
            message = "No reachable cover placement";
        }
        @Override protected void onDisable() { guard.release(Minecraft.getInstance()); message = "Waiting"; }
    }
    public static final class AutoCrystal extends Explosive {
        public final Setting.Num range = num("range", "Opponent range", "Only act against non-friend players in this radius. Item use and attacks still respect normal reach and visible faces.", 8, 3, 12, .5, " blocks");
        public final Setting.Num minimum = num("minimum", "Minimum target damage", "Predicted damage before the opponent's armor. Higher values require a stronger opportunity.", 6, 1, 30, 1, " HP");
        public final Setting.Bool bases = bool("bases", "Place obsidian bases", "Build reachable bases from hotbar obsidian when no existing obsidian or bedrock works.", true);
        private int nextScan;
        AutoCrystal() { super("autocrystal", "Auto Crystal", "Offensive crystal placement and breaking near opponents. Requires hotbar crystals and optional obsidian. Uses normal reach, visible placement faces, friend protection and conservative self-damage limits. All actions stop in menus or while using an item.", Items.END_CRYSTAL); }
        @Override public void tick(Minecraft mc) {
            if (!ready(mc)) return;
            if (mc.player.tickCount < nextScan && nextScan - mc.player.tickCount < 20) return;
            nextScan = mc.player.tickCount + 3;
            List<Player> targets = opponents(mc, range.v);
            if (targets.isEmpty()) { message = "No opponent in range"; return; }
            for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(6), e -> e.isAlive())) {
                if (!targets.stream().anyMatch(p -> ExplosionSafety.damage(mc, crystal.position(), 6, p, null) >= minimum.v)) continue;
                if (safe(mc, crystal.position(), 6, null) && breakCrystal(mc, crystal)) { acted(mc, Math.max(10, interval.i())); message = "Breaking crystal"; return; }
            }
            int crystals = BlockActions.slot(mc, Items.END_CRYSTAL);
            if (crystals < 0) { message = "Need hotbar end crystals"; return; }
            List<BlockPos> candidates = candidates(mc, targets);
            int evaluated = 0;
            for (BlockPos base : candidates) {
                var state = mc.level.getBlockState(base); boolean existing = state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
                int obsidian = BlockActions.slot(mc, Items.OBSIDIAN);
                if (!existing && (!bases.v || obsidian < 0 || BlockActions.placement(mc, base, obsidian) == null)) continue;
                if (!mc.level.getBlockState(base.above()).isAir() || !mc.level.getEntities(null, new AABB(base.above()).expandTowards(0, 1, 0)).isEmpty()) continue;
                BlockHitResult face = existing ? BlockActions.face(mc, base) : null;
                if (existing && face == null) continue;
                if (++evaluated > 24) break;
                Vec3 explosion = Vec3.atBottomCenterOf(base.above());
                if (!safe(mc, explosion, 6, null) || !targets.stream().anyMatch(p -> ExplosionSafety.damage(mc, explosion, 6, p, null) >= minimum.v)) continue;
                boolean success = existing ? BlockActions.use(mc, crystals, face) : BlockActions.place(mc, base, obsidian);
                if (success) { acted(mc, interval.i()); message = existing ? "Placing crystal" : "Preparing obsidian base"; return; }
            }
            message = "Waiting for reachable placement within damage limits";
        }
    }
    public static final class AutoAnchor extends Explosive {
        public final Setting.Num range = num("range", "Opponent range", "Only place anchors near a non-friend opponent. Uses normal block reach.", 8, 3, 12, .5, " blocks");
        public final Setting.Num minimum = num("minimum", "Minimum target damage", "Predicted damage before opponent armor. Every stage rechecks damage limits.", 6, 1, 30, 1, " HP");
        private ClientLevel owner; private Player playerOwner; private BlockPos pending; private int deadline, nextScan;
        AutoAnchor() { super("autoanchor", "Auto Anchor", "Repeats place, charge with one glowstone, then detonate using a non-glowstone item. Needs anchors and glowstone in the hotbar, an empty/non-glowstone slot, and no offhand glowstone. Pauses where anchors set spawn and whenever damage limits fail.", Items.RESPAWN_ANCHOR); }
        @Override public void tick(Minecraft mc) {
            if (!CombatActions.playing(mc)) { pending = null; return; }
            if (owner != mc.level || playerOwner != mc.player) { pending = null; owner = mc.level; playerOwner = mc.player; }
            if (!ready(mc)) return;
            if (!anchorExplodes(mc, mc.player.blockPosition())) { pending = null; message = "Disabled where anchors set spawn"; return; }
            List<Player> targets = opponents(mc, range.v);
            if (targets.isEmpty()) { pending = null; message = "No opponent in range"; return; }
            if (mc.player.getOffhandItem().is(Items.GLOWSTONE)) { message = "Move glowstone out of offhand"; return; }
            if (pending != null) {
                if (mc.player.tickCount > deadline || !BlockActions.usablePosition(mc, pending)) { pending = null; message = "Placement timed out"; return; }
                var state = mc.level.getBlockState(pending);
                if (!state.is(Blocks.RESPAWN_ANCHOR)) { message = "Waiting for anchor placement"; return; }
                Vec3 explosion = Vec3.atCenterOf(pending);
                if (!anchorExplodes(mc, pending) || !safe(mc, explosion, 5, pending)
                    || !targets.stream().anyMatch(p -> ExplosionSafety.damage(mc, explosion, 5, p, pending) >= minimum.v)) { message = "Waiting for damage limits"; return; }
                BlockHitResult hit = BlockActions.face(mc, pending);
                if (hit == null) { message = "Anchor out of reach or obstructed"; return; }
                if (state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
                    int glowstone = BlockActions.slot(mc, Items.GLOWSTONE);
                    if (glowstone < 0) { message = "Need hotbar glowstone"; return; }
                    if (BlockActions.use(mc, glowstone, hit)) { acted(mc, interval.i()); message = "Charging anchor"; }
                } else {
                    int trigger = -1;
                    for (int i = 0; i < 9; i++) if (!mc.player.getInventory().getItem(i).is(Items.GLOWSTONE)) { trigger = i; break; }
                    if (trigger >= 0 && BlockActions.use(mc, trigger, hit)) { acted(mc, Math.max(10, interval.i())); pending = null; message = "Detonating anchor"; }
                }
                return;
            }
            int anchor = BlockActions.slot(mc, Items.RESPAWN_ANCHOR), glowstone = BlockActions.slot(mc, Items.GLOWSTONE);
            if (anchor < 0 || glowstone < 0) { message = "Need hotbar anchors and glowstone"; return; }
            if (mc.player.tickCount < nextScan && nextScan - mc.player.tickCount < 20) return;
            nextScan = mc.player.tickCount + 3;
            int evaluated = 0;
            for (BlockPos pos : candidates(mc, targets)) {
                if (!anchorExplodes(mc, pos) || BlockActions.placement(mc, pos, anchor) == null) continue;
                if (++evaluated > 24) break;
                Vec3 explosion = Vec3.atCenterOf(pos);
                if (!safe(mc, explosion, 5, pos) || !targets.stream().anyMatch(p -> ExplosionSafety.damage(mc, explosion, 5, p, pos) >= minimum.v)) continue;
                if (BlockActions.place(mc, pos, anchor)) { pending = pos; deadline = mc.player.tickCount + 60; acted(mc, interval.i()); message = "Placing anchor"; return; }
            }
            message = "Waiting for reachable placement within damage limits";
        }
        public BlockPos pendingPosition() { return pending; }
        @Override protected void onDisable() { pending = null; owner = null; playerOwner = null; message = "Waiting"; }
    }
    private static List<BlockPos> candidates(Minecraft mc, List<Player> targets) {
        Set<BlockPos> unique = new HashSet<>();
        for (Player target : targets) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -1; y <= 1; y++) {
            BlockPos pos = target.blockPosition().offset(x, y, z);
            if (BlockActions.usablePosition(mc, pos) && mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) <= Math.pow(mc.player.blockInteractionRange() + .5, 2)) unique.add(pos);
        }
        List<BlockPos> positions = new ArrayList<>(unique);
        positions.sort(Comparator.comparingDouble(p -> targets.stream().mapToDouble(t -> t.position().distanceToSqr(Vec3.atCenterOf(p))).min().orElse(0)));
        return positions;
    }
}
