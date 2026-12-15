package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** One owner at a time; manual slot changes always win. */
public final class ShieldGuard {
    private static ShieldGuard active;
    private LocalPlayer owner;
    private int original = -1, selected = -1, yieldUntil, lastGuardTick;
    public boolean guard(Minecraft mc, Vec3 target, double turnRate) {
        if (!CombatActions.playing(mc) || mc.player.containerMenu != mc.player.inventoryMenu
            || !mc.player.containerMenu.getCarried().isEmpty()) { release(mc); return false; }
        if (owner != null && owner != mc.player) release(mc);
        if (active != null && active != this || mc.player.tickCount < yieldUntil) return false;
        if (owner != null && (mc.player.getInventory().getSelectedSlot() != selected || !mc.player.getMainHandItem().is(Items.SHIELD))) {
            release(mc); yieldUntil = mc.player.tickCount + 10; return false;
        }
        if (owner == null) {
            if (mc.player.isUsingItem()) return false;
            int slot = -1;
            for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(Items.SHIELD)
                && !mc.player.getCooldowns().isOnCooldown(mc.player.getInventory().getItem(i))) { slot = i; break; }
            if (slot < 0) return false;
            owner = mc.player; original = owner.getInventory().getSelectedSlot(); selected = slot; active = this;
            owner.getInventory().setSelectedSlot(slot);
            ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
        }
        if (owner.getCooldowns().isOnCooldown(owner.getMainHandItem())) { release(mc); return false; }
        lastGuardTick = owner.tickCount;
        float[] aim = CombatActions.angles(owner.getEyePosition(), target);
        float step = (float)(turnRate / 20);
        owner.setYRot(owner.getYRot() + Mth.clamp(Mth.wrapDegrees(aim[0] - owner.getYRot()), -step, step));
        owner.setXRot(owner.getXRot() + Mth.clamp(aim[1] - owner.getXRot(), -step, step));
        owner.connection.send(new ServerboundMovePlayerPacket.Rot(owner.getYRot(), owner.getXRot(), owner.onGround(), owner.horizontalCollision));
        if (!owner.isUsingItem() && !mc.gameMode.useItem(owner, InteractionHand.MAIN_HAND).consumesAction()) { release(mc); return false; }
        return owner.isUsingItem();
    }
    public static boolean holding(LocalPlayer player) {
        return active != null && active.owner == player && player.getInventory().getSelectedSlot() == active.selected
            && player.tickCount - active.lastGuardTick <= 2 && CombatActions.playing(Minecraft.getInstance())
            && player.getMainHandItem().is(Items.SHIELD) && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
    }
    public void release(Minecraft mc) {
        LocalPlayer previous = owner; int restore = original, shield = selected;
        owner = null; original = selected = -1;
        if (active == this) active = null;
        if (previous == null || previous != mc.player || mc.gameMode == null) return;
        if (previous.getInventory().getSelectedSlot() != shield) return;
        if (previous.isUsingItem() && previous.getUseItem().is(Items.SHIELD)) mc.gameMode.releaseUsingItem(previous);
        if (restore >= 0) { previous.getInventory().setSelectedSlot(restore); ((MiningSelectionAccess)mc.gameMode).pulse$syncSelected(); }
    }
}
