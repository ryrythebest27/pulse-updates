package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import ultrafps.pulse.Pulse;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

/** One real dash during a manually held spear's active kinetic attack window. */
public final class SuperSpear extends Module {
    public static SuperSpear instance;
    public final Setting.Num speed = num("speed", "Dash speed", "Requested real burst speed. Close-range assist limits travel to keep the selected opponent within reach; the run-up limit can restrict actual speed.", 400, 20, 1000, 5, " blocks/s");
    public final Setting.Num recharge = num("recharge", "Boost recharge", "Minimum time between boosted right-click holds. A hold during recharge keeps normal spear behavior.", .75, .1, 5, .05, " s");
    public final Setting.Bool stop = bool("stop", "Stop before target", "Shorten the dash to stop about 2.5 blocks before the entity you are aiming at. This reduces actual speed and damage when already close. Turn off for the full configured burst.", true);
    public final Setting.Choice timing = choice("timing", "Burst timing", "Auto uses two movement ticks on Paper to cover its independent attack timing, and one tick in singleplayer. The same total dash distance is spread across the selected ticks, reducing per-tick speed.", 0, "Auto", "One tick", "Two ticks", "Three ticks");
    public final Setting.Bool paper = bool("paper", "Paper movement allowance", "Prepare a bounded movement allowance on Paper when a burst exceeds its normal per-update limit.", true);
    public final Setting.Bool close = bool("close", "Close-range assist", "Track the opponent selected by your right-click and keep them in real spear reach. When too close, take a short backward run-up before raising the spear if the path has clear space and solid ground. This also prevents overshooting when raw target stopping is off.", true);
    public final Setting.Num runup = num("runup", "Maximum backward run-up", "Maximum preparation step behind you for a strong close-range strike. Walls, ledges and unloaded chunks stop it. Zero disables the backward step.", 8, 0, 12, .25, " blocks");
    public String status = "Ready";
    private LocalPlayer owner, cooldownOwner;
    private ClientLevel level;
    private ItemStack stack;
    private InteractionHand hand;
    private int slot, armedTick, next, dashTick = -1;
    private boolean fired;
    private Vec3 previous, start;
    private int remaining;
    private double budget, chargeTravel;
    private LivingEntity target;
    private boolean preparedRunup, pendingUse, starting;
    public SuperSpear() {
        super("superspear", "Super Spear", "Hold right-click with a spear to dash once when its kinetic attack is ready. Uses real movement and vanilla speed-based spear damage. Releasing early cancels it. Supports either hand; servers may correct boosts.", Items.NETHERITE_SPEAR, false, -1, Cat.PVP, Cat.SURVIVAL);
    }
    public static boolean spear(ItemStack stack) { return stack != null && !stack.isEmpty() && stack.has(DataComponents.KINETIC_WEAPON); }
    // Hit on the first active tick: later contact can already be on the spear's contact cooldown.
    public static int readyAfter(KineticWeapon weapon) { return weapon.delayTicks(); }
    public static int burstTicks(int mode, boolean paper) { return mode == 0 ? paper ? 2 : 1 : Math.clamp(mode, 1, 3); }
    /** Conservative charge floor for 20 HP against vanilla Protection IV netherite. */
    public static double strongStep(KineticWeapon weapon) { return Math.max(3.5, 76 / (Math.max(.01, weapon.damageMultiplier()) * 20)); }
    public static double approach(double requested, double distance) { return DashTargeting.approach(requested, distance, 2.5); }
    public static void used(LocalPlayer player, InteractionHand hand) {
        SuperSpear module = instance;
        if (module != null) module.arm(Minecraft.getInstance(), player, hand);
    }
    /** Sync the backward step before raising the weapon, avoiding an early weak contact. */
    public static boolean deferUse(Player player, InteractionHand hand) {
        SuperSpear module = instance;
        Minecraft mc = Minecraft.getInstance();
        if (module == null || module.starting || !module.active() || !module.close.v || module.runup.v <= 0
            || player != mc.player || !ProjectileBoosts.usable(mc) || player.isUsingItem() || !mc.options.keyUse.isDown()) return false;
        if (module.pendingUse && module.owner == player) return true;
        if (player == module.cooldownOwner && player.tickCount < module.next) return false;
        ItemStack held = player.getItemInHand(hand);
        if (!spear(held) || held.get(DataComponents.KINETIC_WEAPON).damageConditions().isEmpty()) return false;
        LivingEntity selected = pick(mc, mc.player, Math.min(40, module.speed.v / 20 + 10));
        if (selected == null) return false;
        double available = DashTargeting.gapToBox(mc.player, selected.getBoundingBox().inflate(.1), 2.5);
        double needed = Math.clamp(module.speed.v / 20 - available, 0, module.runup.v);
        Vec3 back = ProjectileBoosts.dash(player.getYRot(), 20).scale(-1);
        if (needed <= .05 || safeRunup(mc, mc.player, back, needed) <= .05) return false;
        module.clear(); module.owner = mc.player; module.level = mc.level; module.stack = held; module.hand = hand;
        module.slot = player.getInventory().getSelectedSlot(); module.target = selected;
        module.pendingUse = true; module.status = "Preparing close-range run-up";
        return true;
    }
    private void arm(Minecraft mc, LocalPlayer player, InteractionHand usedHand) {
        if (!active() || player != mc.player || !ProjectileBoosts.usable(mc) || !player.isUsingItem()
            || player.getUsedItemHand() != usedHand || !spear(player.getUseItem())) return;
        if (starting && owner == player && stack == player.getUseItem() && hand == usedHand) {
            armedTick = player.tickCount; status = "Waiting for spear wind-up"; return;
        }
        if (owner == player && stack == player.getUseItem() && (player.getTicksUsingItem() > 0 || armedTick == player.tickCount)) return;
        clear();
        if (player == cooldownOwner && player.tickCount < next) { status = "Recharging: normal spear use"; return; }
        KineticWeapon weapon = player.getUseItem().get(DataComponents.KINETIC_WEAPON);
        if (weapon.damageConditions().isEmpty() || readyAfter(weapon) > weapon.computeDamageUseDuration()) return;
        owner = player; level = mc.level; stack = player.getUseItem(); hand = usedHand;
        slot = player.getInventory().getSelectedSlot(); armedTick = player.tickCount;
        target = close.v ? pick(mc, player, Math.min(40, speed.v / 20 + 10)) : null;
        fired = false; preparedRunup = false; status = "Waiting for spear wind-up";
    }
    private boolean valid(Minecraft mc) {
        return owner != null && active() && mc.player == owner && mc.level == level && ProjectileBoosts.usable(mc)
            && owner.getItemInHand(hand) == stack && owner.getInventory().getSelectedSlot() == slot && spear(stack)
            && (pendingUse ? !owner.isUsingItem() && mc.options.keyUse.isDown()
                : owner.isUsingItem() && owner.getUsedItemHand() == hand && owner.getUseItem() == stack);
    }
    private double distance(Minecraft mc, LocalPlayer player, double requested) {
        if (close.v && target != null) return DashTargeting.limitBox(player, requested, 2.5, predictedBox());
        return stop.v ? DashTargeting.limit(mc, player, requested, 2.5, null) : requested;
    }
    private static LivingEntity pick(Minecraft mc, LocalPlayer player, double range) {
        Vec3 eye = player.getEyePosition(), ray = player.getViewVector(1).scale(range);
        LivingEntity result = null; double nearest = range * range;
        for (var entity : mc.level.getEntities(player, player.getBoundingBox().expandTowards(ray).inflate(1), e -> e instanceof LivingEntity)) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isSpectator() || player.isAlliedTo(living) || Friends.isFriend(living) || !player.hasLineOfSight(living)) continue;
            var hit = living.getBoundingBox().inflate(.2).clip(eye, eye.add(ray));
            if (hit.isPresent() && hit.get().distanceToSqr(eye) < nearest) { nearest = hit.get().distanceToSqr(eye); result = living; }
        }
        return result;
    }
    private Vec3 lead() {
        Vec3 motion = target.getKnownMovement();
        if (motion == null || !motion.isFinite() || motion.lengthSqr() > 2.25) return Vec3.ZERO;
        // A full latency extrapolation can aim past a strafing player when they
        // reverse direction. Keep the predicted aim inside their current width.
        Vec3 horizontal = new Vec3(motion.x, 0, motion.z).scale(2);
        double maximum = Math.min(.2, target.getBbWidth() * .33);
        if (horizontal.horizontalDistance() > maximum) horizontal = horizontal.normalize().scale(maximum);
        return new Vec3(horizontal.x, Math.clamp(motion.y * 2, -.15, .15), horizontal.z);
    }
    private AABB predictedBox() { return target.getBoundingBox().move(lead()).inflate(.1); }
    private void track() {
        if (target == null) return;
        float[] angles = CombatActions.angles(owner.getEyePosition(), target.getBoundingBox().getCenter().add(lead()));
        owner.setYRot(angles[0]); owner.setXRot(angles[1]);
    }
    public static double safeRunup(Minecraft mc, LocalPlayer player, Vec3 direction, double maximum) {
        if (!player.onGround()) return 0;
        double safe = 0;
        for (double amount = Math.min(.25, maximum); amount <= maximum + 1e-8; amount = Math.min(maximum, amount + .25)) {
            Vec3 offset = direction.scale(amount);
            AABB box = player.getBoundingBox().move(offset);
            if (!mc.level.hasChunkAt(BlockPos.containing(player.position().add(offset)))
                || !mc.level.noCollision(player, box) || mc.level.noCollision(player, box.move(0, -.12, 0))) break;
            safe = amount; if (amount >= maximum) break;
        }
        return safe;
    }
    private Vec3 apply(LocalPlayer player, Vec3 original, Vec3 flat, String message) {
        Vec3 result = new Vec3(flat.x, original.y, flat.z);
        previous = player.getDeltaMovement(); start = player.position(); dashTick = player.tickCount;
        status = message; player.setDeltaMovement(result); FunModules.resetMomentum();
        return result;
    }
    public static Vec3 movement(LocalPlayer player, Vec3 original) {
        SuperSpear module = instance;
        if (module == null || module.owner != player) return original;
        Minecraft mc = Minecraft.getInstance();
        if (!module.valid(mc)) { module.clear(); return original; }
        if (module.fired && module.remaining == 0) return original;
        if (module.target != null && (!module.target.isAlive() || module.target.isRemoved() || module.target.getBoundingBox().getCenter().distanceToSqr(player.getEyePosition()) > 4096)) {
            module.clear(); module.status = "Selected target unavailable"; return original;
        }
        module.track();
        if (module.pendingUse) {
            double available = DashTargeting.gapToBox(player, module.predictedBox(), 2.5);
            double needed = Math.clamp(module.speed.v / 20 - available, 0, module.runup.v);
            Vec3 back = ProjectileBoosts.dash(player.getYRot(), 20).scale(-1);
            double amount = needed > .05 ? safeRunup(mc, player, back, needed) : 0;
            module.preparedRunup = true;
            if (amount > .05) {
                module.cooldownOwner = player; module.next = player.tickCount + (int)Math.ceil(module.recharge.v * 20);
            }
            return module.apply(player, original, back.scale(amount), "Preparing close-range run-up");
        }
        KineticWeapon weapon = module.stack.get(DataComponents.KINETIC_WEAPON);
        int ticks = player.getTicksUsingItem();
        if (!module.preparedRunup && ticks >= Math.max(1, readyAfter(weapon) - 2)) {
            module.preparedRunup = true;
            if (module.target != null && module.close.v && module.runup.v > 0) {
                double available = DashTargeting.gapToBox(player, module.predictedBox(), 2.5);
                double needed = Math.clamp(module.speed.v / 20 - available, 0, module.runup.v);
                Vec3 back = ProjectileBoosts.dash(player.getYRot(), 20).scale(-1);
                double amount = needed > .05 ? safeRunup(mc, player, back, needed) : 0;
                if (amount > .05) {
                    module.cooldownOwner = player; module.next = player.tickCount + (int)Math.ceil(module.recharge.v * 20);
                    return module.apply(player, original, back.scale(amount), "Preparing close-range run-up");
                }
            }
        }
        if (ticks < readyAfter(weapon)) return original;
        if (ticks > weapon.computeDamageUseDuration()) { module.clear(); module.status = "Spear attack window expired"; return original; }
        if (!module.fired) {
            module.fired = true; module.cooldownOwner = player;
            module.chargeTravel = 0;
            module.next = player.tickCount + (int)Math.ceil(module.recharge.v * 20);
            module.remaining = burstTicks(module.timing.v, PaperMovement.active(mc));
            module.budget = module.distance(mc, player, module.speed.v / 20);
            if (module.target != null && module.close.v && module.budget < strongStep(weapon) * module.remaining) {
                module.remaining = 0; module.status = "Not enough safe run-up room";
                Pulse.toast("Super Spear: need more space for a strong charge", false); return original;
            }
        }
        double requested = module.budget / module.remaining;
        module.remaining--; module.budget -= requested;
        double blocks = module.distance(mc, player, requested);
        if (module.target != null && module.close.v && blocks < strongStep(weapon)) {
            module.remaining = 0; module.status = "Target moved: not enough strong-charge room"; return original;
        }
        if (blocks < .001) { module.status = "Target too close: normal spear use"; return original; }
        Vec3 flat = ProjectileBoosts.dash(player.getYRot(), blocks * 20);
        return module.apply(player, original, flat, "Spear boost sent");
    }
    public static void afterSendChanges(LocalPlayer player) {
        SuperSpear module = instance;
        if (module == null || module.owner != player) return;
        boolean begin = module.pendingUse && module.dashTick >= 0 && module.valid(Minecraft.getInstance());
        module.restore();
        if (begin) {
            module.pendingUse = false; module.starting = true;
            try { Minecraft.getInstance().gameMode.useItem(player, module.hand); }
            finally { module.starting = false; }
            if (!module.valid(Minecraft.getInstance())) module.clear();
        }
    }
    public static void beforeSendChanges(LocalPlayer player) {
        SuperSpear module = instance;
        if (module != null && module.owner == player && module.valid(Minecraft.getInstance())) module.track();
        if (module != null && module.owner == player && module.dashTick >= 0 && module.paper.v && module.start != null) {
            double moved = player.position().subtract(module.start).horizontalDistance();
            // Consecutive client updates can arrive inside one server tick.
            // Account for the whole forward charge, not just its last segment.
            if (module.fired) module.chargeTravel += moved;
            PaperMovement.prepare(player, module.fired ? module.chargeTravel : moved);
        }
    }
    private void restore() {
        if (dashTick >= 0 && owner == Minecraft.getInstance().player) {
            Vec3 current = owner.getDeltaMovement();
            owner.setDeltaMovement(previous.x, current.y, previous.z);
        }
        dashTick = -1; previous = null; start = null;
    }
    private void clear() {
        restore(); owner = null; level = null; stack = null; hand = null; fired = false; remaining = 0; budget = 0; chargeTravel = 0; target = null; preparedRunup = false; pendingUse = false;
    }
    @Override public void tick(Minecraft mc) { if (owner != null && !valid(mc)) { clear(); status = "Ready"; } }
    @Override protected void onDisable() { clear(); cooldownOwner = null; next = 0; status = "Ready"; }
}
