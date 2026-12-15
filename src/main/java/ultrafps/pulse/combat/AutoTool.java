package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

public final class AutoTool extends Module {
    public final Setting.Num reserve = num("reserve", "Durability reserve", "Skip tools with this many uses or fewer remaining. Your selected tool remains usable manually.", 3, 0, 20, 1, " uses");
    private static final ThreadLocal<Selection> CURRENT = new ThreadLocal<>();
    public AutoTool() { super("autotool", "Auto Tool", "Uses the best suitable hotbar tool for mining, then restores your visible selection before rendering. Also works with Nuker. Keep tools in slots 1-9.", Items.DIAMOND_PICKAXE, false, -1, Cat.SURVIVAL); }
    public static double efficiency(ItemStack stack) {
        for (var entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getKey().is(Enchantments.EFFICIENCY)) { int level = entry.getIntValue(); return level > 0 ? level * level + 1 : 0; }
        }
        return 0;
    }
    public int bestSlot(Minecraft mc, BlockState state) {
        int selected = mc.player.getInventory().getSelectedSlot(), best = selected;
        double bestScore = score(mc.player.getInventory().getItem(selected), state);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= reserve.i()) continue;
            double score = score(stack, state);
            if (score > bestScore + 0.0001) { bestScore = score; best = i; }
        }
        return best;
    }
    public static double score(ItemStack stack, BlockState state) {
        double speed = stack.getDestroySpeed(state);
        if (speed > 1) speed += efficiency(stack);
        // Prefer a tool that preserves the block's drops over an unsuitable high-speed item.
        return (state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state) ? 0 : 10000) + speed;
    }
    public static Selection select(Minecraft mc, BlockPos pos) {
        if (CURRENT.get() != null || UtilityModules.autoTool == null || !UtilityModules.autoTool.active()
            || !CombatActions.playing(mc) || mc.player.isUsingItem() || mc.player.getAbilities().instabuild) return null;
        int original = mc.player.getInventory().getSelectedSlot();
        int best = UtilityModules.autoTool.bestSlot(mc, mc.level.getBlockState(pos));
        if (best == original) return null;
        return new Selection(mc, original, best);
    }
    public static float adjustSpeed(Player player, BlockState state, float speed) {
        Selection current = CURRENT.get();
        if (current == null || current.mc.player != player) return speed;
        double base = player.getMainHandItem().getDestroySpeed(state);
        if (base <= 1) return speed;
        double attribute = player.getAttributeValue(Attributes.MINING_EFFICIENCY);
        // A silent same-tick slot swap does not guarantee the server has refreshed the
        // held-item enchantment attribute yet. Predict base-tool speed until it is
        // actually held; otherwise an early STOP can be rejected and the block reappears.
        return (float) (speed * base / (base + Math.max(0, attribute)));
    }
    public static final class Selection implements AutoCloseable {
        private final Minecraft mc;
        private final int original;
        private boolean closed;
        private Selection(Minecraft mc, int original, int best) {
            this.mc = mc; this.original = original;
            CURRENT.set(this);
            try { mc.player.getInventory().setSelectedSlot(best); ((MiningSelectionAccess) mc.gameMode).pulse$syncSelected(); }
            catch (RuntimeException | Error failure) { close(); throw failure; }
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            try { mc.player.getInventory().setSelectedSlot(original); ((MiningSelectionAccess) mc.gameMode).pulse$syncSelected(); }
            finally { CURRENT.remove(); }
        }
    }
}
