package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.mods.CameraMods;

public final class CombatActions {
    private static HitResult savedHit;
    private static Entity savedCrosshair;
    private static boolean replacedHit;
    private static Rotation rotation;
    private static int restoreSlot = -1;
    private static LocalPlayer sprintPlayer;
    private static boolean previousSprint;
    private static LocalPlayer totemPlayer;
    private static int lastTotemTick = -100;
    private static LivingEntity lockedTarget;
    private static LocalPlayer lockOwner;

    private CombatActions() {}

    public static boolean playing(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.gameMode != null
            && mc.player.isAlive() && !mc.player.isSpectator()
            && mc.gui.screen() == null && !CameraMods.blockInteraction()
            && !CameraMods.freelookActive();
    }

    public static float[] angles(Vec3 origin, Vec3 point) {
        Vec3 delta = point.subtract(origin);
        return new float[] {
            (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90,
            (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))
        };
    }

    public static Vec3 aimPoint(LivingEntity entity) {
        return entity.getBoundingBox().getCenter();
    }

    public static boolean visible(Minecraft mc, Vec3 point) {
        return mc.level.clip(new ClipContext(mc.player.getEyePosition(), point,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    public static LivingEntity target(Minecraft mc, double range, double fov, int targetTypes) {
        LivingEntity best = null;
        double bestAngle = Double.MAX_VALUE;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 view = mc.player.getViewVector(1);
        for (LivingEntity candidate : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(range), entity -> true)) {
            if (!eligible(mc, candidate, range, targetTypes)) continue;
            Vec3 point = aimPoint(candidate);
            double angle = Math.toDegrees(Math.acos(Mth.clamp(view.dot(point.subtract(eye).normalize()), -1, 1)));
            if (angle <= fov / 2 && angle < bestAngle) {
                best = candidate;
                bestAngle = angle;
            }
        }
        return best;
    }

    private static boolean eligible(Minecraft mc, LivingEntity candidate, double range, int targetTypes) {
        if (candidate == null) return false;
        return targetAllowed(mc,candidate,targetTypes)
            && mc.player.getEyePosition().distanceToSqr(ReachActions.hitPoint(mc,candidate)) <= range * range
            && visible(mc, aimPoint(candidate));
    }

    public static boolean targetAllowed(Minecraft mc,LivingEntity candidate,int types){
        return candidate!=null&&((candidate instanceof Player&&types!=1)||(candidate instanceof Mob&&types!=0))
            &&candidate!=mc.player&&candidate.isAlive()&&!candidate.isRemoved()&&!candidate.isSpectator()
            &&candidate.isPickable()&&candidate.isAttackable()&&!mc.player.isPassengerOfSameVehicle(candidate)
            &&!mc.player.isAlliedTo(candidate)&&!Friends.isFriend(candidate);
    }
    private static double acquireRange(Minecraft mc){return CombatModules.aim.customRange.v?CombatModules.aim.acquireRange.v:meleeRange(mc);}
    private static double followRange(){return Math.max(CombatModules.aim.lockRange.v,CombatModules.aim.customRange.v?CombatModules.aim.acquireRange.v:0);}
    public static void lockFromAttack(Minecraft mc,LivingEntity entity){
        if(ComboAssist.enabled()&&entity!=ComboAssist.target(mc))return;
        if(CombatModules.aim!=null&&(CombatModules.aim.active()||SpinAssist.enabled())&&eligible(mc,entity,Math.max(acquireRange(mc),meleeRange(mc)),CombatModules.aim.targets.v)){
            lockedTarget=entity;lockOwner=mc.player;
        }
    }

    public static void followComboTarget(Minecraft mc,LivingEntity entity){
        if(ComboAssist.aiming()&&eligible(mc,entity,followRange(),CombatModules.aim.targets.v)){
            if(lockedTarget!=entity){RealisticAim.clear();SpinAssist.clear();}
            lockedTarget=entity;lockOwner=mc.player;
        }
    }

    public static void clearAimLock() {
        lockedTarget = null;
        lockOwner = null;
        RealisticAim.clear();
        SpinAssist.clear();
    }

    public static LivingEntity currentAimLock(Minecraft mc){
        return mc.player!=null&&mc.level!=null&&lockOwner==mc.player&&CombatModules.aim!=null&&(CombatModules.aim.active()||SpinAssist.enabled())&&eligible(mc,lockedTarget,followRange(),CombatModules.aim.targets.v)?lockedTarget:null;
    }

    private static void acquireAimLock(Minecraft mc) {
        if (!CombatModules.aim.active()&&!SpinAssist.enabled()) return;
        if(ComboAssist.enabled()){followComboTarget(mc,ComboAssist.target(mc));return;}
        LivingEntity clicked = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living ? living : null;
        if (eligible(mc, clicked, acquireRange(mc), CombatModules.aim.targets.v)) {
            lockedTarget = clicked;
        } else if (lockOwner != mc.player || !eligible(mc, lockedTarget, followRange(), CombatModules.aim.targets.v)) {
            lockedTarget = target(mc, acquireRange(mc), CombatModules.aim.fov.v, CombatModules.aim.targets.v);
        }
        lockOwner = mc.player;
    }

    public static double meleeRange(Minecraft mc) {
        return ReachActions.enabled() ? CombatModules.reach.distance.v : Math.min(3.0, mc.player.entityInteractionRange());
    }

    public static void assist(Minecraft mc, double elapsed) {
        if(ComboAssist.enabled())followComboTarget(mc,ComboAssist.target(mc));
        if (BowAim.apply(mc)) { RealisticAim.clear();return; }
        if (!playing(mc) || (!CombatModules.aim.active()&&!SpinAssist.enabled()) || lockOwner != mc.player
            || !eligible(mc, lockedTarget, followRange(), CombatModules.aim.targets.v)) {
            clearAimLock();
            return;
        }
        if(SpinAssist.frame(mc,lockedTarget,elapsed))return;
        if(!CombatModules.aim.active())return;
        if(CombatModules.aim.realistic.v){RealisticAim.track(mc,lockedTarget,elapsed);return;}
        RealisticAim.clear();
        float[] desired = angles(mc.player.getEyePosition(), aimPoint(lockedTarget).add(CooldownSpacing.lead(lockedTarget)));
        float step = (float) (elapsed * CombatModules.aim.speed.v);
        mc.player.setYRot(mc.player.getYRot() + Mth.clamp(Mth.wrapDegrees(desired[0] - mc.player.getYRot()), -step, step));
        if (CombatModules.aim.pitch.v) {
            mc.player.setXRot(Mth.clamp(mc.player.getXRot() + Mth.clamp(desired[1] - mc.player.getXRot(), -step, step), -90, 90));
        }
    }

    /** Runs only inside Minecraft's existing manual attack entry point. */
    public static void prepareManualClick(Minecraft mc) {
        if (!playing(mc) || CombatModules.aim == null) return;
        EntityHitResult extended = ReachActions.pick(mc);
        if (extended != null) replaceHit(mc, extended);
        acquireAimLock(mc);
        if (!CombatModules.silentAim.active()) return;
        LivingEntity target = lockOwner == mc.player && eligible(mc, lockedTarget, meleeRange(mc), CombatModules.silentAim.targets.v)
            ? lockedTarget : target(mc, meleeRange(mc), CombatModules.silentAim.fov.v, CombatModules.silentAim.targets.v);
        if (target == null) return;
        replaceHit(mc, new EntityHitResult(target, ReachActions.enabled() ? ReachActions.hitPoint(mc, target) : aimPoint(target)));
    }

    private static void replaceHit(Minecraft mc, EntityHitResult hit) {
        if (!replacedHit) {
            savedHit = mc.hitResult;
            savedCrosshair = mc.crosshairPickEntity;
            replacedHit = true;
        }
        mc.hitResult = hit;
        mc.crosshairPickEntity = hit.getEntity();
    }

    public static void finishManualClick(Minecraft mc) {
        if (!replacedHit) return;
        mc.hitResult = savedHit;
        mc.crosshairPickEntity = savedCrosshair;
        replacedHit = false;
        savedHit = null;
        savedCrosshair = null;
    }

    public static boolean blockManualClick(Minecraft mc) {
        if (UtilityModules.missGuard == null || !UtilityModules.missGuard.active() || !playing(mc)) return false;
        if (mc.hitResult instanceof EntityHitResult hit)
            return UtilityModules.missGuard.protectFriends.v && Friends.isFriend(hit.getEntity());
        return UtilityModules.missGuard.misses.v && (mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS);
    }

    public static void beforeAttack(Minecraft mc, Entity entity) {
        beforeAttack(mc,entity,false);
    }
    public static void beforeAttack(Minecraft mc, Entity entity,boolean critical) {
        if (!playing(mc) || CombatModules.aim == null || !(entity instanceof LivingEntity target)) return;
        if(critical){sprintPlayer=mc.player;previousSprint=mc.player.isSprinting();mc.player.setSprinting(false);sendSprint(mc.player,false);}
        boolean isPlayer = target instanceof Player;
        if (isPlayer && CombatModules.shield.active() && target.isUsingItem() && target.getUseItem().is(Items.SHIELD)) {
            int selected = mc.player.getInventory().getSelectedSlot();
            for (int slot = 0; slot < 9; slot++) {
                if (!mc.player.getInventory().getItem(slot).is(ItemTags.AXES)) continue;
                if (CombatModules.shield.restore.v) restoreSlot = selected;
                mc.player.getInventory().setSelectedSlot(slot);
                break;
            }
        }
        float yaw = mc.player.getYRot();
        float pitch = mc.player.getXRot();
        if (CombatModules.silentAim.active()) {
            float[] desired = angles(mc.player.getEyePosition(), aimPoint(target));
            yaw = desired[0];
            pitch = desired[1];
        }
        if (isPlayer && CombatModules.backSlap.active()) yaw = mc.player.getYRot() + CombatModules.backSlap.angle.f();
        if (CombatModules.silentAim.active() || (isPlayer && CombatModules.backSlap.active())) {
            if (!critical && isPlayer && CombatModules.backSlap.active() && CombatModules.backSlap.sprintSync.v
                && mc.player.getAttackStrengthScale(0.5f) > 0.9f) {
                // Scope sprint state to the same manual interaction as the facing direction.
                // The server consumes sprint on a successful hit, so prepare it every time.
                sprintPlayer = mc.player;
                previousSprint = mc.player.isSprinting();
                sendSprint(mc.player, false);
                sendSprint(mc.player, true);
                mc.player.setSprinting(true);
            }
            rotation = new Rotation(mc.player, yaw, pitch);
        }
    }

    public static void afterAttack(Minecraft mc) {
        try {
            if (rotation != null) rotation.close();
        } finally {
            rotation = null;
            try {
                if (sprintPlayer != null) {
                    LocalPlayer player = sprintPlayer;
                    sprintPlayer = null;
                    player.setSprinting(previousSprint);
                    // A hit can consume server sprint. A stop/start transition restores a previous sprint
                    // without sending a duplicate START or desynchronizing vanilla's next tick.
                    sendSprint(player, false);
                    if (previousSprint) sendSprint(player, true);
                }
            } finally {
                int slot = restoreSlot;
                restoreSlot = -1;
                if (slot >= 0 && mc.player != null) select(mc.player, slot);
            }
        }
    }

    public static void select(LocalPlayer player, int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (player == null || player != mc.player || mc.level == null || mc.gameMode == null
            || slot < 0 || slot > 8 || !(mc.gameMode instanceof MiningSelectionAccess selection)) return;
        player.getInventory().setSelectedSlot(slot);
        selection.pulse$syncSelected();
    }

    private static void sendSprint(LocalPlayer player, boolean desired) {
        SprintStateAccess state = (SprintStateAccess) player;
        if (state.pulse$sentSprint() == desired) return;
        player.connection.send(new ServerboundPlayerCommandPacket(player, desired
            ? ServerboundPlayerCommandPacket.Action.START_SPRINTING : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
        state.pulse$sentSprint(desired);
    }

    public static void equipTotem(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || !mc.player.isAlive()
            || mc.player.isSpectator() || CameraMods.blockInteraction()) return;
        if (mc.gui.screen() != null && !(mc.gui.screen() instanceof InventoryScreen)) return;
        if (mc.player.containerMenu != mc.player.inventoryMenu || !mc.player.containerMenu.getCarried().isEmpty()) return;
        if (mc.player != totemPlayer) {
            totemPlayer = mc.player;
            lastTotemTick = -100;
        }
        if (mc.player.tickCount - lastTotemTick < 4 || mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
        if (!CombatModules.totem.always.v && mc.player.getHealth() + mc.player.getAbsorptionAmount() > CombatModules.totem.health.v * 2) return;
        for (int slot = 0; slot < 36; slot++) {
            if (!mc.player.getInventory().getItem(slot).is(Items.TOTEM_OF_UNDYING)) continue;
            // SWAP exchanges offhand atomically, preserving the displaced item in the source slot.
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot < 9 ? slot + 36 : slot,
                40, ContainerInput.SWAP, mc.player);
            lastTotemTick = mc.player.tickCount;
            return;
        }
    }

    /** Scope the server-facing rotation to one interaction, restoring before the next rendered frame. */
    public static final class Rotation implements AutoCloseable {
        private final LocalPlayer player;
        private final float yaw;
        private final float pitch;
        private boolean closed;

        public Rotation(LocalPlayer player, float yaw, float pitch) {
            this.player = player;
            this.yaw = player.getYRot();
            this.pitch = player.getXRot();
            player.setYRot(Mth.wrapDegrees(yaw));
            player.setXRot(Mth.clamp(pitch, -90, 90));
            send();
        }

        private void send() {
            player.connection.send(new ServerboundMovePlayerPacket.Rot(player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
        }

        @Override public void close() {
            if (closed) return;
            closed = true;
            player.setYRot(yaw);
            player.setXRot(pitch);
            send();
        }
    }
}
