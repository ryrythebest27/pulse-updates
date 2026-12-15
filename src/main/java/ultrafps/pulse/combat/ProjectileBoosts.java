package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** A real, collision-respecting movement tick followed by the ordinary item action. */
public final class ProjectileBoosts {
    public static SuperPearl superPearl;
    public static Railgun railgun;
    private static Pending pending;
    private static boolean executing;
    private ProjectileBoosts() {}
    public static void register() {
        superPearl = Pulse.add(new SuperPearl());
        railgun = Pulse.add(new Railgun());
    }
    public static boolean usable(Minecraft mc) {
        return MovementModules.available(mc, mc.player) && mc.gui.screen() == null && mc.isWindowActive()
            && !MovementModules.flight.active() && !mc.player.isInWater() && !mc.player.isInLava()
            && !mc.player.onClimbable() && !mc.player.input.keyPresses.shift();
    }
    public static Vec3 dash(float yaw, double blocksPerSecond) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle)).scale(blocksPerSecond / 20);
    }
    public static boolean deferPearl(Player player, InteractionHand hand) {
        Minecraft mc = Minecraft.getInstance();
        if (executing || superPearl == null || !superPearl.active() || player != mc.player) return false;
        if (pending != null && !valid(mc, pending)) cancel();
        if (pending != null) return pending.module == superPearl && pending.player == player;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.ENDER_PEARL) || player.isUsingItem() || player.getCooldowns().isOnCooldown(stack)
            || !usable(mc) || !superPearl.ready(mc.player)) return false;
        pending = new Pending(mc, superPearl, hand, stack, false);
        return true;
    }
    public static boolean deferBow(Player player) {
        Minecraft mc = Minecraft.getInstance();
        if (executing || player != mc.player) return false;
        if (pending != null && !valid(mc, pending)) cancel();
        if (pending != null) return pending.bow && pending.player == player;
        if (!player.isUsingItem() || !player.getUseItem().is(Items.BOW)) return false;
        boolean boost = railgun != null && railgun.active() && player.getTicksUsingItem() >= railgun.draw.i()
            && usable(mc) && railgun.ready(mc.player) && !player.getProjectile(player.getUseItem()).isEmpty();
        if (!boost && !(BowAim.drawing(mc) && mc.isWindowActive())) return false;
        BowAim.apply(mc);
        // Bow-only aiming also releases after position/rotation synchronization,
        // preserving ordinary movement inheritance instead of sending a zero-distance move.
        pending = new Pending(mc, boost ? railgun : null, player.getUsedItemHand(), player.getUseItem(), true);
        return true;
    }
    private static boolean valid(Minecraft mc, Pending shot) {
        return mc.player == shot.player && mc.level == shot.level && mc.gameMode == shot.gameMode
            && (shot.module == null ? BowAim.drawing(mc) && mc.isWindowActive() : shot.module.active() && usable(mc))
            && shot.player.tickCount - shot.tick <= 3
            && shot.player.getInventory().getSelectedSlot() == shot.slot
            && shot.player.getItemInHand(shot.hand) == shot.stack && !shot.stack.isEmpty()
            && (!shot.bow || shot.player.isUsingItem() && shot.player.getUsedItemHand() == shot.hand
                && shot.player.getUseItem() == shot.stack);
    }
    public static Vec3 movement(LocalPlayer player, Vec3 original) {
        Pending shot = pending;
        if (shot == null || shot.player != player) return original;
        if (!valid(Minecraft.getInstance(), shot)) { cancel(); return original; }
        if (shot.moved) return original;
        shot.start = player.position(); shot.previous = player.getDeltaMovement(); shot.moved = true;
        Vec3 result = new Vec3(shot.velocity.x, original.y, shot.velocity.z);
        player.setDeltaMovement(result); FunModules.resetMomentum();
        return result;
    }
    public static Vec3 launchMovement(LocalPlayer player) {
        Pending shot = pending;
        return shot != null && shot.player == player && shot.moved ? player.position().subtract(shot.start) : player.getKnownMovement();
    }
    public static void beforeSendChanges(LocalPlayer player) {
        if (player != Minecraft.getInstance().player) return;
        BowAim.apply(Minecraft.getInstance());
        Pending shot = pending;
        if (shot != null && shot.player == player && shot.module != null && shot.module.paper.v && shot.moved && !shot.prepared) {
            shot.prepared = true;
            PaperMovement.prepare(player, player.position().subtract(shot.start).horizontalDistance());
        }
        SuperSpear.beforeSendChanges(player);
    }
    public static void afterSendChanges(LocalPlayer player) {
        Pending shot = pending;
        if (shot == null || shot.player != player) return;
        if (!valid(Minecraft.getInstance(), shot)) { cancel(); return; }
        if (!shot.moved) return;
        executing = true;
        try {
            // Vanilla just sent the single position update for this tick. The server
            // derives known movement from that update before processing this action.
            boolean boosted = player.position().subtract(shot.start).dot(shot.velocity.normalize()) > .05;
            if (shot.bow) shot.gameMode.releaseUsingItem(player);
            else if (!player.getCooldowns().isOnCooldown(shot.stack)) shot.gameMode.useItem(player, shot.hand);
            if (shot.module != null) shot.module.status = boosted ? "One-tick boost sent" : "Dash blocked: normal launch";
        } finally {
            executing = false;
            if (pending == shot) pending = null;
            restore(shot);
        }
    }
    private static void restore(Pending shot) {
        if (shot.module != null && shot.moved && Minecraft.getInstance().player == shot.player) {
            Vec3 current = shot.player.getDeltaMovement();
            shot.player.setDeltaMovement(shot.previous.x, current.y, shot.previous.z);
        }
    }
    private static void cancel() {
        Pending shot = pending; pending = null;
        if (shot != null) { if (shot.module != null) shot.module.status = "Cancelled"; restore(shot); }
    }
    private static final class Pending {
        final Boost module; final LocalPlayer player; final ClientLevel level; final MultiPlayerGameMode gameMode;
        final InteractionHand hand; final ItemStack stack; final int tick, slot; final Vec3 velocity; final boolean bow;
        boolean moved, prepared; Vec3 start, previous;
        Pending(Minecraft mc, Boost module, InteractionHand hand, ItemStack stack, boolean bow) {
            this.module = module; player = mc.player; level = mc.level; gameMode = mc.gameMode;
            this.hand = hand; this.stack = stack; this.bow = bow; tick = player.tickCount; slot = player.getInventory().getSelectedSlot();
            double blocks = module == null ? 0 : module.speed.v / 20;
            if (module != null && module.paper.v && PaperMovement.active(mc)) blocks = PaperMovement.limit(blocks);
            if (module == railgun && railgun.stop.v) blocks = DashTargeting.limit(mc, player, blocks, railgun.gap.v, BowAim.target(mc));
            velocity = dash(player.getYRot(), blocks * 20);
            if (module == null) { start = player.position(); moved = true; }
            else { module.begin(player); module.status = "Preparing launch"; }
        }
    }
    public abstract static class Boost extends Module {
        public final Setting.Num speed;
        public final Setting.Num recharge;
        public final Setting.Bool paper;
        public String status = "Ready";
        private LocalPlayer cooldownOwner; private int next;
        Boost(String id, String name, String description, net.minecraft.world.item.Item icon, double defaultSpeed, double maximumSpeed) {
            super(id, name, description, icon, false, -1, Cat.PVP, Cat.SURVIVAL);
            speed = num("speed", "Dash speed", "One tick of real horizontal movement along your aim. Walls stop the dash. Above 180 blocks/s is experimental: servers commonly correct it. Servers can also disable projectile momentum.", defaultSpeed, 20, maximumSpeed, 5, " blocks/s");
            recharge = num("recharge", "Boost recharge", "Releases during recharge use normal projectile behavior.", .75, .1, 5, .05, " s");
            paper = bool("paper", "Paper compatibility", "On Paper-family servers, prepare a bounded movement allowance before the normal dash update. Caps a burst at 180 blocks (3,600 blocks/s equivalent). Other checks, collisions and chunk limits still apply.", true);
        }
        boolean ready(LocalPlayer player) { return player != cooldownOwner || player.tickCount >= next; }
        void begin(LocalPlayer player) { cooldownOwner = player; next = player.tickCount + (int)Math.ceil(recharge.v * 20); }
        @Override public void tick(Minecraft mc) { if (pending != null && !valid(mc, pending)) cancel(); }
        @Override protected void onDisable() {
            if (pending != null && pending.module == this) cancel();
            cooldownOwner = null; next = 0; status = "Ready";
        }
    }
    public static final class SuperPearl extends Boost {
        SuperPearl() { super("superpearl", "Super Pearl", "Right-click a held pearl to dash for one tick, then throw it with your movement momentum. Uses a real pearl and normal teleport damage; extra speed does not increase pearl damage.", Items.ENDER_PEARL, 80, 5000); }
    }
    public static final class Railgun extends Boost {
        public final Setting.Bool stop = bool("stop", "Stop before target", "Shorten the dash to stay in front of the aimed target. Uses Bow aimbot's selected target when available, or the entity under your aim. Shorter dashes give less momentum.", true);
        public final Setting.Num gap = num("gap", "Target gap", "Minimum horizontal distance to leave before the target when Stop before target is enabled.", 3, 1, 12, .5, " blocks");
        public final Setting.Num draw = num("draw", "Minimum bow draw", "Only boost manual releases charged for at least this many ticks. Supports either hand and Bow aimbot.", 10, 3, 20, 1, " ticks");
        Railgun() { super("railgun", "Railgun", "Release a drawn bow to dash for one tick before firing. Extra server-accepted arrow velocity can increase impact damage. Does not auto-fire or modify damage values.", Items.BOW, 160, 1000); }
    }
}
