package ultrafps.pulse.combat;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

public final class HotbarRefill extends Module {
    public final Setting.Num interval = num("interval", "Refill interval", "Minimum time between inventory swaps.", 4, 2, 20, 1, " ticks");
    private final ItemStack[] previous = new ItemStack[9];
    private LocalPlayer owner;
    private int lastSwap;
    private boolean initialized;
    public HotbarRefill() {
        super("hotbarrefill", "Hotbar Refill", "Refills emptied stackable hotbar items with matching items from your main inventory. Pauses and resets its memory while you manage inventory.", Items.CHEST, false, -1, Cat.SURVIVAL, Cat.PVP);
        Arrays.fill(previous, ItemStack.EMPTY);
    }
    @Override public void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) { reset(); return; }
        if (owner != mc.player) { reset(); owner = mc.player; lastSwap = -100; }
        if (!CombatActions.playing(mc) || mc.player.containerMenu != mc.player.inventoryMenu || !mc.player.containerMenu.getCarried().isEmpty()) { initialized = false; return; }
        if (!initialized) { snapshot(mc); initialized = true; return; }
        if (mc.player.tickCount - lastSwap < interval.i()) return;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack current = mc.player.getInventory().getItem(slot);
            if (current.isEmpty() && !previous[slot].isEmpty() && previous[slot].getMaxStackSize() > 1) {
                int source = findSource(mc, previous[slot]);
                if (source >= 0) {
                    mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, source, slot, ContainerInput.SWAP, mc.player);
                    lastSwap = mc.player.tickCount;
                    snapshot(mc); return;
                }
            }
        }
        snapshot(mc);
    }
    public int findSource(Minecraft mc, ItemStack wanted) {
        int best = -1, count = 0;
        for (int i = 9; i < 36; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(wanted, stack) && stack.getCount() > count) { best = i; count = stack.getCount(); }
        }
        return best;
    }
    private void snapshot(Minecraft mc) { for (int i = 0; i < 9; i++) previous[i] = mc.player.getInventory().getItem(i).copy(); }
    private void reset() { initialized = false; owner = null; Arrays.fill(previous, ItemStack.EMPTY); }
    @Override protected void onDisable() { reset(); }
}
